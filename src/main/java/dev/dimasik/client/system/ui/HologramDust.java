package dev.dimasik.client.system.ui;

import java.util.Random;
import org.joml.Vector3f;

/**
 * Пыль: окно по волне справа налево рассыпается на мелкие частички, их уносит ветром вправо и вверх.
 * Край, по которому идёт распад, тлеет цветом темы.
 */
final class HologramDust extends HologramEffect {
   private static final int COLUMNS = 150;
   private static final float EMBER_MS = 70.0F;

   private static final float EMBER_LIGHT = 0.5F;

   private final float pace;
   private final int columns;
   private final int rows;
   private final float cellW;
   private final float cellH;
   private final float[] start;
   private final float[] life;
   private final float[] driftX;
   private final float[] driftY;
   private final float[] driftZ;
   private final float[] spin;
   private final boolean[] spark;
   private final float endMs;

   HologramDust(HologramPlane plane, boolean inWorld) {
      super(plane);
      this.pace = inWorld ? 1.0F : 0.72F;
      this.columns = COLUMNS;
      this.rows = Math.clamp(Math.round(COLUMNS * plane.bodyHeight() / Math.max(1.0E-4F, plane.bodyWidth())), 8, 160);
      this.cellW = plane.bodyWidth() / this.columns;
      this.cellH = plane.bodyHeight() / this.rows;
      int cells = this.columns * this.rows;
      this.start = new float[cells];
      this.life = new float[cells];
      this.driftX = new float[cells];
      this.driftY = new float[cells];
      this.driftZ = new float[cells];
      this.spin = new float[cells];
      this.spark = new boolean[cells];

      Random random = new Random();
      float[][] coarse = lattice(random, 9, 7);
      float[][] fine = lattice(random, 27, 19);
      float end = 0.0F;
      for (int row = 0; row < this.rows; row++) {
         for (int column = 0; column < this.columns; column++) {
            int cell = row * this.columns + column;
            float s = (column + 0.5F) / this.columns;
            float t = (row + 0.5F) / this.rows;
            float ragged = noise(coarse, s, t) * 0.65F + noise(fine, s, t) * 0.35F;
            this.start[cell] = (1.0F - s) * 620.0F + (1.0F - t) * 110.0F + ragged * 420.0F + random.nextFloat() * 60.0F;
            this.life[cell] = 560.0F + random.nextFloat() * 520.0F;
            this.driftX[cell] = (0.55F + 1.35F * random.nextFloat()) * plane.unit;
            this.driftY[cell] = (0.1F + 0.75F * random.nextFloat() * random.nextFloat()) * plane.unit;
            this.driftZ[cell] = (random.nextFloat() - 0.35F) * 0.7F * plane.unit;
            this.spin[cell] = (random.nextFloat() * 2.0F - 1.0F) * 6.0F;
            this.spark[cell] = random.nextFloat() < 0.16F;
            end = Math.max(end, this.start[cell] + this.life[cell]);
         }
      }
      this.endMs = end;
   }

   @Override
   boolean finished(float ms) {
      return ms / this.pace >= this.endMs;
   }

   @Override
   void draw(HologramMesh mesh, float ms, Vector3f eye) {
      float now = ms / this.pace;
      mesh.shadow(1.0F - now / 420.0F);
      for (int cell = 0; cell < this.start.length; cell++) {
         if (now <= this.start[cell]) {
            this.resting(mesh, cell, now);
         }
      }
      for (int cell = 0; cell < this.start.length; cell++) {
         if (now > this.start[cell] && now < this.start[cell] + this.life[cell]) {
            this.flying(mesh, cell, now);
         }
      }
   }

   /** Нетронутые клетки стоят общей сеткой, углы у соседей совпадают, поэтому швов не видно. */
   private void resting(HologramMesh mesh, int cell, float now) {
      float x0 = this.plane.left + cell % this.columns * this.cellW;
      float y0 = this.plane.bottom + cell / this.columns * this.cellH;
      float x1 = this.plane.left + (cell % this.columns + 1) * this.cellW;
      float y1 = this.plane.bottom + (cell / this.columns + 1) * this.cellH;
      mesh.picture(x0, y0, 0.0F, x0, y0, 1.0F, 1.0F);
      mesh.picture(x1, y0, 0.0F, x1, y0, 1.0F, 1.0F);
      mesh.picture(x1, y1, 0.0F, x1, y1, 1.0F, 1.0F);
      mesh.picture(x0, y1, 0.0F, x0, y1, 1.0F, 1.0F);
      float heat = 1.0F - (this.start[cell] - now) / EMBER_MS;
      if (heat > 0.0F) {
         float glow = EMBER_LIGHT * heat * heat;
         this.ember(mesh, x0, y0, 0.0F, glow);
         this.ember(mesh, x1, y0, 0.0F, glow);
         this.ember(mesh, x1, y1, 0.0F, glow);
         this.ember(mesh, x0, y1, 0.0F, glow);
      }
   }

   private void flying(HologramMesh mesh, int cell, float now) {
      float age = (now - this.start[cell]) / this.life[cell];
      float homeX = this.plane.left + (cell % this.columns + 0.5F) * this.cellW;
      float homeY = this.plane.bottom + (cell / this.columns + 0.5F) * this.cellH;
      float unit = this.plane.unit;

      float path = 0.3F * age + 0.7F * age * age;
      float swirl = 0.13F * unit * age;
      float phaseX = homeX / unit * 3.1F + age * 4.5F;
      float phaseY = homeY / unit * 3.7F + age * 3.5F;
      float rise = this.driftY[cell] * path + (float) Math.sin(phaseX) * swirl;
      float x = homeX + this.driftX[cell] * path + (float) Math.sin(phaseY) * swirl - this.plane.down.x * rise;
      float y = homeY - this.plane.down.y * rise;
      float z = this.driftZ[cell] * path + (float) Math.cos(phaseX + phaseY) * swirl * 0.6F - this.plane.down.z * rise;

      float size = (1.0F - age * age) * (1.0F + 0.25F * smooth(age / 0.15F));
      float alpha = 1.0F - smooth((age - 0.45F) / 0.55F);
      float angle = this.spin[cell] * age;
      float cos = (float) Math.cos(angle) * size / 2.0F;
      float sin = (float) Math.sin(angle) * size / 2.0F;
      float heat = 1.0F - age;
      float glow = this.spark[cell] ? mix(EMBER_LIGHT, 0.9F * heat, smooth(age / 0.1F))
         : EMBER_LIGHT * Math.max(0.0F, 1.0F - age * 9.0F);
      for (int pass = 0; pass < (glow > 0.01F ? 2 : 1); pass++) {
         for (int corner = 0; corner < 4; corner++) {
            float sx = (corner == 1 || corner == 2 ? 1.0F : -1.0F) * this.cellW;
            float sy = (corner >= 2 ? 1.0F : -1.0F) * this.cellH;
            float px = x + sx * cos - sy * sin;
            float py = y + sx * sin + sy * cos;
            if (pass == 0) {
               mesh.picture(px, py, z, homeX + sx / 2.0F, homeY + sy / 2.0F, 1.0F - 0.3F * age, alpha);
            } else {
               this.ember(mesh, px, py, z, glow * alpha);
            }
         }
      }
   }

   private void ember(HologramMesh mesh, float x, float y, float z, float glow) {
      mesh.solid(x, y, z, this.plane.accentR * glow, this.plane.accentG * glow, this.plane.accentB * glow, 0.0F);
   }

   private static float[][] lattice(Random random, int width, int height) {
      float[][] values = new float[height + 1][width + 1];
      for (float[] line : values) {
         for (int i = 0; i < line.length; i++) {
            line[i] = random.nextFloat();
         }
      }
      return values;
   }

   private static float noise(float[][] values, float s, float t) {
      float x = s * (values[0].length - 1);
      float y = t * (values.length - 1);
      int column = Math.min((int) x, values[0].length - 2);
      int row = Math.min((int) y, values.length - 2);
      float fx = smooth(x - column);
      float fy = smooth(y - row);
      return mix(mix(values[row][column], values[row][column + 1], fx),
         mix(values[row + 1][column], values[row + 1][column + 1], fx), fy);
   }
}
