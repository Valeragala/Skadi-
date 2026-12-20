package dev.dimasik.client.system.graphics.skadi;

import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

/**
 * "Сквозь таргета": decides whether a piece of the effect that has swung behind the target is still drawn. The body is
 * taken as an ellipsoid the size of its hitbox, and a point counts as hidden when the straight line from the camera to
 * it enters that ellipsoid first.
 *
 * <p>The test deliberately does not use the depth buffer. Depth would also bring back every wall, and the whole point
 * of this toggle is that the effect can keep ignoring the world while the target itself still blocks it.
 *
 * <p>Geometry built in Java asks {@link #hidden} per element; the custom shaders get the same ellipsoid in their
 * uniforms and run the identical test per fragment.
 */
public final class SkadiOccluder {
   private boolean active;
   private float radiusXZ = 0.3F;
   private float radiusY = 0.9F;
   private float localX;
   private float localY;
   private float localZ;

   private final Matrix4f pose = new Matrix4f();
   private float centreX;
   private float centreY;
   private float centreZ;
   private float axXx;
   private float axXy;
   private float axXz;
   private float axYx;
   private float axYy;
   private float axYz;
   private float axZx;
   private float axZy;
   private float axZz;
   private float camU;
   private float camV;
   private float camW;
   private boolean frameReady;

   /** Called once a frame: whether the toggle is on, and how big the body to hide behind is. */
   public void configure(boolean active, LivingEntity target) {
      this.active = active && target != null;
      this.frameReady = false;
      if (target == null) return;
      // A touch wider than half the hitbox, so the shoulders of the model are covered as well.
      this.radiusXZ = Math.max(0.12F, target.getBbWidth() * 0.52F);
      this.radiusY = Math.max(0.25F, target.getBbHeight() * 0.50F);
   }

   /** Where the body's centre sits in the space the geometry is built in. */
   public void space(float x, float y, float z) {
      this.localX = x;
      this.localY = y;
      this.localZ = z;
      this.frameReady = false;
   }

   public boolean active() {
      return active;
   }

   /** 1 when the shaders must drop what is behind the target, 0 when they must not. */
   public float flag() {
      return active ? 1.0F : 0.0F;
   }

   public float localX() {
      return localX;
   }

   public float localY() {
      return localY;
   }

   public float localZ() {
      return localZ;
   }

   public float radiusXZ() {
      return radiusXZ;
   }

   public float radiusY() {
      return radiusY;
   }

   /**
    * Prepares the per-point test for geometry drawn with this pose. The pose may carry any scale and any turn about
    * the body's own axis — normalising its columns recovers the world axes in view space either way, and the ellipsoid
    * is round in XZ, so a spin about Y cannot throw the test off.
    */
   public void beginFrame(Matrix4f matrix) {
      frameReady = false;
      if (!active) return;
      pose.set(matrix);
      centreX = view(localX, localY, localZ, 0);
      centreY = view(localX, localY, localZ, 1);
      centreZ = view(localX, localY, localZ, 2);

      axXx = pose.m00();
      axXy = pose.m01();
      axXz = pose.m02();
      float len = length(axXx, axXy, axXz);
      if (len < 1.0E-6F) return;
      axXx /= len;
      axXy /= len;
      axXz /= len;

      axYx = pose.m10();
      axYy = pose.m11();
      axYz = pose.m12();
      len = length(axYx, axYy, axYz);
      if (len < 1.0E-6F) return;
      axYx /= len;
      axYy /= len;
      axYz /= len;

      axZx = pose.m20();
      axZy = pose.m21();
      axZz = pose.m22();
      len = length(axZx, axZy, axZz);
      if (len < 1.0E-6F) return;
      axZx /= len;
      axZy /= len;
      axZz /= len;

      // The camera sits at the origin of view space, so this is the camera written in the ellipsoid's own frame.
      camU = -(centreX * axXx + centreY * axXy + centreZ * axXz) / radiusXZ;
      camV = -(centreX * axYx + centreY * axYy + centreZ * axYz) / radiusY;
      camW = -(centreX * axZx + centreY * axZy + centreZ * axZz) / radiusXZ;
      frameReady = true;
   }

   /** True when the body blocks the straight line from the camera to this point of the current pose's space. */
   public boolean hidden(float lx, float ly, float lz) {
      if (!frameReady) return false;
      float px = view(lx, ly, lz, 0) - centreX;
      float py = view(lx, ly, lz, 1) - centreY;
      float pz = view(lx, ly, lz, 2) - centreZ;
      float fu = (px * axXx + py * axXy + pz * axXz) / radiusXZ;
      float fv = (px * axYx + py * axYy + pz * axYz) / radiusY;
      float fw = (px * axZx + py * axZy + pz * axZz) / radiusXZ;
      float du = fu - camU;
      float dv = fv - camV;
      float dw = fw - camW;
      float a = du * du + dv * dv + dw * dw;
      if (a < 1.0E-8F) return false;
      float h = -(camU * du + camV * dv + camW * dw);
      float k = camU * camU + camV * camV + camW * camW - 1.0F;
      float disc = h * h - a * k;
      if (disc <= 0.0F) return false;
      // Nearest crossing of the ellipsoid; between the camera and the point means the body is in the way.
      float t = (h - (float) Math.sqrt(disc)) / a;
      return t > 0.0F && t < 1.0F;
   }

   /** One component of {@code pose * (x, y, z, 1)}; the matrix is column-major, so mCR is column C, row R. */
   private float view(float x, float y, float z, int row) {
      return switch (row) {
         case 0 -> pose.m00() * x + pose.m10() * y + pose.m20() * z + pose.m30();
         case 1 -> pose.m01() * x + pose.m11() * y + pose.m21() * z + pose.m31();
         default -> pose.m02() * x + pose.m12() * y + pose.m22() * z + pose.m32();
      };
   }

   private static float length(float x, float y, float z) {
      return (float) Math.sqrt(x * x + y * y + z * z);
   }
}
