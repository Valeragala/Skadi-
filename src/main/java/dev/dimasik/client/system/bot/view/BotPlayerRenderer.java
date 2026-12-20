package dev.dimasik.client.system.bot.view;

import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.BotLog;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;

final class BotPlayerRenderer {
   public final AvatarRenderState state = new AvatarRenderState();

   /**
    * В 26.2 у {@link AvatarRenderer} граница типа {@code Avatar & ClientAvatarEntity}.
    * Игроки ботов её выполняют ({@code BotPlayer}, {@code BotRemotePlayer}), но здесь
    * на руках только {@link Player}, поэтому состояние заполняем через сырой тип.
    */
   @SuppressWarnings({"rawtypes", "unchecked"})
   private static void extractAvatarState(AvatarRenderer<?> renderer, Player player, AvatarRenderState state, float tickDelta) {
      ((AvatarRenderer)renderer).extractRenderState(player, state, tickDelta);
   }

   static AvatarRenderer<?> rendererFor(PlayerModelType var0) {
      Map<PlayerModelType, AvatarRenderer<AbstractClientPlayer>> renderers = Minecraft.getInstance().getEntityRenderDispatcher().playerRenderers;
      AvatarRenderer<?> entityrenderer = renderers.get(var0);
      if (entityrenderer == null) {
         entityrenderer = renderers.get(PlayerModelType.WIDE);
      }

      return entityrenderer;
   }

   void render(
      Player var1,
      BotPlayHandler var2,
      double var3,
      double var5,
      double var7,
      float var9,
      PoseStack var10,
      SubmitNodeCollector var11,
      CameraRenderState cameraState,
      int var12,
      boolean var13
   ) {
      PlayerSkin skintextures = resolveSkin(var1, var2);
      AvatarRenderer<?> playerentityrenderer = rendererFor(skintextures.model());
      if (playerentityrenderer != null) {
         this.fillState(var1, skintextures, var9, var3, var5, var7, var13, this.state);
         double d0 = Mth.lerp((double)var9, var1.xOld, var1.getX());
         double d1 = Mth.lerp((double)var9, var1.yOld, var1.getY());
         double d2 = Mth.lerp((double)var9, var1.zOld, var1.getZ());
         var10.pushPose();
         var10.translate(d0 - var3, d1 - var5, d2 - var7);
         playerentityrenderer.submit(this.state, var10, var11, cameraState);
         var10.popPose();
      }
   }

   static PlayerSkin resolveSkin(Player var0, BotPlayHandler var1) {
      if (var1 != null) {
         PlayerInfo playerlistentry = var1.getPlayerInfo(var0.getUUID());
         if (playerlistentry != null) {
            try {
               return playerlistentry.getSkin();
            } catch (Exception var4) {
               BotLog.swallow(var4);
            }
         }
      }

      return DefaultPlayerSkin.get(var0.getUUID());
   }

   public void fillState(Player player, PlayerSkin skin, float tickDelta, double cameraX, double cameraY, double cameraZ, boolean showName) {
      this.fillState(player, skin, tickDelta, cameraX, cameraY, cameraZ, showName, this.state);
   }

   public void fillState(
      Player player, PlayerSkin skin, float tickDelta, double cameraX, double cameraY, double cameraZ, boolean showName, AvatarRenderState targetState
   ) {
      AvatarRenderer<?> renderer = rendererFor(skin.model());
      if (renderer != null) {
         try {
            extractAvatarState(renderer, player, targetState, tickDelta);
         } catch (Throwable var14) {
            BotLog.swallow(var14);
         }

         targetState.skin = skin;
         targetState.x = Mth.lerp((double)tickDelta, player.xOld, player.getX());
         targetState.y = Mth.lerp((double)tickDelta, player.yOld, player.getY());
         targetState.z = Mth.lerp((double)tickDelta, player.zOld, player.getZ());
         targetState.distanceToCameraSq = player.distanceToSqr(cameraX, cameraY, cameraZ);
         Component name = showName && targetState.distanceToCameraSq < 4096.0 ? player.getDisplayName() : null;
         targetState.nameTag = name;
         if (targetState.nameTagAttachment == null) {
            targetState.nameTagAttachment = new Vec3(0.0, player.getBbHeight() + 0.5, 0.0);
         }

         targetState.showCape = false;
      }
   }
}
