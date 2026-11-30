package dev.dimasik.mixin;

import dev.dimasik.client.system.core.ServerListComponent;
import dev.dimasik.client.ui.screen.Screen_1;
import dev.dimasik.client.ui.screen.StarGuiStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OnlineServerEntry.class)
public abstract class ServerSelectionList_OnlineServerEntryMixin {
   @Shadow
   @Final
   private ServerData serverData;

   @Inject(method = "extractContent", at = @At("HEAD"))
   private void dimasik$drawPinnedBackground(GuiGraphicsExtractor var1, int var2, int var3, boolean var4, float var5, CallbackInfo var6) {
      ServerListComponent.FFaLNU4IbnkHPl5I var7 = ServerListComponent.m_2939(this.serverData);
      LayoutElement row = (LayoutElement)this;
      int x = row.getX(), y = row.getY(), w = row.getWidth(), h = row.getHeight();
      if (Screen_1.isStarStyle()) {
         StarGuiStyle.serverRow(var1, x + 1, y + 1, w - 2, h - 2, var4, var7 != null ? var7.fill(var4) : 0);
         return;
      }
      int fill = var7 != null ? var7.fill(var4) : var4 ? 0xC82E2A24 : 0xAA161616;
      var1.fill(x + 3, y + 1, x + w - 3, y + h - 1, fill);
      var1.fill(x + 1, y + 3, x + 3, y + h - 3, fill);
      var1.fill(x + w - 3, y + 3, x + w - 1, y + h - 3, fill);
   }
}
