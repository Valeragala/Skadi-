package dev.dimasik.client.system.rotation.zenith;

import dev.dimasik.client.system.rotation.RotationSensitivity;
import java.io.IOException;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Runs Zenith's BcError model against a block face using the shared camera inference. */
public final class MiningAim {
   private static final String MODEL_PATH = "/models/bc_camera_err.json";

   private CompletableFuture<BcCameraNet> model;
   private ZenithCamera camera;
   private BlockPos target;
   private int turns;

   public void prepare() {
      if (model == null) {
         model = CompletableFuture.supplyAsync(MiningAim::loadModel);
      }
   }

   public void turn(LocalPlayer player, BlockPos pos, Vec3 point, boolean neural) {
      Vec3 eye = player.getEyePosition();
      Vec2 wanted = angles(eye, point);
      float yaw = player.getYRot();
      float pitch = player.getXRot();
      if (neural) {
         prepare();
         if (!model.isDone()) {
            return;
         }
         BcCameraNet net = model.getNow(null);
         if (net != null) {
            if (!pos.equals(target) || camera == null) {
               target = pos;
               camera = new ZenithCamera(net, new Random());
               turns = 0;
            }
            // Finish on the actual block face if the sampled turns leave the crosshair outside it.
            if (++turns <= 12) {
               Input input = player.input.keyPresses;
               int mask = inputMask(input);
               var sample = new BcCameraNet.TickSample();
               sample.playerX = eye.x;
               sample.playerY = eye.y - (input.shift() ? 1.27 : 1.62);
               sample.playerZ = eye.z;
               sample.yaw = yaw;
               sample.pitch = pitch;
               sample.onGround = player.onGround();
               sample.horizontalCollision = player.horizontalCollision;
               sample.inputMask = mask;
               sample.targetId = 0;
               sample.candidateCount = 1;
               sample.targetX = point.x;
               sample.targetY = point.y - 0.9;
               sample.targetZ = point.z;
               camera.tick(sample, mask, RotationSensitivity.minimumStep(), net.holdFraction);
               float[] result = camera.apply();
               if (result != null && Float.isFinite(result[0]) && Float.isFinite(result[1])) {
                  player.setYRot(result[0]);
                  player.setXRot(result[1]);
                  return;
               }
            }
         }
      }
      player.setYRot(yaw + Mth.wrapDegrees(wanted.y - yaw));
      player.setXRot(wanted.x);
   }

   public void clear() {
      if (camera != null) {
         camera = null;
         target = null;
      }
   }

   public static Vec2 angles(Vec3 origin, Vec3 point) {
      Vec3 delta = point.subtract(origin);
      return new Vec2((float)-Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())),
         (float)Math.toDegrees(Math.atan2(-delta.x, delta.z)));
   }

   private static int inputMask(Input input) {
      return (input.forward() ? 1 : 0) | (input.backward() ? 2 : 0) | (input.left() ? 4 : 0)
         | (input.right() ? 8 : 0) | (input.jump() ? 16 : 0) | (input.shift() ? 32 : 0)
         | (input.sprint() ? 64 : 0);
   }

   private static BcCameraNet loadModel() {
      try (var stream = MiningAim.class.getResourceAsStream(MODEL_PATH)) {
         if (stream == null) {
            throw new IOException("Missing " + MODEL_PATH);
         }
         return BcCameraNet.load(stream);
      } catch (IOException | RuntimeException failure) {
         LoggerFactory.getLogger(MiningAim.class).warn("Could not load AutoMineFT BcError; using instant aim", failure);
         return null;
      }
   }
}
