package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;

public final class ChatComponent3 {
   private static final String f_6345 = "people";
   private static final String f_6346 = "chat";
   private static final String f_6347 = "copy";
   private static final String f_6348 = "back";
   private static final String f_6349 = "person";
   private static final String f_6350 = "\ue110";
   private static final String f_6351 = "\ue111";
   private static final String f_6352 = "\ue112";
   private static final String f_6353 = "\ue113";
   private static final String f_6354 = "W";
   private static final String f_6355 = "person";
   private static final float f_6356 = -0.03076172F;
   private static final float f_6357 = -0.15625F;
   private static final float f_6358 = 0.5F;
   private static final String f_6359 = "reply";
   private static final String f_6360 = "forward";
   private static final String f_6361 = "pin";
   private static final String f_6362 = "edit";
   private static final String f_6363 = "delete";
   private static final String f_6364 = "select";
   private static final String f_6365 = "check";
   private static final String f_6366 = "checks";
   private static final String f_6367 = "more";
   private static final String f_6368 = "compose";
   private static final String f_6369 = "search";
   private static final String f_6370 = "send";
   private static final String f_6371 = "down";
   private static final String f_6372 = "smile";
   private static final String f_6373 = "globe";
   private static final String f_6374 = "close";
   private static final String f_6375 = "\ue001";
   private static final float f_6376 = 0.06003662F;
   private static final String f_6377 = "\ue002";
   private static final float f_6378 = 0.11183838F;
   private static final String f_6379 = "\ue003";
   private static final float f_6380 = 0.17985685F;
   private static final String f_6381 = "\ue005";
   private static final float f_6382 = 0.13225F;
   private static final String f_6383 = "\ue006";
   private static final float f_6384 = 0.109375F;
   private static final String f_6385 = "\ue007";
   private static final float f_6386 = 0.0859375F;
   private static final String f_6387 = "\ue008";
   private static final float f_6388 = 0.17206806F;
   private static final String f_6389 = "\ue009";
   private static final float f_6390 = -0.00771308F;
   private static final String f_6391 = "\ue00b";
   private static final float f_6392 = 0.0859375F;
   private static final String f_6393 = "\ue00c";
   private static final float f_6394 = 0.15971227F;
   private static final String f_6395 = "\ue00e";
   private static final float f_6396 = 0.0850625F;
   private static final String f_6397 = "\ue00f";
   private static final float f_6398 = 0.08376926F;
   private static final String f_6399 = "\ue010";
   private static final float f_6400 = 0.15625F;
   private static final String f_6401 = "\ue013";
   private static final float f_6402 = 0.046875F;
   private static final String f_6403 = "\ue014";
   private static final float f_6404 = 0.0859375F;
   private static final String f_6405 = "\ue015";
   private static final float f_6406 = 0.1640625F;
   private static final float f_6407 = 0.5F;

   private ChatComponent3() {
   }

   public static void m_2446(String var0, float var1, float var2, float var3, int var4) {
      String var5 = switch (var0) {
         case f_6345 -> f_6350;
         case f_6346 -> f_6351;
         case f_6347 -> f_6352;
         case f_6348 -> f_6353;
         case f_6349 -> f_6354;
         default -> null;
      };
      if (var5 != null) {
         float var10 = var0.equals(f_6355) ? f_6356 : f_6357;
         AimbotComponent5.m_4857(ArmorDurabilityUtils.m_9591(), var5, var1 + var10 * var3, var2, var3, var4, 0.0F, f_6358, 1.0F);
      } else {
         ChatComponent3.q5yeHBf3KCgtwc5p var9 = switch (var0) {
            case f_6359 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6375, f_6376);
            case f_6360 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6377, f_6378);
            case f_6361 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6379, f_6380);
            case f_6362 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6381, f_6382);
            case f_6363 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6383, f_6384);
            case f_6364 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6385, f_6386);
            case f_6365 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6387, f_6388);
            case f_6366 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6389, f_6390);
            case f_6367 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6391, f_6392);
            case f_6368 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6393, f_6394);
            case f_6369 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6395, f_6396);
            case f_6370 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6397, f_6398);
            case f_6371 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6399, f_6400);
            case f_6372 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6401, f_6402);
            case f_6373 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6403, f_6404);
            case f_6374 -> new ChatComponent3.q5yeHBf3KCgtwc5p(f_6405, f_6406);
            default -> throw new IllegalArgumentException(var0 + "");
         };
         AimbotComponent5.m_4857(ArmorDurabilityUtils.m_9592(), var9.text, var1 + var9.left * var3, var2, var3, var4, 0.0F, f_6407, 1.0F);
      }
   }

   private record q5yeHBf3KCgtwc5p(String text, float left) {
   }
}
