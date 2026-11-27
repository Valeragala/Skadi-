package dev.dimasik.client.system.core;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils;
import dev.dimasik.client.system.ui.ClickGuiUtils;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.visual.ColorComponent2;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Vector4i;

public class VectorComponent {
   private static final float f_2572 = 420.0F;
   private static final float f_2573 = 360.0F;
   private static final float f_2574 = 122.0F;
   private static final float f_2575 = 56.0F;
   private static final float f_2576 = 10.0F;
   private static final float f_2577 = 10.0F;
   private static final int f_2578 = 3;
   private final ThemeEditor f_2579;
   private final BoundedAnimation f_2580;
   private final Map<String, BoundedAnimation> f_2581;
   private float f_2582;
   private static final float f_2583 = 10.0F;
   private static final float f_2584 = 210.0F;
   private static final float f_2585 = 180.0F;
   private static final float f_2586 = 15.0F;
   private static final float f_2587 = 20.0F;
   private static final double f_2588 = 255.0;
   private static final float f_2589 = 420.0F;
   private static final float f_2590 = 360.0F;
   private static final float f_2591 = 12.0F;
   private static final float f_2592 = 420.0F;
   private static final float f_2593 = 360.0F;
   private static final float f_2594 = 12.0F;
   private static final String f_2595 = "Готовые темы";
   private static final float f_2596 = 14.0F;
   private static final float f_2597 = 14.0F;
   private static final double f_2598 = 255.0;
   private static final String f_2599 = "Выбери стиль и примени";
   private static final float f_2600 = 14.0F;
   private static final float f_2601 = 34.0F;
   private static final float f_2602 = 420.0F;
   private static final float f_2603 = 34.0F;
   private static final float f_2604 = 10.0F;
   private static final float f_2605 = 24.0F;
   private static final float f_2606 = 10.0F;
   private static final String f_2607 = "s";
   private static final float f_2608 = 12.0F;
   private static final float f_2609 = 10.0F;
   private static final float f_2610 = 24.0F;
   private static final float f_2611 = 24.0F;
   private static final float f_2612 = 8.0F;
   private static final String f_2613 = "s";
   private static final float f_2614 = 14.0F;
   private static final float f_2615 = 58.0F;
   private static final float f_2616 = 288.0F;
   private static final float f_2617 = 396.0F;
   private static final float f_2618 = 12.0F;
   private static final float f_2619 = 20.0F;
   private static final float f_2620 = 132.0F;
   private static final float f_2621 = 66.0F;
   private static final double f_2622 = 122.0;
   private static final double f_2623 = 56.0;
   private static final float f_2624 = 10.0F;
   private static final float f_2625 = 16.0F;
   private static final float f_2626 = 122.0F;
   private static final float f_2627 = 56.0F;
   private static final float f_2628 = 10.0F;
   private static final float f_2629 = 0.01F;
   private static final float f_2630 = 0.08F;
   private static final float f_2631 = 0.65F;
   private static final float f_2632 = 0.25F;
   private static final float f_2633 = 122.0F;
   private static final float f_2634 = 56.0F;
   private static final float f_2635 = 10.0F;
   private static final float f_2636 = 10.0F;
   private static final float f_2637 = 34.0F;
   private static final double f_2638 = 255.0;
   private static final float f_2639 = 66.0F;
   private static final float f_2640 = 10.0F;
   private static final float f_2641 = 10.0F;
   private static final float f_2642 = 36.0F;
   private static final float f_2643 = 16.0F;
   private static final float f_2644 = 4.0F;
   private static final float f_2645 = 0.22F;
   private static final float f_2646 = 0.66F;
   private static final float f_2647 = 0.44F;
   private static final float f_2648 = 16.0F;
   private static final float f_2649 = 16.0F;
   private static final float f_2650 = 4.0F;
   private static final float f_2651 = 12.0F;
   private static final float f_2652 = 6.0F;
   private static final float f_2653 = 16.0F;
   private static final float f_2654 = 16.0F;
   private static final float f_2655 = 4.0F;
   private static final float f_2656 = 20.0F;
   private static final float f_2657 = 66.0F;
   private static final float f_2658 = 12.0F;
   private static final float f_2659 = 12.0F;
   private static final float f_2660 = 210.0F;
   private static final float f_2661 = 180.0F;
   private static final float f_2662 = 420.0F;
   private static final float f_2663 = 34.0F;
   private static final float f_2664 = 10.0F;
   private static final double f_2665 = 24.0;
   private static final double f_2666 = 24.0;
   private static final float f_2667 = 14.0F;
   private static final float f_2668 = 58.0F;
   private static final float f_2669 = 288.0F;
   private static final double f_2670 = 396.0;
   private static final double f_2671 = 420.0;
   private static final double f_2672 = 360.0;
   private static final float f_2673 = 20.0F;
   private static final float f_2674 = 66.0F;
   private static final float f_2675 = 12.0F;
   private static final float f_2676 = 20.0F;
   private static final float f_2677 = 132.0F;
   private static final float f_2678 = 66.0F;
   private static final double f_2679 = 122.0;
   private static final double f_2680 = 56.0;
   private static final float f_2681 = 210.0F;
   private static final float f_2682 = 180.0F;
   private static final double f_2683 = 420.0;
   private static final double f_2684 = 360.0;
   private static final float f_2685 = 288.0F;
   private static final float f_2686 = 42.0F;
   private static final float f_2687 = 14.0F;

   private BoundedAnimation m_1516(String var1) {
      return this.f_2581.computeIfAbsent(var1, var0 -> new BoundedAnimation(0.0F, f_2687, ArrowsUtils.f_19100));
   }

   public void m_1517(GuiGraphicsExtractor var1, float var2, float var3, float var4) {
      float var5 = this.f_2579.m_3861().getGuiX();
      float var6 = this.f_2579.m_3861().getGuiY();
      float var7 = var5 + this.f_2579.m_3861().getGuiWidth() / 2.0F - f_2584;
      float var8 = var6 + this.f_2579.m_3861().getGuiHeight() / 2.0F - f_2585;
      AimbotComponent5.m_4858(
         this.f_2579.m_3861().getGuiX(),
         this.f_2579.m_3861().getGuiY(),
         this.f_2579.m_3861().getGuiWidth(),
         this.f_2579.m_3861().getGuiHeight(),
         f_2586,
         f_2587,
         AmbienceUtils.m_2303(255, 255, 255, f_2588)
      );
      AimbotComponent5.m_4817(
         var7, var8, f_2589, f_2590, f_2591, AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.BACKGROUND), 1.0F)
      );
      AimbotComponent5.m_4854(var7, var8, f_2592, f_2593, 1.0F, f_2594, ThemeEditor.m_3820(ThemeColorRole.OUTLINE));
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(f_2595),
         var7 + f_2596,
         var8 + f_2597,
         16,
         AmbienceUtils.m_2303(255, 255, 255, f_2598)
      );
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(f_2599),
         var7 + f_2600,
         var8 + f_2601,
         12,
         ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_TEXT)
      );
      float var9 = var7 + f_2602 - f_2603;
      float var10 = var8 + f_2604;
      ScreenComponent5 var11 = ArmorDurabilityUtils.m_9591();
      float var12 = var9 + (f_2605 - var11.m_7383().m_2150(115, f_2606)) / 2.0F;
      float var13 = AimbotComponent5.m_4863(var11, f_2607, var10 + f_2608, f_2609);
      AimbotComponent5.m_4854(var9, var10, f_2610, f_2611, 1.0F, f_2612, ThemeEditor.m_3820(ThemeColorRole.OUTLINE));
      AimbotComponent5.m_4866(var11, f_2613, var12, var13, 10, ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_TEXT));
      float var14 = var7 + f_2614;
      float var15 = var8 + f_2615;
      float var16 = f_2616;
      float var17 = this.m_1524();
      float var18 = Math.max(0.0F, var17 - var16);
      this.f_2582 = Math.clamp(this.f_2582, -var18, 0.0F);
      this.f_2580.m_9283(this.f_2582);
      float var19 = this.f_2580.m_9288();
      AimbotComponent5.m_4822(var14 - 2.0F, var15, f_2617, var16);
      float var20 = var19;
      var20 = this.m_1526(ColorComponent2.ozcXGydC9qtCmQiR.SOLID, var14, var15 + var20, var2, var3);
      var20 = this.m_1526(ColorComponent2.ozcXGydC9qtCmQiR.DUAL, var14, var20 + f_2618, var2, var3);
      AimbotComponent5.m_4830();
   }

   public void m_1518() {
      this.f_2582 = 0.0F;
      this.f_2580.m_9281(0.0F);

      for (BoundedAnimation var2 : this.f_2581.values()) {
         var2.m_9281(0.0F);
      }
   }

   private void m_1519(ColorComponent2.Class_6ABf3zzemVxhvnyS var1, float var2, float var3) {
      float var4 = var2 + f_2640;
      float var5 = var3 + f_2641;
      if (var1.m_7449()) {
         AimbotComponent5.m_4843(
            var4,
            var5,
            f_2642,
            f_2643,
            f_2644,
            new Vector4i(
               ColorComponent2.m_7459(0.0F, 255),
               ColorComponent2.m_7459(f_2645, 255),
               ColorComponent2.m_7459(f_2646, 255),
               ColorComponent2.m_7459(f_2647, 255)
            )
         );
      } else {
         AimbotComponent5.m_4817(var4, var5, f_2648, f_2649, f_2650, var1.m_7448());
         if (var1.m_7446() == ColorComponent2.ozcXGydC9qtCmQiR.DUAL) {
            AimbotComponent5.m_4817(var4 + f_2651, var5 + f_2652, f_2653, f_2654, f_2655, var1.m_7447());
         }
      }
   }

   private boolean m_1521(ColorComponent2.ozcXGydC9qtCmQiR var1, float var2, float var3, float var4, float var5) {
      List var6 = ColorComponent2.m_7452(var1);
      float var7 = var3 + f_2676;
      int var8 = 0;

      for (ColorComponent2.Class_6ABf3zzemVxhvnyS var10 : (Iterable<ColorComponent2.Class_6ABf3zzemVxhvnyS>) (Iterable) var6) {
         int var11 = var8 % 3;
         int var12 = var8 / 3;
         float var13 = var2 + var11 * f_2677;
         float var14 = var7 + var12 * f_2678;
         if (AimAssistUtils2.m_2697(var4, var5, var13, var14, f_2679, f_2680)) {
            this.f_2579.m_3857(var10, var4, var5);
            this.f_2579.m_3860(false);
            return true;
         }

         var8++;
      }

      return false;
   }

   private String m_1522() {
      UnknownComponent var1 = this.f_2579.m_3846().m_1243();
      return var1 == null ? "" : var1.m_4983();
   }

   public VectorComponent(ThemeEditor var1) {
      this.f_2580 = new BoundedAnimation(0.0F, f_2583);
      this.f_2581 = new HashMap<>();
      this.f_2579 = var1;
   }

   public boolean m_1523(float var1, float var2, int var3) {
      float var4 = this.f_2579.m_3861().getGuiX();
      float var5 = this.f_2579.m_3861().getGuiY();
      float var6 = var4 + this.f_2579.m_3861().getGuiWidth() / 2.0F - f_2660;
      float var7 = var5 + this.f_2579.m_3861().getGuiHeight() / 2.0F - f_2661;
      if (AimAssistUtils2.m_2697(var1, var2, var6 + f_2662 - f_2663, var7 + f_2664, f_2665, f_2666)) {
         this.f_2579.m_3860(false);
         return true;
      }

      float var8 = var6 + f_2667;
      float var9 = var7 + f_2668;
      float var10 = f_2669;
      float var11 = this.f_2580.m_9288();
      if (!AimAssistUtils2.m_2697(var1, var2, var8 - 2.0F, var9, f_2670, var10)) {
         if (!AimAssistUtils2.m_2697(var1, var2, var6, var7, f_2671, f_2672)) {
            this.f_2579.m_3860(false);
         }

         return true;
      } else {
         float var12 = var9 + var11;
         if (this.m_1521(ColorComponent2.ozcXGydC9qtCmQiR.SOLID, var8, var12, var1, var2)) {
            return true;
         }

         List var13 = ColorComponent2.m_7452(ColorComponent2.ozcXGydC9qtCmQiR.SOLID);
         int var14 = (var13.size() + 3 - 1) / 3;
         var12 += f_2673 + var14 * f_2674 + f_2675;
         this.m_1521(ColorComponent2.ozcXGydC9qtCmQiR.DUAL, var8, var12, var1, var2);
         return true;
      }
   }

   private float m_1524() {
      float var1 = 0.0F;

      for (ColorComponent2.ozcXGydC9qtCmQiR var5 : ColorComponent2.ozcXGydC9qtCmQiR.values()) {
         List var6 = ColorComponent2.m_7452(var5);
         int var7 = (var6.size() + 3 - 1) / 3;
         var1 += f_2656 + var7 * f_2657 + f_2658;
      }

      return Math.max(0.0F, var1 - f_2659);
   }

   public boolean m_1525(float var1, float var2, double var3) {
      float var5 = this.f_2579.m_3861().getGuiX();
      float var6 = this.f_2579.m_3861().getGuiY();
      float var7 = var5 + this.f_2579.m_3861().getGuiWidth() / 2.0F - f_2681;
      float var8 = var6 + this.f_2579.m_3861().getGuiHeight() / 2.0F - f_2682;
      if (!AimAssistUtils2.m_2697(var1, var2, var7, var8, f_2683, f_2684)) {
         return true;
      } else {
         float var9 = f_2685;
         float var10 = Math.max(0.0F, this.m_1524() - var9);
         if (var10 <= 0.0F) {
            this.f_2582 = 0.0F;
            return true;
         } else {
            this.f_2582 = this.f_2582 + (float)var3 * f_2686;
            this.f_2582 = Math.clamp(this.f_2582, -var10, 0.0F);
            return true;
         }
      }
   }

   private float m_1526(ColorComponent2.ozcXGydC9qtCmQiR var1, float var2, float var3, float var4, float var5) {
      List var6 = ColorComponent2.m_7452(var1);
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(var1.m_7450()),
         var2,
         var3,
         13,
         ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT)
      );
      float var7 = var3 + f_2619;
      int var8 = 0;
      String var9 = this.m_1522();

      for (ColorComponent2.Class_6ABf3zzemVxhvnyS var11 : (Iterable<ColorComponent2.Class_6ABf3zzemVxhvnyS>) (Iterable) var6) {
         int var12 = var8 % 3;
         int var13 = var8 / 3;
         float var14 = var2 + var12 * f_2620;
         float var15 = var7 + var13 * f_2621;
         boolean var16 = AimAssistUtils2.m_2697(var4, var5, var14, var15, f_2622, f_2623);
         boolean var17 = var9.equalsIgnoreCase(var11.m_7445());
         BoundedAnimation var18 = this.m_1516(var11.m_7445());
         var18.m_9283(var16 ? 1.0F : 0.0F);
         float var19 = var18.m_9288();
         int var20 = (int)(f_2624 + f_2625 * var19 + (var17 ? 10 : 0));
         AimbotComponent5.m_4817(var14, var15, f_2626, f_2627, f_2628, AmbienceUtils.m_2303(255, 255, 255, var20));
         if (var17 || var19 > f_2629) {
            int var21 = var11.m_7449() ? ColorComponent2.m_7459(f_2630, 255) : var11.m_7448();
            float var22 = var17 ? f_2631 : f_2632 * var19;
            AimbotComponent5.m_4854(var14, var15, f_2633, f_2634, 1.0F, f_2635, AmbienceUtils.m_2306(var21, var22));
         }

         this.m_1519(var11, var14, var15);
         AimbotComponent5.m_4866(
            ArmorDurabilityUtils.m_9588(),
            ClickGuiUtils.m_801(var11.m_7445()),
            var14 + f_2636,
            var15 + f_2637,
            11,
            !var16 && !var17 ? ThemeEditor.m_3820(ThemeColorRole.TEXT) : AmbienceUtils.m_2303(255, 255, 255, f_2638)
         );
         var8++;
      }

      int var23 = (var6.size() + 3 - 1) / 3;
      return var7 + var23 * f_2639;
   }
}
