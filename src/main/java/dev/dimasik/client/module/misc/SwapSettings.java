package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;

/**
 * Shared inventory-swap behaviour, ported from Brokke's SwapSettings.
 *
 * <p>Every feature that moves items through the inventory asks this module how to behave:
 * whether to stop the player while the swap is in flight, whether the steps of a swap may run
 * back to back, and whether to force a slot resync afterwards. The server profiles pick those
 * three answers; {@code Custom} exposes them directly.
 *
 * <p>The module is always active — it holds settings rather than a feature, so it cannot be
 * toggled off.
 */
public class SwapSettings extends Module {
   private static final String MODE_RW = "ReallyWorld";
   private static final String MODE_FT = "FunTime";
   private static final String MODE_HW = "HolyWorld";
   private static final String MODE_CUSTOM = "Custom";
   private static final String MODE_OLD = "Old";
   private static SwapSettings instance;

   /**
    * Brokke lists ReallyWorld first; Skadi defaults to FunTime instead, because that profile
    * (hold still, respect the swap delay, no resync) is what the client did before this module
    * existed, so updating does not change anyone's swap timing until they pick another profile.
    */
   private final MultiChoiceSetting mode = new MultiChoiceSetting(
      "Режим",
      1,
      new ModuleEntry(MODE_RW),
      new ModuleEntry(MODE_FT),
      new ModuleEntry(MODE_HW),
      new ModuleEntry(MODE_CUSTOM),
      new ModuleEntry(MODE_OLD)
   );
   private final CheckboxSetting stopping = new CheckboxSetting("Остановка движения", true).m_822(() -> this.mode.m_7568(MODE_CUSTOM));
   private final CheckboxSetting delayMoveItem = new CheckboxSetting("Задержка перемещения предметов", true)
      .m_822(() -> this.mode.m_7568(MODE_CUSTOM));
   private final CheckboxSetting updateSlot = new CheckboxSetting("Обновление слота", false).m_822(() -> this.mode.m_7568(MODE_CUSTOM));

   public SwapSettings() {
      super("SwapSettings", "Общие настройки свапов инвентаря", Category.MISC);
      this.m_795(this.mode, this.stopping, this.delayMoveItem, this.updateSlot);
      this.f_414 = true;
      instance = this;
   }

   /** Settings-only module: it stays on, so nothing can toggle it off. */
   @Override
   public void m_789() {
   }

   @Override
   public void m_777() {
   }

   @Override
   public void m_792() {
   }

   public static SwapSettings get() {
      return instance;
   }

   /** Brokke's {@code isOld()}. Skadi drives all swaps through one handler, so this is informational. */
   public boolean oldHandler() {
      return this.mode.m_7568(MODE_OLD);
   }

   /** Brokke's {@code method2396()}: the steps of a swap may run without waiting between them. */
   public boolean immediate() {
      if (this.mode.m_7568(MODE_RW)) {
         return true;
      } else if (this.mode.m_7568(MODE_FT) || this.mode.m_7568(MODE_HW)) {
         return false;
      } else {
         return !this.delayMoveItem.m_8768();
      }
   }

   /** Brokke's {@code method2397()}: hold the player still while a swap is in flight. */
   public boolean stopMovement() {
      if (this.mode.m_7568(MODE_RW) || this.mode.m_7568(MODE_FT)) {
         return true;
      } else if (this.mode.m_7568(MODE_HW)) {
         return false;
      } else {
         return this.stopping.m_8768();
      }
   }

   /** Brokke's {@code method2398()}: force a slot resync after the swap. */
   public boolean updateSlot() {
      return this.mode.m_7568(MODE_CUSTOM) && this.updateSlot.m_8768();
   }

   // Null-safe shorthands, so callers need no instance check before the client is built.

   public static boolean isImmediate() {
      return instance != null && instance.immediate();
   }

   public static boolean shouldStopMovement() {
      return instance == null || instance.stopMovement();
   }

   public static boolean shouldUpdateSlot() {
      return instance != null && instance.updateSlot();
   }

   public static boolean isOldHandler() {
      return instance != null && instance.oldHandler();
   }
}
