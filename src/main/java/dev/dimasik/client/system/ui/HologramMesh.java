package dev.dimasik.client.system.ui;

/**
 * Приёмник четырёхугольников снимка. Цвет везде уже умножен на прозрачность, поэтому вершина с нулевой
 * прозрачностью и ненулевым цветом просто добавляет свет.
 */
abstract class HologramMesh {
   /** Координата текстуры, по которой шейдер понимает, что вершина закрашена сплошным цветом. */
   private static final float SOLID = 2.0F;

   protected final HologramPlane plane;

   HologramMesh(HologramPlane plane) {
      this.plane = plane;
   }

   /** Координаты u и v — доля ширины и высоты снимка. */
   protected abstract void vertex(float x, float y, float z, float u, float v, float r, float g, float b, float a);

   /** Вершина с картинкой меню из точки (sourceX, sourceY) плоскости. */
   final void picture(float x, float y, float z, float sourceX, float sourceY, float light, float alpha) {
      float color = light * alpha;
      this.vertex(x, y, z, sourceX / this.plane.width, sourceY / this.plane.height, color, color, color, alpha);
   }

   final void solid(float x, float y, float z, float r, float g, float b, float a) {
      // Яркость складывается из нескольких слоёв, а в вершине на канал всего байт: лишнее перешло бы через ноль.
      this.vertex(x, y, z, SOLID, SOLID, Math.min(1.0F, r), Math.min(1.0F, g), Math.min(1.0F, b), Math.min(1.0F, a));
   }

   /** Снимок целиком на своём месте. */
   final void whole(float alpha, float scale) {
      float cx = this.plane.width / 2.0F;
      float cy = this.plane.height / 2.0F;
      for (int i = 0; i < 4; i++) {
         float x = i == 1 || i == 2 ? this.plane.width : 0.0F;
         float y = i >= 2 ? this.plane.height : 0.0F;
         this.picture(cx + (x - cx) * scale, cy + (y - cy) * scale, 0.0F, x, y, 1.0F, alpha);
      }
   }

   /** Поля вокруг корпуса, где лежит только тень окна. */
   final void shadow(float alpha) {
      if (alpha <= 0.0F) {
         return;
      }
      HologramPlane p = this.plane;
      this.piece(0.0F, 0.0F, p.width, p.bottom, alpha);
      this.piece(0.0F, p.top, p.width, p.height, alpha);
      this.piece(0.0F, p.bottom, p.left, p.top, alpha);
      this.piece(p.right, p.bottom, p.width, p.top, alpha);
   }

   private void piece(float x0, float y0, float x1, float y1, float alpha) {
      if (x1 <= x0 || y1 <= y0) {
         return;
      }
      this.picture(x0, y0, 0.0F, x0, y0, 1.0F, alpha);
      this.picture(x1, y0, 0.0F, x1, y0, 1.0F, alpha);
      this.picture(x1, y1, 0.0F, x1, y1, 1.0F, alpha);
      this.picture(x0, y1, 0.0F, x0, y1, 1.0F, alpha);
   }

   /** Кольцо с плавным переходом яркости от внутреннего края к внешнему; цвет только добавляет свет. */
   final void glowRing(float cx, float cy, float z, float inner, float outer, float innerGlow, float outerGlow,
                       float r, float g, float b) {
      this.ring(cx, cy, z, inner, outer, r * innerGlow, g * innerGlow, b * innerGlow, 0.0F,
         r * outerGlow, g * outerGlow, b * outerGlow, 0.0F);
   }

   final void ring(float cx, float cy, float z, float inner, float outer, float r0, float g0, float b0, float a0,
                   float r1, float g1, float b1, float a1) {
      int segments = 48;
      float cos = 1.0F;
      float sin = 0.0F;
      for (int i = 1; i <= segments; i++) {
         double angle = Math.PI * 2.0 * i / segments;
         float nextCos = (float) Math.cos(angle);
         float nextSin = (float) Math.sin(angle);
         this.solid(cx + cos * inner, cy + sin * inner, z, r0, g0, b0, a0);
         this.solid(cx + cos * outer, cy + sin * outer, z, r1, g1, b1, a1);
         this.solid(cx + nextCos * outer, cy + nextSin * outer, z, r1, g1, b1, a1);
         this.solid(cx + nextCos * inner, cy + nextSin * inner, z, r0, g0, b0, a0);
         cos = nextCos;
         sin = nextSin;
      }
   }
}
