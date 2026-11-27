package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.mixin.LivingEntityMixin;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public final class UseTracker extends Module {
   private static final String USE = "Использовать";
   private static final String DRINK = "Пить";
   private static final String THROW = "Выкидывать";
   private static final String RECEIVED_EFFECTS = "Полученные эффекты";
   private static final String NOTIFICATIONS = "Уведомления";
   private static final String CHAT = "Чат";
   private static final long POTION_DATA_WAIT_NS = 150_000_000L;
   private static final long RECENT_HAND_NS = 350_000_000L;
   private static final long EFFECT_BATCH_NS = 150_000_000L;
   private static final double MAX_THROW_ORIGIN_DISTANCE_SQUARED = 9.0;

   private final ItemListSetting types = new ItemListSetting(
      "Types", new ModuleEntry(USE, true), new ModuleEntry(DRINK, true),
      new ModuleEntry(THROW, true), new ModuleEntry(RECEIVED_EFFECTS, true)
   );
   private final ItemListSetting output = new ItemListSetting(
      "Вывод", new ModuleEntry(NOTIFICATIONS, true), new ModuleEntry(CHAT, true)
   );
   private final Map<Player, ItemUse> itemUses = new HashMap<>();
   private final Map<Player, PotionHands> potionHands = new HashMap<>();
   private final List<PendingPotion> pendingPotions = new ArrayList<>();
   private final Map<Player, List<ParticleOptions>> visibleEffects = new HashMap<>();
   private final Map<Player, PendingEffects> pendingEffects = new LinkedHashMap<>();
   private final AhEvent2<AhEvent3> tickListener = event -> tick();
   private Map<Integer, Holder<MobEffect>> effectsByParticleColor;
   private ClientLevel level;

   public UseTracker() {
      super("UseTracker", "Уведомления об использовании предметов игроками", Category.MISC);
      this.m_795(this.types, this.output);
   }

   @Override
   public void m_732() {
      this.reset(null);
      super.m_732();
   }

   public void onPotionSpawn(ClientLevel level, AbstractThrownPotion potion, int ownerId) {
      if (!this.m_776() || !this.types.m_7145(THROW) || !this.syncLevel(level)) return;

      Item item = potion instanceof ThrownLingeringPotion ? Items.LINGERING_POTION : Items.SPLASH_POTION;
      Entity owner = getOwner(potion, ownerId);
      if (owner != null && !(owner instanceof Player)) return;

      long now = System.nanoTime();
      ItemStack held = ItemStack.EMPTY;
      if (owner instanceof Player player && player.getEyePosition().distanceToSqr(potion.position()) <= MAX_THROW_ORIGIN_DISTANCE_SQUARED) {
         held = this.findHeldPotion(player, item, now).copyWithCount(1);
      }
      this.pendingPotions.add(new PendingPotion(potion, item, ownerId, owner instanceof Player player ? player : null, held, now));
   }

   public void beforeEffectUpdate(ClientLevel level, ClientboundUpdateMobEffectPacket packet) {
      if (!this.m_776() || !this.types.m_7145(RECEIVED_EFFECTS) || !this.syncLevel(level)
         || !(level.getEntity(packet.getEntityId()) instanceof Player player)) return;

      Holder<MobEffect> type = packet.getEffect();
      int duration = packet.getEffectDurationTicks();
      int amplifier = packet.getEffectAmplifier();
      if (isNewOrRefreshedEffect(player.getEffect(type), amplifier, duration)) {
         this.queueEffect(player, type, new MobEffectInstance(type, duration, amplifier), System.nanoTime());
      }
   }

   private static boolean isNewOrRefreshedEffect(MobEffectInstance previous, int amplifier, int duration) {
      if (duration == 0) return false;
      if (previous == null || amplifier > previous.getAmplifier()) return true;
      return amplifier == previous.getAmplifier() && !previous.isInfiniteDuration()
         && (duration == MobEffectInstance.INFINITE_DURATION || duration > previous.getDuration() + 2L);
   }

   private boolean syncLevel(ClientLevel level) {
      if (this.level != level) this.reset(level);
      return level != null;
   }

   private void reset(ClientLevel level) {
      this.level = level;
      this.itemUses.clear();
      this.potionHands.clear();
      this.pendingPotions.clear();
      this.visibleEffects.clear();
      this.pendingEffects.clear();
   }

   private void tick() {
      if (!this.syncLevel(f_11537.level) || f_11537.player == null) return;

      long now = System.nanoTime();
      boolean trackThrows = this.types.m_7145(THROW);
      boolean trackEffects = this.types.m_7145(RECEIVED_EFFECTS);
      this.itemUses.keySet().removeIf(player -> player.isRemoved() || !player.isAlive());
      this.potionHands.entrySet().removeIf(entry -> entry.getKey().isRemoved() || now - entry.getValue().observedAt() > RECENT_HAND_NS);
      this.visibleEffects.keySet().removeIf(Player::isRemoved);

      for (Player player : this.level.players()) {
         if (!player.isAlive() || player.isRemoved()) continue;
         this.itemUses.computeIfAbsent(player, unused -> new ItemUse()).update(player);
         if (trackThrows) this.rememberHands(player, now);
         if (trackEffects && player != f_11537.player) this.trackVisibleEffects(player, now);
      }

      if (trackThrows) {
         this.flushPotions(now);
      } else {
         this.potionHands.clear();
         this.pendingPotions.clear();
      }

      if (trackEffects) {
         this.flushEffects(now);
      } else {
         this.visibleEffects.clear();
         this.pendingEffects.clear();
      }
   }

   private void rememberHands(Player player, long now) {
      ItemStack main = player.getMainHandItem();
      ItemStack off = player.getOffhandItem();
      if (!isThrownPotion(main) && !isThrownPotion(off)) return;
      this.potionHands.put(player, new PotionHands(
         isThrownPotion(main) ? main.copyWithCount(1) : ItemStack.EMPTY,
         isThrownPotion(off) ? off.copyWithCount(1) : ItemStack.EMPTY, now
      ));
   }

   private ItemStack findHeldPotion(Player player, Item item, long now) {
      ItemStack main = player.getMainHandItem();
      ItemStack off = player.getOffhandItem();
      if (main.is(item) || off.is(item)) return selectHeldPotion(main, off, item);

      PotionHands recent = this.potionHands.get(player);
      return recent != null && now - recent.observedAt() <= RECENT_HAND_NS
         ? selectHeldPotion(recent.main(), recent.off(), item) : ItemStack.EMPTY;
   }

   private static ItemStack selectHeldPotion(ItemStack main, ItemStack off, Item item) {
      if (!main.is(item)) return off.is(item) ? off : ItemStack.EMPTY;
      return off.is(item) && !ItemStack.isSameItemSameComponents(main, off) ? ItemStack.EMPTY : main;
   }

   private static boolean isThrownPotion(ItemStack stack) {
      return stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
   }

   private static Entity getOwner(AbstractThrownPotion potion, int ownerId) {
      Entity owner = potion.getOwner();
      return owner != null || ownerId == 0 ? owner : potion.level().getEntity(ownerId);
   }

   private void flushPotions(long now) {
      var iterator = this.pendingPotions.iterator();
      while (iterator.hasNext()) {
         PendingPotion pending = iterator.next();
         AbstractThrownPotion potion = pending.potion();
         ItemStack projectileStack = potion.getItem();
         // Minecraft initializes both projectile types with a water potion before receiving metadata.
         boolean hasData = hasPotionData(projectileStack, false);
         // The spawn packet precedes the item metadata, including for a potion that breaks within one tick.
         if (now - pending.spawnedAt() < POTION_DATA_WAIT_NS && !hasData) continue;
         iterator.remove();

         Entity entity = pending.owner() != null ? pending.owner() : getOwner(potion, pending.ownerId());
         if (entity != null && !(entity instanceof Player)) continue;
         boolean fromHand = !hasData && hasPotionData(pending.held(), true);
         ItemStack stack = hasData ? projectileStack : fromHand ? pending.held() : pending.item().getDefaultInstance();
         if (!hasData && !fromHand) stack.set(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
         this.showThrow(stack, entity instanceof Player player ? player : null, fromHand);
      }
   }

   private static Component customItemName(ItemStack stack) {
      Component custom = stack.get(DataComponents.CUSTOM_NAME);
      if (custom != null) return custom;
      return stack.getComponentsPatch().get(DataComponentMap.EMPTY, DataComponents.ITEM_NAME);
   }

   private static boolean hasPotionData(ItemStack stack, boolean allowDefaultContents) {
      if (!isThrownPotion(stack)) return false;
      if (customItemName(stack) != null) return true;
      PotionContents contents = allowDefaultContents
         ? stack.get(DataComponents.POTION_CONTENTS)
         : stack.getComponentsPatch().get(DataComponentMap.EMPTY, DataComponents.POTION_CONTENTS);
      return contents != null
         && (contents.customName().isPresent() || contents.hasEffects()
            || contents.potion().isPresent() && (allowDefaultContents || !contents.is(Potions.WATER)));
   }

   private void showThrow(ItemStack stack, Player owner, boolean fromHand) {
      PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
      MutableComponent message = owner == null
         ? Component.literal("Брошено ")
         : accent(owner.getGameProfile().name()).append(Component.literal(" бросил ").withColor(0xFFFFFF));
      if (fromHand) message.append(Component.literal("≈ ").withColor(0xFFFFFF));
      Component name = potionName(stack, contents);
      message.append((name == null ? Component.translatable(stack.getItem().getDescriptionId()) : name.copy())
         .withColor(AmbienceUtils.m_2304(0) & 0xFFFFFF));

      MutableComponent hudMessage = message.copy();
      var effects = contents.getAllEffects().iterator();
      if (name == null && effects.hasNext()) {
         MobEffectInstance first = effects.next();
         hudMessage.append(" · ").append(effectName(first.getEffect(), first.getAmplifier()).withColor(0xFFFFFF));
         if (effects.hasNext()) hudMessage.append(" и др.");
      }
      this.hud(hudMessage, stack, owner == f_11537.player);
      if (this.output.m_7145(CHAT)) {
         MutableComponent chat = message.copy();
         boolean first = true;
         for (MobEffectInstance effect : contents.getAllEffects()) {
            chat.append(Component.literal(first ? " · " : ", ").withColor(0xFFFFFF));
            chat.append(effectName(effect.getEffect(), effect.getAmplifier()).withColor(0xFFFFFF));
            first = false;
         }
         AiTesterUtils.m_6731(chat);
      }
   }

   private static Component potionName(ItemStack stack, PotionContents contents) {
      Component customName = customItemName(stack);
      if (customName != null) return customName;
      if (contents.customName().isPresent()) {
         String name = contents.customName().get();
         return Component.translatableWithFallback(stack.getItem().getDescriptionId() + ".effect." + name, name);
      }
      if (contents.hasEffects()) {
         String special = identifyPotion(contents);
         if (special != null) return Component.literal(special);
      }
      boolean namedBasePotion = contents.potion()
         .filter(potion -> !potion.equals(Potions.WATER) || contents.customEffects().isEmpty()).isPresent();
      return namedBasePotion ? stack.getHoverName() : null;
   }

   private static String identifyPotion(PotionContents contents) {
      Set<String> keys = new HashSet<>();
      for (MobEffectInstance effect : contents.getAllEffects()) {
         var id = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
         if (id != null && id.getNamespace().equals("minecraft")) keys.add(id.getPath() + ":" + effect.getAmplifier());
      }
      if (keys.containsAll(Set.of("strength:3", "speed:2")) && (keys.contains("haste:1") || keys.contains("haste:0"))) return "[★] Зелье Ассасина";
      if (keys.containsAll(Set.of("poison:1", "slowness:2", "hunger:4", "glowing:0"))) return "[★] Зелье Радиации";
      if (keys.containsAll(Set.of("weakness:2", "mining_fatigue:1", "wither:2", "blindness:0"))) return "[★] Снотворное";
      if (keys.containsAll(Set.of("resistance:0", "fire_resistance:0", "health_boost:2"))) return "[★] Зелье Палладина";
      if (keys.containsAll(Set.of("slowness:8", "speed:4", "blindness:8", "glowing:0"))) return "[★] Хлопушка";
      if (keys.containsAll(Set.of("instant_health:1", "regeneration:1", "invisibility:0"))) return "[★] Святая вода";
      if (keys.containsAll(Set.of("strength:4", "slowness:3"))) return "[★] Зелье Гнева";
      return null;
   }

   private void trackVisibleEffects(Player player, long now) {
      List<ParticleOptions> current = player.getEntityData().get(LivingEntityMixin.dimasik$getEffectParticles());
      List<ParticleOptions> previous = this.visibleEffects.put(player, current);
      if (previous == null || previous == current || current.isEmpty()) return;

      Set<Holder<MobEffect>> previousTypes = this.visibleEffectTypes(previous);
      for (Holder<MobEffect> type : this.visibleEffectTypes(current)) {
         if (!previousTypes.contains(type) && !player.hasEffect(type)) this.queueEffect(player, type, null, now);
      }
   }

   private Set<Holder<MobEffect>> visibleEffectTypes(List<ParticleOptions> particles) {
      if (this.effectsByParticleColor == null) this.effectsByParticleColor = buildParticleColorIndex();
      Set<Holder<MobEffect>> types = new HashSet<>();
      for (ParticleOptions particle : particles) {
         if (particle instanceof ColorParticleOption color && particle.getType() == ParticleTypes.ENTITY_EFFECT) {
            int rgb = (Math.round(color.getRed() * 255) << 16) | (Math.round(color.getGreen() * 255) << 8) | Math.round(color.getBlue() * 255);
            Holder<MobEffect> effect = this.effectsByParticleColor.get(rgb);
            if (effect != null) types.add(effect);
         }
      }
      return types;
   }

   private static Map<Integer, Holder<MobEffect>> buildParticleColorIndex() {
      Map<Integer, Holder<MobEffect>> byColor = new HashMap<>();
      Set<Integer> ambiguous = new HashSet<>();
      BuiltInRegistries.MOB_EFFECT.listElements().forEach(effect -> {
         ParticleOptions particle = new MobEffectInstance(effect).getParticleOptions();
         if (particle.getType() == ParticleTypes.ENTITY_EFFECT) {
            int color = effect.value().getColor() & 0xFFFFFF;
            if (byColor.putIfAbsent(color, effect) != null) ambiguous.add(color);
         }
      });
      ambiguous.forEach(byColor::remove);
      return byColor;
   }

   private void queueEffect(Player player, Holder<MobEffect> type, MobEffectInstance details, long now) {
      PendingEffects pending = this.pendingEffects.computeIfAbsent(player, unused -> new PendingEffects(now));
      if (details != null || !pending.effects().containsKey(type)) pending.effects().put(type, details);
   }

   private void flushEffects(long now) {
      var iterator = this.pendingEffects.entrySet().iterator();
      while (iterator.hasNext()) {
         var entry = iterator.next();
         PendingEffects pending = entry.getValue();
         if (now - pending.firstUpdateAt() < EFFECT_BATCH_NS) continue;
         iterator.remove();

         Player player = entry.getKey();
         if (player.isRemoved()) continue;
         MutableComponent prefix = accent(player.getGameProfile().name())
            .append(Component.literal(" получил ").withColor(0xFFFFFF));
         MutableComponent chat = prefix.copy();
         boolean first = true;
         for (var effect : pending.effects().entrySet()) {
            Holder<MobEffect> type = effect.getKey();
            MobEffectInstance details = effect.getValue();
            Component description = effectDescription(type, details);
            if (!first) chat.append(", ");
            chat.append(description);
            first = false;

            ItemStack icon = new ItemStack(Items.POTION);
            icon.set(DataComponents.POTION_CONTENTS, PotionContents.EMPTY.withEffectAdded(details == null ? new MobEffectInstance(type) : details));
            this.hud(prefix.copy().append(description), icon, player == f_11537.player);
         }
         if (this.output.m_7145(CHAT)) AiTesterUtils.m_6731(chat);
      }
   }

   private static Component effectDescription(Holder<MobEffect> type, MobEffectInstance details) {
      if (details == null) return type.value().getDisplayName().copy().withColor(0xFFFFFF);

      int seconds = (int)((details.getDuration() + 19L) / 20);
      String duration = details.isInfiniteDuration() ? "∞" : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
      return effectName(type, details.getAmplifier()).append(" (" + duration + ")").withColor(0xFFFFFF);
   }

   private static MutableComponent effectName(Holder<MobEffect> type, int amplifier) {
      Component name = type.value().getDisplayName();
      if (amplifier == 0) return name.copy();
      Component level = Component.translatableWithFallback("potion.potency." + amplifier, Integer.toString(amplifier + 1));
      return Component.translatable("potion.withAmplifier", name, level);
   }

   private void hud(Component message, ItemStack stack, boolean self) {
      if (this.output.m_7145(NOTIFICATIONS)) {
         ArrowSwapComponent.m_1791(message, stack, AmbienceUtils.m_2304(0), self ? HudMode.SELF_USE : HudMode.PLAYER_USE);
      }
   }

   private static MutableComponent accent(String text) {
      return Component.literal(text).withColor(AmbienceUtils.m_2304(0) & 0xFFFFFF);
   }

   private final class ItemUse {
      private int ticks;
      private int duration;
      private ItemStack stack = ItemStack.EMPTY;

      private void update(Player player) {
         if (player.isUsingItem()) {
            ItemStack used = player.getUseItem();
            ItemUseAnimation animation = used.getUseAnimation();
            if (animation != ItemUseAnimation.EAT && animation != ItemUseAnimation.DRINK) {
               this.clear();
               return;
            }
            int using = player.getTicksUsingItem();
            if (this.stack.isEmpty() || using < this.ticks || !ItemStack.isSameItemSameComponents(this.stack, used)) {
               this.stack = used.copyWithCount(1);
            }
            this.ticks = using;
            this.duration = this.stack.getUseDuration(player);
            return;
         }

         if (this.ticks > 0 && this.duration > 0 && this.ticks >= this.duration - 1 && !this.stack.isEmpty()) {
            boolean drink = this.stack.getUseAnimation() == ItemUseAnimation.DRINK;
            boolean self = player == f_11537.player;
            if (UseTracker.this.types.m_7145(drink ? DRINK : USE)) {
               MutableComponent message = self
                  ? Component.literal(drink ? "Вы выпили " : "Вы съели ")
                  : Component.empty().append(accent(player.getName().getString())).append(drink ? " выпил " : " съел ");
               message.append(accent(this.stack.getHoverName().getString()));
               UseTracker.this.hud(message, this.stack, self);
               if (UseTracker.this.output.m_7145(CHAT)) AiTesterUtils.m_6731(message);
            }
         }
         this.clear();
      }

      private void clear() {
         this.ticks = 0;
         this.duration = 0;
         this.stack = ItemStack.EMPTY;
      }
   }

   private record PotionHands(ItemStack main, ItemStack off, long observedAt) {
   }

   private record PendingPotion(AbstractThrownPotion potion, Item item, int ownerId, Player owner, ItemStack held, long spawnedAt) {
   }

   private record PendingEffects(long firstUpdateAt, Map<Holder<MobEffect>, MobEffectInstance> effects) {
      private PendingEffects(long firstUpdateAt) {
         this(firstUpdateAt, new LinkedHashMap<>());
      }
   }
}
