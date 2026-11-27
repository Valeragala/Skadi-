package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.animation.FloatAnimationCallback;

import lombok.Generated;

public final class ArrowsUtils {
   public static final double f_19090 = 1.70158;
   public static final double f_19091 = 2.5949095;
   public static final double f_19092 = 2.70158;
   public static final double f_19093 = Math.PI * 2.0 / 3.0;
   public static final double f_19094 = Math.PI * 4.0 / 9.0;
   public static final FloatAnimationCallback f_19095 = var0 -> var0;
   public static final FloatAnimationCallback f_19096 = m_6380(2);
   public static final FloatAnimationCallback f_19097 = m_6395(2);
   public static final FloatAnimationCallback f_19098 = m_6392(ArrowsUtils.f_19231);
   public static final FloatAnimationCallback f_19099 = m_6380(3);
   public static final FloatAnimationCallback f_19100 = m_6395(3);
   public static final FloatAnimationCallback f_19101 = m_6392(ArrowsUtils.f_19232);
   public static final FloatAnimationCallback f_19102 = m_6380(4);
   public static final FloatAnimationCallback f_19103 = m_6395(4);
   public static final FloatAnimationCallback f_19104 = m_6392(ArrowsUtils.f_19233);
   public static final FloatAnimationCallback f_19105 = m_6380(5);
   public static final FloatAnimationCallback f_19106 = m_6395(5);
   public static final FloatAnimationCallback f_19107 = m_6392(ArrowsUtils.f_19234);
   public static final FloatAnimationCallback f_19108 = var0 -> 1.0 - Math.cos(var0 * ArrowsUtils.f_19229 / ArrowsUtils.f_19230);
   public static final FloatAnimationCallback f_19109 = var0 -> Math.sin(var0 * ArrowsUtils.f_19227 / ArrowsUtils.f_19228);
   public static final FloatAnimationCallback f_19110 = var0 -> -(Math.cos(ArrowsUtils.f_19225 * var0) - 1.0) / ArrowsUtils.f_19226;
   public static final FloatAnimationCallback f_19111 = var0 -> 1.0 - Math.sqrt(1.0 - Math.pow(var0, ArrowsUtils.f_19224));
   public static final FloatAnimationCallback f_19112 = var0 -> Math.sqrt(1.0 - Math.pow(var0 - 1.0, ArrowsUtils.f_19223));
   public static final FloatAnimationCallback f_19113 = var0 -> var0 < ArrowsUtils.f_19215
      ? (1.0 - Math.sqrt(1.0 - Math.pow(ArrowsUtils.f_19216 * var0, ArrowsUtils.f_19217))) / ArrowsUtils.f_19218
      : (Math.sqrt(1.0 - Math.pow(ArrowsUtils.f_19219 * var0 + ArrowsUtils.f_19220, ArrowsUtils.f_19221)) + 1.0)
         / ArrowsUtils.f_19222;
   public static final FloatAnimationCallback f_19114 = var0 -> var0 != 0.0 && var0 != 1.0
      ? Math.pow(ArrowsUtils.f_19209, ArrowsUtils.f_19210 * var0 - ArrowsUtils.f_19211)
         * Math.sin((var0 * ArrowsUtils.f_19212 - ArrowsUtils.f_19213) * ArrowsUtils.f_19214)
      : var0;
   public static final FloatAnimationCallback f_19115 = var0 -> var0 != 0.0 && var0 != 1.0
      ? Math.pow(ArrowsUtils.f_19204, ArrowsUtils.f_19205 * var0)
            * Math.sin((var0 * ArrowsUtils.f_19206 - ArrowsUtils.f_19207) * ArrowsUtils.f_19208)
         + 1.0
      : var0;
   public static final FloatAnimationCallback f_19116 = var0 -> {
      if (var0 != 0.0 && var0 != 1.0) {
         return var0 < ArrowsUtils.f_19189
            ? -(
                  Math.pow(ArrowsUtils.f_19190, ArrowsUtils.f_19191 * var0 - ArrowsUtils.f_19192)
                     * Math.sin((ArrowsUtils.f_19193 * var0 - ArrowsUtils.f_19194) * ArrowsUtils.f_19195)
               )
               / ArrowsUtils.f_19196
            : Math.pow(ArrowsUtils.f_19197, ArrowsUtils.f_19198 * var0 + ArrowsUtils.f_19199)
                  * Math.sin((ArrowsUtils.f_19200 * var0 - ArrowsUtils.f_19201) * ArrowsUtils.f_19202)
                  / ArrowsUtils.f_19203
               + 1.0;
      } else {
         return var0;
      }
   };
   public static final FloatAnimationCallback f_19117 = var0 -> var0 != 0.0
      ? Math.pow(ArrowsUtils.f_19186, ArrowsUtils.f_19187 * var0 - ArrowsUtils.f_19188)
      : var0;
   public static final FloatAnimationCallback f_19118 = var0 -> var0 != 1.0
      ? 1.0 - Math.pow(ArrowsUtils.f_19184, ArrowsUtils.f_19185 * var0)
      : var0;
   public static final FloatAnimationCallback f_19119 = var0 -> {
      if (var0 != 0.0 && var0 != 1.0) {
         return var0 < ArrowsUtils.f_19174
            ? Math.pow(ArrowsUtils.f_19175, ArrowsUtils.f_19176 * var0 - ArrowsUtils.f_19177) / ArrowsUtils.f_19178
            : (
                  ArrowsUtils.f_19179
                     - Math.pow(ArrowsUtils.f_19180, ArrowsUtils.f_19181 * var0 + ArrowsUtils.f_19182)
               )
               / ArrowsUtils.f_19183;
      } else {
         return var0;
      }
   };
   public static final FloatAnimationCallback f_19120 = var0 -> ArrowsUtils.f_19170 * Math.pow(var0, ArrowsUtils.f_19171)
      - ArrowsUtils.f_19172 * Math.pow(var0, ArrowsUtils.f_19173);
   public static final FloatAnimationCallback f_19121 = var0 -> 1.0
      + ArrowsUtils.f_19166 * Math.pow(var0 - 1.0, ArrowsUtils.f_19167)
      + ArrowsUtils.f_19168 * Math.pow(var0 - 1.0, ArrowsUtils.f_19169);
   public static final FloatAnimationCallback f_19122 = var0 -> var0 < ArrowsUtils.f_19151
      ? Math.pow(ArrowsUtils.f_19152 * var0, ArrowsUtils.f_19153)
         * (ArrowsUtils.f_19154 * var0 - ArrowsUtils.f_19155)
         / ArrowsUtils.f_19156
      : (
            Math.pow(ArrowsUtils.f_19157 * var0 - ArrowsUtils.f_19158, ArrowsUtils.f_19159)
                  * (ArrowsUtils.f_19160 * (var0 * ArrowsUtils.f_19161 - ArrowsUtils.f_19162) + ArrowsUtils.f_19163)
               + ArrowsUtils.f_19164
         )
         / ArrowsUtils.f_19165;
   public static final FloatAnimationCallback f_19123 = var0 -> {
      double var2 = ArrowsUtils.f_19137;
      double var4 = ArrowsUtils.f_19138;
      if (var0 < 1.0 / var4) {
         return var2 * Math.pow(var0, ArrowsUtils.f_19139);
      } else if (var0 < ArrowsUtils.f_19140 / var4) {
         return var2 * Math.pow(var0 - ArrowsUtils.f_19141 / var4, ArrowsUtils.f_19142) + ArrowsUtils.f_19143;
      } else {
         return var0 < ArrowsUtils.f_19144 / var4
            ? var2 * Math.pow(var0 - ArrowsUtils.f_19145 / var4, ArrowsUtils.f_19146) + ArrowsUtils.f_19147
            : var2 * Math.pow(var0 - ArrowsUtils.f_19148 / var4, ArrowsUtils.f_19149) + ArrowsUtils.f_19150;
      }
   };
   public static final FloatAnimationCallback f_19124 = var0 -> 1.0 - f_19123.m_4476(1.0 - var0);
   public static final FloatAnimationCallback f_19125 = var0 -> var0 < ArrowsUtils.f_19132
      ? (1.0 - f_19123.m_4476(1.0 - ArrowsUtils.f_19133 * var0)) / ArrowsUtils.f_19134
      : (1.0 + f_19123.m_4476(ArrowsUtils.f_19135 * var0 - 1.0)) / ArrowsUtils.f_19136;
   private static final String f_19126 = "This is a utility class and cannot be instantiated";
   private static final double f_19127 = 0.5;
   private static final double f_19128 = 2.0;
   private static final double f_19129 = -2.0;
   private static final double f_19130 = 2.0;
   private static final double f_19131 = 2.0;
   private static final double f_19132 = 0.5;
   private static final double f_19133 = 2.0;
   private static final double f_19134 = 2.0;
   private static final double f_19135 = 2.0;
   private static final double f_19136 = 2.0;
   private static final double f_19137 = 7.5625;
   private static final double f_19138 = 2.75;
   private static final double f_19139 = 2.0;
   private static final double f_19140 = 2.0;
   private static final double f_19141 = 1.5;
   private static final double f_19142 = 2.0;
   private static final double f_19143 = 0.75;
   private static final double f_19144 = 2.5;
   private static final double f_19145 = 2.25;
   private static final double f_19146 = 2.0;
   private static final double f_19147 = 0.9375;
   private static final double f_19148 = 2.625;
   private static final double f_19149 = 2.0;
   private static final double f_19150 = 0.984375;
   private static final double f_19151 = 0.5;
   private static final double f_19152 = 2.0;
   private static final double f_19153 = 2.0;
   private static final double f_19154 = 7.189819;
   private static final double f_19155 = 2.5949095;
   private static final double f_19156 = 2.0;
   private static final double f_19157 = 2.0;
   private static final double f_19158 = 2.0;
   private static final double f_19159 = 2.0;
   private static final double f_19160 = 3.5949095;
   private static final double f_19161 = 2.0;
   private static final double f_19162 = 2.0;
   private static final double f_19163 = 2.5949095;
   private static final double f_19164 = 2.0;
   private static final double f_19165 = 2.0;
   private static final double f_19166 = 2.70158;
   private static final double f_19167 = 3.0;
   private static final double f_19168 = 1.70158;
   private static final double f_19169 = 2.0;
   private static final double f_19170 = 2.70158;
   private static final double f_19171 = 3.0;
   private static final double f_19172 = 1.70158;
   private static final double f_19173 = 2.0;
   private static final double f_19174 = 0.5;
   private static final double f_19175 = 2.0;
   private static final double f_19176 = 20.0;
   private static final double f_19177 = 10.0;
   private static final double f_19178 = 2.0;
   private static final double f_19179 = 2.0;
   private static final double f_19180 = 2.0;
   private static final double f_19181 = -20.0;
   private static final double f_19182 = 10.0;
   private static final double f_19183 = 2.0;
   private static final double f_19184 = 2.0;
   private static final double f_19185 = -10.0;
   private static final double f_19186 = 2.0;
   private static final double f_19187 = 10.0;
   private static final double f_19188 = 10.0;
   private static final double f_19189 = 0.5;
   private static final double f_19190 = 2.0;
   private static final double f_19191 = 20.0;
   private static final double f_19192 = 10.0;
   private static final double f_19193 = 20.0;
   private static final double f_19194 = 11.125;
   private static final double f_19195 = Math.PI * 4.0 / 9.0;
   private static final double f_19196 = 2.0;
   private static final double f_19197 = 2.0;
   private static final double f_19198 = -20.0;
   private static final double f_19199 = 10.0;
   private static final double f_19200 = 20.0;
   private static final double f_19201 = 11.125;
   private static final double f_19202 = Math.PI * 4.0 / 9.0;
   private static final double f_19203 = 2.0;
   private static final double f_19204 = 2.0;
   private static final double f_19205 = -10.0;
   private static final double f_19206 = 10.0;
   private static final double f_19207 = 0.75;
   private static final double f_19208 = Math.PI * 2.0 / 3.0;
   private static final double f_19209 = -2.0;
   private static final double f_19210 = 10.0;
   private static final double f_19211 = 10.0;
   private static final double f_19212 = 10.0;
   private static final double f_19213 = 10.75;
   private static final double f_19214 = Math.PI * 2.0 / 3.0;
   private static final double f_19215 = 0.5;
   private static final double f_19216 = 2.0;
   private static final double f_19217 = 2.0;
   private static final double f_19218 = 2.0;
   private static final double f_19219 = -2.0;
   private static final double f_19220 = 2.0;
   private static final double f_19221 = 2.0;
   private static final double f_19222 = 2.0;
   private static final double f_19223 = 2.0;
   private static final double f_19224 = 2.0;
   private static final double f_19225 = Math.PI;
   private static final double f_19226 = 2.0;
   private static final double f_19227 = Math.PI;
   private static final double f_19228 = 2.0;
   private static final double f_19229 = Math.PI;
   private static final double f_19230 = 2.0;
   private static final double f_19231 = 2.0;
   private static final double f_19232 = 3.0;
   private static final double f_19233 = 4.0;
   private static final double f_19234 = 5.0;

   public static FloatAnimationCallback m_6374(double var0) {
      return var2 -> 1.0 - Math.pow(1.0 - var2, var0);
   }

   public static FloatAnimationCallback m_6380(int var0) {
      return m_6390(var0);
   }

   public static FloatAnimationCallback m_6390(double var0) {
      return var2 -> Math.pow(var2, var0);
   }

   @Generated
   private ArrowsUtils() {
      throw new UnsupportedOperationException(f_19126);
   }

   public static FloatAnimationCallback m_6392(double var0) {
      return var2 -> var2 < f_19127 ? Math.pow(f_19128, var0 - 1.0) * Math.pow(var2, var0) : 1.0 - Math.pow(f_19129 * var2 + f_19130, var0) / f_19131;
   }

   public static FloatAnimationCallback m_6395(int var0) {
      return m_6374(var0);
   }
}
