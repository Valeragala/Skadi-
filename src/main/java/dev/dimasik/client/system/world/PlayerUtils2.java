package dev.dimasik.client.system.world;

import dev.dimasik.client.system.visual.AmbienceUtils;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public class PlayerUtils2 {
   private static final Map<Integer, String> f_9422 = new HashMap<>();
   private static final Map<Integer, int[]> f_9423 = new HashMap<>();
   private static final boolean[] f_9424 = new boolean[PlayerUtils2.f_9429];
   private static final LinkedHashMap<Character, String> f_9425 = new LinkedHashMap<>();
   private static final int[] f_9426 = new int[]{
      PlayerUtils2.f_9430,
      PlayerUtils2.f_9431,
      PlayerUtils2.f_9432,
      PlayerUtils2.f_9433,
      PlayerUtils2.f_9434,
      PlayerUtils2.f_9435,
      PlayerUtils2.f_9436,
      PlayerUtils2.f_9437,
      PlayerUtils2.f_9438,
      PlayerUtils2.f_9439,
      PlayerUtils2.f_9440,
      PlayerUtils2.f_9441,
      PlayerUtils2.f_9442,
      PlayerUtils2.f_9443,
      PlayerUtils2.f_9444,
      PlayerUtils2.f_9445,
      PlayerUtils2.f_9446,
      PlayerUtils2.f_9447,
      PlayerUtils2.f_9448,
      PlayerUtils2.f_9449,
      PlayerUtils2.f_9450,
      PlayerUtils2.f_9451,
      PlayerUtils2.f_9452,
      PlayerUtils2.f_9453,
      PlayerUtils2.f_9454,
      PlayerUtils2.f_9455,
      PlayerUtils2.f_9456,
      PlayerUtils2.f_9457
   };
   private static final int f_9427 = 42240;
   private static final String f_9428 = "rank";
   private static final int f_9429 = 65536;
   private static final int f_9430 = 42240;
   private static final int f_9431 = 42244;
   private static final int f_9432 = 42248;
   private static final int f_9433 = 42258;
   private static final int f_9434 = 42262;
   private static final int f_9435 = 42272;
   private static final int f_9436 = 42276;
   private static final int f_9437 = 42280;
   private static final int f_9438 = 42336;
   private static final int f_9439 = 42290;
   private static final int f_9440 = 42294;
   private static final int f_9441 = 42308;
   private static final int f_9442 = 42326;
   private static final int f_9443 = 42312;
   private static final int f_9444 = 42304;
   private static final int f_9445 = 42322;
   private static final int f_9446 = 42249;
   private static final int f_9447 = 42259;
   private static final int f_9448 = 42263;
   private static final int f_9449 = 42273;
   private static final int f_9450 = 42277;
   private static final int f_9451 = 42281;
   private static final int f_9452 = 42291;
   private static final int f_9453 = 42295;
   private static final int f_9454 = 42241;
   private static final int f_9455 = 42245;
   private static final int f_9456 = 42313;
   private static final int f_9457 = 42313;
   private static final int f_9458 = 42240;
   private static final String f_9459 = "PLAYER";
   private static final int f_9460 = 42244;
   private static final String f_9461 = "HERO";
   private static final int f_9462 = 42248;
   private static final String f_9463 = "TITAN";
   private static final int f_9464 = 42258;
   private static final String f_9465 = "AVENGER";
   private static final int f_9466 = 42262;
   private static final String f_9467 = "OVERLORD";
   private static final int f_9468 = 42272;
   private static final String f_9469 = "MAGISTER";
   private static final int f_9470 = 42276;
   private static final String f_9471 = "IMPERATOR";
   private static final int f_9472 = 42280;
   private static final String f_9473 = "DRAGON";
   private static final int f_9474 = 42336;
   private static final String f_9475 = "D.HELPER";
   private static final int f_9476 = 42290;
   private static final String f_9477 = "BULL";
   private static final int f_9478 = 42294;
   private static final String f_9479 = "TIGER";
   private static final int f_9480 = 42308;
   private static final String f_9481 = "DRACULA";
   private static final int f_9482 = 42326;
   private static final String f_9483 = "BUNNY";
   private static final int f_9484 = 42312;
   private static final String f_9485 = "COBRA";
   private static final int f_9486 = 42304;
   private static final String f_9487 = "HYDRA";
   private static final int f_9488 = 42322;
   private static final String f_9489 = "RABBIT";
   private static final int f_9490 = 42249;
   private static final String f_9491 = "HELPER";
   private static final int f_9492 = 42259;
   private static final String f_9493 = "ML.MODER";
   private static final int f_9494 = 42263;
   private static final String f_9495 = "MODER";
   private static final int f_9496 = 42273;
   private static final String f_9497 = "MODER+";
   private static final int f_9498 = 42277;
   private static final String f_9499 = "ST.MODER";
   private static final int f_9500 = 42281;
   private static final String f_9501 = "GL.MODER";
   private static final int f_9502 = 42291;
   private static final String f_9503 = "ML.ADMIN";
   private static final int f_9504 = 42295;
   private static final String f_9505 = "ADMIN";
   private static final int f_9506 = 42241;
   private static final String f_9507 = "MEDIA";
   private static final int f_9508 = 42245;
   private static final String f_9509 = "YT";
   private static final int f_9510 = 42305;
   private static final String f_9511 = "GOD";
   private static final int f_9512 = 42313;
   private static final String f_9513 = "PEGAS";
   private static final int f_9514 = 42309;
   private static final String f_9515 = "VAMPIRE";
   private static final String f_9516 = "~";
   private static final String f_9517 = "&";
   private static final String f_9518 = "A";
   private static final String f_9519 = "B";
   private static final String f_9520 = "C";
   private static final String f_9521 = "D";
   private static final String f_9522 = "E";
   private static final int f_9523 = 42800;
   private static final String f_9524 = "F";
   private static final String f_9525 = "G";
   private static final String f_9526 = "H";
   private static final String f_9527 = "I";
   private static final String f_9528 = "J";
   private static final String f_9529 = "K";
   private static final String f_9530 = "L";
   private static final String f_9531 = "M";
   private static final String f_9532 = "N";
   private static final String f_9533 = "O";
   private static final String f_9534 = "P";
   private static final String f_9535 = "Q";
   private static final String f_9536 = "R";
   private static final String f_9537 = "T";
   private static final String f_9538 = "U";
   private static final int f_9539 = 42801;
   private static final String f_9540 = "S";
   private static final String f_9541 = "V";
   private static final String f_9542 = "W";
   private static final String f_9543 = "X";
   private static final String f_9544 = "Y";
   private static final String f_9545 = "Z";
   private static final int f_9546 = 42240;
   private static final int f_9547 = 42244;
   private static final int f_9548 = 42248;
   private static final int f_9549 = 42258;
   private static final int f_9550 = 42262;
   private static final int f_9551 = 42272;
   private static final int f_9552 = 42276;
   private static final int f_9553 = 42280;
   private static final int f_9554 = 42336;
   private static final int f_9555 = 42290;
   private static final int f_9556 = 42294;
   private static final int f_9557 = 42308;
   private static final int f_9558 = 42326;
   private static final int f_9559 = 42312;
   private static final int f_9560 = 42304;
   private static final int f_9561 = 42322;
   private static final int f_9562 = 42249;
   private static final int f_9563 = 42259;
   private static final int f_9564 = 42263;
   private static final int f_9565 = 42273;
   private static final int f_9566 = 42277;
   private static final int f_9567 = 42281;
   private static final int f_9568 = 42291;
   private static final int f_9569 = 42295;
   private static final int f_9570 = 42241;
   private static final int f_9571 = 42245;
   private static final int f_9572 = 42305;
   private static final int f_9573 = 42309;
   private static final int f_9574 = 42313;
   private static final int f_9575 = 42240;
   private static final String f_9576 = "PLAYER";
   private static final int f_9577 = 42244;
   private static final String f_9578 = "HERO";
   private static final int f_9579 = 42248;
   private static final String f_9580 = "TITAN";
   private static final int f_9581 = 42258;
   private static final String f_9582 = "AVENGER";
   private static final int f_9583 = 42262;
   private static final String f_9584 = "OVERLORD";
   private static final int f_9585 = 42272;
   private static final String f_9586 = "MAGISTER";
   private static final int f_9587 = 42276;
   private static final String f_9588 = "IMPERATOR";
   private static final int f_9589 = 42280;
   private static final String f_9590 = "DRAGON";
   private static final int f_9591 = 42336;
   private static final String f_9592 = "D.HELPER";
   private static final int f_9593 = 42290;
   private static final String f_9594 = "BULL";
   private static final int f_9595 = 42294;
   private static final String f_9596 = "TIGER";
   private static final int f_9597 = 42308;
   private static final String f_9598 = "DRACULA";
   private static final int f_9599 = 42326;
   private static final String f_9600 = "BUNNY";
   private static final int f_9601 = 42312;
   private static final String f_9602 = "COBRA";
   private static final int f_9603 = 42304;
   private static final String f_9604 = "HYDRA";
   private static final int f_9605 = 42322;
   private static final String f_9606 = "RABBIT";
   private static final int f_9607 = 42249;
   private static final String f_9608 = "HELPER";
   private static final int f_9609 = 42259;
   private static final String f_9610 = "ML.MODER";
   private static final int f_9611 = 42263;
   private static final String f_9612 = "MODER";
   private static final int f_9613 = 42273;
   private static final String f_9614 = "MODER+";
   private static final int f_9615 = 42277;
   private static final String f_9616 = "ST.MODER";
   private static final int f_9617 = 42281;
   private static final String f_9618 = "GL.MODER";
   private static final int f_9619 = 42291;
   private static final String f_9620 = "ML.ADMIN";
   private static final int f_9621 = 42295;
   private static final String f_9622 = "ADMIN";
   private static final int f_9623 = 42241;
   private static final String f_9624 = "MEDIA";
   private static final int f_9625 = 42245;
   private static final String f_9626 = "YT";
   private static final int f_9627 = 42305;
   private static final String f_9628 = "GOD";
   private static final int f_9629 = 42313;
   private static final String f_9630 = "PEGAS";
   private static final int f_9631 = 42309;
   private static final String f_9632 = "VAMPIRE";

   public static String m_3253(int var0) {
      // Asked for every character; plain Latin and Cyrillic are never replaced.
      return var0 < 491 || var0 >= 1024 && var0 < 1424 ? null : f_9422.get(var0);
   }

   public static boolean m_3254(char var0) {
      return f_9425.containsKey(var0);
   }

   public static String[] m_3255() {
      return f_9425.values().toArray(new String[0]);
   }

   public static boolean m_3256(int var0) {
      int var1 = var0 - f_9427;
      if (var1 >= 0 && var1 <= 99) {
         int var2 = var1 >>> 4;
         int var3 = var1 & 15;
         return var2 < 6 ? var3 <= 9 : var2 == 6 && var3 <= 3;
      } else {
         return false;
      }
   }

   public static String m_3257(int var0) {
      return f_9425.getOrDefault((char)var0, f_9428);
   }

   public static int m_3258(int var0, int var1, int var2, float var3, int var4) {
      if (var0 >= 0 && var0 < f_9424.length && f_9424[var0]) {
         int[] var5 = f_9423.get(var0);
         if (var5 == null) {
            return AmbienceUtils.m_2306(var4, var3);
         }

         int var6 = var5[0];
         int var7 = var5[1];
         float var8 = var2 <= 1 ? 0.0F : (float)var1 / (var2 - 1);
         int var9 = AmbienceUtils.m_2302(var6, var7, var8);
         return AmbienceUtils.m_2306(var9, var3);
      } else {
         return AmbienceUtils.m_2306(var4, var3);
      }
   }

   private static void m_3259(char var0, int var1, int var2) {
      f_9423.put(Integer.valueOf(var0), new int[]{var1, var2});
   }

   static {
      for (int var3 : f_9426) {
         if (var3 >= 0 && var3 < f_9424.length) {
            f_9424[var3] = true;
         }
      }

      f_9422.put(f_9458, f_9459);
      f_9422.put(f_9460, f_9461);
      f_9422.put(f_9462, f_9463);
      f_9422.put(f_9464, f_9465);
      f_9422.put(f_9466, f_9467);
      f_9422.put(f_9468, f_9469);
      f_9422.put(f_9470, f_9471);
      f_9422.put(f_9472, f_9473);
      f_9422.put(f_9474, f_9475);
      f_9422.put(f_9476, f_9477);
      f_9422.put(f_9478, f_9479);
      f_9422.put(f_9480, f_9481);
      f_9422.put(f_9482, f_9483);
      f_9422.put(f_9484, f_9485);
      f_9422.put(f_9486, f_9487);
      f_9422.put(f_9488, f_9489);
      f_9422.put(f_9490, f_9491);
      f_9422.put(f_9492, f_9493);
      f_9422.put(f_9494, f_9495);
      f_9422.put(f_9496, f_9497);
      f_9422.put(f_9498, f_9499);
      f_9422.put(f_9500, f_9501);
      f_9422.put(f_9502, f_9503);
      f_9422.put(f_9504, f_9505);
      f_9422.put(f_9506, f_9507);
      f_9422.put(f_9508, f_9509);
      f_9422.put(f_9510, f_9511);
      f_9422.put(f_9512, f_9513);
      f_9422.put(f_9514, f_9515);
      f_9422.put(9679, f_9516);
      f_9422.put(9733, f_9517);
      f_9422.put(7424, f_9518);
      f_9422.put(665, f_9519);
      f_9422.put(7428, f_9520);
      f_9422.put(7429, f_9521);
      f_9422.put(7431, f_9522);
      f_9422.put(f_9523, f_9524);
      f_9422.put(610, f_9525);
      f_9422.put(668, f_9526);
      f_9422.put(618, f_9527);
      f_9422.put(7434, f_9528);
      f_9422.put(7435, f_9529);
      f_9422.put(671, f_9530);
      f_9422.put(7437, f_9531);
      f_9422.put(628, f_9532);
      f_9422.put(7439, f_9533);
      f_9422.put(7448, f_9534);
      f_9422.put(491, f_9535);
      f_9422.put(640, f_9536);
      f_9422.put(7451, f_9537);
      f_9422.put(7452, f_9538);
      f_9422.put(f_9539, f_9540);
      f_9422.put(7456, f_9541);
      f_9422.put(7457, f_9542);
      f_9422.put(7521, f_9543);
      f_9422.put(655, f_9544);
      f_9422.put(7458, f_9545);
      m_3259((char)f_9546, AmbienceUtils.m_2310(160, 160, 160), AmbienceUtils.m_2310(90, 90, 90));
      m_3259((char)f_9547, AmbienceUtils.m_2310(130, 145, 255), AmbienceUtils.m_2310(70, 85, 200));
      m_3259((char)f_9548, AmbienceUtils.m_2310(250, 235, 90), AmbienceUtils.m_2310(170, 145, 20));
      m_3259((char)f_9549, AmbienceUtils.m_2310(140, 220, 90), AmbienceUtils.m_2310(60, 140, 40));
      m_3259((char)f_9550, AmbienceUtils.m_2310(120, 255, 255), AmbienceUtils.m_2310(30, 170, 200));
      m_3259((char)f_9551, AmbienceUtils.m_2310(230, 160, 90), AmbienceUtils.m_2310(150, 90, 30));
      m_3259((char)f_9552, AmbienceUtils.m_2310(230, 90, 90), AmbienceUtils.m_2310(140, 30, 30));
      m_3259((char)f_9553, AmbienceUtils.m_2310(255, 90, 245), AmbienceUtils.m_2310(170, 30, 160));
      m_3259((char)f_9554, AmbienceUtils.m_2310(250, 235, 90), AmbienceUtils.m_2310(170, 145, 20));
      m_3259((char)f_9555, AmbienceUtils.m_2310(160, 110, 230), AmbienceUtils.m_2310(80, 40, 150));
      m_3259((char)f_9556, AmbienceUtils.m_2310(230, 160, 90), AmbienceUtils.m_2310(150, 90, 30));
      m_3259((char)f_9557, AmbienceUtils.m_2310(230, 90, 90), AmbienceUtils.m_2310(140, 30, 30));
      m_3259((char)f_9558, AmbienceUtils.m_2310(110, 110, 110), AmbienceUtils.m_2310(40, 40, 40));
      m_3259((char)f_9559, AmbienceUtils.m_2310(160, 240, 110), AmbienceUtils.m_2310(80, 160, 50));
      m_3259((char)f_9560, AmbienceUtils.m_2310(150, 190, 40), AmbienceUtils.m_2310(60, 90, 5));
      m_3259((char)f_9561, AmbienceUtils.m_2310(160, 160, 160), AmbienceUtils.m_2310(90, 90, 90));
      m_3259((char)f_9562, AmbienceUtils.m_2310(250, 235, 90), AmbienceUtils.m_2310(170, 145, 20));
      m_3259((char)f_9563, AmbienceUtils.m_2310(130, 145, 255), AmbienceUtils.m_2310(70, 85, 200));
      m_3259((char)f_9564, AmbienceUtils.m_2310(130, 145, 255), AmbienceUtils.m_2310(70, 85, 200));
      m_3259((char)f_9565, AmbienceUtils.m_2310(160, 110, 230), AmbienceUtils.m_2310(80, 40, 150));
      m_3259((char)f_9566, AmbienceUtils.m_2310(130, 145, 255), AmbienceUtils.m_2310(70, 85, 200));
      m_3259((char)f_9567, AmbienceUtils.m_2310(160, 110, 230), AmbienceUtils.m_2310(80, 40, 150));
      m_3259((char)f_9568, AmbienceUtils.m_2310(100, 190, 240), AmbienceUtils.m_2310(30, 100, 160));
      m_3259((char)f_9569, AmbienceUtils.m_2310(230, 90, 90), AmbienceUtils.m_2310(140, 30, 30));
      m_3259((char)f_9570, AmbienceUtils.m_2310(160, 110, 230), AmbienceUtils.m_2310(80, 40, 150));
      m_3259((char)f_9571, AmbienceUtils.m_2310(255, 255, 255), AmbienceUtils.m_2310(180, 180, 180));
      m_3259((char)f_9572, AmbienceUtils.m_2310(250, 235, 90), AmbienceUtils.m_2310(170, 145, 20));
      m_3259((char)f_9573, AmbienceUtils.m_2310(200, 30, 30), AmbienceUtils.m_2310(90, 0, 0));
      m_3259((char)f_9574, AmbienceUtils.m_2310(255, 230, 90), AmbienceUtils.m_2310(180, 130, 0));
      f_9425.put(Character.valueOf((char)f_9575), f_9576);
      f_9425.put(Character.valueOf((char)f_9577), f_9578);
      f_9425.put(Character.valueOf((char)f_9579), f_9580);
      f_9425.put(Character.valueOf((char)f_9581), f_9582);
      f_9425.put(Character.valueOf((char)f_9583), f_9584);
      f_9425.put(Character.valueOf((char)f_9585), f_9586);
      f_9425.put(Character.valueOf((char)f_9587), f_9588);
      f_9425.put(Character.valueOf((char)f_9589), f_9590);
      f_9425.put(Character.valueOf((char)f_9591), f_9592);
      f_9425.put(Character.valueOf((char)f_9593), f_9594);
      f_9425.put(Character.valueOf((char)f_9595), f_9596);
      f_9425.put(Character.valueOf((char)f_9597), f_9598);
      f_9425.put(Character.valueOf((char)f_9599), f_9600);
      f_9425.put(Character.valueOf((char)f_9601), f_9602);
      f_9425.put(Character.valueOf((char)f_9603), f_9604);
      f_9425.put(Character.valueOf((char)f_9605), f_9606);
      f_9425.put(Character.valueOf((char)f_9607), f_9608);
      f_9425.put(Character.valueOf((char)f_9609), f_9610);
      f_9425.put(Character.valueOf((char)f_9611), f_9612);
      f_9425.put(Character.valueOf((char)f_9613), f_9614);
      f_9425.put(Character.valueOf((char)f_9615), f_9616);
      f_9425.put(Character.valueOf((char)f_9617), f_9618);
      f_9425.put(Character.valueOf((char)f_9619), f_9620);
      f_9425.put(Character.valueOf((char)f_9621), f_9622);
      f_9425.put(Character.valueOf((char)f_9623), f_9624);
      f_9425.put(Character.valueOf((char)f_9625), f_9626);
      f_9425.put(Character.valueOf((char)f_9627), f_9628);
      f_9425.put(Character.valueOf((char)f_9629), f_9630);
      f_9425.put(Character.valueOf((char)f_9631), f_9632);
   }

   public static char m_3260(String var0) {
      for (Entry var2 : f_9425.entrySet()) {
         if (((String)var2.getValue()).equalsIgnoreCase(var0)) {
            return (Character)var2.getKey();
         }
      }

      return f_9425.keySet().iterator().next();
   }
}
