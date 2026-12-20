package dev.dimasik.client.system.render;

import dev.dimasik.client.system.combat.AimAssistEvent3;
import org.joml.Matrix4f;

/**
 * Camera side planes for skipping off-screen effects. Coordinates are relative to the camera, the same ones the effects
 * feed to their vertices. Near and far are left out: the depth range is reversed and the effects limit distance themselves.
 */
public final class ViewCull {
   /** Covers view bobbing, which is not part of the event matrices. */
   private static final float MARGIN = 0.6F;
   private final Matrix4f clip = new Matrix4f();
   private final float[] planes = new float[16];
   private boolean active;

   /** Prepares the planes for this frame; everything passes while culling is off. */
   public ViewCull update(AimAssistEvent3 event, boolean enabled) {
      this.active = false;
      if (!enabled || event.m_5009() == null || event.m_5007() == null) {
         return this;
      }

      Matrix4f m = this.clip.set(event.m_5009()).mul(event.m_5007());
      boolean valid = true;
      valid &= this.plane(0, m.m03() + m.m00(), m.m13() + m.m10(), m.m23() + m.m20(), m.m33() + m.m30());
      valid &= this.plane(4, m.m03() - m.m00(), m.m13() - m.m10(), m.m23() - m.m20(), m.m33() - m.m30());
      valid &= this.plane(8, m.m03() + m.m01(), m.m13() + m.m11(), m.m23() + m.m21(), m.m33() + m.m31());
      valid &= this.plane(12, m.m03() - m.m01(), m.m13() - m.m11(), m.m23() - m.m21(), m.m33() - m.m31());
      this.active = valid;
      return this;
   }

   private boolean plane(int at, float x, float y, float z, float w) {
      float length = (float)Math.sqrt(x * x + y * y + z * z);
      if (!(length > 1.0E-6F) || !Float.isFinite(length) || !Float.isFinite(w)) {
         return false;
      }

      this.planes[at] = x / length;
      this.planes[at + 1] = y / length;
      this.planes[at + 2] = z / length;
      this.planes[at + 3] = w / length;
      return true;
   }

   public boolean sphere(double x, double y, double z, double radius) {
      if (!this.active) {
         return true;
      }

      double limit = -(radius + MARGIN);
      float[] p = this.planes;
      for (int at = 0; at < 16; at += 4) {
         if (p[at] * x + p[at + 1] * y + p[at + 2] * z + p[at + 3] < limit) {
            return false;
         }
      }

      return true;
   }
}
