package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.inventory.ItemShortcut;
import dev.dimasik.client.system.feature.HolyWorldData;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.graphics.ShaderComponent6;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import org.joml.Vector2f;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.mixin.BossHealthOverlayMixin_2;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.AABB;
import java.util.UUID;

public class HolyWorldHelper extends Module {
   private final IntegerSetting tridentKey = new IntegerSetting("Трезубец");
   private final IntegerSetting healKey = new IntegerSetting("Исцеление");
   private final IntegerSetting chorusKey = new IntegerSetting("Хорус");
   private final CheckboxSetting radiusSetting = new CheckboxSetting("Отображать радиус", true);
   private final CheckboxSetting bossTimerSetting = new CheckboxSetting("Таймер действия", true);
   private final CheckboxSetting mineHelperSetting = new CheckboxSetting("Хелпер шахт", false);
   private static final UUID STUN_BAR = UUID.fromString("00000000-0000-0000-0000-000000000077");
   private static final UUID TRAP_BAR = UUID.fromString("00000000-0000-0000-0000-000000000078");
   private static final UUID MINE_BAR = UUID.fromString("00000000-0000-0000-0000-000000000079");
   private final HolyWorldMineTimer mineTimer = new HolyWorldMineTimer();
   private LocalPlayer useOwner;
   private ItemStack displaced = ItemStack.EMPTY;
   private boolean swapped;
   private long useStarted;
   private final IntegerSetting f_9100;
   private final IntegerSetting f_9101;
   private final IntegerSetting f_9102;
   private final IntegerSetting f_9103;
   private final IntegerSetting f_9104;
   private final IntegerSetting f_9105;
   private final CheckboxSetting f_9106;
   private final CheckboxSetting f_9107;
   private final Queue<HolyWorldHelper.i2bLwhBEi5HI6cmT> f_9108;
   private final List<HolyWorldData> f_9109;
   private final ShaderComponent6 f_9110;
   private ClientLevel f_9111;
   private HolyWorldHelper.hVDindftTeKTtA2A f_9112;
   private Item f_9113;
   private int f_9114;
   private int f_9115;
   private long f_9116;
   private final AhEvent2<AhEvent> f_9117;
   private final AhEvent2<AhEvent3> f_9118;
   private final AhEvent2<AuraEvent2> f_9119;
   private final AhEvent2<AntiServerSwapEvent> f_9120;
   private final AhEvent2<AimAssistEvent> f_9121;
   private final AhEvent2<AimAssistEvent3> f_9122;
   private static final String f_9123 = "HolyWorld Helper";
   private static final String f_9124 = "Помощник для сервера HolyWorld";
   private static final String f_9125 = "Штучка";
   private static final String f_9126 = "Стан";
   private static final String f_9127 = "Взрывная трапка";
   private static final String f_9128 = "Трапка (Хорус)";
   private static final String f_9129 = "Снежок";
   private static final String f_9130 = "Рюкзак (Шалкер)";
   private static final String f_9131 = "Полная остановка";
   private static final String f_9132 = "Таймеры эффектов";
   private static final String f_9133 = "minecraft:entity.generic.explode";
   private static final long f_9134 = 15000L;
   private static final long f_9135 = 11000L;
   private static final String f_9136 = "minecraft:block.beacon.deactivate";
   private static final float f_9137 = 1.5F;
   private static final long f_9138 = 15000L;
   private static final long f_9139 = 11000L;
   private static final double f_9140 = 1000.0;
   private static final String f_9141 = "%.1fs";
   private static final double f_9142 = 10.0;
   private static final double f_9143 = 10.0;
   private static final float f_9144 = 34.0F;
   private static final float f_9145 = 24.0F;
   private static final float f_9146 = 0.5F;
   private static final float f_9147 = 0.5F;
   private static final float f_9148 = 9.0F;
   private static final double f_9149 = 205.0;
   private static final float f_9150 = 7.0F;
   private static final double f_9151 = 140.0;
   private static final float f_9152 = 7.0F;
   private static final double f_9153 = 38.0;
   private static final float f_9154 = 6.0F;
   private static final float f_9155 = 4.0F;
   private static final float f_9156 = 27.0F;
   private static final float f_9157 = 4.0F;
   private static final double f_9158 = 255.0;
   private static final String f_9159 = "null";
   private static final String f_9160 = "(?:-|#)(\\d+)";
   private static final long f_9161 = 100L;
   private static final double f_9162 = 2.25;

   private int m_3124(int var1) {
      return var1 < 9 ? var1 + 36 : var1;
   }

   private void m_3126() {
      if (f_11537.player.containerMenu != f_11537.player.inventoryMenu || !f_11537.player.inventoryMenu.getCarried().isEmpty() || f_11537.player.isUsingItem()) {
         this.m_3128();
         return;
      }
      if (this.matches(f_11537.player.getOffhandItem(), this.f_9113)) {
         if (!f_11537.player.getCooldowns().isOnCooldown(f_11537.player.getOffhandItem())) {
            f_11537.gameMode.useItem(f_11537.player, InteractionHand.OFF_HAND);
         }
         this.m_3128();
         return;
      }
      int var1 = this.m_3132(this.f_9113);
      if (var1 == -1) {
         this.m_3128();
      } else {
         int var2 = f_11537.player.getInventory().selected;
         if (f_11537.player.getCooldowns().isOnCooldown(f_11537.player.getInventory().getItem(var1))) { this.m_3128(); return; }
         if (this.f_9106.m_8768()) f_11537.player.setSprinting(false);
         this.f_9114 = this.m_3124(var1);
         this.f_9115 = var2;
         this.useOwner = f_11537.player;
         this.swapped = var1 != var2;
         if (this.swapped) {
            this.displaced = f_11537.player.getMainHandItem().copy();
            f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId, this.f_9114, this.f_9115, ContainerInput.SWAP, f_11537.player);
         }
         f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
         f_11537.player.swing(InteractionHand.MAIN_HAND);
         if (f_11537.gui.screen() == null) {
            f_11537.player.connection.send(new ServerboundContainerClosePacket(f_11537.player.containerMenu.containerId));
         }

         this.f_9116 = System.currentTimeMillis() + f_9161;
         this.useStarted = System.currentTimeMillis();
         this.f_9112 = HolyWorldHelper.hVDindftTeKTtA2A.RESTORE;
      }
   }

   public boolean m_3127() {
      if (this.m_3134() && this.f_9112 == HolyWorldHelper.hVDindftTeKTtA2A.IDLE && this.m_3132(Items.POPPED_CHORUS_FRUIT) != -1) {
         this.f_9113 = Items.POPPED_CHORUS_FRUIT;
         this.f_9112 = HolyWorldHelper.hVDindftTeKTtA2A.USE;
         return true;
      } else {
         return false;
      }
   }

   private void m_3128() {
      this.f_9112 = HolyWorldHelper.hVDindftTeKTtA2A.IDLE;
      this.f_9113 = null;
      this.f_9114 = -1;
      this.f_9115 = -1;
      this.f_9116 = 0L;
      this.useOwner = null;
      this.displaced = ItemStack.EMPTY;
      this.swapped = false;
   }

   private void m_3129(AhEvent3 var1) {
      if (!this.m_3134()) {
         this.m_3128();
         this.f_9108.clear();
         this.f_9109.clear();
         this.f_9110.m_7648();
         this.f_9111 = null;
         this.removeBossBars();
      } else {
         if (this.f_9111 != f_11537.level) {
            this.m_3128();
            this.f_9108.clear();
            this.f_9109.clear();
            this.f_9110.m_7648();
            this.f_9111 = f_11537.level;
            this.removeBossBars();
         }

         HolyWorldHelper.i2bLwhBEi5HI6cmT var2;
         while ((var2 = this.f_9108.poll()) != null) {
            this.m_3142(var2);
         }

         long var3 = System.currentTimeMillis();
         Iterator var5 = this.f_9109.iterator();

         while (var5.hasNext()) {
            HolyWorldData var6 = (HolyWorldData)var5.next();
            if (var6.expiresAt() <= var3) {
               if (var6.item() == Items.NETHER_STAR) {
                  this.f_9110.m_7646(var6.position());
               }

               var5.remove();
            }
         }

         if (this.f_9112 == HolyWorldHelper.hVDindftTeKTtA2A.USE) {
            this.m_3126();
         } else if (this.f_9112 == HolyWorldHelper.hVDindftTeKTtA2A.RESTORE && this.useOwner != f_11537.player) {
            this.m_3128();
         } else if (this.f_9112 == HolyWorldHelper.hVDindftTeKTtA2A.RESTORE && System.currentTimeMillis() >= this.f_9116 && f_11537.player.containerMenu == f_11537.player.inventoryMenu && f_11537.player.inventoryMenu.getCarried().isEmpty() && (!f_11537.player.isUsingItem() || System.currentTimeMillis() - this.useStarted > 4000L)) {
            this.m_3140();
         }
         this.updateBossBars(var3);
      }
   }

   @Override
   public void m_732() {
      this.f_9108.clear();
      this.f_9109.clear();
      this.f_9110.m_7648();
      this.f_9111 = null;
      this.removeBossBars();
      if (this.f_9112 == HolyWorldHelper.hVDindftTeKTtA2A.RESTORE && this.m_3134()) {
         this.m_3140();
      } else {
         this.m_3128();
      }
   }

   private String m_3130() {
      return f_11537.level == null ? f_9159 : f_11537.level.dimension().identifier().getPath();
   }

   private static String m_3131(ClientboundSoundPacket var0) {
      Identifier var1 = ((SoundEvent)var0.getSound().value()).location();
      return var1 == null ? "" : var1.toString();
   }

   private int m_3132(Item var1) {
      if (f_11537.player != null && var1 != null) {
         for (int var2 = 0; var2 < 36; var2++) {
            if (this.matches(f_11537.player.getInventory().getItem(var2), var1)) {
               return var2;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private boolean matches(ItemStack stack, Item item) {
      if (!stack.is(item)) return false;
      if (item != Items.SPLASH_POTION) return true;
      PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
      if (contents == null) return false;
      for (var effect : contents.getAllEffects()) if (effect.getEffect().equals(MobEffects.INSTANT_HEALTH)) return true;
      return false;
   }

   private void m_3133(AuraEvent2 var1) {
      if (this.f_9112 != HolyWorldHelper.hVDindftTeKTtA2A.IDLE && this.f_9106.m_8768()) {
         var1.m_7590(0.0F);
         var1.m_7596(0.0F);
         var1.m_7587(false);
         var1.m_7597(false);
         var1.m_7599(false);
         var1.m_7594(false);
      }
   }

   private boolean m_3134() {
      return f_11537.player != null && f_11537.level != null && f_11537.gameMode != null && f_11537.getConnection() != null;
   }

   private int m_3135() {
      if (f_11537.level == null) {
         return -1;
      }

      Objective var1 = f_11537.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
      if (var1 == null) {
         return -1;
      }

      Matcher var2 = Pattern.compile(f_9160).matcher(var1.getDisplayName().getString());
      return var2.find() ? Integer.parseInt(var2.group(1)) : -1;
   }

   private boolean m_3136(IntegerSetting var1, int var2) {
      return var1.m_8768() >= 0 && var1.m_8768() == var2;
   }

   private boolean m_3137(ClientboundLevelParticlesPacket var1) {
      return var1.getParticle().getType() == ParticleTypes.POOF
              || var1.getParticle().getType() == ParticleTypes.EXPLOSION
              || var1.getParticle().getType() == ParticleTypes.EXPLOSION_EMITTER;
   }

   private void m_3138(AntiServerSwapEvent var1) {
      if (this.f_9107.m_8768() || this.bossTimerSetting.m_8768() || this.radiusSetting.m_8768()) {
         if (!(var1.m_5619() instanceof ClientboundSoundPacket var2)) {
            if (var1.m_5619() instanceof ClientboundLevelParticlesPacket var7 && this.m_3137(var7)) {
               this.f_9108.add(new HolyWorldHelper.i2bLwhBEi5HI6cmT(Items.PRISMARINE_SHARD, new Vec3(var7.getX(), var7.getY(), var7.getZ()), f_9139));
            } else if (var1.m_5619() instanceof ClientboundLevelParticlesPacket var7 && var7.getParticle().getType() == ParticleTypes.SQUID_INK) {
               this.f_9108.add(new HolyWorldHelper.i2bLwhBEi5HI6cmT(Items.NETHER_STAR, new Vec3(var7.getX(), var7.getY(), var7.getZ()), f_9138));
            }
         } else {
            String var8 = m_3131(var2);
            float var4 = var2.getVolume();
            float var5 = var2.getPitch();
            BlockPos var6 = BlockPos.containing(var2.getX(), var2.getY(), var2.getZ());
            if (var8.contains(f_9133) && (var4 == 1.0F || var5 == 1.0F)) {
               this.f_9108.add(new HolyWorldHelper.i2bLwhBEi5HI6cmT(Items.NETHER_STAR, Vec3.atCenterOf(var6), f_9134));
               this.f_9108.add(new HolyWorldHelper.i2bLwhBEi5HI6cmT(Items.PRISMARINE_SHARD, Vec3.atCenterOf(var6.above()), f_9135));
            }

            if (var8.contains(f_9136)) {
               this.f_9108.add(new HolyWorldHelper.i2bLwhBEi5HI6cmT(Items.NETHER_STAR, Vec3.atCenterOf(var6), f_9138));
            }
         }
      }
   }

   public HolyWorldHelper() {
      super(f_9123, f_9124, Category.MISC);
      this.f_9100 = new IntegerSetting(f_9125);
      this.f_9101 = new IntegerSetting(f_9126);
      this.f_9102 = new IntegerSetting(f_9127);
      this.f_9103 = new IntegerSetting(f_9128);
      this.f_9104 = new IntegerSetting(f_9129);
      this.f_9105 = new IntegerSetting(f_9130);
      this.f_9106 = new CheckboxSetting(f_9131, false);
      this.f_9107 = new CheckboxSetting(f_9132, true);
      this.f_9108 = new ConcurrentLinkedQueue<>();
      this.f_9109 = new ArrayList<>();
      this.f_9110 = new ShaderComponent6();
      this.f_9112 = HolyWorldHelper.hVDindftTeKTtA2A.IDLE;
      this.f_9114 = -1;
      this.f_9115 = -1;
      this.f_9117 = this::m_3143;
      this.f_9118 = this::m_3129;
      this.f_9119 = this::m_3133;
      this.f_9120 = this::m_3138;
      this.f_9121 = this::m_3139;
      this.f_9122 = this::m_3144;
      this.m_795(this.tridentKey, this.healKey, this.chorusKey, this.f_9100, this.f_9101, this.f_9102, this.f_9103, this.f_9104, this.f_9105, this.f_9106, this.f_9107, this.radiusSetting, this.bossTimerSetting, this.mineHelperSetting);
   }

   private void m_3139(AimAssistEvent var1) {
      if (this.f_9107.m_8768() && var1.m_6083() != null && f_11537.level != null) {
         String var2 = this.m_3130();
         int var3 = this.m_3135();

         for (HolyWorldData var5 : this.f_9109) {
            if (var5.world().equals(var2) && (var5.anarchy() < 0 || var3 < 0 || var5.anarchy() == var3)) {
               Vector2f var6 = AimAssistUtils2.m_2690(var5.position());
               if (var6 != null) {
                  double var7 = Math.max(0.0, (var5.expiresAt() - System.currentTimeMillis()) / f_9140);
                  String var9 = String.format(Locale.US, f_9141, Math.round(var7 * f_9142) / f_9143);
                  float var10 = f_9144 + AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var9, 12);
                  float var11 = f_9145;
                  float var12 = var6.x - var10 * f_9146;
                  float var13 = var6.y - var11 * f_9147;
                  AimbotComponent5.m_4859(var12, var13, var10, var11, f_9148, AmbienceUtils.m_2303(0, 0, 0, f_9149));
                  AimbotComponent5.m_4817(var12, var13, var10, var11, f_9150, AmbienceUtils.m_2303(9, 14, 22, f_9151));
                  AimbotComponent5.m_4854(var12, var13, var10, var11, 1.0F, f_9152, AmbienceUtils.m_2303(93, 184, 255, f_9153));
                  AimbotComponent5.m_4851(var5.item().getDefaultInstance(), var12 + f_9154, var13 + f_9155, 1.0F, false);
                  AimbotComponent5.m_4866(
                          ArmorDurabilityUtils.m_9588(), var9, var12 + f_9156, var13 + f_9157, 12, AmbienceUtils.m_2303(232, 246, 255, f_9158)
                  );
               }
            }
         }
      }
   }

   private void m_3140() {
      if (this.swapped && this.useOwner == f_11537.player && this.f_9114 != -1 && this.f_9115 != -1 && f_11537.player.containerMenu == f_11537.player.inventoryMenu && f_11537.player.inventoryMenu.getCarried().isEmpty() && ItemStack.matches(this.displaced, f_11537.player.inventoryMenu.getSlot(this.f_9114).getItem())) {
         f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId, this.f_9114, this.f_9115, ContainerInput.SWAP, f_11537.player);
         if (f_11537.gui.screen() == null) {
            f_11537.player.connection.send(new ServerboundContainerClosePacket(f_11537.player.containerMenu.containerId));
         }
      }

      this.m_3128();
   }

   public boolean isUsingBoundItem() { return this.m_776() && this.f_9113 != null; }

   public List<ItemShortcut> m_3141() {
      return List.of(
              new ItemShortcut(Items.TRIDENT, this.tridentKey.m_8768()),
              new ItemShortcut(Items.SPLASH_POTION, this.healKey.m_8768()),
              new ItemShortcut(Items.CHORUS_FRUIT, this.chorusKey.m_8768()),
              new ItemShortcut(Items.FIRE_CHARGE, this.f_9100.m_8768()),
              new ItemShortcut(Items.NETHER_STAR, this.f_9101.m_8768()),
              new ItemShortcut(Items.PRISMARINE_SHARD, this.f_9102.m_8768()),
              new ItemShortcut(Items.POPPED_CHORUS_FRUIT, this.f_9103.m_8768()),
              new ItemShortcut(Items.SNOWBALL, this.f_9104.m_8768()),
              new ItemShortcut(Items.SHULKER_BOX, this.f_9105.m_8768())
      );
   }

   private void m_3142(HolyWorldHelper.i2bLwhBEi5HI6cmT var1) {
      if (!this.f_9109.stream().anyMatch(var1x -> var1x.item() == var1.item() && var1x.position().distanceToSqr(var1.position()) < (var1.item() == Items.NETHER_STAR ? 64.0 : f_9162))) {
         this.f_9109.add(new HolyWorldData(var1.item(), var1.position(), this.m_3130(), this.m_3135(), System.currentTimeMillis() + var1.duration()));
      }
   }

   private void m_3143(AhEvent var1) {
      if (var1.m_2116() == 1 && var1.m_2117() >= 0 && f_11537.gui.screen() == null && this.m_3134() && f_11537.player.containerMenu == f_11537.player.inventoryMenu && this.f_9112 == HolyWorldHelper.hVDindftTeKTtA2A.IDLE) {
         Item var2 = this.m_3145(var1.m_2117());
         if (var2 == Items.TRIDENT) { this.equipTrident(); return; }
         if (var2 != null && (this.m_3132(var2) != -1 || this.matches(f_11537.player.getOffhandItem(), var2))) {
            this.f_9113 = var2;
            this.f_9112 = HolyWorldHelper.hVDindftTeKTtA2A.USE;
         }
      }
   }

   private void m_3144(AimAssistEvent3 var1) {
      if (this.radiusSetting.m_8768() && this.m_3134()) this.renderRadii(var1);
      if (this.f_9107.m_8768() && f_11537.level != null) {
         ArrayList var2 = new ArrayList();
         String var3 = this.m_3130();
         int var4 = this.m_3135();

         for (HolyWorldData var6 : this.f_9109) {
            if (var6.item() == Items.NETHER_STAR && var6.world().equals(var3) && (var6.anarchy() < 0 || var4 < 0 || var6.anarchy() == var4)) {
               var2.add(var6.position());
            }
         }

         this.f_9110.m_7649(var1, var2);
      }
   }

   private Item m_3145(int var1) {
      if (this.m_3136(this.tridentKey, var1)) return Items.TRIDENT;
      if (this.m_3136(this.healKey, var1)) return Items.SPLASH_POTION;
      if (this.m_3136(this.chorusKey, var1)) return Items.CHORUS_FRUIT;
      if (this.m_3136(this.f_9100, var1)) {
         return Items.FIRE_CHARGE;
      } else if (this.m_3136(this.f_9101, var1)) {
         return Items.NETHER_STAR;
      } else if (this.m_3136(this.f_9102, var1)) {
         return Items.PRISMARINE_SHARD;
      } else if (this.m_3136(this.f_9103, var1)) {
         return Items.POPPED_CHORUS_FRUIT;
      } else if (this.m_3136(this.f_9104, var1)) {
         return Items.SNOWBALL;
      } else {
         return this.m_3136(this.f_9105, var1) ? Items.SHULKER_BOX : null;
      }
   }

   private void equipTrident() {
      if (!f_11537.player.inventoryMenu.getCarried().isEmpty() || f_11537.player.getMainHandItem().is(Items.TRIDENT)) return;
      int slot = this.m_3132(Items.TRIDENT);
      if (slot >= 0 && slot < 9) {
         f_11537.player.getInventory().selected = slot;
         f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
      } else if (slot >= 9 || f_11537.player.getOffhandItem().is(Items.TRIDENT)) {
         f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId, slot >= 9 ? slot : 45, f_11537.player.getInventory().selected, ContainerInput.SWAP, f_11537.player);
      }
   }

   private void removeBossBars() {
      this.mineTimer.clear();
      var bars = getBossBars();
      if (bars != null) {
         bars.remove(STUN_BAR);
         bars.remove(TRAP_BAR);
         bars.remove(MINE_BAR);
      }
   }

   private void updateBossBars(long now) {
      var bars = getBossBars();
      if (bars == null) return;

      if (!this.mineHelperSetting.m_8768()) {
         this.mineTimer.clear();
         bars.remove(MINE_BAR);
      } else {
         var countdown = this.mineTimer.update(f_11537.level, f_11537.player.position());
         if (countdown == null) {
            bars.remove(MINE_BAR);
         } else {
            setBossBar(bars, MINE_BAR, countdown.title(), countdown.progress(), BossBarColor.PURPLE);
         }
      }

      if (!this.bossTimerSetting.m_8768()) {
         bars.remove(STUN_BAR);
         bars.remove(TRAP_BAR);
         return;
      }
      long stun = 0L, trap = 0L;
      for (HolyWorldData data : this.f_9109) {
         if (data.item() == Items.NETHER_STAR) stun = Math.max(stun, data.expiresAt());
         if (data.item() == Items.PRISMARINE_SHARD) trap = Math.max(trap, data.expiresAt());
      }
      updateEffectBossBar(bars, STUN_BAR, "Действие стана", stun - now, 15000L, BossBarColor.GREEN);
      updateEffectBossBar(bars, TRAP_BAR, "Действие взрывной трапки", trap - now, 11000L, BossBarColor.WHITE);
   }

   private static Map<UUID, LerpingBossEvent> getBossBars() {
      if (f_11537.gui == null || f_11537.gui.hud == null || f_11537.gui.hud.getBossOverlay() == null) return null;
      return ((BossHealthOverlayMixin_2)f_11537.gui.hud.getBossOverlay()).getBossBars();
   }

   private static void updateEffectBossBar(Map<UUID, LerpingBossEvent> bars, UUID id, String title, long remaining, long duration, BossBarColor color) {
      if (remaining <= 0) { bars.remove(id); return; }
      int seconds = (int)Math.ceil(remaining / 1000.0);
      Component text = Component.literal("§f" + title + " §7- " + (seconds <= 5 ? "§c" : "§f") + seconds + " сек.");
      float progress = Math.max(0.0F, Math.min(1.0F, (float)remaining / duration));
      setBossBar(bars, id, text, progress, color);
   }

   private static void setBossBar(Map<UUID, LerpingBossEvent> bars, UUID id, Component text, float progress, BossBarColor color) {
      LerpingBossEvent bar = bars.get(id);
      if (bar == null) bars.put(id, new LerpingBossEvent(id, text, progress, color, BossBarOverlay.PROGRESS, false, false, false));
      else { bar.setName(text); bar.setProgress(progress); }
   }

   private boolean holdingOrBound(Item item, IntegerSetting key) {
      return f_11537.player.getMainHandItem().is(item) || f_11537.player.getOffhandItem().is(item)
              || f_11537.gui.screen() == null && key.m_8768() >= 0 && InputConstants.isKeyDown(f_11537.getWindow(), key.m_8768());
   }

   private void renderRadii(AimAssistEvent3 event) {
      BlockPos self = f_11537.player.blockPosition();
      VertexConsumer vertices = event.m_5008().m_881(AimAssistComponent.f_3816);
      PoseStack poses = event.m_5006();
      Vec3 camera = event.m_5010();
      if (holdingOrBound(Items.NETHER_STAR, this.f_9101)) renderRadius(poses, vertices, camera, self, 15.01);
      if (holdingOrBound(Items.PRISMARINE_SHARD, this.f_9102)) renderRadius(poses, vertices, camera, self, 3.99);
      if (holdingOrBound(Items.POPPED_CHORUS_FRUIT, this.f_9103)) renderRadius(poses, vertices, camera, self, 1.99);
      for (HolyWorldData data : this.f_9109) {
         if ((data.item() == Items.NETHER_STAR || data.item() == Items.PRISMARINE_SHARD) && data.world().equals(this.m_3130()) && (data.anarchy() < 0 || this.m_3135() < 0 || data.anarchy() == this.m_3135())) renderRadius(poses, vertices, camera, BlockPos.containing(data.position()), 15.01);
      }
   }

   private void renderRadius(PoseStack poses, VertexConsumer vertices, Vec3 camera, BlockPos pos, double radius) {
      AABB box = new AABB(pos.above()).deflate(0.0, 0.2, 0.0).inflate(radius);
      int color = isEnemyNear(box) ? 0xF0FF4242 : 0xE45DB8FF;
      // Один виклик малює весь каркас у світових координатах — без проєктування тисяч точок щокадру.
      AimAssistUtils.m_6087(poses, vertices, camera, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color);
   }

   private boolean isEnemyNear(AABB box) {
      for (var p : f_11537.level.players()) {
         if (p == f_11537.player || !p.isAlive() || p.isRemoved()) continue;
         if (!box.intersects(p.getBoundingBox())) continue;
         if (!dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2804().m_2877(p.getGameProfile().name())) return true;
      }
      return false;
   }

   private enum hVDindftTeKTtA2A {
      IDLE,
      USE,
      RESTORE;
   }

   private record i2bLwhBEi5HI6cmT(Item item, Vec3 position, long duration) {
   }
}
