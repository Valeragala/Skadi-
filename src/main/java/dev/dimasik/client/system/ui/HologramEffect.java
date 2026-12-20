package dev.dimasik.client.system.ui;

import org.joml.Vector3f;

/** Анимация закрытия меню: каждый кадр заново собирает геометрию снимка. */
abstract class HologramEffect {
   protected final HologramPlane plane;

   HologramEffect(HologramPlane plane) {
      this.plane = plane;
   }

   /** @param inWorld меню висело в мире: есть пол, и анимация может идти дольше, чем прямо на экране */
   static HologramEffect create(ClickGuiComponent.CloseAnimation animation, HologramPlane plane, HologramPlane.Floor floor,
                                boolean inWorld) {
      return switch (animation) {
         case GLASS -> new HologramGlass(plane, floor, inWorld);
         case DUST -> new HologramDust(plane, inWorld);
         case VORTEX -> new HologramVortex(plane, inWorld);
         case NONE -> null;
      };
   }

   abstract boolean finished(float ms);

   /** @param eye положение камеры в координатах плоскости */
   abstract void draw(HologramMesh mesh, float ms, Vector3f eye);

   static float clamp01(float value) {
      return Math.clamp(value, 0.0F, 1.0F);
   }

   static float smooth(float value) {
      float t = clamp01(value);
      return t * t * (3.0F - 2.0F * t);
   }

   static float easeOut(float value) {
      float left = 1.0F - clamp01(value);
      return 1.0F - left * left * left;
   }

   static float mix(float from, float to, float delta) {
      return from + (to - from) * delta;
   }
}
