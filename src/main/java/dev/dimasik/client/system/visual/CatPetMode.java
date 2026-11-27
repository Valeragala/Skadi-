package dev.dimasik.client.system.visual;

import dev.dimasik.client.system.core.ExecutorRegistry;
import dev.dimasik.client.system.core.ModuleEntry;

public enum CatPetMode {
   SHTREBUX("Штребух", "shtrebux"),
   HONEY("МЁД ПО ТЕЛУ", "med"),
   OAR("Весло", "weslo");

   private final String f_11650;
   private final String f_11651;

   CatPetMode(String var3, String var4) {
      this.f_11650 = var3;
      this.f_11651 = var4;
   }

   public static ModuleEntry[] m_4070() {
      CatPetMode[] var0 = values();
      ModuleEntry[] var1 = new ModuleEntry[var0.length];

      for (int var2 = 0; var2 < var0.length; var2++) {
         var1[var2] = new ModuleEntry(var0[var2].f_11650);
      }

      return var1;
   }

   public static CatPetMode m_4071(String var0) {
      for (CatPetMode var4 : values()) {
         if (var4.f_11650.equals(var0)) {
            return var4;
         }
      }

      return SHTREBUX;
   }

   public String m_4072() {
      return this.f_11650;
   }

   public void m_4073(float var1) {
      ExecutorRegistry.m_5966().m_5965(this.f_11651, var1);
   }
}
