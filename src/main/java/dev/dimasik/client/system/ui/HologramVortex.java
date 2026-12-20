package dev.dimasik.client.system.ui;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import org.joml.Vector3f;

/**
 * Воронка: перед окном открывается чёрная дыра, закручивает картинку по спирали и втягивает её в себя,
 * потом схлопывается вспышкой.
 */
final class HologramVortex extends HologramEffect {
   private static final int COLUMNS = 84;
   private static final int ROWS = 54;
   private static final int SPARKS = 90;
   /** К этой доле времени последний угол окна уже внутри, дальше дыра схлопывается. */
   private static final float SWALLOWED = 0.8F;

   private final float lifeMs;
   private final float centerX;
   private final float centerY;
   private final float reach;
   private final Integer[] order;
   private final float[] sparkAngle = new float[SPARKS];
   private final float[] sparkStart = new float[SPARKS];
   private final float[] sparkReach = new float[SPARKS];

   private final float[] x = new float[(COLUMNS + 1) * (ROWS + 1)];
   private final float[] y = new float[x.length];
   private final float[] z = new float[x.length];
   private final float[] light = new float[x.length];
   private final float[] alpha = new float[x.length];

   HologramVortex(HologramPlane plane, boolean inWorld) {
      super(plane);
      this.lifeMs = inWorld ? 1650.0F : 1150.0F;
      this.centerX = (plane.left + plane.right) / 2.0F;
      this.centerY = (plane.bottom + plane.top) / 2.0F;
      this.reach = (float) Math.hypot(Math.max(this.centerX, plane.width - this.centerX),
         Math.max(this.centerY, plane.height - this.centerY));

      // Витки накладываются друг на друга: сначала рисуем внешние, внутренние ложатся поверх.
      this.order = new Integer[COLUMNS * ROWS];
      Arrays.setAll(this.order, i -> i);
      Arrays.sort(this.order, Comparator.comparingDouble((Integer cell) -> -Math.hypot(
         (cell % COLUMNS + 0.5F) / COLUMNS * plane.width - this.centerX,
         (cell / COLUMNS + 0.5F) / ROWS * plane.height - this.centerY)));

      Random random = new Random();
      for (int i = 0; i < SPARKS; i++) {
         this.sparkAngle[i] = random.nextFloat() * (float) Math.PI * 2.0F;
         this.sparkStart[i] = random.nextFloat() * 0.5F;
         this.sparkReach[i] = (0.35F + 0.65F * random.nextFloat()) * this.reach * 0.8F;
      }
   }

   @Override
   boolean finished(float ms) {
      return ms >= this.lifeMs;
   }

   @Override
   void draw(HologramMesh mesh, float ms, Vector3f eye) {
      float time = clamp01(ms / this.lifeMs);
      if (time < SWALLOWED) {
         this.bend(time / SWALLOWED);
         for (int cell : this.order) {
            int corner = cell / COLUMNS * (COLUMNS + 1) + cell % COLUMNS;
            this.corner(mesh, corner);
            this.corner(mesh, corner + 1);
            this.corner(mesh, corner + COLUMNS + 2);
            this.corner(mesh, corner + COLUMNS + 1);
         }
      }
      this.drawHole(mesh, time);
   }

   /** Чем ближе точка к центру, тем раньше её подхватывает. */
   private void bend(float time) {
      HologramPlane p = this.plane;
      for (int row = 0; row <= ROWS; row++) {
         for (int column = 0; column <= COLUMNS; column++) {
            int i = row * (COLUMNS + 1) + column;
            float dx = p.width * column / COLUMNS - this.centerX;
            float dy = p.height * row / ROWS - this.centerY;
            float distance = (float) Math.hypot(dx, dy);
            float far = distance / this.reach;
            float pulled = clamp01((time - 0.38F * far) / 0.62F);
            float fall = pulled * pulled * (1.6F - 0.6F * pulled);
            float early = smooth(time / 0.5F) * (float) Math.exp(-4.0F * far);
            double angle = 5.2F * Math.pow(fall, 0.8) + 1.1F * early;
            float left = 1.0F - fall;
            float cos = (float) Math.cos(angle) * left;
            float sin = (float) Math.sin(angle) * left;
            this.x[i] = this.centerX + dx * cos + dy * sin;
            this.y[i] = this.centerY - dx * sin + dy * cos;
            this.z[i] = 0.3F * p.unit * fall;
            this.light[i] = 1.0F - 0.55F * fall;
            this.alpha[i] = 1.0F - smooth((fall - 0.88F) / 0.12F);
         }
      }
   }

   private void corner(HologramMesh mesh, int i) {
      float sourceX = this.plane.width * (i % (COLUMNS + 1)) / COLUMNS;
      float sourceY = this.plane.height * (i / (COLUMNS + 1)) / ROWS;
      mesh.picture(this.x[i], this.y[i], this.z[i], sourceX, sourceY, this.light[i], this.alpha[i]);
   }

   private void drawHole(HologramMesh mesh, float time) {
      HologramPlane p = this.plane;
      float unit = p.unit;
      float z = 0.32F * unit;
      float grow = easeOut(time / 0.3F) * (1.0F + 0.25F * smooth(time / SWALLOWED));
      float collapse = smooth((time - SWALLOWED) / 0.1F);
      float radius = 0.17F * unit * grow * (1.0F - collapse);
      float r = mix(1.0F, p.accentR, 0.75F);
      float g = mix(1.0F, p.accentG, 0.75F);
      float b = mix(1.0F, p.accentB, 0.75F);

      if (radius > 1.0E-3F * unit) {
         mesh.glowRing(this.centerX, this.centerY, z, radius, radius * 3.4F, 0.42F, 0.0F, p.accentR, p.accentG, p.accentB);
         this.drawSparks(mesh, time, radius, z, 1.0F - collapse);
         mesh.ring(this.centerX, this.centerY, z, 0.0F, radius * 0.96F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F);
         mesh.ring(this.centerX, this.centerY, z, radius * 0.96F, radius * 1.08F, 0.0F, 0.0F, 0.0F, 1.0F, r, g, b, 0.9F);
         mesh.glowRing(this.centerX, this.centerY, z, radius * 1.08F, radius * 1.32F, 1.0F, 0.0F, r, g, b);
      }

      float burst = (time - SWALLOWED - 0.05F) / (0.95F - SWALLOWED);
      if (burst > 0.0F && burst < 1.0F) {
         float size = unit * 1.5F * easeOut(burst);
         float power = (1.0F - burst) * (1.0F - burst);
         mesh.glowRing(this.centerX, this.centerY, z, size * 0.72F, size, 0.0F, 0.8F * power, r, g, b);
         mesh.glowRing(this.centerX, this.centerY, z, size, size * 1.1F, 0.8F * power, 0.0F, r, g, b);
         mesh.glowRing(this.centerX, this.centerY, z, 0.0F, unit * 0.45F * (1.0F - 0.5F * burst), power, 0.0F, r, g, b);
      }
   }

   /** Искры, которые по спирали слетаются к дыре. */
   private void drawSparks(HologramMesh mesh, float time, float radius, float z, float strength) {
      HologramPlane p = this.plane;
      for (int i = 0; i < SPARKS; i++) {
         float age = (time - this.sparkStart[i]) / 0.3F;
         if (age <= 0.0F || age >= 1.0F) {
            continue;
         }
         float distance = mix(this.sparkReach[i], radius, age * age);
         float angle = this.sparkAngle[i] - 4.5F * age * age;
         // Искра вытянута вдоль пути: хвост там, где она была мгновение назад.
         float before = Math.max(0.0F, age - 0.07F);
         float tail = mix(this.sparkReach[i], radius, before * before);
         float tailAngle = this.sparkAngle[i] - 4.5F * before * before;
         float glow = (float) Math.sin(Math.PI * age) * 0.9F * strength;
         float width = 0.006F * p.unit;
         float cos = (float) Math.cos(angle);
         float sin = (float) Math.sin(angle);
         float tailX = this.centerX + (float) Math.cos(tailAngle) * tail;
         float tailY = this.centerY + (float) Math.sin(tailAngle) * tail;
         mesh.solid(this.centerX + cos * (distance - width), this.centerY + sin * (distance - width), z,
            p.accentR * glow, p.accentG * glow, p.accentB * glow, 0.0F);
         mesh.solid(this.centerX + cos * (distance + width), this.centerY + sin * (distance + width), z,
            p.accentR * glow, p.accentG * glow, p.accentB * glow, 0.0F);
         mesh.solid(tailX, tailY, z, 0.0F, 0.0F, 0.0F, 0.0F);
         mesh.solid(tailX, tailY, z, 0.0F, 0.0F, 0.0F, 0.0F);
      }
   }
}
