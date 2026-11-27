package dev.dimasik.client.system.hud;

final class HudAlignmentGrid {
   private static final float SNAP_DISTANCE = 6.0F;

   private HudAlignmentGrid() {
   }

   static float spacing(float width, float height) {
      return Math.max(24.0F, 8.0F * Math.round(Math.min(width, height) / 256.0F));
   }

   static Alignment align(float position, float size, float extent, float spacing, boolean snap) {
      float maxPosition = Math.max(0.0F, extent - size);
      float clamped = Math.clamp(position, 0.0F, maxPosition);
      if (!snap || maxPosition == 0.0F) {
         return new Alignment(clamped, -1.0F);
      }

      float center = extent * 0.5F;
      float centerPosition = maxPosition * 0.5F;
      float centerDistance = Math.abs(clamped - centerPosition);
      float trailingGap = maxPosition - clamped;
      float edgeDistance = Math.min(clamped, trailingGap);
      if (edgeDistance <= SNAP_DISTANCE && edgeDistance <= centerDistance) {
         return clamped <= trailingGap ? new Alignment(0.0F, 0.0F) : new Alignment(maxPosition, extent);
      }
      if (centerDistance <= SNAP_DISTANCE) {
         return new Alignment(centerPosition, center);
      }

      float gridLine = center + Math.round((clamped - center) / spacing) * spacing;
      if (gridLine > 0.0F && gridLine < maxPosition && Math.abs(clamped - gridLine) <= SNAP_DISTANCE) {
         return new Alignment(gridLine, gridLine);
      }
      return new Alignment(clamped, -1.0F);
   }

   record Alignment(float position, float guide) {
   }
}
