package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.scripting.LuaExposed;
import dev.dimasik.client.system.world.LivingEntityMixinAccess;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class ItemComponent2 {
   @LuaExposed("isCrawling")
   public boolean m_3170(AbstractClientPlayer var1) {
      return var1.isVisuallyCrawling();
   }

   @LuaExposed("isItemCoolingDown")
   public boolean m_3171(ItemStack var1, AbstractClientPlayer var2) {
      return var2.getCooldowns().isOnCooldown(var1);
   }

   @LuaExposed("isUsingRiptide")
   public boolean m_3172(AbstractClientPlayer var1) {
      return var1.isAutoSpinAttack();
   }

   @LuaExposed
   public double m_3173(AbstractClientPlayer var1) {
      return var1.getX();
   }

   @LuaExposed("getPitch")
   public double m_3174(AbstractClientPlayer var1) {
      return var1.getXRot();
   }

   @LuaExposed
   public double m_3175(AbstractClientPlayer var1) {
      return var1.getDeltaMovement().x();
   }

   @LuaExposed("getSpeed")
   public double m_3176(AbstractClientPlayer var1) {
      return var1.getDeltaMovement().length();
   }

   @LuaExposed
   public double m_3177(AbstractClientPlayer var1) {
      return var1.getDeltaMovement().z();
   }

   @LuaExposed("getMainItem")
   public ItemStack m_3178(AbstractClientPlayer var1) {
      return var1.getMainHandItem();
   }

   @LuaExposed("getOffhandItem")
   public ItemStack m_3179(AbstractClientPlayer var1) {
      return var1.getOffhandItem();
   }

   @LuaExposed("getYaw")
   public double m_3180(AbstractClientPlayer var1) {
      return var1.getYRot();
   }

   @LuaExposed("isOnGround")
   public boolean m_3181(AbstractClientPlayer var1) {
      return var1.onGround();
   }

   @LuaExposed
   public boolean m_3182(AbstractClientPlayer var1) {
      return var1.isScoping();
   }

   @LuaExposed
   public boolean m_3183(AbstractClientPlayer var1, int var2) {
      return var1.isPassenger();
   }

   @LuaExposed
   public double m_3184(AbstractClientPlayer var1) {
      return var1.getHealth();
   }

   @LuaExposed
   public boolean m_3185(AbstractClientPlayer var1) {
      return var1.isUnderWater();
   }

   @LuaExposed("getSwingCount")
   public double m_3186(AbstractClientPlayer var1) {
      return var1 instanceof LivingEntityMixinAccess var2 ? var2.hMI5_0$getSwingCount() : 0.0;
   }

   @LuaExposed
   public double m_3187(AbstractClientPlayer var1) {
      return var1.getY();
   }

   @LuaExposed("isUsingItem")
   public boolean m_3188(AbstractClientPlayer var1) {
      return var1.isUsingItem();
   }

   @LuaExposed("isSneaking")
   public boolean m_3189(AbstractClientPlayer var1) {
      return var1.isShiftKeyDown();
   }

   @LuaExposed("getActiveHand")
   public InteractionHand m_3190(AbstractClientPlayer var1) {
      return var1.getUsedItemHand();
   }

   @LuaExposed("isSwimming")
   public boolean m_3191(AbstractClientPlayer var1) {
      return var1.isSwimming();
   }

   @LuaExposed
   public String m_3192(AbstractClientPlayer var1, int var2) {
      return var1.level().getBlockState(var1.blockPosition().below().below(var2)).getBlock().builtInRegistryHolder().getRegisteredName();
   }

   @LuaExposed
   public double m_3193(AbstractClientPlayer var1) {
      return var1.getZ();
   }

   @LuaExposed("getAge")
   public int m_3194(AbstractClientPlayer var1) {
      return var1.tickCount;
   }

   @LuaExposed("isClimbing")
   public boolean m_3195(AbstractClientPlayer var1) {
      return var1.onClimbable();
   }

   @LuaExposed
   public String m_3196(AbstractClientPlayer var1, int var2) {
      return var1.level().getBlockState(var1.blockPosition().above().above().above(var2)).getBlock().builtInRegistryHolder().getRegisteredName();
   }

   @LuaExposed("getYSpeed")
   public double m_3197(AbstractClientPlayer var1) {
      return var1.getDeltaMovement().y();
   }

   @LuaExposed("isTouchingWater")
   public boolean m_3198(AbstractClientPlayer var1) {
      return var1.isInWater();
   }

   @LuaExposed
   public String m_3199(AbstractClientPlayer var1) {
      return var1.level().getBlockState(var1.blockPosition().below()).getBlock().builtInRegistryHolder().getRegisteredName();
   }
}
