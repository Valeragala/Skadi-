package dev.dimasik.client.system.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Разбитое стекло: от точки удара расходятся трещины, потом окно разлетается на осколки.
 *
 * <p>Осколки — ячейки Вороного вокруг точек, расставленных кольцами от удара: у удара они мелкие, к краям крупнее.
 * В мире они падают на блоки и какое-то время лежат на полу.
 */
final class HologramGlass extends HologramEffect {
   private static final float GRAVITY = 8.5F;
   private static final float THICKNESS = 0.02F;
   private static final float EDGE = 0.011F;
   private static final float EDGE_LIGHT = 0.62F;
   private static final float FLASH_MS = 170.0F;
   private static final float MAX_STEP = 1.0F / 120.0F;
   private static final int SPLINTERS = 120;
   private static final Vector3f LIGHT = new Vector3f(0.3F, 0.55F, 0.8F).normalize();

   private final HologramPlane.Floor floor;
   private final Random random = new Random();
   private final List<Shard> shards = new ArrayList<>();
   private final float crackMs;
   private final float lifeMs;
   private final float fadeMs;
   /** Расстояние от удара до самого дальнего угла. */
   private final float reach;
   /** До какого момента после разлёта просчитано движение, в секундах. */
   private float simulated;

   private final Vector3f normal = new Vector3f();
   private final Vector3f view = new Vector3f();
   private final Vector3f half = new Vector3f();
   private final Vector3f point = new Vector3f();
   private final Quaternionf turn = new Quaternionf();
   private final Quaternionf still = new Quaternionf();

   HologramGlass(HologramPlane plane, HologramPlane.Floor floor, boolean inWorld) {
      super(plane);
      this.floor = floor;
      this.crackMs = inWorld ? 260.0F : 140.0F;
      this.lifeMs = inWorld ? 2900.0F : 1050.0F;
      this.fadeMs = inWorld ? 700.0F : 450.0F;
      float dx = Math.max(plane.focusX - plane.left, plane.right - plane.focusX);
      float dy = Math.max(plane.focusY - plane.bottom, plane.top - plane.focusY);
      this.reach = Math.max(1.0E-3F, (float) Math.hypot(dx, dy));
      this.breakWindow();
      this.addSplinters();
   }

   @Override
   boolean finished(float ms) {
      return ms >= this.crackMs + this.lifeMs;
   }

   /* ---------------------------------- осколки ---------------------------------- */

   private static final class Shard {
      /** Углы осколка относительно центра. */
      float[] x;
      float[] y;
      /** Ребро лежит на кромке окна, трещины там нет. */
      boolean[] rim;
      float homeX;
      float homeY;
      float size;
      boolean splinter;

      final Vector3f position = new Vector3f();
      final Vector3f speed = new Vector3f();
      final Vector3f spin = new Vector3f();
      final Quaternionf rotation = new Quaternionf();
      float release;
      float lift;
      float fadeShift;
      float floorLevel = Float.NEGATIVE_INFINITY;
      boolean landed;
      float distance;
   }

   private void breakWindow() {
      List<float[]> seeds = this.seeds();
      float[][] body = this.body();
      for (int i = 0; i < seeds.size(); i++) {
         float[] seed = seeds.get(i);
         float[] xs = body[0];
         float[] ys = body[1];
         for (int j = 0; j < seeds.size() && xs.length >= 3; j++) {
            if (j != i) {
               float[] other = seeds.get(j);
               float nx = other[0] - seed[0];
               float ny = other[1] - seed[1];
               float limit = nx * (seed[0] + other[0]) / 2.0F + ny * (seed[1] + other[1]) / 2.0F;
               float[][] cut = cut(xs, ys, nx, ny, limit);
               xs = cut[0];
               ys = cut[1];
            }
         }
         if (xs.length >= 3) {
            this.addShard(xs, ys, body);
         }
      }
   }

   /**
    * Центры осколков. Точки стоят на лучах от удара, поэтому границы между ними складываются в длинные радиальные
    * трещины. Дальше от удара лучей вдвое больше. Несколько случайных точек сбивают правильность рисунка.
    */
   private List<float[]> seeds() {
      List<float[]> seeds = new ArrayList<>();
      HologramPlane p = this.plane;
      double[] rays = new double[26];
      double shift = this.random.nextDouble() * Math.PI * 2.0;
      for (int i = 0; i < rays.length; i++) {
         rays[i] = shift + Math.PI * 2.0 * (i + (this.random.nextDouble() - 0.5) * 0.75) / rays.length;
      }
      float ring = 0.07F * p.unit;
      while (ring < this.reach * 1.1F) {
         int every = ring < 0.45F * p.unit ? 2 : 1;
         for (int i = 0; i < rays.length; i += every) {
            double angle = rays[i] + (this.random.nextDouble() - 0.5) * 0.035;
            float distance = ring * (0.78F + this.random.nextFloat() * 0.44F);
            this.addSeed(seeds, p.focusX + (float) Math.cos(angle) * distance, p.focusY + (float) Math.sin(angle) * distance);
         }
         ring *= 1.62F;
      }
      for (int i = 0; i < 14; i++) {
         this.addSeed(seeds, p.left + p.bodyWidth() * this.random.nextFloat(), p.bottom + p.bodyHeight() * this.random.nextFloat());
      }
      return seeds;
   }

   private void addSeed(List<float[]> seeds, float x, float y) {
      HologramPlane p = this.plane;
      if (x <= p.left || x >= p.right || y <= p.bottom || y >= p.top) {
         return;
      }
      float apart = 0.02F * p.unit;
      for (float[] seed : seeds) {
         if (Math.abs(seed[0] - x) < apart && Math.abs(seed[1] - y) < apart) {
            return;
         }
      }
      seeds.add(new float[]{x, y});
   }

   /** Корпус окна со скруглёнными углами, против часовой стрелки. */
   private float[][] body() {
      HologramPlane p = this.plane;
      float radius = Math.max(1.0E-4F, Math.min(p.radius, Math.min(p.bodyWidth(), p.bodyHeight()) / 2.0F));
      int steps = 5;
      float[] xs = new float[4 * (steps + 1)];
      float[] ys = new float[xs.length];
      for (int corner = 0; corner < 4; corner++) {
         float cx = corner == 0 || corner == 3 ? p.right - radius : p.left + radius;
         float cy = corner < 2 ? p.top - radius : p.bottom + radius;
         for (int i = 0; i <= steps; i++) {
            double angle = Math.PI / 2.0 * (corner + (double) i / steps);
            xs[corner * (steps + 1) + i] = cx + (float) Math.cos(angle) * radius;
            ys[corner * (steps + 1) + i] = cy + (float) Math.sin(angle) * radius;
         }
      }
      return new float[][]{xs, ys};
   }

   /** Часть выпуклого многоугольника, где nx * x + ny * y не больше limit. */
   private static float[][] cut(float[] xs, float[] ys, float nx, float ny, float limit) {
      int size = xs.length;
      float[] side = new float[size];
      boolean crossed = false;
      for (int i = 0; i < size; i++) {
         side[i] = nx * xs[i] + ny * ys[i] - limit;
         crossed |= side[i] > 0.0F;
      }
      if (!crossed) {
         return new float[][]{xs, ys};
      }
      float[] outX = new float[size + 2];
      float[] outY = new float[size + 2];
      int count = 0;
      for (int i = 0; i < size; i++) {
         int next = (i + 1) % size;
         if (side[i] <= 0.0F) {
            outX[count] = xs[i];
            outY[count++] = ys[i];
         }
         if (side[i] <= 0.0F != side[next] <= 0.0F) {
            float t = side[i] / (side[i] - side[next]);
            outX[count] = xs[i] + (xs[next] - xs[i]) * t;
            outY[count++] = ys[i] + (ys[next] - ys[i]) * t;
         }
      }
      return new float[][]{java.util.Arrays.copyOf(outX, count), java.util.Arrays.copyOf(outY, count)};
   }

   private void addShard(float[] xs, float[] ys, float[][] body) {
      Shard shard = new Shard();
      for (int i = 0; i < xs.length; i++) {
         shard.homeX += xs[i] / xs.length;
         shard.homeY += ys[i] / xs.length;
      }
      shard.x = new float[xs.length];
      shard.y = new float[xs.length];
      shard.rim = new boolean[xs.length];
      for (int i = 0; i < xs.length; i++) {
         int next = (i + 1) % xs.length;
         shard.x[i] = xs[i] - shard.homeX;
         shard.y[i] = ys[i] - shard.homeY;
         shard.rim[i] = this.onBorder((xs[i] + xs[next]) / 2.0F, (ys[i] + ys[next]) / 2.0F, body);
         shard.size = Math.max(shard.size, (float) Math.hypot(shard.x[i], shard.y[i]));
      }
      this.launch(shard, 1.0F);
      this.shards.add(shard);
   }

   private boolean onBorder(float x, float y, float[][] body) {
      float near = 1.0E-3F * this.plane.unit;
      for (int i = 0; i < body[0].length; i++) {
         int next = (i + 1) % body[0].length;
         float ax = body[0][i];
         float ay = body[1][i];
         float ex = body[0][next] - ax;
         float ey = body[1][next] - ay;
         float length = (float) Math.hypot(ex, ey);
         if (length > 0.0F && Math.abs((x - ax) * ey - (y - ay) * ex) / length < near) {
            return true;
         }
      }
      return false;
   }

   /** Мелкая крошка, которая вылетает из трещин. */
   private void addSplinters() {
      for (int i = 0; i < SPLINTERS; i++) {
         float spread = this.random.nextFloat();
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         float distance = spread * spread * this.reach;
         Shard shard = new Shard();
         shard.splinter = true;
         shard.homeX = this.plane.focusX + (float) Math.cos(angle) * distance;
         shard.homeY = this.plane.focusY + (float) Math.sin(angle) * distance;
         if (shard.homeX < this.plane.left || shard.homeX > this.plane.right
            || shard.homeY < this.plane.bottom || shard.homeY > this.plane.top) {
            continue;
         }
         shard.size = (0.008F + 0.02F * this.random.nextFloat()) * this.plane.unit;
         shard.x = new float[3];
         shard.y = new float[3];
         shard.rim = new boolean[3];
         double turn = this.random.nextDouble() * Math.PI * 2.0;
         for (int k = 0; k < 3; k++) {
            float length = shard.size * (0.45F + 0.55F * this.random.nextFloat());
            shard.x[k] = (float) Math.cos(turn + Math.PI * 2.0 * k / 3.0) * length;
            shard.y[k] = (float) Math.sin(turn + Math.PI * 2.0 * k / 3.0) * length;
         }
         this.launch(shard, 1.7F);
         this.shards.add(shard);
      }
   }

   private void launch(Shard shard, float power) {
      float unit = this.plane.unit;
      float dx = shard.homeX - this.plane.focusX;
      float dy = shard.homeY - this.plane.focusY;
      float distance = Math.max(1.0E-4F, (float) Math.hypot(dx, dy));
      float impact = (float) Math.exp(-distance / (0.75F * unit));
      float outward = (0.35F + 1.7F * impact) * (0.7F + 0.6F * this.random.nextFloat()) * power * unit;
      float toward = ((0.15F + 1.5F * impact) * (0.35F + 0.9F * this.random.nextFloat()) + this.around(0.4F)) * power * unit;
      shard.position.set(shard.homeX, shard.homeY, 0.0F);
      shard.speed.set(dx / distance * outward, dy / distance * outward, toward)
         .fma(-(0.25F + 0.55F * this.random.nextFloat()) * unit, this.plane.down);
      // Осколок опрокидывается от удара наружу, плюс своё случайное вращение.
      shard.spin.set(-dy / distance, dx / distance, 0.0F).mul(1.2F + 5.0F * impact)
         .add(this.around(2.2F), this.around(2.2F), this.around(1.4F)).mul(power);
      shard.release = 0.17F * distance / this.reach + 0.05F * this.random.nextFloat();
      shard.lift = (0.006F + 0.012F * this.random.nextFloat()) * unit;
      shard.fadeShift = this.random.nextFloat();
      shard.floorLevel = this.plane.heightOf(shard.position) - this.floor.distance(shard.position);
   }

   private float around(float spread) {
      return (this.random.nextFloat() * 2.0F - 1.0F) * spread;
   }

   /* ---------------------------------- движение ---------------------------------- */

   private void simulate(float seconds) {
      float passed = seconds - this.simulated;
      if (passed <= 0.0F) {
         return;
      }
      int steps = Math.min(60, (int) Math.ceil(passed / MAX_STEP));
      float step = passed / steps;
      for (int i = 0; i < steps; i++) {
         this.simulated += step;
         for (Shard shard : this.shards) {
            if (this.simulated >= shard.release) {
               this.move(shard, step);
            }
         }
      }
      this.simulated = seconds;
   }

   private void move(Shard shard, float step) {
      HologramPlane p = this.plane;
      shard.speed.fma(GRAVITY * p.unit * step, p.down).mul(1.0F - 0.3F * step);
      shard.position.fma(step, shard.speed);
      float spin = shard.spin.length();
      if (spin > 1.0E-3F) {
         this.turn.rotationAxis(spin * step, shard.spin.x / spin, shard.spin.y / spin, shard.spin.z / spin);
         shard.rotation.premul(this.turn).normalize();
      }
      if (shard.floorLevel == Float.NEGATIVE_INFINITY) {
         return;
      }

      shard.rotation.transform(this.normal.set(0.0F, 0.0F, 1.0F));
      float flat = this.normal.dot(p.down);
      float support = shard.lift + 0.6F * shard.size * (float) Math.sqrt(Math.max(0.0F, 1.0F - flat * flat));
      float height = p.heightOf(shard.position) - shard.floorLevel;
      if (shard.landed) {
         // Осколок ложится плашмя той стороной, к которой он ближе.
         this.point.set(p.down).mul(flat > 0.0F ? 1.0F : -1.0F);
         this.turn.rotationTo(this.normal, this.point);
         this.turn.slerp(this.still, (float) Math.exp(-8.0F * step));
         shard.rotation.premul(this.turn).normalize();
         shard.spin.mul((float) Math.exp(-9.0F * step));
      }
      if (height >= support) {
         return;
      }
      if (!shard.landed) {
         // За время полёта осколок мог сместиться за край блока: пол под ним уже другой.
         this.point.set(shard.position).fma(-(support - height) - 0.05F * p.unit, p.down);
         float level = p.heightOf(this.point) - this.floor.distance(this.point);
         if (level < shard.floorLevel - 0.05F * p.unit) {
            shard.floorLevel = level;
            return;
         }
         shard.landed = true;
         // От удара осколки разбегаются по полу, а не складываются в полосу под окном.
         this.point.set(this.around(1.0F), this.around(1.0F), this.around(1.0F)).fma(-this.point.dot(p.down), p.down);
         shard.speed.fma(0.9F * p.unit, this.point);
      }
      shard.position.fma(height - support, p.down);
      float falling = shard.speed.dot(p.down);
      if (falling > 0.0F) {
         shard.speed.fma(-falling * (falling > 1.1F * p.unit ? 1.28F : 1.0F), p.down);
      }
      shard.speed.mul((float) Math.exp(-5.0F * step));
   }

   /* ---------------------------------- отрисовка ---------------------------------- */

   @Override
   void draw(HologramMesh mesh, float ms, Vector3f eye) {
      if (ms < this.crackMs) {
         mesh.whole(1.0F, 1.0F);
         float front = this.reach * 1.2F * easeOut(ms / this.crackMs);
         for (Shard shard : this.shards) {
            if (!shard.splinter) {
               this.drawCracks(mesh, shard, front);
            }
         }
      } else {
         float after = ms - this.crackMs;
         this.simulate(after / 1000.0F);
         mesh.shadow(1.0F - after / 160.0F);
         for (Shard shard : this.shards) {
            shard.distance = shard.position.distance(eye);
         }
         this.shards.sort(Comparator.comparingDouble((Shard shard) -> shard.distance).reversed());
         for (Shard shard : this.shards) {
            this.drawShard(mesh, shard, after, eye);
         }
      }

      if (ms < FLASH_MS) {
         float left = 1.0F - ms / FLASH_MS;
         float size = this.plane.unit * (0.16F + 0.3F * easeOut(ms / FLASH_MS));
         mesh.glowRing(this.plane.focusX, this.plane.focusY, 0.01F * this.plane.unit, 0.0F, size, 0.75F * left * left, 0.0F,
            mix(0.85F, this.plane.accentR, 0.45F), mix(0.95F, this.plane.accentG, 0.45F), mix(1.0F, this.plane.accentB, 0.45F));
      }
   }

   private void drawCracks(HologramMesh mesh, Shard shard, float front) {
      int size = shard.x.length;
      for (int i = 0; i < size; i++) {
         if (shard.rim[i]) {
            continue;
         }
         int next = (i + 1) % size;
         float a = this.crack(shard, i, front);
         float b = this.crack(shard, next, front);
         if (a <= 0.0F && b <= 0.0F) {
            continue;
         }
         float innerA = 1.0F - this.edge(shard, i);
         float innerB = 1.0F - this.edge(shard, next);
         this.glass(mesh, shard.homeX + shard.x[i], shard.homeY + shard.y[i], 0.0F, a);
         this.glass(mesh, shard.homeX + shard.x[next], shard.homeY + shard.y[next], 0.0F, b);
         this.glass(mesh, shard.homeX + shard.x[next] * innerB, shard.homeY + shard.y[next] * innerB, 0.0F, 0.0F);
         this.glass(mesh, shard.homeX + shard.x[i] * innerA, shard.homeY + shard.y[i] * innerA, 0.0F, 0.0F);
      }
   }

   private float crack(Shard shard, int corner, float front) {
      float distance = (float) Math.hypot(shard.homeX + shard.x[corner] - this.plane.focusX,
         shard.homeY + shard.y[corner] - this.plane.focusY);
      return EDGE_LIGHT * smooth((front - distance) / (0.18F * this.reach));
   }

   /** Какую долю пути от угла к центру занимает светлая кромка. */
   private float edge(Shard shard, int corner) {
      float length = (float) Math.hypot(shard.x[corner], shard.y[corner]);
      return Math.min(0.4F, EDGE * this.plane.unit / Math.max(1.0E-5F, length));
   }

   private void glass(HologramMesh mesh, float x, float y, float z, float alpha) {
      mesh.solid(x, y, z, 0.78F * alpha, 0.93F * alpha, alpha, alpha * 0.75F);
   }

   private void drawShard(HologramMesh mesh, Shard shard, float after, Vector3f eye) {
      float unit = this.plane.unit;
      float flying = after / 1000.0F - shard.release;
      float moved = smooth(flying / 0.16F);
      if (shard.splinter && flying <= 0.0F) {
         return;
      }
      float fadeStart = this.lifeMs - this.fadeMs * (1.0F + 0.5F * shard.fadeShift);
      float alpha = 1.0F - smooth((after - fadeStart) / this.fadeMs);
      // Осколок у самого лица не должен закрывать собой весь экран.
      alpha *= mix(1.0F, clamp01((shard.distance - 0.25F * unit) / (0.6F * unit)), moved);
      if (alpha <= 0.003F) {
         return;
      }

      shard.rotation.transform(this.normal.set(0.0F, 0.0F, 1.0F));
      this.view.set(eye).sub(shard.position).normalize();
      boolean back = this.normal.dot(this.view) < 0.0F;
      if (back) {
         this.normal.negate();
      }
      this.half.set(LIGHT).add(this.view).normalize();
      float shine = (float) Math.pow(Math.max(0.0F, this.normal.dot(this.half)), 42.0) * 0.5F * moved * alpha;
      float light = mix(1.0F, (0.62F + 0.38F * Math.abs(this.normal.dot(LIGHT))) * (back ? 0.75F : 1.0F), moved);

      int size = shard.x.length;
      float[] px = new float[size];
      float[] py = new float[size];
      float[] pz = new float[size];
      for (int i = 0; i < size; i++) {
         shard.rotation.transform(this.point.set(shard.x[i], shard.y[i], 0.0F)).add(shard.position);
         px[i] = this.point.x;
         py[i] = this.point.y;
         pz[i] = this.point.z;
      }

      if (shard.splinter) {
         float tint = (0.35F + 0.4F * light) * alpha;
         for (int i = 0; i < 4; i++) {
            int corner = Math.min(i, 2);
            mesh.solid(px[corner], py[corner], pz[corner], 0.72F * tint + shine, 0.9F * tint + shine, tint + shine, tint * 0.7F);
         }
         return;
      }

      shard.rotation.transform(this.half.set(0.0F, 0.0F, -THICKNESS * unit));
      float side = 0.4F * moved * alpha;
      if (side > 0.003F) {
         for (int i = 0; i < size; i++) {
            int next = (i + 1) % size;
            this.glass(mesh, px[i], py[i], pz[i], side);
            this.glass(mesh, px[next], py[next], pz[next], side);
            this.glass(mesh, px[next] + this.half.x, py[next] + this.half.y, pz[next] + this.half.z, side * 0.5F);
            this.glass(mesh, px[i] + this.half.x, py[i] + this.half.y, pz[i] + this.half.z, side * 0.5F);
         }
      }

      for (int i = 1; i < size - 1; i += 2) {
         int last = Math.min(i + 2, size - 1);
         this.face(mesh, shard, px, py, pz, 0, light, alpha);
         this.face(mesh, shard, px, py, pz, i, light, alpha);
         this.face(mesh, shard, px, py, pz, i + 1, light, alpha);
         this.face(mesh, shard, px, py, pz, last, light, alpha);
      }
      if (shine > 0.004F) {
         for (int i = 1; i < size - 1; i += 2) {
            int last = Math.min(i + 2, size - 1);
            mesh.solid(px[0], py[0], pz[0], shine, shine, shine, 0.0F);
            mesh.solid(px[i], py[i], pz[i], shine, shine, shine, 0.0F);
            mesh.solid(px[i + 1], py[i + 1], pz[i + 1], shine, shine, shine, 0.0F);
            mesh.solid(px[last], py[last], pz[last], shine, shine, shine, 0.0F);
         }
      }

      float cx = shard.position.x;
      float cy = shard.position.y;
      float cz = shard.position.z;
      for (int i = 0; i < size; i++) {
         int next = (i + 1) % size;
         float bright = EDGE_LIGHT * alpha * (shard.rim[i] ? moved : 1.0F);
         float a = this.edge(shard, i);
         float b = this.edge(shard, next);
         this.glass(mesh, px[i], py[i], pz[i], bright);
         this.glass(mesh, px[next], py[next], pz[next], bright);
         this.glass(mesh, mix(px[next], cx, b), mix(py[next], cy, b), mix(pz[next], cz, b), 0.0F);
         this.glass(mesh, mix(px[i], cx, a), mix(py[i], cy, a), mix(pz[i], cz, a), 0.0F);
      }
   }

   private void face(HologramMesh mesh, Shard shard, float[] px, float[] py, float[] pz, int corner, float light, float alpha) {
      mesh.picture(px[corner], py[corner], pz[corner], shard.homeX + shard.x[corner], shard.homeY + shard.y[corner], light, alpha);
   }
}
