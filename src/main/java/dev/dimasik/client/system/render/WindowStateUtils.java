package dev.dimasik.client.system.render;

import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.social.IrcSession;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class WindowStateUtils {
   private IrcSession f_3834;
   private boolean f_3835;
   private String f_3836;

   public static String m_1761() {
      return "Skadi Client Recode";
   }

   public void m_1762() {
      Window var1 = Minecraft.getInstance().getWindow();
      this.f_3836 = GLFW.glfwGetWindowTitle(var1.handle());
      var1.setTitle(m_1761());
      this.f_3834 = IrcSession.m_9320();
      this.f_3835 = this.f_3834 != null && !this.f_3834.m_9318();
      if (this.f_3834 != null) {
         this.f_3834.m_9317(true);
      }

      AiTesterUtils.m_6729();
   }

   public void m_1763() {
      AiTesterUtils.m_6729();
      if (this.f_3836 != null) {
         Minecraft.getInstance().getWindow().setTitle(this.f_3836);
      }

      this.f_3836 = null;
      if (this.f_3835 && this.f_3834 == IrcSession.m_9320()) {
         this.f_3834.m_9317(false);
      }

      this.f_3834 = null;
      this.f_3835 = false;
   }
}
