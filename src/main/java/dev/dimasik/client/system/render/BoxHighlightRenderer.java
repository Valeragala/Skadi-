package dev.dimasik.client.system.render;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Translucent faces and soft, narrow borders using the xray quad pipeline. */
public final class BoxHighlightRenderer {
   public static final int ALL_FACES = 63;

   private BoxHighlightRenderer() {
   }

   /** Animated approximation of Wild's BlockESP surface using the existing quad pipeline. */
   public static void drawWildStyle(PoseStack poses, VertexConsumer vertices, Vec3 camera, AABB box, int color, double seconds) {
      drawWildStyle(poses, vertices, camera, box, color, seconds, ALL_FACES, true);
   }

   /** {@code faces} has a bit per visible face: down, up, west, east, north, south. */
   public static void drawWildStyle(
      PoseStack poses, VertexConsumer vertices, Vec3 camera, AABB box, int color, double seconds, int faces, boolean borders
   ) {
      float x0 = (float)(box.minX - camera.x), y0 = (float)(box.minY - camera.y), z0 = (float)(box.minZ - camera.z);
      float x1 = (float)(box.maxX - camera.x), y1 = (float)(box.maxY - camera.y), z1 = (float)(box.maxZ - camera.z);
      float size = Math.min(x1 - x0, Math.min(y1 - y0, z1 - z0));
      if (!Float.isFinite(x0 + y0 + z0 + x1 + y1 + z1) || size <= 0.0F) return;
      double phase = box.minX * 0.31 + box.minY * 0.17 + box.minZ * 0.23;
      float pulse = (float)(0.5 + 0.5 * Math.sin(seconds * 1.25 + phase));
      int rgb = color & 0xFFFFFF;
      int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
      int light = ((r + (255 - r) / 3) << 16) | ((g + (255 - g) / 3) << 8) | (b + (255 - b) / 3);
      int bottom = ((int)(34 + pulse * 12) << 24) | rgb;
      int top = ((int)(22 + pulse * 10) << 24) | light;
      int edgeBottom = ((int)(105 + pulse * 30) << 24) | rgb;
      int edgeTop = ((int)(90 + pulse * 30) << 24) | light;
      float border = borders ? Math.min(0.012F, size * 0.025F) : 0.0F;
      PoseStack.Pose pose = poses.last();
      if ((faces & 1) != 0) face(pose, vertices, 1, y0, x0, z0, x1, z1, bottom, bottom, edgeBottom, edgeBottom, border);
      if ((faces & 2) != 0) face(pose, vertices, 1, y1, x0, z0, x1, z1, top, top, edgeTop, edgeTop, border);
      if ((faces & 4) != 0) face(pose, vertices, 0, x0, z0, y0, z1, y1, bottom, top, edgeBottom, edgeTop, border);
      if ((faces & 8) != 0) face(pose, vertices, 0, x1, z0, y0, z1, y1, bottom, top, edgeBottom, edgeTop, border);
      if ((faces & 16) != 0) face(pose, vertices, 2, z0, x0, y0, x1, y1, bottom, top, edgeBottom, edgeTop, border);
      if ((faces & 32) != 0) face(pose, vertices, 2, z1, x0, y0, x1, y1, bottom, top, edgeBottom, edgeTop, border);
   }

   public static void draw(PoseStack poses, VertexConsumer vertices, Vec3 camera, AABB box, int color) {
      // Subtract in double precision before converting to camera-relative vertices.
      float x0 = (float)(box.minX - camera.x);
      float y0 = (float)(box.minY - camera.y);
      float z0 = (float)(box.minZ - camera.z);
      float x1 = (float)(box.maxX - camera.x);
      float y1 = (float)(box.maxY - camera.y);
      float z1 = (float)(box.maxZ - camera.z);
      float smallest = Math.min(x1 - x0, Math.min(y1 - y0, z1 - z0));
      if (!Float.isFinite(x0 + y0 + z0 + x1 + y1 + z1) || smallest <= 0.0F) {
         return;
      }

      int rgb = color & 0xFFFFFF;
      int red = (rgb >> 16) & 255;
      int green = (rgb >> 8) & 255;
      int blue = rgb & 255;
      int light = (red + (255 - red) / 5) << 16
         | (green + (255 - green) / 5) << 8
         | (blue + (255 - blue) / 5);
      int bottom = 0x38000000 | rgb;
      int top = 0x16000000 | light;
      int borderBottom = 0x68000000 | rgb;
      int borderTop = 0x50000000 | light;
      float border = Math.min(0.006F, smallest * 0.012F);
      PoseStack.Pose pose = poses.last();

      face(pose, vertices, 1, y0, x0, z0, x1, z1, 0x20000000 | rgb, 0x20000000 | rgb, borderBottom, borderBottom, border);
      face(pose, vertices, 1, y1, x0, z0, x1, z1, top, top, borderTop, borderTop, border);
      face(pose, vertices, 0, x0, z0, y0, z1, y1, bottom, top, borderBottom, borderTop, border);
      face(pose, vertices, 0, x1, z0, y0, z1, y1, bottom, top, borderBottom, borderTop, border);
      face(pose, vertices, 2, z0, x0, y0, x1, y1, bottom, top, borderBottom, borderTop, border);
      face(pose, vertices, 2, z1, x0, y0, x1, y1, bottom, top, borderBottom, borderTop, border);
   }

   private static void face(PoseStack.Pose pose, VertexConsumer vertices, int axis, float plane,
                            float u0, float v0, float u1, float v1,
                            int bottom, int top, int borderBottom, int borderTop, float width) {
      rectangle(pose, vertices, axis, plane, u0, v0, u1, v1, bottom, top);
      if (width <= 0.0F) return;
      // Quad borders blend correctly; the old DEBUG_LINES pipeline is opaque.
      rectangle(pose, vertices, axis, plane, u0, v0, u1, v0 + width, borderBottom, borderBottom);
      rectangle(pose, vertices, axis, plane, u0, v1 - width, u1, v1, borderTop, borderTop);
      rectangle(pose, vertices, axis, plane, u0, v0 + width, u0 + width, v1 - width, borderBottom, borderTop);
      rectangle(pose, vertices, axis, plane, u1 - width, v0 + width, u1, v1 - width, borderBottom, borderTop);
   }

   private static void rectangle(PoseStack.Pose pose, VertexConsumer vertices, int axis, float plane,
                                 float u0, float v0, float u1, float v1, int bottom, int top) {
      vertex(pose, vertices, axis, plane, u0, v0, bottom);
      vertex(pose, vertices, axis, plane, u1, v0, bottom);
      vertex(pose, vertices, axis, plane, u1, v1, top);
      vertex(pose, vertices, axis, plane, u0, v1, top);
   }

   private static void vertex(PoseStack.Pose pose, VertexConsumer vertices, int axis, float plane, float u, float v, int color) {
      switch (axis) {
         case 0 -> vertices.addVertex(pose, plane, v, u).setColor(color);
         case 1 -> vertices.addVertex(pose, u, plane, v).setColor(color);
         case 2 -> vertices.addVertex(pose, u, v, plane).setColor(color);
         default -> throw new IllegalArgumentException("Invalid box face axis: " + axis);
      }
   }
}
