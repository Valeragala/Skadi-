package dev.dimasik.client.system.core;


import dev.dimasik.client.system.ui.ClickGuiComponent;
import dev.dimasik.client.ui.screen.NeoClickGuiScreen;
import dev.dimasik.client.ui.screen.Screen_8;
import lombok.Generated;
import net.minecraft.client.gui.screens.Screen;

public class ClientScreenState {
   private final Screen_8 f_5821 = new Screen_8();
   private final NeoClickGuiScreen neoClickGui = new NeoClickGuiScreen();

   @Generated
   public Screen_8 m_2276() {
      return this.f_5821;
   }

   @Generated
   public NeoClickGuiScreen neoClickGui() {
      return this.neoClickGui;
   }

   /** Экран ClickGUI согласно выбранному стилю меню. */
   public Screen activeClickGui() {
      return ClickGuiComponent.style() != ClickGuiComponent.Style.CLASSIC ? this.neoClickGui : this.f_5821;
   }
}
