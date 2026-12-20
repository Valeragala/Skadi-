package dev.dimasik.client.system.bot.util;

import dev.dimasik.client.system.bot.BotLog;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Состояние кнопок мыши для экрана управления ботом: перенесено из Brokke
 * ({@code brokke.cc.util.system.MouseUtil}).
 *
 * <p>Экран держит кнопку нажатой, пока игрок её не отпустил, поэтому своего флага мало:
 * если событие отпускания потерялось, состояние спрашивается напрямую у окна. В Brokke
 * (26.3) это был SDL, в 26.2 окно живёт на GLFW, поэтому спрашиваем его, а в крайнем
 * случае — {@code MouseHandler} клиента.
 */
public final class BotMouse {
   private static volatile boolean leftDown;
   private static volatile boolean rightDown;
   private static volatile boolean middleDown;

   private BotMouse() {
   }

   public static void onMouseButton(int button, int action) {
      boolean pressed = action == GLFW.GLFW_PRESS;
      if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
         leftDown = pressed;
      } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
         rightDown = pressed;
      } else if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
         middleDown = pressed;
      }
   }

   public static void reset() {
      leftDown = false;
      rightDown = false;
      middleDown = false;
   }

   public static boolean isLeftDown() {
      return leftDown || glfwDown(GLFW.GLFW_MOUSE_BUTTON_LEFT) || handlerDown(GLFW.GLFW_MOUSE_BUTTON_LEFT);
   }

   public static boolean isRightDown() {
      return rightDown || glfwDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT) || handlerDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
   }

   public static boolean isMiddleDown() {
      return middleDown || glfwDown(GLFW.GLFW_MOUSE_BUTTON_MIDDLE) || handlerDown(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
   }

   private static boolean glfwDown(int button) {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.getWindow() == null) {
            return false;
         }

         return GLFW.glfwGetMouseButton(mc.getWindow().handle(), button) == GLFW.GLFW_PRESS;
      } catch (Throwable broken) {
         BotLog.swallow(broken);
         return false;
      }
   }

   private static boolean handlerDown(int button) {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.mouseHandler == null) {
         return false;
      }

      return switch (button) {
         case GLFW.GLFW_MOUSE_BUTTON_LEFT -> mc.mouseHandler.isLeftPressed();
         case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> mc.mouseHandler.isRightPressed();
         default -> mc.mouseHandler.isMiddlePressed();
      };
   }
}
