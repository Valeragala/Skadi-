package dev.dimasik.client.system.scripting;


import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class LuaKeyMappingBridge {
   public KeyMapping f_14625;

   @LuaExposed("isKeyPressed")
   public boolean m_5182(int var1) {
      if (var1 == 0) {
         return false;
      }

      long var2 = Minecraft.getInstance().getWindow().handle();
      return GLFW.glfwGetKey(var2, var1) == 1;
   }
}
