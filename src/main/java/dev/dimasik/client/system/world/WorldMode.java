package dev.dimasik.client.system.world;

import dev.dimasik.client.system.visual.HatsMode;

public enum WorldMode {
   HEAD,
   BODY,
   ARMS,
   LEGS,
   PAWS,
   STOCKINGS,
   WORLD;

   public static WorldMode m_3627(String var0) {
      return switch (var0) {
         case "head" -> HEAD;
         case "body" -> BODY;
         case "arms" -> ARMS;
         case "legs" -> LEGS;
         case "paws" -> PAWS;
         case "stockings" -> STOCKINGS;
         case "world" -> WORLD;
         default -> throw new IllegalArgumentException(var0);
      };
   }

   public static WorldMode m_3628(HatsMode var0) {
      return switch (var0) {
         case HATS, MASKS, EARS, HEADS -> HEAD;
         case PAWS -> PAWS;
         case STOCKINGS -> STOCKINGS;
         case WINGS, BACKPACKS, PETS, TAILS -> BODY;
      };
   }

   public boolean m_3629() {
      return this == WORLD;
   }
}
