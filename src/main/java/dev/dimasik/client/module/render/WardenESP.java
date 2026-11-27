package dev.dimasik.client.module.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AutoWardenUtils3;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.feature.AutoWardenComponent;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;

public final class WardenESP extends Module {
   private final AutoWardenComponent f_14817 = new AutoWardenComponent();
   private final AhEvent2<AhEvent3> f_14818 = this::m_5248;
   private final AhEvent2<AimAssistEvent3> f_14819 = this::m_5249;
   private final AhEvent2<AimAssistEvent> f_14820 = this::m_5247;
   private static final String f_14821 = "Warden ESP";
   private static final String f_14822 = "Отображает сундуки в городе варденов с таймером возрождения";
   private static final double f_14823 = 255.0;
   private static final double f_14824 = 0.6;
   private static final long f_14825 = 1000L;
   private static final String f_14826 = "%02d:%02d";
   private static final float f_14827 = 28.0F;
   private static final float f_14828 = 22.0F;
   private static final float f_14829 = 0.5F;
   private static final float f_14830 = 0.5F;
   private static final float f_14831 = 6.0F;
   private static final double f_14832 = 210.0;
   private static final float f_14833 = 4.0F;
   private static final float f_14834 = 3.0F;
   private static final float f_14835 = 0.9F;
   private static final float f_14836 = 22.0F;
   private static final float f_14837 = 0.5F;
   private static final float f_14838 = 11.0F;
   private static final double f_14839 = 255.0;

   // Якщо новий скан відрізняється від збереженого прогнозу менше ніж на це - ігноруємо (проти тремтіння)
   private static final long SMOOTH_TOLERANCE_MS = 3000L;
   // Якщо скан сильно відрізняється, приймаємо його тільки коли він стабільний цей час
   private static final long CONFIRM_TIME_MS = 600L;
   // Допуск між двома "підозрілими" читаннями, щоб вважати їх одним значенням
   private static final long CONFIRM_TOLERANCE_MS = 2000L;

   // Збережені таймери: позиція сундука -> момент, коли він відкриється
   private final Map<BlockPos, SavedTimer> savedTimers = new HashMap<>();
   private Level lastLevel = null;

   private record ChestMarker(BlockPos pos, long remaining, boolean hasTimer, boolean open) {}

   private static final class SavedTimer {
      long expiresAt;
      long pendingExpiresAt = -1L;
      long pendingSince = 0L;

      SavedTimer(long expiresAt) {
         this.expiresAt = expiresAt;
      }

      long remaining(long now) {
         return expiresAt - now;
      }
   }

   public WardenESP() {
      super(f_14821, f_14822, Category.RENDER);
   }

   /** Скидає збережені таймери при зміні світу/сервера. */
   private void checkLevel() {
      Level level = f_11537.level;
      if (level != this.lastLevel) {
         this.savedTimers.clear();
         this.lastLevel = level;
      }
   }

   /** Прибирає збережені віртуальні позиції, якщо справжня скриня з тими ж X/Z вже прогрузилась. */
   private void pruneSuperseded() {
      this.savedTimers.keySet().removeIf(this.f_14817::isSupersededByRealChest);
   }

   /** Оновлює збережені таймери з того, що знайшов компонент. */
   private void syncSavedTimers() {
      checkLevel();
      if (f_11537.level == null || !AutoWardenUtils3.m_5864(f_11537.level)) {
         return;
      }

      pruneSuperseded();

      long now = System.currentTimeMillis();

      for (BlockPos pos : this.f_14817.m_7690()) {
         AutoWardenComponent.HZs4HwDaM8Wd3CUt timer = this.f_14817.m_7696(pos);
         if (timer == null) {
            continue;
         }

         long scannedRemaining = timer.m_7689();
         if (scannedRemaining <= 0L) {
            continue;
         }
         long scannedExpires = now + scannedRemaining;

         BlockPos key = pos.immutable();
         SavedTimer saved = this.savedTimers.get(key);

         if (saved == null || saved.remaining(now) <= 0L) {
            // Знайшли вперше (або старий вже вийшов) - зберігаємо
            this.savedTimers.put(key, new SavedTimer(scannedExpires));
            continue;
         }

         long diff = Math.abs(scannedExpires - saved.expiresAt);
         if (diff <= SMOOTH_TOLERANCE_MS) {
            // Збігається з прогнозом - лишаємо наш стабільний відлік
            saved.pendingExpiresAt = -1L;
            continue;
         }

         // Скан сильно відрізняється - приймаємо тільки якщо значення стабільне
         if (saved.pendingExpiresAt >= 0L && Math.abs(saved.pendingExpiresAt - scannedExpires) <= CONFIRM_TOLERANCE_MS) {
            if (now - saved.pendingSince >= CONFIRM_TIME_MS) {
               saved.expiresAt = scannedExpires;
               saved.pendingExpiresAt = -1L;
            }
         } else {
            saved.pendingExpiresAt = scannedExpires;
            saved.pendingSince = now;
         }
      }

      // Прибираємо ті, що вже відлічили
      Iterator<Map.Entry<BlockPos, SavedTimer>> it = this.savedTimers.entrySet().iterator();
      while (it.hasNext()) {
         if (it.next().getValue().remaining(now) <= 0L) {
            it.remove();
         }
      }
   }

   private void m_5247(AimAssistEvent var1) {
      if (var1.m_6083() != null && f_11537.level != null && AutoWardenUtils3.m_5864(f_11537.level)) {
         checkLevel();
         pruneSuperseded();
         AimbotComponent5.m_4814(new Matrix4f());

         long now = System.currentTimeMillis();

         // Всі відомі позиції: актуальні від компонента + збережені (без віртуальних дублів)
         Set<BlockPos> allPositions = new LinkedHashSet<>();
         for (BlockPos pos : this.f_14817.m_7690()) {
            if (!this.f_14817.isSupersededByRealChest(pos)) {
               allPositions.add(pos.immutable());
            }
         }
         for (BlockPos pos : this.savedTimers.keySet()) {
            if (!this.f_14817.isSupersededByRealChest(pos)) {
               allPositions.add(pos);
            }
         }

         List<ChestMarker> markers = new ArrayList<>();
         for (BlockPos pos : allPositions) {
            SavedTimer saved = this.savedTimers.get(pos);
            long remaining = saved == null ? 0L : saved.remaining(now);
            boolean hasTimer = saved != null && remaining > 0L;
            boolean open = this.f_14817.isOpenChest(pos);
            if (hasTimer || open) {
               markers.add(new ChestMarker(pos, hasTimer ? remaining : Long.MAX_VALUE, hasTimer, open));
            }
         }
         markers.sort(Comparator.comparingLong(ChestMarker::remaining).reversed());

         for (ChestMarker marker : markers) {
            BlockPos var3 = marker.pos();
            boolean openChest = marker.open();
            Vector2f var5 = AimAssistUtils2.m_2690(Vec3.atCenterOf(var3).add(0.0, f_14824, 0.0));
            if (var5 != null) {
               int var6 = marker.hasTimer() ? (int)(marker.remaining() / f_14825) : 0;
               String var7 = !marker.hasTimer() ? "" : String.format(Locale.US, f_14826, var6 / 60, var6 % 60);
               float var8 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var7, 11);
               float var9 = f_14827 + var8;
               float var10 = f_14828;
               float var11 = var5.x - var9 * f_14829;
               float var12 = var5.y - var10 * f_14830;
               AimbotComponent5.m_4817(var11, var12, var9, var10, f_14831, AmbienceUtils.m_2303(11, 11, 13, f_14832));
               AimbotComponent5.m_4851((openChest ? Items.TRIAL_KEY : Items.CHEST).getDefaultInstance(), var11 + f_14833, var12 + f_14834, f_14835, false);
               AimbotComponent5.m_4866(
                       ArmorDurabilityUtils.m_9588(),
                       var7,
                       var11 + f_14836,
                       AimbotComponent5.m_4839(ArmorDurabilityUtils.m_9588(), var12 + var10 * f_14837, f_14838),
                       11,
                       AmbienceUtils.m_2303(238, 247, 255, f_14839)
               );
            }
         }
      }
   }

   private void m_5248(AhEvent3 var1) {
      this.f_14817.m_7695();
      this.syncSavedTimers();
   }

   private void m_5249(AimAssistEvent3 var1) {
      if (f_11537.level != null && AutoWardenUtils3.m_5864(f_11537.level)) {
         VertexConsumer var2 = var1.m_5008().m_881(AimAssistComponent.f_3816);
         Vec3 var3 = var1.m_5010();
         int var4 = AmbienceUtils.m_2303(255, 100, 100, f_14823);
         long now = System.currentTimeMillis();

         for (BlockPos var6 : this.f_14817.m_7690()) {
            SavedTimer saved = this.savedTimers.get(var6);
            boolean hasTimer = saved != null && saved.remaining(now) > 0L;
            if (!hasTimer && !this.f_14817.isOpenChest(var6)) {
               AimAssistUtils.m_6088(
                       var1.m_5006(), var2, var3, var6.getX(), var6.getY(), var6.getZ(), var6.getX() + 1.0, var6.getY() + 1.0, var6.getZ() + 1.0, var4, false
               );
            }
         }
      }
   }

   public AutoWardenComponent m_5250() {
      return this.f_14817;
   }
}