package dev.dimasik.client.system.core;

import dev.dimasik.client.system.animation.PositionAnimation;
import dev.dimasik.client.system.animation.PositionAnimationController;
import dev.dimasik.client.system.world.WorldComponent4;

import dev.dimasik.client.system.render.RenderComponent13;
import dev.dimasik.client.system.render.RenderComponent3;
import dev.dimasik.client.system.render.RenderComponent5;
import dev.dimasik.client.system.render.RenderComponent6;
import dev.dimasik.client.system.render.VertexRendererBase;

import net.minecraft.resources.Identifier;

public enum AvatarModelType {
   ANGEL("Ангел", "angel", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   PARROT("Попугай", "parrot", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   BAT("Летучая мышь", "bat", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   DRAGON("Дракон", "dragon", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   EVIL("Демон", "evil", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   FIRE("Огонь", "fire", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   METALLIC("Металл", "metallic", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   GOD("Бог", "god", AvatarModelType.RSrilN6G7x5TOTnV.AVIAN),
   BLUE_BUTTERFLY("Синяя бабочка", "blue_butterfly", AvatarModelType.RSrilN6G7x5TOTnV.INSECTOID),
   MONARCH_BUTTERFLY("Бабочка монарх", "monarch_butterfly", AvatarModelType.RSrilN6G7x5TOTnV.INSECTOID),
   FAIRY("Фея", "fairy", AvatarModelType.RSrilN6G7x5TOTnV.INSECTOID),
   SLIME("Слизень", "slime", AvatarModelType.RSrilN6G7x5TOTnV.INSECTOID),
   KANEKI_KAGUNE("Кагуне Канеки", "kaneki_kagune", AvatarModelType.RSrilN6G7x5TOTnV.KAGUNE);

   private static VertexRendererBase f_30675;
   private static VertexRendererBase f_30676;
   private static VertexRendererBase f_30677;
   private static VertexRendererBase f_30678;
   private final String f_30679;
   private final Identifier f_30680;
   private final AvatarModelType.RSrilN6G7x5TOTnV f_30681;

   AvatarModelType(String var3, String var4, AvatarModelType.RSrilN6G7x5TOTnV var5) {
      this.f_30679 = var3;
      this.f_30680 = Identifier.fromNamespaceAndPath("dimasik", "textures/wings/" + var4 + "_wings.png");
      this.f_30681 = var5;
   }

   public String m_8627() {
      return this.f_30679;
   }

   public Identifier m_8628() {
      return this.f_30680;
   }

   public PositionAnimationController m_8629() {
      return switch (this.f_30681) {
         case AVIAN, ALLAY -> new PositionAnimation();
         case INSECTOID, KAGUNE -> new WorldComponent4();
      };
   }

   public VertexRendererBase m_8630() {
      return switch (this.f_30681) {
         case AVIAN -> {
            if (f_30675 == null) {
               f_30675 = new RenderComponent3();
            }

            yield f_30675;
         }
         case INSECTOID -> {
            if (f_30676 == null) {
               f_30676 = new RenderComponent13();
            }

            yield f_30676;
         }
         case KAGUNE -> {
            if (f_30677 == null) {
               f_30677 = new RenderComponent5();
            }

            yield f_30677;
         }
         case ALLAY -> {
            if (f_30678 == null) {
               f_30678 = new RenderComponent6();
            }

            yield f_30678;
         }
      };
   }

   public static String[] m_8631() {
      AvatarModelType[] var0 = values();
      String[] var1 = new String[var0.length];

      for (int var2 = 0; var2 < var0.length; var2++) {
         var1[var2] = var0[var2].f_30679;
      }

      return var1;
   }

   public static AvatarModelType m_8632(String var0) {
      for (AvatarModelType var4 : values()) {
         if (var4.f_30679.equals(var0)) {
            return var4;
         }
      }

      return ANGEL;
   }

   private enum RSrilN6G7x5TOTnV {
      AVIAN,
      INSECTOID,
      KAGUNE,
      ALLAY;
   }
}
