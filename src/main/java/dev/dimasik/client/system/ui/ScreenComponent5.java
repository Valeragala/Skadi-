package dev.dimasik.client.system.ui;

import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.graphics.TextureComponent;
import dev.dimasik.client.system.render.PictureAccess;

import lombok.Generated;

public class ScreenComponent5 implements MinecraftContext, PictureAccess {
   private final TextureComponent f_24765;

   public ScreenComponent5(String var1, String var2) {
      this.f_24765 = TextureComponent.m_2159().m_2141(var2).m_2139(var1).m_2137(var2).m_2138();
   }

   public ScreenComponent5(String var1) {
      this(var1, var1);
   }

   @Generated
   public TextureComponent m_7383() {
      return this.f_24765;
   }
}
