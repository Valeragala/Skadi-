package dev.dimasik.client.system.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.system.core.MinecraftContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.glfw.GLFW;

/**
 * Tap/hold tracking for helper key binds: a short tap uses the item at once, holding the key
 * keeps the bind "armed" so the module can draw the item's area or trajectory first.
 */
public final class HoldBindTracker implements MinecraftContext {
   private static final int LAST_MOUSE_BUTTON = 7;
   private final Map<Integer, Long> pressedAt = new HashMap<>();

   public void press(int key) {
      if (key >= 0) {
         this.pressedAt.putIfAbsent(key, System.currentTimeMillis());
      }
   }

   /** Consumes the press for this key; true when it was armed here (so the caller must use the item). */
   public boolean release(int key) {
      return key >= 0 && this.pressedAt.remove(key) != null;
   }

   public boolean held(int key, long delayMs) {
      if (key < 0) {
         return false;
      }
      Long since = this.pressedAt.get(key);
      return since != null && System.currentTimeMillis() - since >= delayMs;
   }

   public boolean armed() {
      return !this.pressedAt.isEmpty();
   }

   /** Keys whose release never arrived (focus loss, a screen opening): the caller treats them as released. */
   public List<Integer> collectLost() {
      if (this.pressedAt.isEmpty()) {
         return List.of();
      }
      List<Integer> lost = new ArrayList<>();
      for (Integer key : this.pressedAt.keySet()) {
         if (!down(key)) {
            lost.add(key);
         }
      }
      for (Integer key : lost) {
         this.pressedAt.remove(key);
      }
      return lost;
   }

   public void clear() {
      this.pressedAt.clear();
   }

   public static boolean down(int key) {
      if (key < 0 || f_11537.getWindow() == null) {
         return false;
      }
      if (key <= LAST_MOUSE_BUTTON) {
         return GLFW.glfwGetMouseButton(f_11537.getWindow().handle(), key) == GLFW.GLFW_PRESS;
      }
      return InputConstants.isKeyDown(f_11537.getWindow(), key);
   }
}
