package dev.dimasik.client.system.movement;

import static dev.dimasik.client.system.movement.ElytraApproach.leadTicks;

public class ElytraApproachCheck {
   public static void main(String[] args) {
      assert leadTicks(6, 1.7, 0, 0, .6, 4) == 0;
      assert leadTicks(6, 1.7, 0, .3, .6, 0) == 0;
      assert leadTicks(6, 1.7, 0, 4, .6, 4) == 0;
      assert leadTicks(15, 1.7, 0, .3, .6, 4) == 4;
      double sideways = leadTicks(3, 1.5, 0, .3, .6, 4);
      assert sideways == 3;
      assert leadTicks(3, 1.5, .3, .3, .6, 4) > sideways;
      assert leadTicks(3, 1.5, -.3, .3, .6, 4) < sideways;
      assert leadTicks(3, 2, 0, .3, .6, 4) < sideways;
      for (double speed : new double[]{.1, .28, .45, .9, 1.5}) {
         double near = leadTicks(-1, 1.7, 0, speed, .6, 4);
         assert near > 0 && near * speed < .3;
      }
      assert leadTicks(30, 0, .9, .9, .6, 8) * .9 <= 3;
      System.out.println("14 ElytraApproach assertions passed");
   }
}
