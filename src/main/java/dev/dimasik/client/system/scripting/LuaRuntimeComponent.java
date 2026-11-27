package dev.dimasik.client.system.scripting;

import dev.dimasik.client.system.render.CameraAccess;

import net.minecraft.client.Minecraft;

public class LuaRuntimeComponent {
   @LuaExposed
   public void m_4050(double var1, double var3, double var5) {
      if (Minecraft.getInstance().gameRenderer.mainCamera() instanceof CameraAccess var8) {
         var8.hMI5_0$setRotationValues((float)var1, (float)var3, (float)var5);
      }
   }

   @LuaExposed
   public void m_4051(double var1, double var3, double var5) {
      if (Minecraft.getInstance().gameRenderer.mainCamera() instanceof CameraAccess var8) {
         var8.hMI5_0$setPosValues((float)var1, (float)var3, (float)var5);
      }
   }
}
