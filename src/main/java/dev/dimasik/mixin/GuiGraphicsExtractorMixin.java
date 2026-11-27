package dev.dimasik.mixin;

import dev.dimasik.client.system.chat.NameProtectComponent;
import dev.dimasik.client.system.chat.NameProtectComponent2;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphicsExtractor.class)
public class GuiGraphicsExtractorMixin {
   @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private Component protectCompleteText(Component var1) {
      if (!NameProtectComponent.m_932() && !NameProtectComponent.m_975()) {
         Component var2;
         if (NameProtectComponent.m_974()) {
            var2 = var1;
         } else {
            var2 = NameProtectComponent.m_952() ? NameProtectComponent.m_933(var1) : NameProtectComponent.m_989(var1);
         }

         return NameProtectComponent2.m_2247(var2);
      } else {
         return var1;
      }
   }

   @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private String protectCompleteString(String var1) {
      if (!NameProtectComponent.m_932() && !NameProtectComponent.m_975()) {
         String var2 = NameProtectComponent.m_952() ? NameProtectComponent.m_988(var1) : NameProtectComponent.m_945(var1);
         return NameProtectComponent2.m_2256(var2);
      } else {
         return var1;
      }
   }

   @ModifyVariable(
      method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private FormattedCharSequence protectCompleteOrderedText(FormattedCharSequence var1) {
      if (!NameProtectComponent.m_932() && !NameProtectComponent.m_975()) {
         return NameProtectComponent.m_952() ? var1 : NameProtectComponent.m_948(var1);
      } else {
         return var1;
      }
   }
}
