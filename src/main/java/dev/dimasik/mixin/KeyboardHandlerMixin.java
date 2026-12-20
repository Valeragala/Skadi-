package dev.dimasik.mixin;

import dev.dimasik.client.module.misc.DoubleJoin;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.ClientSounds;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.chat.NameProtectComponent2;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
   @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
   private void doubleJoinKey(long window, int action, KeyEvent event, CallbackInfo ci) {
      if (DoubleJoin.blockLocal()) {
         if (action == GLFW.GLFW_PRESS && event.key() == GLFW.GLFW_KEY_F8) DoubleJoin.reclaim();
         ci.cancel();
      }
   }

   @Inject(method = "keyPress", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/FramerateLimitTracker;onInputReceived()V"), cancellable = true)
   private void onKey(long var1, int var3, KeyEvent var4, CallbackInfo var5) {
      int returnModifiers = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
      if (var3 == GLFW.GLFW_PRESS && var4.key() == GLFW.GLFW_KEY_B
         && (var4.modifiers() & returnModifiers) == returnModifiers
         && (BotAttach.getActive() != null || BotAttach.isWaitingForReattach())) {
         BotAttach.leaveManually();
         var5.cancel();
         return;
      }
      if (BotControlScreen.isControlContextActive() && var3 != org.lwjgl.glfw.GLFW.GLFW_RELEASE) return;
      AhEvent var6 = new AhEvent(var4.input(), var3);
      DimasikClient.m_9057().m_9051().m_9708(var6);
   }

   @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
   private void onChar(long var1, CharacterEvent var3, CallbackInfo var4) {
      if (DoubleJoin.blockLocal() || NameProtectComponent2.m_2238(var3.codepointAsString())) {
         var4.cancel();
      } else {
         Screen var5 = Minecraft.getInstance().gui.screen();
         if (var5 != null && var5.getFocused() instanceof EditBox) {
            ClientSounds.m_9461();
         }
      }
   }
}
