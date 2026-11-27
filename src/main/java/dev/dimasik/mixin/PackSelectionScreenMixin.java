package dev.dimasik.mixin;

import dev.dimasik.client.system.ui.UiRenderUtils;
import dev.dimasik.client.system.graphics.ResourceComponent2;
import java.nio.file.Path;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PackSelectionScreen.class)
public abstract class PackSelectionScreenMixin {
   private static final String f_36613 = "resourcepacks";

   @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private static Path dimasik$redirectResourcePackFolder(Path var0) {
      if (UiRenderUtils.m_2883() && var0 != null) {
         Path var1 = var0.getFileName();
         if (var1 != null && f_36613.equalsIgnoreCase(var1.toString())) {
            Path var2 = ResourceComponent2.m_7093();
            return var2 == null ? var0 : var2;
         } else {
            return var0;
         }
      } else {
         return var0;
      }
   }
}
