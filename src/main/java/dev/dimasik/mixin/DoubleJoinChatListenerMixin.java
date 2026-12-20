package dev.dimasik.mixin;

import com.mojang.authlib.GameProfile;
import dev.dimasik.client.module.misc.DoubleJoin;
import java.time.Instant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatListener.class)
public class DoubleJoinChatListenerMixin {
   // This path is reached only after the host validates the player's message
   // and applies its chat restrictions. Bot and local UI messages bypass it.
   @Inject(method = "showMessageToPlayer", at = @At("RETURN"))
   private void doubleJoinPlayerMessage(ChatType.Bound type, PlayerChatMessage message, Component decorated,
                                        GameProfile sender, boolean secureOnly, Instant received,
                                        CallbackInfoReturnable<Boolean> result) {
      if (!result.getReturnValueZ() || (Object)this != Minecraft.getInstance().gui.chatListener()) return;
      var filter = message.filterMask();
      Component content = filter.isEmpty() ? decorated : filter.applyWithFormatting(message.signedContent());
      if (content != null) DoubleJoin.forwardChat(filter.isEmpty() ? content : type.decorate(content));
   }
}
