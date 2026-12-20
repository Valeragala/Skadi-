package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.feature.AntiServerSwapComponent;
import dev.dimasik.client.setting.impl.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Locale;

/** HolyWorld AutoTotem behavior adapted from Brokke. */
public final class BrokkeHolyTotem implements MinecraftContext {
 public final SliderSetting healthThreshold = new SliderSetting("Здоровье", 6, 1, 20).m_828(0.5F);
 public final SliderSetting elytraHealthThreshold = new SliderSetting("Здоровье на элитрах", 6, 1, 20).m_828(0.5F);
 public final CheckboxSetting swapWhileUsing = new CheckboxSetting("Свапать при использовании", true);
 public final CheckboxSetting ignoreAbsorption = new CheckboxSetting("Не учитывать доп сердца", false);
 public final CheckboxSetting returnItem = new CheckboxSetting("Вернуть предмет", true);
 public final ItemListSetting triggers = new ItemListSetting(
    "Брать при",
    new ModuleEntry("Падение", true),
    new ModuleEntry("Кристалл", true),
    new ModuleEntry("Якори", true),
    new ModuleEntry("Динамит", true),
    new ModuleEntry("Трезубец", true),
    new ModuleEntry("Булава", false),
    new ModuleEntry("Копье", false)
 );
 public final SliderSetting tntDistance = new SliderSetting("Дистанция до динамита", 19, 1, 80).m_828(1);
 public final SliderSetting crystalDistance = new SliderSetting("Дистанция до кристалла", 19, 1, 80).m_828(1);
 public final SliderSetting anchorDistance = new SliderSetting("Дистанция до якорей", 6, 1, 20).m_828(0.5F);
 private final AntiServerSwapComponent swap;
 private int savedSlot = -1;
 private int totemCount;
 private boolean holdingTotem;
 private ClientLevel lastLevel;
 private long swapTime, returnTime;

 public BrokkeHolyTotem(AntiServerSwapComponent swap) {
  this.swap = swap;
  // Brokke's names collide with the Default implementation's, so keep the old config keys.
  this.healthThreshold.withConfigKey("HW здоровье");
  this.elytraHealthThreshold.withConfigKey("HW здоровье на элитрах");
  this.swapWhileUsing.withConfigKey("HW свапать при использовании");
  this.ignoreAbsorption.withConfigKey("HW не учитывать доп сердца");
  this.returnItem.withConfigKey("HW вернуть предмет");
  this.triggers.withConfigKey("HW брать при");
  this.tntDistance.withConfigKey("HW дистанция динамита");
  this.crystalDistance.withConfigKey("HW дистанция кристалла");
  this.anchorDistance.withConfigKey("HW дистанция якоря");
 }

 /** All settings of this implementation, in the order Brokke lists them. */
 public java.util.List<dev.dimasik.client.setting.Setting<?>> settings() {
  return java.util.List.of(
     this.healthThreshold,
     this.elytraHealthThreshold,
     this.swapWhileUsing,
     this.ignoreAbsorption,
     this.returnItem,
     this.triggers,
     this.crystalDistance,
     this.anchorDistance,
     this.tntDistance
  );
 }
 public void reset() { savedSlot=-1; swapTime=0; returnTime=0; danger=false; holdingTotem=false; totemCount=0; }
 private boolean danger;
 public boolean isDanger() { return danger || savedSlot != -1 || f_11537.player != null && f_11537.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING); }
 public boolean isHoldingTotem() { return holdingTotem || danger; }
 public int totemCount() { return totemCount; }

 /** Puts a borrowed item back where it came from, the way Brokke does when the module is turned off. */
 public void returnSavedItem() {
  if (savedSlot != -1 && f_11537.player != null && f_11537.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
      && savedSlot >= 9 && savedSlot <= 44 && !f_11537.player.inventoryMenu.getSlot(savedSlot).getItem().isEmpty()) {
   swap.m_925(40, savedSlot);
   swap.m_921();
  }
  savedSlot = -1;
 }
 public void tick() {
  if (lastLevel != f_11537.level) { reset(); lastLevel = f_11537.level; }
  if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null || f_11537.player.getMaxHealth() <= 2) return;
  if (f_11537.player.containerMenu != f_11537.player.inventoryMenu || !f_11537.player.containerMenu.getCarried().isEmpty()) return;
  totemCount = countTotems();
  danger = isHealthLow()
      || triggers.m_7145("Кристалл") && isCrystalNearby()
      || triggers.m_7145("Якори") && isAnchorNearby()
      || triggers.m_7145("Динамит") && isTntNearby()
      || triggers.m_7145("Трезубец") && TridentTotemStrategy.isTridentNearby(f_11537.level, f_11537.player)
      || triggers.m_7145("Булава") && isMaceThreat()
      || triggers.m_7145("Копье") && isSpearThreat()
      || triggers.m_7145("Падение") && isFallLethal();
  ItemStack off=f_11537.player.getOffhandItem(); boolean in=off.is(Items.TOTEM_OF_UNDYING);
  holdingTotem = totemCount > 0 && (danger || savedSlot != -1);
  boolean cooldown=f_11537.player.getCooldowns().isOnCooldown(Items.TOTEM_OF_UNDYING.getDefaultInstance());
  long now=System.currentTimeMillis();
  if (danger && (!cooldown || in)) {
   returnTime=now; int slot=findTotem();
   if (slot!=-1 && (!in || factor(off)>factor(f_11537.player.inventoryMenu.getSlot(slot).getItem())) && (swapWhileUsing.m_8768() || !f_11537.player.isUsingItem()) && now-swapTime>=200) {
    swap.m_925(40,slot); swap.m_921(); if(savedSlot==-1 && returnItem.m_8768()) savedSlot=slot; swapTime=now;
   }
  } else if (savedSlot!=-1 && now-returnTime>=350 && (swapWhileUsing.m_8768() || !f_11537.player.isUsingItem())) {
   if (!in) savedSlot=-1;
   else if (!f_11537.player.inventoryMenu.getSlot(savedSlot).getItem().isEmpty()) { swap.m_925(40,savedSlot); swap.m_921(); savedSlot=-1; swapTime=now; }
  }
 }
 private int findTotem() {
  int found=-1; for(int i=9;i<=44;i++) { ItemStack s=f_11537.player.inventoryMenu.getSlot(i).getItem(); if(s.is(Items.TOTEM_OF_UNDYING) && (found==-1 || factor(s)<factor(f_11537.player.inventoryMenu.getSlot(found).getItem()) || factor(s)==factor(f_11537.player.inventoryMenu.getSlot(found).getItem()) && !s.isEnchanted() && f_11537.player.inventoryMenu.getSlot(found).getItem().isEnchanted())) found=i; } return found;
 }
 private static int factor(ItemStack s) { return Math.max(0, totemFactor(s)); }

 private static int countTotems() {
  int count = 0;
  for (int i = 0; i < 36; i++) {
   if (f_11537.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) count++;
  }
  if (f_11537.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) count++;
  for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
   if (f_11537.player.getItemBySlot(slot).is(Items.TOTEM_OF_UNDYING)) count++;
  }
  return count;
 }
public static CompoundTag getNBT(ItemStack stack) {
      return BrokkeItemUtility.getNBT(stack);
   }

   public static String donNBT(ItemStack itemStack) {
      return BrokkeItemUtility.donNBT(itemStack);
   }

   public static BrokkeDonateItem getBrokkeDonateItem(ItemStack stack) {
      return BrokkeItemUtility.getDonateItem(stack);
   }

   public static int totemFactor(ItemStack stack) {
      return BrokkeItemUtility.totemFactor(stack);
   }

private float currentHealth() {
      return this.ignoreAbsorption.m_8768() ? f_11537.player.getHealth() : f_11537.player.getHealth() + f_11537.player.getAbsorptionAmount();
   }

private boolean isAnchorNearby() {
      double range = this.anchorDistance.m_8768();
      int r = (int)Math.ceil(range);
      BlockPos center = f_11537.player.blockPosition();

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               BlockPos pos = center.offset(x, y, z);
               if (!(f_11537.player.distanceToSqr(Vec3.atCenterOf(pos)) > range * range)) {
                  BlockState state = f_11537.level.getBlockState(pos);
                  if (state.is(Blocks.RESPAWN_ANCHOR)
                     && (state.getLightEmission() > 0 || state.hasProperty(RespawnAnchorBlock.CHARGE) && state.getValue(RespawnAnchorBlock.CHARGE) > 0)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

private boolean isHealthLow() {
      float health = this.currentHealth();
      float threshold = f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
         ? this.elytraHealthThreshold.m_8768()
         : this.healthThreshold.m_8768();
      return health <= threshold;
   }

private boolean isCrystalNearby() {
      return !f_11537
         .level
         .getEntitiesOfClass(EndCrystal.class, f_11537.player.getBoundingBox().inflate(this.crystalDistance.m_8768()), entity -> true)
         .isEmpty();
   }

private boolean isTntNearby() {
      return !f_11537.level.getEntitiesOfClass(PrimedTnt.class, f_11537.player.getBoundingBox().inflate(this.tntDistance.m_8768()), entity -> true).isEmpty();
   }

private boolean isMaceThreat() {
      for (Player player : f_11537.level.players()) {
         if (player != f_11537.player && player.isAlive() && !player.isSpectator() && player.getMainHandItem().is(Items.MACE)) {
            double dy = player.getY() - f_11537.player.getY();
            if (!(dy <= 0.0) && !(dy >= 20.0)) {
               double dx = player.getX() - f_11537.player.getX();
               double dz = player.getZ() - f_11537.player.getZ();
               if (dx * dx + dz * dz <= 36.0 && !player.onGround() && player.getY() - player.yo <= -0.1) {
                  return true;
               }
            }
         }
      }

      return false;
   }

private boolean isSpearThreat() {
      for (Player player : f_11537.level.players()) {
         if (player != f_11537.player
            && player.isAlive()
            && !player.isSpectator()
            && player.isUsingItem()
            && player.getUseItem().is(ItemTags.SPEARS)
            && player.distanceToSqr(f_11537.player) <= 64.0) {
            return true;
         }
      }

      return false;
   }

private boolean isFallLethal() {
      return !f_11537.player.onGround()
            && !f_11537.player.isFallFlying()
            && !f_11537.player.isInWater()
            && !f_11537.player.onClimbable()
            && !f_11537.player.isInLava()
         ? this.predictFallDamage(30) >= this.currentHealth()
         : false;
   }

private float predictFallDamage(int ticks) {
      Vec3 velocity = f_11537.player.getDeltaMovement();
      AABB box = f_11537.player.getBoundingBox();
      double fallen = 0.0;

      for (int i = 0; i < ticks; i++) {
         velocity = velocity.add(0.0, -0.08, 0.0).scale(0.98);
         box = box.move(velocity);
         if (!f_11537.level.noCollision(box.move(0.0, -0.001, 0.0))) {
            break;
         }

         if (velocity.y < 0.0) {
            fallen -= velocity.y;
         }
      }

      float distance = (float)fallen;
      if (distance <= 3.0F) {
         return 0.0F;
      } else {
         float damage = Mth.floor(distance - 3.0F);
         int featherFalling = this.featherFallingLevel(f_11537.player.getItemBySlot(EquipmentSlot.FEET));
         if (featherFalling > 0) {
            damage = Math.max(damage - damage * 0.15F * featherFalling, 0.0F);
         }

         return f_11537.player.hasEffect(MobEffects.SLOW_FALLING) ? 0.0F : damage;
      }
   }

private int featherFallingLevel(ItemStack stack) {
      if (stack.isEmpty()) {
         return 0;
      } else {
         Holder<Enchantment> holder = f_11537.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FEATHER_FALLING).orElse(null);
         return holder == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
      }
   }
}
