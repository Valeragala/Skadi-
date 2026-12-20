package dev.dimasik.mixin;

import dev.dimasik.client.module.misc.DoubleJoin;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.ui.MouseHandlerEvent;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimAssistEvent4;
import dev.dimasik.client.system.ui.MouseHandlerEvent2;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Vector2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
   @Inject(method = {"onMove", "onScroll"}, at = @At("HEAD"), cancellable = true)
   private void doubleJoinMouse(long window, double x, double y, CallbackInfo ci) {
      if (DoubleJoin.blockLocal()) ci.cancel();
   }

   @Shadow
   private double accumulatedDX;
   @Shadow
   private double accumulatedDY;

   @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
   private void onMouseButton(long var1, MouseButtonInfo var3, int var4, CallbackInfo var5) {
      if (DoubleJoin.blockLocal()) { var5.cancel(); return; }
      if (BotControlScreen.isControlContextActive() && var4 != org.lwjgl.glfw.GLFW.GLFW_RELEASE) return;
      DimasikClient.m_9057().m_9051().m_9708(new AhEvent(var3.button(), var4));
      Minecraft var6 = Minecraft.getInstance();
      if (var4 == 1 && var6.gui.screen() != null) {
         Vector2f var7 = AimAssistUtils2.m_2693(var6.mouseHandler.xpos(), var6.mouseHandler.ypos());
         MouseHandlerEvent var8 = new MouseHandlerEvent(var7.x, var7.y, var3.button());
         DimasikClient.m_9057().m_9051().m_9708(var8);
         if (var8.m_1581()) {
            var5.cancel();
         }
      }
   }

   @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
   private void forwardMouseToBot(CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.isWindowActive() && mc.gui.screen() instanceof BotControlScreen screen) {
         screen.onMouseDelta(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), this.accumulatedDX, this.accumulatedDY);
      }
   }

   @Inject(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;turnPlayer(D)V", shift = Shift.AFTER))
   private void accumulateMove(CallbackInfo var1) {
      if (BotControlScreen.isControlContextActive()) return;
      MouseHandlerEvent2 var2 = new MouseHandlerEvent2(this.accumulatedDX, this.accumulatedDY);
      DimasikClient.m_9057().m_9051().m_9708(var2);
   }

   @Redirect(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
   public void changeLookDirection(LocalPlayer var1, double var2, double var4) {
      if (BotControlScreen.isControlContextActive()) return;
      AimAssistEvent4 var6 = new AimAssistEvent4((float)var2, (float)var4);
      DimasikClient.m_9057().m_9051().m_9708(var6);
      if (!var6.m_1581()) {
         var1.turn(var2, var4);
         // Legit из Deluxe доводит камеру сразу после поворота мышью.
         DimasikClient.m_9057().m_9049().m_2801().m_3576().updateLegitAim();
      }
   }
}
