package dev.dimasik.client.system.bot.util;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import net.minecraft.client.Minecraft;

/** Клавиши и кнопки мыши: перенесено из Brokke ({@code brokke.cc.core.bind.Keybinds}). */
public final class BotKeybinds {
   public static final int NONE = -1;
   public static final int MOUSE_OFFSET = 100;
   public static final int MOUSE_LEFT = fromMouse(1);
   public static final int MOUSE_MIDDLE = fromMouse(2);
   public static final int MOUSE_RIGHT = fromMouse(3);
   public static final int MOUSE_4 = fromMouse(4);
   public static final int MOUSE_5 = fromMouse(5);
   private static final boolean[] MOUSE_DOWN = new boolean[32];

   private BotKeybinds() {
   }

   public static boolean isNone(int code) {
      return code == 0 || code == -1;
   }

   public static boolean isMouse(int code) {
      return code <= -100 || code >= 1000;
   }

   public static int fromMouse(int button) {
      return -(button + 100);
   }

   public static int toMouse(int code) {
      return code >= 1000 ? code - 1000 : -code - 100;
   }

   public static void onMouse(int button, int action) {
      if (button >= 0 && button < MOUSE_DOWN.length) {
         if (action == 1) {
            MOUSE_DOWN[button] = true;
         } else if (action == 0) {
            MOUSE_DOWN[button] = false;
         }
      }
   }

   public static boolean isMouseDown(int button) {
      if (button < 0 || button >= MOUSE_DOWN.length) {
         return false;
      } else if (MOUSE_DOWN[button]) {
         return true;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.mouseHandler != null) {
            return switch (button) {
               case 1 -> mc.mouseHandler.isLeftPressed();
               case 2 -> mc.mouseHandler.isMiddlePressed();
               case 3 -> mc.mouseHandler.isRightPressed();
               default -> false;
            };
         } else {
            return false;
         }
      }
   }

   public static boolean isDown(int code) {
      if (isNone(code)) {
         return false;
      } else if (isMouse(code)) {
         return isMouseDown(toMouse(code));
      } else if (code < 0) {
         return false;
      } else {
         try {
            return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   public static void releaseAllMouse() {
      Arrays.fill(MOUSE_DOWN, false);
   }

   public static String mouseName(int button) {
      return switch (button) {
         case 1 -> "LMB";
         case 2 -> "MMB";
         case 3 -> "RMB";
         default -> "M" + button;
      };
   }
}
