package dev.dimasik.client.system.world;

import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.visual.AmbienceUtils;

import java.util.Collections;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public final class OceanUtils {
   private static final LinkedHashMap<String, int[]> f_25118 = new LinkedHashMap<>();
   private static final String f_25119 = "Ocean";
   private static final double f_25120 = 255.0;
   private static final double f_25121 = 255.0;
   private static final double f_25122 = 13.0;
   private static final double f_25123 = 200.0;
   private static final double f_25124 = 170.0;
   private static final double f_25125 = 13.0;
   private static final double f_25126 = 130.0;
   private static final double f_25127 = 255.0;
   private static final double f_25128 = 255.0;
   private static final double f_25129 = 255.0;
   private static final double f_25130 = 200.0;
   private static final double f_25131 = 255.0;
   private static final double f_25132 = 255.0;
   private static final double f_25133 = 255.0;
   private static final double f_25134 = 255.0;
   private static final double f_25135 = 255.0;
   private static final double f_25136 = 255.0;
   private static final double f_25137 = 255.0;
   private static final double f_25138 = 255.0;
   private static final double f_25139 = 255.0;
   private static final double f_25140 = 255.0;
   private static final double f_25141 = 255.0;
   private static final double f_25142 = 175.0;
   private static final double f_25143 = 150.0;
   private static final double f_25144 = 175.0;

   static {
      m_7476(
         f_25119,
         new int[]{
            AmbienceUtils.m_2303(128, 179, 255, f_25120),
            AmbienceUtils.m_2303(128, 179, 255, f_25121),
            AmbienceUtils.m_2303(255, 255, 255, f_25122),
            AmbienceUtils.m_2303(15, 19, 28, f_25123),
            AmbienceUtils.m_2303(0, 0, 0, f_25124),
            AmbienceUtils.m_2303(255, 255, 255, f_25125),
            AmbienceUtils.m_2303(128, 179, 255, f_25126),
            AmbienceUtils.m_2303(128, 179, 255, f_25127),
            AmbienceUtils.m_2303(5, 8, 15, f_25128),
            AmbienceUtils.m_2303(167, 207, 255, f_25129),
            AmbienceUtils.m_2303(31, 32, 40, f_25130),
            AmbienceUtils.m_2303(206, 207, 210, f_25131),
            AmbienceUtils.m_2303(133, 136, 142, f_25132),
            AmbienceUtils.m_2303(133, 136, 142, f_25133),
            AmbienceUtils.m_2303(236, 236, 237, f_25134),
            AmbienceUtils.m_2303(206, 207, 210, f_25135),
            AmbienceUtils.m_2303(114, 115, 121, f_25136),
            AmbienceUtils.m_2303(114, 115, 121, f_25137),
            AmbienceUtils.m_2303(255, 255, 255, f_25138),
            AmbienceUtils.m_2303(95, 102, 116, f_25139),
            AmbienceUtils.m_2303(255, 255, 255, f_25140),
            AmbienceUtils.m_2303(195, 195, 195, f_25141),
            AmbienceUtils.m_2303(15, 19, 28, f_25142),
            AmbienceUtils.m_2303(15, 19, 28, f_25143),
            AmbienceUtils.m_2303(15, 19, 28, f_25144)
         }
      );
      addAccentPreset("Violet", 0xFFA482F7, 0xFFCF9BFF, 0xFFE4C5FF);
      addAccentPreset("Rose", 0xFFF279B6, 0xFFFFA1C7, 0xFFFFC9DE);
      addAccentPreset("Mint", 0xFF70D999, 0xFF78E5CE, 0xFFB4F4D5);
      addAccentPreset("Aurora", 0xFF58D6C7, 0xFF8B8CFF, 0xFFBAF9ED);
      addAccentPreset("Sunset", 0xFFFF8A65, 0xFFFFC46B, 0xFFFFDFC0);
      addAccentPreset("Cherry", 0xFFE95D79, 0xFFFFA3B5, 0xFFFFCFDA);
      addAccentPreset("Lavender", 0xFFB89AF5, 0xFFE2BAFF, 0xFFF0DDFF);
      addAccentPreset("Emerald", 0xFF3ECF8E, 0xFF84E8A4, 0xFFB8F7D1);
      addAccentPreset("Sapphire", 0xFF518CF5, 0xFF75C7FF, 0xFFB4DFFF);
      addAccentPreset("Arctic", 0xFF71C9E8, 0xFFB6E9F7, 0xFFD9F7FF);
      addAccentPreset("Gold", 0xFFE4B84F, 0xFFFFDB80, 0xFFFFECB5);
      addAccentPreset("Coral", 0xFFFF766D, 0xFFFFAD8F, 0xFFFFD0BE);
      addAccentPreset("Peach", 0xFFFFA981, 0xFFFFD2AE, 0xFFFFE5CF);
      addAccentPreset("Lemon", 0xFFE5D75B, 0xFFF5ED9A, 0xFFFFF7C2);
      addAccentPreset("Lime", 0xFFA5D95C, 0xFFD5F58A, 0xFFE8FFC0);
      addAccentPreset("Forest", 0xFF54B87A, 0xFF95D68A, 0xFFC4EFC0);
      addAccentPreset("Lagoon", 0xFF40C6C9, 0xFF80E4D9, 0xFFB8F5EE);
      addAccentPreset("Deep Sea", 0xFF428BBE, 0xFF53C5CB, 0xFFA1E8E4);
      addAccentPreset("Indigo", 0xFF747DEB, 0xFFA89BFF, 0xFFD1C7FF);
      addAccentPreset("Amethyst", 0xFFAA6FE5, 0xFFD99CF2, 0xFFECC7FA);
      addAccentPreset("Orchid", 0xFFD77DDD, 0xFFF4A7DB, 0xFFFFD1ED);
      addAccentPreset("Berry", 0xFFC65C96, 0xFFEC91B4, 0xFFF7C4D7);
      addAccentPreset("Ruby", 0xFFE25A68, 0xFFFF8F87, 0xFFFFC5BD);
      addAccentPreset("Ember", 0xFFEF7D45, 0xFFFFBA6B, 0xFFFFD8AC);
      addAccentPreset("Coffee", 0xFFC49A78, 0xFFE4C3A4, 0xFFF5DDC8);
      addAccentPreset("Silver", 0xFF9EADBF, 0xFFCBD6E2, 0xFFE8EFF6);
      addAccentPreset("Monochrome", 0xFFB9BEC8, 0xFFF0F2F5, 0xFFFFFFFF);
   }

   private static void addAccentPreset(String name, int main, int second, int circle) {
      int[] colors = Arrays.copyOf(f_25118.get(f_25119), ThemeColorRole.values().length);
      colors[ThemeColorRole.MAIN.ordinal()] = main;
      colors[ThemeColorRole.MAIN_TWO.ordinal()] = second;
      colors[ThemeColorRole.SCROLL.ordinal()] = colors[ThemeColorRole.SCROLL.ordinal()] & 0xFF000000 | main & 0x00FFFFFF;
      colors[ThemeColorRole.ACTIVE_STATE.ordinal()] = main;
      colors[ThemeColorRole.CIRCLE.ordinal()] = circle;
      m_7476(name, colors);
   }

   public static Map<String, int[]> m_7475() {
      return Collections.unmodifiableMap(f_25118);
   }

   private OceanUtils() {
   }

   private static void m_7476(String var0, int[] var1) {
      f_25118.put(var0, var1);
   }
}
