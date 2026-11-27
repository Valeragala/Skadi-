package dev.dimasik.client.system.ui;


import lombok.Generated;

public final class UiRenderUtils {
   private static boolean f_8082 = false;
   private static final String f_8083 = "This is a utility class and cannot be instantiated";

   @Generated
   public static void m_2882(boolean var0) {
      f_8082 = var0;
   }

   @Generated
   private UiRenderUtils() {
      throw new UnsupportedOperationException(f_8083);
   }

   @Generated
   public static boolean m_2883() {
      return f_8082;
   }
}
