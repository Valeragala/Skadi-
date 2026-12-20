package dev.dimasik.client.system.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.visual.AmbienceUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the area or the trajectory a helper item would cover: ported from the VoidCore server helper
 * (radius ring, cage cube, plast wall) plus the thrown-potion arc from its projectile tracer.
 * One instance per rendered frame: it keeps that frame's buffers and partial tick.
 */
public final class ItemAreaPreview implements MinecraftContext {
   private static final int ARC_STEPS = 160;
   private static final double ARC_DRAG = 0.99;
   private static final float LANDING_RADIUS = 0.45F;
   private static final int RING_SEGMENTS = 40;

   private final PoseStack poses;
   private final Vec3 camera;
   private final VertexConsumer lines;
   private final VertexConsumer quads;
   private final float partial;

   public ItemAreaPreview(AimAssistEvent3 event) {
      this.poses = event.m_5006();
      this.camera = event.m_5010();
      this.lines = event.m_5008().m_881(AimAssistComponent.f_3816);
      this.quads = event.m_5008().m_881(AimAssistComponent.f_3818);
      this.partial = event.m_5004();
   }

   // ------------------------------------------------------------------ shapes

   /** Ring of block-sized boxes along the edge of a radius around the player. */
   public void radius(float radius, int line, int fill) {
      LocalPlayer player = f_11537.player;
      if (player == null || radius <= 0.0F) {
         return;
      }
      Vec3 center = player.getPosition(this.partial);
      boolean target = enemyAround(player.position(), radius);
      int ringLine = target ? alertColor() : line;
      int ringFill = target ? AmbienceUtils.m_2306(alertColor(), alpha(fill) / 255.0F) : fill;
      int limit = (int)Math.ceil(radius) + 1;

      for (int dx = -limit; dx <= limit; dx++) {
         for (int dz = -limit; dz <= limit; dz++) {
            boolean inside = false;
            boolean outside = false;

            for (double ox = -0.5; ox <= 0.5; ox += 1.0) {
               for (double oz = -0.5; oz <= 0.5; oz += 1.0) {
                  double offsetX = dx + ox;
                  double offsetZ = dz + oz;
                  if (Math.sqrt(offsetX * offsetX + offsetZ * offsetZ) <= radius) {
                     inside = true;
                  } else {
                     outside = true;
                  }
               }
            }

            if (inside && outside) {
               double x = center.x + dx;
               double z = center.z + dz;
               this.box(new AABB(x - 0.5, center.y, z - 0.5, x + 0.5, center.y + 1.0, z + 0.5), ringLine, ringFill);
            }
         }
      }
   }

   /** The cage a trap item builds around the player. */
   public void cube(float size, int line, int fill) {
      LocalPlayer player = f_11537.player;
      if (player == null) {
         return;
      }
      AABB box = new AABB(player.blockPosition().above()).move(this.smooth()).inflate(size);
      this.marked(box, line, fill);
   }

   /** The wall a plast item builds, following where the player looks. */
   public void plast(int line, int fill) {
      LocalPlayer player = f_11537.player;
      if (player == null) {
         return;
      }
      BlockPos self = player.blockPosition();
      Vec3 smooth = this.smooth();
      float yaw = Mth.wrapDegrees(player.getYRot());

      if (Math.abs(player.getXRot()) > 60.0F) {
         BlockPos anchor = self.above().relative(player.getDirection(), 3);
         this.wall(anchor.east(3).south(3).below(), anchor.west(2).north(2).above(), smooth, line, fill);
      } else if (yaw <= -157.5F || yaw >= 157.5F) {
         BlockPos anchor = self.north(3).above();
         this.wall(anchor.below(2).east(3), anchor.above(3).west(2).south(2), smooth, line, fill);
      } else if (yaw <= -112.5F) {
         this.sidePlast(self.east(5).south().below(), smooth, line, fill, -1, true);
      } else if (yaw <= -67.5F) {
         BlockPos anchor = self.east(2).above();
         this.wall(anchor.below(2).south(3), anchor.above(3).north(2).east(2), smooth, line, fill);
      } else if (yaw <= -22.5F) {
         this.sidePlast(self.east(5).below(), smooth, line, fill, 1, false);
      } else if (yaw <= 22.5F) {
         BlockPos anchor = self.south(2).above();
         this.wall(anchor.below(2).east(3), anchor.above(3).west(2).south(2), smooth, line, fill);
      } else if (yaw <= 67.5F) {
         this.sidePlast(self.west(4).below(), smooth, line, fill, 1, true);
      } else if (yaw <= 112.5F) {
         BlockPos anchor = self.west(3).above();
         this.wall(anchor.below(2).south(3), anchor.above(3).north(2).east(2), smooth, line, fill);
      } else if (yaw <= 157.5F) {
         this.sidePlast(self.west(4).south().below(), smooth, line, fill, -1, false);
      }
   }

   /**
    * The flight path of a thrown item plus where it lands.
    *
    * @param speed       launch speed, 0.5 for a splash potion
    * @param gravity     per-tick drop, 0.05 for a splash potion
    * @param pitchOffset degrees added to the view pitch, -20 for a splash potion
    * @param splash      radius of the cloud on impact, 0 to skip it
    */
   public void arc(double speed, double gravity, float pitchOffset, float splash, int line, int fill) {
      LocalPlayer player = f_11537.player;
      if (player == null || f_11537.level == null) {
         return;
      }
      float pitch = Mth.lerp(this.partial, player.xRotO, player.getXRot()) + pitchOffset;
      float yaw = Mth.rotLerp(this.partial, player.yRotO, player.getYRot());
      Vec3 position = player.getEyePosition(this.partial);
      Vec3 velocity = look(pitch, yaw).scale(speed);
      Vec3 landing = null;
      Direction face = Direction.UP;

      for (int step = 0; step < ARC_STEPS; step++) {
         Vec3 next = position.add(velocity);
         BlockHitResult clip = f_11537.level
            .clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
         int fade = AmbienceUtils.m_2306(line, 0.25F + 0.75F * step / ARC_STEPS);
         if (clip.getType() == HitResult.Type.BLOCK) {
            this.line(position, clip.getLocation(), fade);
            landing = clip.getLocation();
            face = clip.getDirection();
            break;
         }

         this.line(position, next, fade);
         velocity = new Vec3(velocity.x * ARC_DRAG, velocity.y - gravity, velocity.z * ARC_DRAG);
         position = next;
      }

      if (landing != null) {
         boolean target = splash > 0.0F && enemyAround(landing, splash);
         int marker = target ? alertColor() : line;
         this.ring(landing, face, LANDING_RADIUS, AmbienceUtils.m_2306(marker, 0.95F));
         if (splash > 0.0F) {
            this.ring(landing, face, splash, AmbienceUtils.m_2306(marker, 0.5F));
            this.spokes(landing, face, splash, AmbienceUtils.m_2306(marker, 0.18F));
         }
      }
   }

   // ------------------------------------------------------------------ targets

   public static int alertColor() {
      return AmbienceUtils.m_2303(0, 255, 0, 240.0);
   }

   public static boolean enemyInBox(AABB box) {
      if (f_11537.level == null || f_11537.player == null) {
         return false;
      }
      for (AbstractClientPlayer other : f_11537.level.players()) {
         if (other != f_11537.player
            && other.isAlive()
            && !other.isRemoved()
            && box.intersects(other.getBoundingBox())
            && !friend(other)) {
            return true;
         }
      }
      return false;
   }

   public static boolean enemyAround(Vec3 center, double radius) {
      if (f_11537.level == null || f_11537.player == null) {
         return false;
      }
      double squared = radius * radius;
      for (AbstractClientPlayer other : f_11537.level.players()) {
         if (other != f_11537.player
            && other.isAlive()
            && !other.isRemoved()
            && other.getBoundingBox().getCenter().distanceToSqr(center) <= squared
            && !friend(other)) {
            return true;
         }
      }
      return false;
   }

   private static boolean friend(AbstractClientPlayer player) {
      return DimasikClient.m_9057().m_9049().m_2804().m_2877(player.getGameProfile().name());
   }

   // ------------------------------------------------------------------ drawing

   public void box(AABB box, int line, int fill) {
      if (alpha(fill) > 0) {
         AimAssistUtils.m_6088(
            this.poses, this.quads, this.camera, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, fill, true
         );
      }
      if (alpha(line) > 0) {
         AimAssistUtils.m_6087(
            this.poses, this.lines, this.camera, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, line
         );
      }
   }

   private void marked(AABB box, int line, int fill) {
      boolean target = enemyInBox(box);
      this.box(box, target ? alertColor() : line, target ? AmbienceUtils.m_2306(alertColor(), alpha(fill) / 255.0F) : fill);
   }

   private void wall(BlockPos from, BlockPos to, Vec3 smooth, int line, int fill) {
      this.marked(new AABB(Vec3.atLowerCornerOf(from).add(smooth), Vec3.atLowerCornerOf(to).add(smooth)), line, fill);
   }

   private void sidePlast(BlockPos anchor, Vec3 smooth, int line, int fill, int step, boolean mirrored) {
      Vec3 origin = Vec3.atLowerCornerOf(anchor).add(smooth);
      int cross = AmbienceUtils.m_2306(line, 0.6F);
      double shift = mirrored ? step : -step;
      List<Vec3> outline = new ArrayList<>();
      Vec3 cursor = origin;

      outline.add(cursor);
      cursor = cursor.add(shift, 0.0, 0.0);
      outline.add(cursor);

      for (int i = 0; i < 4; i++) {
         cursor = cursor.add(0.0, 0.0, step);
         outline.add(cursor);
         cursor = cursor.add(shift, 0.0, 0.0);
         outline.add(cursor);
      }

      cursor = cursor.add(0.0, 0.0, step);
      outline.add(cursor);
      cursor = cursor.add(shift * -2.0, 0.0, 0.0);
      outline.add(cursor);

      for (int i = 0; i < 3; i++) {
         cursor = cursor.add(0.0, 0.0, -step);
         outline.add(cursor);
         cursor = cursor.add(-shift, 0.0, 0.0);
         outline.add(cursor);
      }

      outline.add(cursor.add(0.0, 0.0, step * -2.0));

      for (int i = 0; i < outline.size() - 1; i++) {
         Vec3 start = outline.get(i);
         Vec3 end = outline.get(i + 1);
         Vec3 startTop = start.add(0.0, 5.0, 0.0);
         Vec3 endTop = end.add(0.0, 5.0, 0.0);
         this.line(start, end, line);
         this.line(startTop, endTop, line);
         this.quad(start, end, endTop, startTop, fill);
         this.quad(startTop, endTop, end, start, fill);
         this.line(start, endTop, cross);
         this.line(end, startTop, cross);
      }

      for (Vec3 point : outline) {
         this.line(point, point.add(0.0, 5.0, 0.0), line);
      }
   }

   private void ring(Vec3 center, Direction face, float radius, int color) {
      for (int i = 0; i < RING_SEGMENTS; i++) {
         Vec3 from = onFace(center, face, radius, 2.0 * Math.PI * i / RING_SEGMENTS);
         Vec3 to = onFace(center, face, radius, 2.0 * Math.PI * (i + 1) / RING_SEGMENTS);
         this.line(from, to, color);
      }
   }

   private void spokes(Vec3 center, Direction face, float radius, int color) {
      Vec3 middle = onFace(center, face, 0.0F, 0.0);
      for (int i = 0; i < 12; i++) {
         this.line(middle, onFace(center, face, radius, 2.0 * Math.PI * i / 12), color);
      }
   }

   private void line(Vec3 from, Vec3 to, int color) {
      if (alpha(color) == 0) {
         return;
      }
      AimAssistUtils.m_6090(
         this.poses.last(),
         this.lines,
         (float)(from.x - this.camera.x),
         (float)(from.y - this.camera.y),
         (float)(from.z - this.camera.z),
         (float)(to.x - this.camera.x),
         (float)(to.y - this.camera.y),
         (float)(to.z - this.camera.z),
         color
      );
   }

   private void quad(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color) {
      if (alpha(color) == 0) {
         return;
      }
      PoseStack.Pose pose = this.poses.last();
      this.vertex(pose, first, color);
      this.vertex(pose, second, color);
      this.vertex(pose, third, color);
      this.vertex(pose, fourth, color);
   }

   private void vertex(PoseStack.Pose pose, Vec3 point, int color) {
      this.quads
         .addVertex(pose, (float)(point.x - this.camera.x), (float)(point.y - this.camera.y), (float)(point.z - this.camera.z))
         .setColor(color);
   }

   // ------------------------------------------------------------------ helpers

   /** Offset that keeps block-aligned shapes moving smoothly while the player walks. */
   private Vec3 smooth() {
      LocalPlayer player = f_11537.player;
      BlockPos now = player.blockPosition();
      BlockPos before = BlockPos.containing(player.xo, player.yo, player.zo);
      return new Vec3(
         Mth.lerp((double)this.partial, before.getX(), now.getX()) - now.getX(),
         Mth.lerp((double)this.partial, before.getY(), now.getY()) - now.getY(),
         Mth.lerp((double)this.partial, before.getZ(), now.getZ()) - now.getZ()
      );
   }

   private static Vec3 look(float pitch, float yaw) {
      float pitchRad = (float)Math.toRadians(pitch);
      float yawRad = (float)Math.toRadians(yaw);
      float cosPitch = Mth.cos(pitchRad);
      return new Vec3(-Mth.sin(yawRad) * cosPitch, -Mth.sin(pitchRad), Mth.cos(yawRad) * cosPitch);
   }

   private static Vec3 onFace(Vec3 center, Direction face, float radius, double angle) {
      double cos = Math.cos(angle) * radius;
      double sin = Math.sin(angle) * radius;
      double offsetX = face.getStepX() * 0.02;
      double offsetY = face.getStepY() * 0.02;
      double offsetZ = face.getStepZ() * 0.02;
      return switch (face) {
         case UP, DOWN -> new Vec3(center.x + offsetX + cos, center.y + offsetY, center.z + offsetZ + sin);
         case NORTH, SOUTH -> new Vec3(center.x + offsetX + cos, center.y + offsetY + sin, center.z + offsetZ);
         case EAST, WEST -> new Vec3(center.x + offsetX, center.y + offsetY + sin, center.z + offsetZ + cos);
      };
   }

   private static int alpha(int color) {
      return color >>> 24;
   }
}
