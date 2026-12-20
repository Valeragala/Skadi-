package dev.dimasik.client.system.ui;

import org.joml.Vector3f;

/**
 * Снимок меню как плоскость в собственных координатах: x вправо, y вверх, z к игроку, ноль в левом нижнем углу.
 * Анимации закрытия считают движение здесь и не знают ни про камеру, ни про мир.
 */
final class HologramPlane {
   final float width;
   final float height;
   /** Во сколько раз плоскость меньше обычной: у стены она ставится ближе, и вся физика уменьшается вместе с ней. */
   final float unit;

   /** Корпус окна без полей под тень. */
   final float left;
   final float bottom;
   final float right;
   final float top;
   final float radius;

   /** Точка удара: место курсора в момент закрытия. */
   final float focusX;
   final float focusY;

   /** Куда падают осколки. */
   final Vector3f down;
   final float accentR;
   final float accentG;
   final float accentB;

   HologramPlane(float width, float height, float unit, float left, float bottom, float right, float top, float radius,
                 float focusX, float focusY, Vector3f down, int accent) {
      this.width = width;
      this.height = height;
      this.unit = unit;
      this.left = left;
      this.bottom = bottom;
      this.right = right;
      this.top = top;
      this.radius = radius;
      this.focusX = focusX;
      this.focusY = focusY;
      this.down = down;
      this.accentR = (accent >>> 16 & 0xFF) / 255.0F;
      this.accentG = (accent >>> 8 & 0xFF) / 255.0F;
      this.accentB = (accent & 0xFF) / 255.0F;
   }

   float bodyWidth() {
      return this.right - this.left;
   }

   float bodyHeight() {
      return this.top - this.bottom;
   }

   /** Высота точки над нулём плоскости вдоль вертикали. */
   float heightOf(Vector3f point) {
      return -this.down.dot(point);
   }

   /** Расстояние от точки вниз до пола; бесконечность, если падать некуда. */
   interface Floor {
      Floor NONE = point -> Float.POSITIVE_INFINITY;

      float distance(Vector3f point);
   }
}
