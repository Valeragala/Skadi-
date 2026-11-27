package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.movement.Spider;
import dev.dimasik.client.system.event.CubeFieldEvent;
import dev.dimasik.client.system.world.LivingEntityMixinEvent;
import dev.dimasik.client.system.world.LivingEntityMixinComponent;
import dev.dimasik.client.system.movement.ElytraMotionEvent;
import dev.dimasik.client.system.world.LivingEntityMixinEvent2;
import dev.dimasik.client.system.world.LivingEntityMixinUtils;
import dev.dimasik.client.system.render.CameraTransformUtils;
import dev.dimasik.client.system.world.LivingEntityMixinAccess;
import dev.dimasik.client.system.world.LevelMixinUtils;
import dev.dimasik.client.system.world.LivingEntityMixinEvent3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin_2 implements LivingEntityMixinAccess {
   @Shadow
   private InteractionHand swingingArm;
   @Unique
   private boolean hmiInteractOffhand;
   @Unique
   private boolean hmiInteractMainHand;
   @Unique
   private boolean hmiBlockBreaking;
   @Unique
   private int hmiMainSwingCount;
   @Unique
   private boolean hmiSwingMHand;
   @Unique
   private boolean hmiSwingOHand;
   @Unique
   private int hmiMainHandSwingTicks;
   @Unique
   private int hmiOffHandSwingTicks;
   @Unique
   private boolean hmiMainHandSwinging;
   @Unique
   private boolean hmiOffHandSwinging;
   @Unique
   private float hmiMainHandSwingProgress;
   @Unique
   private float hmiLastMainHandSwingProgress;
   @Unique
   private float hmiOffHandSwingProgress;
   @Unique
   private float hmiLastOffHandSwingProgress;
   private static final double f_36653 = 3.0;

   @ModifyExpressionValue(
      method = "tickHeadTurn",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;wrapDegrees(F)F", ordinal = 1)
   )
   private float turnSpiderBody(float original) {
      if ((Object)this == Minecraft.getInstance().player && DimasikClient.m_9057() != null) {
         Spider spider = DimasikClient.m_9057().m_9049().m_2801().m_3589();
         if (spider.hasVisualBlockRotation()) {
            return Mth.wrapDegrees(spider.getVisualBlockYaw(1.0F) - ((LivingEntity)(Object)this).yBodyRot);
         }
      }
      return original;
   }

   @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
   private void onLocalJump(CallbackInfo var1) {
      if ((Object)this == Minecraft.getInstance().player && DimasikClient.m_9057() != null) {
         if (DimasikClient.m_9057().m_9049().m_2801().m_3590().blocksMovementInput()) {
            var1.cancel();
            return;
         }
         DimasikClient.m_9057().m_9051().m_9708(new CubeFieldEvent());
      }
   }

   @ModifyReturnValue(method = "isCurrentlyGlowing", at = @At("RETURN"))
   private boolean removePlayerGlowing(boolean var1) {
      return var1 && !LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.GLOWING);
   }

   @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
   private void onGetHandSwingDuration(CallbackInfoReturnable<Integer> var1) {
      LivingEntityMixinEvent2 var2 = new LivingEntityMixinEvent2(this.swingingArm, (Integer)var1.getReturnValue());
      DimasikClient.m_9057().m_9051().m_9708(var2);
      if (var2.m_1581()) {
         int var3 = var2.m_4469();
         var1.setReturnValue(Math.max(1, 25 - var3 * 2));
      }
   }

   @ModifyReturnValue(method = "updateFallFlyingMovement", at = @At("RETURN"))
   private Vec3 onCalcGlidingVelocity(Vec3 var1) {
      if ((Object)this instanceof LocalPlayer) {
         ElytraMotionEvent var2 = new ElytraMotionEvent(var1);
         DimasikClient.m_9057().m_9051().m_9708(var2);
         return var2.m_3884();
      } else {
         return var1;
      }
   }

   @Redirect(
      method = "travelInWater",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D")
   )
   private double applyLegacyWaterMovement(LivingEntity var1, Holder<Attribute> var2) {
      double var3 = var1.getAttributeValue(var2);
      ProtocolVersion var5 = LivingEntityMixinUtils.m_5424();
      if (!var2.is(Attributes.WATER_MOVEMENT_EFFICIENCY) || var5 == null || !var5.olderThanOrEqualTo(ProtocolVersion.v1_21_4)) {
         return var3;
      }

      if (var1 != Minecraft.getInstance().player) {
         return var3;
      }

      ItemStack var6 = var1.getItemBySlot(EquipmentSlot.FEET);
      if (var6.isEmpty()) {
         return var3;
      }

      Reference var7 = var1.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.DEPTH_STRIDER);
      int var8 = Math.min(3, EnchantmentHelper.getItemEnchantmentLevel(var7, var6));
      return var8 <= 0 ? var3 : Math.min(var3, Math.min(3, var8) / f_36653);
   }

   @Inject(method = "baseTick", at = @At("HEAD"))
   private void hmiTick(CallbackInfo var1) {
      if (CameraTransformUtils.m_5499()) {
         LivingEntity var2 = (LivingEntity)(Object)this;
         this.hmiLastOffHandSwingProgress = this.hmiOffHandSwingProgress;
         this.hmiLastMainHandSwingProgress = this.hmiMainHandSwingProgress;
         int var3 = LivingEntityMixinComponent.f_10581.getOrDefault(var2.getMainHandItem().getItem().toString(), 10);
         if (this.hmiMainHandSwinging) {
            this.hmiMainHandSwingTicks++;
            if (this.hmiMainHandSwingTicks >= var3) {
               this.hmiMainHandSwingTicks = 0;
               this.hmiMainHandSwinging = false;
            }
         } else {
            if (this.hmiInteractMainHand) {
               this.hmiInteractMainHand = false;
            }

            if (this.hmiBlockBreaking) {
               this.hmiBlockBreaking = false;
            }

            this.hmiMainHandSwingTicks = 0;
         }

         this.hmiMainHandSwingProgress = (float)this.hmiMainHandSwingTicks / var3;
         int var4 = LivingEntityMixinComponent.f_10581.getOrDefault(var2.getOffhandItem().getItem().toString(), 10);
         if (this.hmiOffHandSwinging) {
            this.hmiOffHandSwingTicks++;
            if (this.hmiOffHandSwingTicks >= var4) {
               this.hmiOffHandSwingTicks = 0;
               this.hmiOffHandSwinging = false;
            }
         } else {
            if (this.hmiInteractOffhand) {
               this.hmiInteractOffhand = false;
            }

            this.hmiOffHandSwingTicks = 0;
         }

         this.hmiOffHandSwingProgress = (float)this.hmiOffHandSwingTicks / var4;
      }
   }

   @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"))
   private void hmiSwingHand(InteractionHand var1, boolean var2, CallbackInfo var3) {
      if (CameraTransformUtils.m_5499()) {
         LivingEntity var4 = (LivingEntity)(Object)this;
         if (var1 == InteractionHand.OFF_HAND) {
            int var5 = LivingEntityMixinComponent.f_10581.getOrDefault(var4.getOffhandItem().getItem().toString(), 10);
            if (!this.hmiOffHandSwinging || this.hmiOffHandSwingTicks >= var5 / 2 || this.hmiOffHandSwingTicks < 0) {
               this.hmiOffHandSwingTicks = -1;
               this.hmiOffHandSwinging = true;
            }
         } else {
            int var6 = LivingEntityMixinComponent.f_10581.getOrDefault(var4.getMainHandItem().getItem().toString(), 10);
            if (!this.hmiMainHandSwinging || this.hmiMainHandSwingTicks >= var6 / 2 || this.hmiMainHandSwingTicks < 0) {
               this.hmiMainHandSwingTicks = -1;
               this.hmiMainHandSwinging = true;
               if (Minecraft.getInstance().gameMode.isDestroying()) {
                  this.hmiBlockBreaking = true;
               }
            }
         }
      }
   }

   @Override
   public float hMI5_0$getMainHandSwingProgress(float var1) {
      float var2 = this.hmiMainHandSwingProgress - this.hmiLastMainHandSwingProgress;
      if (var2 < 0.0F) {
         var2++;
      }

      return this.hmiLastMainHandSwingProgress + var2 * var1;
   }

   @Override
   public float hMI5_0$getOffHandSwingProgress(float var1) {
      float var2 = this.hmiOffHandSwingProgress - this.hmiLastOffHandSwingProgress;
      if (var2 < 0.0F) {
         var2++;
      }

      return this.hmiLastOffHandSwingProgress + var2 * var1;
   }

   @Override
   public boolean hMI5_0$getMHandEvent() {
      return this.hmiSwingMHand;
   }

   @Override
   public boolean hMI5_0$getOHandEvent() {
      return this.hmiSwingOHand;
   }

   @Override
   public boolean hMI5_0$getMInteract() {
      return this.hmiInteractMainHand;
   }

   @Override
   public boolean hMI5_0$getOInteract() {
      return this.hmiInteractOffhand;
   }

   @Override
   public boolean hMI5_0$getBlockBreak() {
      return this.hmiBlockBreaking;
   }

   @Override
   public int hMI5_0$getSwingCount() {
      return this.hmiMainSwingCount;
   }

   @Override
   public void hMI5_0$resetOffHandSwing(boolean var1) {
      this.hmiOffHandSwingTicks = 0;
      this.hmiOffHandSwinging = true;
      this.hmiSwingOHand = !this.hmiSwingOHand;
      this.hmiInteractOffhand = var1;
   }

   @Override
   public void hMI5_0$resetMainHandSwing(boolean var1) {
      this.hmiMainHandSwingTicks = 0;
      this.hmiMainHandSwinging = true;
      this.hmiSwingMHand = !this.hmiSwingMHand;
      this.hmiMainSwingCount++;
      this.hmiInteractMainHand = var1;
      if (Minecraft.getInstance().gameMode.isDestroying()) {
         this.hmiBlockBreaking = true;
      }
   }

   @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
   private void hookTravel(Vec3 var1, CallbackInfo var2) {
      LivingEntity var3 = (LivingEntity)(Object)this;
      LivingEntityMixinEvent var4 = new LivingEntityMixinEvent(var3);
      DimasikClient.m_9057().m_9051().m_9708(var4);
      if (var4.m_1581()) {
         var2.cancel();
      }
   }
}
