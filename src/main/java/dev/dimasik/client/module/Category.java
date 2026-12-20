package dev.dimasik.client.module;

import dev.dimasik.client.system.animation.BoundedAnimation;
import lombok.Generated;

public enum Category {
   COMBAT("Combat", "b"),
   MOVEMENT("Movement", "c"),
   RENDER("Render", "d"),
   MISC("Misc", "f"),
   AUTOBUY("AutoBuy", "F"),
   COSMETICS("Cosmetics", "o"),
   THEMES("Themes", "e"),
   BOTS("Bots", "I"),
   BASE_FINDER("BaseFinder", "t");

   private final String f_31065;
   private final String f_31066;
   private final BoundedAnimation f_31067 = new BoundedAnimation(0.0F, 10.0F);

   @Generated
   public String m_8687() {
      return this.f_31065;
   }

   @Generated
   public String m_8688() {
      return this.f_31066;
   }

   @Generated
   public BoundedAnimation m_8689() {
      return this.f_31067;
   }

   @Generated
   Category(String var3, String var4) {
      this.f_31065 = var3;
      this.f_31066 = var4;
   }
}
