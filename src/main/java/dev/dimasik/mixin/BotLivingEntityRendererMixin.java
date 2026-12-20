package dev.dimasik.mixin;

import dev.dimasik.client.system.bot.world.BotWorld;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Имена и невидимость в мире бота: перенесено из Brokke
 * ({@code brokke.cc.mixin.render.BotLivingEntityRendererMixin}).
 *
 * <p>Ванильный рендер смотрит на игрока клиента; когда рисуется мир бота
 * ({@link BotWorld}), наблюдателем должен быть сам бот, иначе имена и невидимость
 * считаются от чужого игрока. Для обычных миров миксин ничего не меняет.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class BotLivingEntityRendererMixin {
   @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
   private void skadi$botName(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> info) {
      if (entity.level() instanceof BotWorld world && world.getBotPlayer() != null) {
         Player observer = world.getBotPlayer();
         info.setReturnValue(
            entity != observer
               && distance < (entity.isDiscrete() ? 1024.0 : 4096.0)
               && !entity.isInvisibleTo(observer)
               && (entity.hasCustomName() || entity instanceof Player)
         );
      }
   }

   @Redirect(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInvisibleTo(Lnet/minecraft/world/entity/player/Player;)Z")
   )
   private boolean skadi$botVisibility(LivingEntity entity, Player observer) {
      if (entity.level() instanceof BotWorld world && world.getBotPlayer() != null) {
         observer = world.getBotPlayer();
      }

      return observer == null ? entity.isInvisible() : entity.isInvisibleTo(observer);
   }
}
