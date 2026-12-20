package dev.dimasik.client.system.bot.view;

import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotPlayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public final class BotHeldItemRenderer {
   public static final RenderType MAP_BACKGROUND = RenderTypes.text(Identifier.withDefaultNamespace("textures/map/map_background.png"));
   public static final RenderType MAP_BACKGROUND_CHECKERBOARD = RenderTypes.text(
      Identifier.withDefaultNamespace("textures/map/map_background_checkerboard.png")
   );
   public final MapRenderState mapRenderState = new MapRenderState();
   public ItemStack mainHand = ItemStack.EMPTY;
   public ItemStack offHand = ItemStack.EMPTY;
   public float equipProgressMainHand;
   public float prevEquipProgressMainHand;
   public float equipProgressOffHand;
   public float prevEquipProgressOffHand;
   public static Minecraft minecraftClient3 = Minecraft.getInstance();

   public void renderFirstPersonItem(
      BotPlayer var1,
      BotPlayHandler var2,
      float var3,
      float var4,
      InteractionHand var5,
      float var6,
      ItemStack var7,
      float var8,
      PoseStack var9,
      SubmitNodeCollector var10,
      int var11
   ) {
      if (!var1.isScoping()) {
         boolean flag = var5 == InteractionHand.MAIN_HAND;
         HumanoidArm arm = flag ? var1.mainHand() : var1.mainHand().getOpposite();
         var9.pushPose();
         if (var7.isEmpty()) {
            if (flag && !var1.isInvisible()) {
               this.renderArmHoldingItem(var1, var2, var9, var10, var11, var8, var6, arm);
            }
         } else if (var7.has(DataComponents.MAP_ID)) {
            if (flag && this.offHand.isEmpty()) {
               this.renderMapInBothHands(var1, var2, var9, var10, var11, var4, var8, var6);
            } else {
               this.renderMapInOneHand(var1, var2, var9, var10, var11, var8, arm, var6, var7);
            }
         } else if (var7.is(Items.CROSSBOW)) {
            boolean flag1 = CrossbowItem.isCharged(var7);
            boolean flag2 = arm == HumanoidArm.RIGHT;
            int i = flag2 ? 1 : -1;
            if (var1.isUsingItem() && var1.getUseItemRemainingTicks() > 0 && var1.getUsedItemHand() == var5) {
               this.applyEquipOffset(var9, arm, var8);
               var9.translate(i * -0.4785682F, -0.094387F, 0.05731531F);
               var9.mulPose(Axis.XP.rotationDegrees(-11.935F));
               var9.mulPose(Axis.YP.rotationDegrees(i * 65.3F));
               var9.mulPose(Axis.ZP.rotationDegrees(i * -9.785F));
               float f = var7.getUseDuration(var1) - (var1.getUseItemRemainingTicks() - var3 + 1.0F);
               float f1 = f / CrossbowItem.getChargeDuration(var7, var1);
               if (f1 > 1.0F) {
                  f1 = 1.0F;
               }

               if (f1 > 0.1F) {
                  float f2 = Mth.sin((f - 0.1F) * 1.3F) * (f1 - 0.1F);
                  var9.translate(0.0F, f2 * 0.004F, 0.0F);
               }

               var9.translate(0.0F, 0.0F, f1 * 0.04F);
               var9.scale(1.0F, 1.0F, 1.0F + f1 * 0.2F);
               var9.mulPose(Axis.YN.rotationDegrees(i * 45.0F));
            } else {
               this.swingArm(var6, var8, var9, i, arm);
               if (flag1 && var6 < 0.001F && flag) {
                  var9.translate(i * -0.641864F, 0.0F, 0.0F);
                  var9.mulPose(Axis.YP.rotationDegrees(i * 10.0F));
               }
            }

            this.renderItem(
               var1, var7, flag2 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !flag2, var9, var10, var11
            );
         } else {
            boolean flag3 = arm == HumanoidArm.RIGHT;
            int j = flag3 ? 1 : -1;
            if (var1.isUsingItem() && var1.getUseItemRemainingTicks() > 0 && var1.getUsedItemHand() == var5) {
               switch (var7.getUseAnimation()) {
                  case NONE:
                     this.applyEquipOffset(var9, arm, var8);
                     break;
                  case EAT:
                  case DRINK:
                     this.applyEatOrDrinkTransformation(var9, var3, arm, var7, var1);
                     this.applyEquipOffset(var9, arm, var8);
                     break;
                  case BLOCK:
                     this.applyEquipOffset(var9, arm, var8);
                     if (!(var7.getItem() instanceof ShieldItem)) {
                        var9.translate(j * -0.14142136F, 0.08F, 0.14142136F);
                        var9.mulPose(Axis.XP.rotationDegrees(-102.25F));
                        var9.mulPose(Axis.YP.rotationDegrees(j * 13.365F));
                        var9.mulPose(Axis.ZP.rotationDegrees(j * 78.05F));
                     }
                     break;
                  case BOW:
                     this.applyEquipOffset(var9, arm, var8);
                     var9.translate(j * -0.2785682F, 0.18344387F, 0.15731531F);
                     var9.mulPose(Axis.XP.rotationDegrees(-13.935F));
                     var9.mulPose(Axis.YP.rotationDegrees(j * 35.3F));
                     var9.mulPose(Axis.ZP.rotationDegrees(j * -9.785F));
                     float f4 = var7.getUseDuration(var1) - (var1.getUseItemRemainingTicks() - var3 + 1.0F);
                     float f6 = f4 / 20.0F;
                     f6 = (f6 * f6 + f6 * 2.0F) / 3.0F;
                     if (f6 > 1.0F) {
                        f6 = 1.0F;
                     }

                     if (f6 > 0.1F) {
                        float f8 = Mth.sin((f4 - 0.1F) * 1.3F) * (f6 - 0.1F);
                        var9.translate(0.0F, f8 * 0.004F, 0.0F);
                     }

                     var9.translate(0.0F, 0.0F, f6 * 0.04F);
                     var9.scale(1.0F, 1.0F, 1.0F + f6 * 0.2F);
                     var9.mulPose(Axis.YN.rotationDegrees(j * 45.0F));
                     break;
                  case SPEAR:
                     this.applyEquipOffset(var9, arm, var8);
                     var9.translate(j * -0.5F, 0.7F, 0.1F);
                     var9.mulPose(Axis.XP.rotationDegrees(-55.0F));
                     var9.mulPose(Axis.YP.rotationDegrees(j * 35.3F));
                     var9.mulPose(Axis.ZP.rotationDegrees(j * -9.785F));
                     float f3 = var7.getUseDuration(var1) - (var1.getUseItemRemainingTicks() - var3 + 1.0F);
                     float f5 = Math.min(f3 / 10.0F, 1.0F);
                     if (f5 > 0.1F) {
                        float f7 = Mth.sin((f3 - 0.1F) * 1.3F) * (f5 - 0.1F);
                        var9.translate(0.0F, f7 * 0.004F, 0.0F);
                     }

                     var9.translate(0.0F, 0.0F, f5 * 0.2F);
                     var9.scale(1.0F, 1.0F, 1.0F + f5 * 0.2F);
                     var9.mulPose(Axis.YN.rotationDegrees(j * 45.0F));
                     break;
                  case BRUSH:
                     this.applyBrushTransformation(var9, var3, arm, var1, var8);
                     break;
                  case BUNDLE:
                  default:
                     this.swingArm(var6, var8, var9, j, arm);
               }
            } else if (var1.isAutoSpinAttack()) {
               this.applyEquipOffset(var9, arm, var8);
               var9.translate(j * -0.4F, 0.8F, 0.3F);
               var9.mulPose(Axis.YP.rotationDegrees(j * 65.0F));
               var9.mulPose(Axis.ZP.rotationDegrees(j * -85.0F));
            } else {
               this.swingArm(var6, var8, var9, j, arm);
            }

            this.renderItem(
               var1, var7, flag3 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !flag3, var9, var10, var11
            );
         }

         var9.popPose();
      }
   }

   void tick(BotPlayer var1) {
      this.prevEquipProgressMainHand = this.equipProgressMainHand;
      this.prevEquipProgressOffHand = this.equipProgressOffHand;
      ItemStack itemstack = var1.getMainHandItem();
      ItemStack itemstack1 = var1.getOffhandItem();
      if (this.mainHand.isEmpty() || itemstack.isEmpty() || this.shouldSkipHandAnimationOnSwap(this.mainHand, itemstack)) {
         this.mainHand = itemstack;
      }

      if (this.offHand.isEmpty() || itemstack1.isEmpty() || this.shouldSkipHandAnimationOnSwap(this.offHand, itemstack1)) {
         this.offHand = itemstack1;
      }

      if (var1.isPassenger()) {
         this.equipProgressMainHand = Mth.clamp(this.equipProgressMainHand - 0.4F, 0.0F, 1.0F);
         this.equipProgressOffHand = Mth.clamp(this.equipProgressOffHand - 0.4F, 0.0F, 1.0F);
      } else {
         float f = var1.getAttackStrengthScale(1.0F);
         if (f <= 0.0F) {
            f = 1.0F;
         }

         float f1 = !ItemStack.matches(this.mainHand, itemstack) ? 0.0F : f * f * f;
         float f2 = !ItemStack.matches(this.offHand, itemstack1) ? 0.0F : 1.0F;
         this.equipProgressMainHand = this.equipProgressMainHand + Mth.clamp(f1 - this.equipProgressMainHand, -0.4F, 0.4F);
         this.equipProgressOffHand = this.equipProgressOffHand + Mth.clamp(f2 - this.equipProgressOffHand, -0.4F, 0.4F);
      }

      if (this.equipProgressMainHand < 0.1F) {
         this.mainHand = itemstack;
      }

      if (this.equipProgressOffHand < 0.1F) {
         this.offHand = itemstack1;
      }
   }

   void snap(BotPlayer var1) {
      this.mainHand = var1.getMainHandItem();
      this.offHand = var1.getOffhandItem();
      this.equipProgressMainHand = this.prevEquipProgressMainHand = 1.0F;
      this.equipProgressOffHand = this.prevEquipProgressOffHand = 1.0F;
   }

   public void resetEquipProgress(InteractionHand var1) {
      if (var1 == InteractionHand.MAIN_HAND) {
         this.equipProgressMainHand = 0.0F;
      } else {
         this.equipProgressOffHand = 0.0F;
      }
   }

   public boolean shouldSkipHandAnimationOnSwap(ItemStack var1, ItemStack var2) {
      return ItemStack.matches(var1, var2) || !minecraftClient3.getItemModelResolver().shouldPlaySwapAnimation(var2);
   }

   void render(BotPlayer var1, BotPlayHandler var2, float var3, PoseStack var4, SubmitNodeCollector var5, int var6) {
      if (this.mainHand.isEmpty() && !var1.getMainHandItem().isEmpty()) {
         this.mainHand = var1.getMainHandItem();
         this.equipProgressMainHand = this.prevEquipProgressMainHand = 1.0F;
      }

      if (this.offHand.isEmpty() && !var1.getOffhandItem().isEmpty()) {
         this.offHand = var1.getOffhandItem();
         this.equipProgressOffHand = this.prevEquipProgressOffHand = 1.0F;
      }

      float f = var1.getAttackAnim(var3);
      InteractionHand hand = var1.preferredHand != null ? var1.preferredHand : InteractionHand.MAIN_HAND;
      float f1 = var1.getViewXRot(var3);
      BotHeldItemRenderer_HandRenderType bothelditemrenderer_handrendertype = getHandRenderType(var1);
      if (bothelditemrenderer_handrendertype.renderMainHand) {
         float f2 = hand == InteractionHand.MAIN_HAND ? f : 0.0F;
         float f3 = 1.0F - Mth.lerp(var3, this.prevEquipProgressMainHand, this.equipProgressMainHand);
         this.renderFirstPersonItem(var1, var2, var3, f1, InteractionHand.MAIN_HAND, f2, this.mainHand, f3, var4, var5, var6);
      }

      if (bothelditemrenderer_handrendertype.renderOffHand) {
         float f4 = hand == InteractionHand.OFF_HAND ? f : 0.0F;
         float f5 = 1.0F - Mth.lerp(var3, this.prevEquipProgressOffHand, this.equipProgressOffHand);
         this.renderFirstPersonItem(var1, var2, var3, f1, InteractionHand.OFF_HAND, f4, this.offHand, f5, var4, var5, var6);
      }
   }

   public static BotHeldItemRenderer_HandRenderType getHandRenderType(BotPlayer var0) {
      ItemStack itemstack = var0.getMainHandItem();
      ItemStack itemstack1 = var0.getOffhandItem();
      boolean flag = itemstack.is(Items.BOW) || itemstack1.is(Items.BOW);
      boolean flag1 = itemstack.is(Items.CROSSBOW) || itemstack1.is(Items.CROSSBOW);
      if (!flag && !flag1) {
         return BotHeldItemRenderer_HandRenderType.RENDER_BOTH_HANDS;
      } else if (var0.isUsingItem()) {
         return getUsingItemHandRenderType(var0);
      } else {
         return isChargedCrossbow(itemstack) ? BotHeldItemRenderer_HandRenderType.RENDER_MAIN_HAND_ONLY : BotHeldItemRenderer_HandRenderType.RENDER_BOTH_HANDS;
      }
   }

   public static BotHeldItemRenderer_HandRenderType getUsingItemHandRenderType(BotPlayer var0) {
      ItemStack itemstack = var0.getUseItem();
      InteractionHand hand = var0.getUsedItemHand();
      if (!itemstack.is(Items.BOW) && !itemstack.is(Items.CROSSBOW)) {
         return hand == InteractionHand.MAIN_HAND && isChargedCrossbow(var0.getOffhandItem())
            ? BotHeldItemRenderer_HandRenderType.RENDER_MAIN_HAND_ONLY
            : BotHeldItemRenderer_HandRenderType.RENDER_BOTH_HANDS;
      } else {
         return BotHeldItemRenderer_HandRenderType.shouldOnlyRender(hand);
      }
   }

   public static boolean isChargedCrossbow(ItemStack var0) {
      return var0.is(Items.CROSSBOW) && CrossbowItem.isCharged(var0);
   }

   public void renderItem(BotPlayer var1, ItemStack var2, ItemDisplayContext var3, boolean var4, PoseStack var5, SubmitNodeCollector var6, int var7) {
      if (!var2.isEmpty()) {
         ItemStackRenderState renderState = new ItemStackRenderState();
         minecraftClient3.getItemModelResolver().updateForLiving(renderState, var2, var3, var1);
         renderState.submit(var5, var6, var7, OverlayTexture.NO_OVERLAY, 0);
      }
   }

   public void renderArmHoldingItem(
      BotPlayer var1, BotPlayHandler var2, PoseStack var3, SubmitNodeCollector var4, int var5, float var6, float var7, HumanoidArm var8
   ) {
      boolean flag = var8 != HumanoidArm.LEFT;
      float f = flag ? 1.0F : -1.0F;
      float f1 = Mth.sqrt(var7);
      float f2 = -0.3F * Mth.sin(f1 * (float) Math.PI);
      float f3 = 0.4F * Mth.sin(f1 * (float) (Math.PI * 2));
      float f4 = -0.4F * Mth.sin(var7 * (float) Math.PI);
      var3.translate(f * (f2 + 0.64000005F), f3 + -0.6F + var6 * -0.6F, f4 + -0.71999997F);
      var3.mulPose(Axis.YP.rotationDegrees(f * 45.0F));
      float f5 = Mth.sin(var7 * var7 * (float) Math.PI);
      float f6 = Mth.sin(f1 * (float) Math.PI);
      var3.mulPose(Axis.YP.rotationDegrees(f * f6 * 70.0F));
      var3.mulPose(Axis.ZP.rotationDegrees(f * f5 * -20.0F));
      var3.translate(f * -1.0F, 3.6F, 3.5F);
      var3.mulPose(Axis.ZP.rotationDegrees(f * 120.0F));
      var3.mulPose(Axis.XP.rotationDegrees(200.0F));
      var3.mulPose(Axis.YP.rotationDegrees(f * -135.0F));
      var3.translate(f * 5.6F, 0.0F, 0.0F);
      this.renderArm(var1, var2, var3, var4, var5, var8);
   }

   public void renderArm(BotPlayer var1, BotPlayHandler var2, PoseStack var3, SubmitNodeCollector var4, int var5, HumanoidArm var6) {
      PlayerSkin skintextures = BotPlayerRenderer.resolveSkin(var1, var2);
      AvatarRenderer<?> playerentityrenderer = BotPlayerRenderer.rendererFor(skintextures.model());
      if (playerentityrenderer != null) {
         Identifier identifier = skintextures.body().texturePath();
         if (var6 == HumanoidArm.RIGHT) {
            playerentityrenderer.renderRightHand(var3, var4, var5, identifier, true);
         } else {
            playerentityrenderer.renderLeftHand(var3, var4, var5, identifier, true);
         }
      }
   }

   public void renderMapInOneHand(
      BotPlayer var1, BotPlayHandler var2, PoseStack var3, SubmitNodeCollector var4, int var5, float var6, HumanoidArm var7, float var8, ItemStack var9
   ) {
      float f = var7 == HumanoidArm.RIGHT ? 1.0F : -1.0F;
      var3.translate(f * 0.125F, -0.125F, 0.0F);
      if (!var1.isInvisible()) {
         var3.pushPose();
         var3.mulPose(Axis.ZP.rotationDegrees(f * 10.0F));
         this.renderArmHoldingItem(var1, var2, var3, var4, var5, var6, var8, var7);
         var3.popPose();
      }

      var3.pushPose();
      var3.translate(f * 0.51F, -0.08F + var6 * -1.2F, -0.75F);
      float f1 = Mth.sqrt(var8);
      float f2 = Mth.sin(f1 * (float) Math.PI);
      float f3 = -0.5F * f2;
      float f4 = 0.4F * Mth.sin(f1 * (float) (Math.PI * 2));
      float f5 = -0.3F * Mth.sin(var8 * (float) Math.PI);
      var3.translate(f * f3, f4 - 0.3F * f2, f5);
      var3.mulPose(Axis.XP.rotationDegrees(f2 * -45.0F));
      var3.mulPose(Axis.YP.rotationDegrees(f * f2 * -30.0F));
      this.renderFirstPersonMap(var1, var3, var4, var5, var9);
      var3.popPose();
   }

   public void renderMapInBothHands(BotPlayer var1, BotPlayHandler var2, PoseStack var3, SubmitNodeCollector var4, int var5, float var6, float var7, float var8) {
      float f = Mth.sqrt(var8);
      float f1 = -0.2F * Mth.sin(var8 * (float) Math.PI);
      float f2 = -0.4F * Mth.sin(f * (float) Math.PI);
      var3.translate(0.0F, -f1 / 2.0F, f2);
      float f3 = this.getMapAngle(var6);
      var3.translate(0.0F, 0.04F + var7 * -1.2F + f3 * -0.5F, -0.72F);
      var3.mulPose(Axis.XP.rotationDegrees(f3 * -85.0F));
      if (!var1.isInvisible()) {
         var3.pushPose();
         var3.mulPose(Axis.YP.rotationDegrees(90.0F));
         this.renderPlainArm(var1, var2, var3, var4, var5, HumanoidArm.RIGHT);
         this.renderPlainArm(var1, var2, var3, var4, var5, HumanoidArm.LEFT);
         var3.popPose();
      }

      float f4 = Mth.sin(f * (float) Math.PI);
      var3.mulPose(Axis.XP.rotationDegrees(f4 * 20.0F));
      var3.scale(2.0F, 2.0F, 2.0F);
      this.renderFirstPersonMap(var1, var3, var4, var5, this.mainHand);
   }

   public void renderPlainArm(BotPlayer var1, BotPlayHandler var2, PoseStack var3, SubmitNodeCollector var4, int var5, HumanoidArm var6) {
      var3.pushPose();
      float f = var6 == HumanoidArm.RIGHT ? 1.0F : -1.0F;
      var3.mulPose(Axis.YP.rotationDegrees(92.0F));
      var3.mulPose(Axis.XP.rotationDegrees(45.0F));
      var3.mulPose(Axis.ZP.rotationDegrees(f * -41.0F));
      var3.translate(f * 0.3F, -1.1F, 0.45F);
      this.renderArm(var1, var2, var3, var4, var5, var6);
      var3.popPose();
   }

   public void renderFirstPersonMap(BotPlayer var1, PoseStack var2, SubmitNodeCollector var3, int var4, ItemStack var5) {
      var2.mulPose(Axis.YP.rotationDegrees(180.0F));
      var2.mulPose(Axis.ZP.rotationDegrees(180.0F));
      var2.scale(0.38F, 0.38F, 0.38F);
      var2.translate(-0.5F, -0.5F, 0.0F);
      var2.scale(0.0078125F, 0.0078125F, 0.0078125F);
      MapItemSavedData mapstate = MapItem.getSavedData(var5, var1.level());
      RenderType background = mapstate == null ? MAP_BACKGROUND : MAP_BACKGROUND_CHECKERBOARD;
      var3.submitCustomGeometry(var2, background, (pose, vertexconsumer) -> {
         vertexconsumer.addVertex(pose, -7.0F, 135.0F, 0.0F).setColor(-1).setUv(0.0F, 1.0F).setLight(var4);
         vertexconsumer.addVertex(pose, 135.0F, 135.0F, 0.0F).setColor(-1).setUv(1.0F, 1.0F).setLight(var4);
         vertexconsumer.addVertex(pose, 135.0F, -7.0F, 0.0F).setColor(-1).setUv(1.0F, 0.0F).setLight(var4);
         vertexconsumer.addVertex(pose, -7.0F, -7.0F, 0.0F).setColor(-1).setUv(0.0F, 0.0F).setLight(var4);
      });
      if (mapstate != null) {
         MapId mapidcomponent = var5.get(DataComponents.MAP_ID);
         MapRenderer maprenderer = minecraftClient3.getMapRenderer();
         maprenderer.extractRenderState(mapidcomponent, mapstate, this.mapRenderState);
         maprenderer.render(this.mapRenderState, var2, var3, false, var4);
      }
   }

   public float getMapAngle(float var1) {
      float f = 1.0F - var1 / 45.0F + 0.1F;
      f = Mth.clamp(f, 0.0F, 1.0F);
      return -Mth.cos(f * (float) Math.PI) * 0.5F + 0.5F;
   }

   public void applyEatOrDrinkTransformation(PoseStack var1, float var2, HumanoidArm var3, ItemStack var4, BotPlayer var5) {
      float f = var5.getUseItemRemainingTicks() - var2 + 1.0F;
      float f1 = f / var4.getUseDuration(var5);
      if (f1 < 0.8F) {
         float f2 = Mth.abs(Mth.cos(f / 4.0F * (float) Math.PI) * 0.1F);
         var1.translate(0.0F, f2, 0.0F);
      }

      float f3 = 1.0F - (float)Math.pow(f1, 27.0);
      int i = var3 == HumanoidArm.RIGHT ? 1 : -1;
      var1.translate(f3 * 0.6F * i, f3 * -0.5F, 0.0F);
      var1.mulPose(Axis.YP.rotationDegrees(i * f3 * 90.0F));
      var1.mulPose(Axis.XP.rotationDegrees(f3 * 10.0F));
      var1.mulPose(Axis.ZP.rotationDegrees(i * f3 * 30.0F));
   }

   public void applyBrushTransformation(PoseStack var1, float var2, HumanoidArm var3, BotPlayer var4, float var5) {
      this.applyEquipOffset(var1, var3, var5);
      float f = var4.getUseItemRemainingTicks() % 10;
      float f1 = f - var2 + 1.0F;
      float f2 = 1.0F - f1 / 10.0F;
      float f3 = -15.0F + 75.0F * Mth.cos(f2 * 2.0F * (float) Math.PI);
      if (var3 != HumanoidArm.RIGHT) {
         var1.translate(0.1, 0.83, 0.35);
         var1.mulPose(Axis.XP.rotationDegrees(-80.0F));
         var1.mulPose(Axis.YP.rotationDegrees(-90.0F));
         var1.mulPose(Axis.XP.rotationDegrees(f3));
         var1.translate(-0.3, 0.22, 0.35);
      } else {
         var1.translate(-0.25, 0.22, 0.35);
         var1.mulPose(Axis.XP.rotationDegrees(-80.0F));
         var1.mulPose(Axis.YP.rotationDegrees(90.0F));
         var1.mulPose(Axis.XP.rotationDegrees(f3));
      }
   }

   public void applySwingOffset(PoseStack var1, HumanoidArm var2, float var3) {
      int i = var2 == HumanoidArm.RIGHT ? 1 : -1;
      float f = Mth.sin(var3 * var3 * (float) Math.PI);
      var1.mulPose(Axis.YP.rotationDegrees(i * (45.0F + f * -20.0F)));
      float f1 = Mth.sin(Mth.sqrt(var3) * (float) Math.PI);
      var1.mulPose(Axis.ZP.rotationDegrees(i * f1 * -20.0F));
      var1.mulPose(Axis.XP.rotationDegrees(f1 * -80.0F));
      var1.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
   }

   public void applyEquipOffset(PoseStack var1, HumanoidArm var2, float var3) {
      int i = var2 == HumanoidArm.RIGHT ? 1 : -1;
      var1.translate(i * 0.56F, -0.52F + var3 * -0.6F, -0.72F);
   }

   public void swingArm(float var1, float var2, PoseStack var3, int var4, HumanoidArm var5) {
      float f = -0.4F * Mth.sin(Mth.sqrt(var1) * (float) Math.PI);
      float f1 = 0.2F * Mth.sin(Mth.sqrt(var1) * (float) (Math.PI * 2));
      float f2 = -0.2F * Mth.sin(var1 * (float) Math.PI);
      var3.translate(var4 * f, f1, f2);
      this.applyEquipOffset(var3, var5, var2);
      this.applySwingOffset(var3, var5, var1);
   }
}
