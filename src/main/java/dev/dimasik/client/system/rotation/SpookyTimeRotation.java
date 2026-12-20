package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.mixin.BossHealthOverlayMixin_2;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import org.joml.Vector2f;

/**
 * Порт ротации "SpookyTime" из Deluxe: {@code TimedAuraRotation} в обычном бою
 * и {@code ShieldBreaker} на PvP-аренах / при боссбаре с таймером.
 */
public final class SpookyTimeRotation extends RotationStrategy {
   private static final Pattern BOSS_TIMER = Pattern.compile("(\\d+)\\s*сек");

   private float snapCharge;
   private float heldYaw;
   private float heldPitch;
   private long snapMillis;
   private long holdMillis;
   private float yawVelocity;
   private float pitchVelocity;
   private float maxSpeed;
   private float speedRange;
   private float acceleration;
   private float pitchCoupling;
   private float deadZone;
   private long paramsMillis;
   private long paramsDuration;
   private long startMillis;
   private long onTargetMillis;
   private float onTargetFactor;
   private float heightFactor;
   private float offsetX;
   private float offsetZ;
   private LivingEntity lastTarget;

   public SpookyTimeRotation() {
      super(null, Speed.SLOW);
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f fallback) {
      if (this.f_25114 || f_11537.player == null || f_11537.level == null) {
         this.m_1801();
         return new Vector2f(fallback);
      }
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura == null ? null : aura.m_1114();
      if (target == null || !target.isAlive()) {
         this.m_1801();
         return new Vector2f(current);
      }
      if (target != this.lastTarget) {
         // Deluxe сбрасывает ротацию при выборе новой цели.
         this.m_1801();
         this.lastTarget = target;
      }

      Player player = f_11537.player;
      float reach = player.getMainHandItem().is(Items.MACE) ? 3.0F : Math.max(3.0F, aura.attackReach());
      boolean attackReady = aura.isReallyWorldAttackReady();
      return this.isPvpArenaOrBoss()
         ? this.shieldBreaker(current, aura, target, attackReady, reach)
         : this.timed(current, target, attackReady, reach);
   }

   private Vector2f timed(Vector2f current, LivingEntity target, boolean attackReady, float reach) {
      Player player = f_11537.player;
      long now = System.currentTimeMillis();
      boolean mace = !player.onGround() && player.getMainHandItem().is(Items.MACE);
      if (this.startMillis == 0L) {
         this.startMillis = now;
      }
      if (this.heightFactor == 0.0F) {
         this.heightFactor = rnd(0.24F, 0.72F);
      }
      if (now - this.paramsMillis > this.paramsDuration) {
         ThreadLocalRandom random = ThreadLocalRandom.current();
         this.paramsMillis = now;
         this.paramsDuration = (long)rnd(25.0F, 50.0F);
         this.maxSpeed = rnd(142.0F, 200.0F);
         this.speedRange = rnd(34.0F, 54.0F);
         this.acceleration = rnd(7.0F, 14.0F);
         this.pitchCoupling = rnd(0.04F, 0.12F) * (random.nextBoolean() ? 1.0F : -1.0F);
         this.deadZone = rnd(0.4F, 0.9F);
      }

      Vec3 eye = player.getEyePosition();
      AABB box = target.getBoundingBox();
      Vec3 direction = this.aimPoint(target, mace ? 1.0 : this.heightFactor, mace ? 0.0 : this.offsetX, mace ? 0.0 : this.offsetZ)
         .subtract(eye)
         .normalize();
      float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
      float pitch = (float)Mth.clamp(-Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z))), -90.0, 90.0);

      if (attackReady && distanceToBox(eye, box) < reach) {
         this.snapCharge = rnd(1.9F, 2.3F);
         this.snapMillis = now;
         this.holdMillis = (long)rnd(200.0F, 250.0F);
         this.heightFactor = rnd(0.54F, 0.72F);
         this.offsetX = rnd(-0.12F, 0.12F);
         this.offsetZ = rnd(-0.12F, 0.12F);
      }

      boolean snap = false;
      if (this.snapCharge > rnd(0.43F, 0.75F)) {
         snap = true;
         this.snapCharge = rnd(0.13F, 0.25F);
      }
      if (snap) {
         this.heldYaw = yaw;
         this.heldPitch = pitch;
      } else if (now - this.snapMillis < this.holdMillis) {
         yaw = this.heldYaw;
         pitch = this.heldPitch;
      }

      if (HitboxAimPoint.rayIntersection(eye, current, box, reach + 1.0).isPresent()) {
         if (this.onTargetMillis == 0L) {
            this.onTargetMillis = now;
         }
      } else {
         this.onTargetMillis = 0L;
      }
      float onTarget = Mth.clamp(((float)(this.onTargetMillis == 0L ? 0L : now - this.onTargetMillis) - 250.0F) / 300.0F, 0.0F, 1.0F);
      if (onTarget >= this.onTargetFactor) {
         this.onTargetFactor = onTarget;
      } else {
         this.onTargetFactor = this.onTargetFactor + (onTarget - this.onTargetFactor) * 4.0F;
      }

      float yawDelta = Mth.wrapDegrees(yaw - current.x);
      float pitchDelta = pitch - current.y;
      float distance = (float)Math.hypot(yawDelta, pitchDelta);
      float speed = this.maxSpeed
         * clampUnit(distance / this.speedRange)
         * Mth.lerp(Mth.clamp((float)(now - this.startMillis) / 220.0F, 0.0F, 1.0F), 0.78F, 1.0F)
         * (1.0F - clampUnit(this.onTargetFactor) * (mace ? 0.35F : 1.0F))
         * (snap ? 1.25F : 1.0F)
         * (mace ? 3.2F : 1.0F)
         * (player.swingTime > 0 && !mace ? 0.5F : 1.0F);
      float accel = this.acceleration * (snap ? 4.0F : 1.0F) * (mace ? 2.6F : 1.0F);
      float yawAccel = accel * (mace ? 0.6F : 1.2F);
      boolean intersecting = player.getBoundingBox().intersects(box);
      this.yawVelocity = this.yawVelocity
         + Mth.clamp(
            speed * (distance < 0.001F ? 0.0F : yawDelta / distance) * 1.25F / (intersecting ? 2.0F : 1.0F) - this.yawVelocity,
            -yawAccel,
            yawAccel
         );
      this.pitchVelocity = this.pitchVelocity
         + Mth.clamp(
            speed * (distance < 0.001F ? 0.0F : pitchDelta / distance) + this.yawVelocity * this.pitchCoupling - this.pitchVelocity,
            -accel * 0.68F,
            accel * 0.68F
         );
      this.yawVelocity = Mth.clamp(this.yawVelocity, -Math.abs(yawDelta), Math.abs(yawDelta));
      float coupled = Math.abs(this.yawVelocity * this.pitchCoupling);
      this.pitchVelocity = Mth.clamp(this.pitchVelocity, -Math.abs(pitchDelta) - coupled, Math.abs(pitchDelta) + coupled);
      if (distance < this.deadZone) {
         this.yawVelocity = this.pitchVelocity = 0.0F;
      }

      float yawSpeed = Math.min(Math.abs(this.yawVelocity), speedLimit(Math.abs(yawDelta), mace ? 0.6F : 1.0F, mace ? 1.0F : 1.5F))
         * (mace ? 3.4F : 1.0F);
      float pitchSpeed = Math.min(Math.abs(this.pitchVelocity), speedLimit(Math.abs(pitchDelta), mace ? 1.0F : 2.5F, mace ? 1.8F : 4.0F))
         * (mace ? 3.4F : 1.0F);
      return step(current, yaw, pitch, yawSpeed, pitchSpeed);
   }

   private Vector2f shieldBreaker(Vector2f current, Aura aura, LivingEntity target, boolean attackReady, float reach) {
      Player player = f_11537.player;
      ThreadLocalRandom random = ThreadLocalRandom.current();
      float yaw = current.x;
      float pitch = current.y;
      Vec3 eye = player.getEyePosition();
      AABB box = target.getBoundingBox();
      Vec3 center = box.getCenter();
      Vec3 lead = new Vec3(target.getX() - target.xOld, 0.0, target.getZ() - target.zOld)
         .subtract(player.getDeltaMovement().x, 0.0, player.getDeltaMovement().z)
         .scale(1.5);
      Vec3 aim = new Vec3(center.x, box.minY + box.getYsize() * 0.82, center.z).add(lead).subtract(eye);
      boolean above = aim.x * aim.x + aim.z * aim.z < 0.03F;
      double horizontal = Math.max(0.05, Math.hypot(aim.x, aim.z));
      float closeness = (float)Mth.clamp(horizontal / 2.0, 0.7, 1.0);
      Vec3 pitchAim = new Vec3(center.x, box.minY + box.getYsize() * 0.87, center.z).subtract(eye);
      float yawDelta = above ? 0.0F : Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-aim.x, aim.z)) - yaw);
      float pitchDelta = (float)(-Math.toDegrees(Math.atan2(pitchAim.y, Math.max(0.7, Math.hypot(pitchAim.x, pitchAim.z))))) - pitch;
      float halfWidth = (float)Math.toDegrees(Math.atan2(box.getXsize() * 0.5, horizontal));
      boolean charged = this.attackCharged(aura);
      boolean cooled = attackReady || charged;
      float cooldown = player.getAttackStrengthScale(0.5F);
      float wobbleScale = cooled ? 0.0F : 0.55F + 0.45F * cooldown + 0.2F;
      double time = System.currentTimeMillis() / 60.0;
      float wobbleYaw = ((float)(Math.cos(time * 0.7) + Math.sin(time * 1.7) * 0.5) * (halfWidth * 1.8F + 7.0F) + random.nextFloat(-4.0F, 4.0F))
         * wobbleScale;
      float wobblePitch = ((float)(Math.sin(time * 0.55) + Math.cos(time * 1.3) * 0.4) * 6.0F + random.nextFloat(-2.0F, 2.0F)) * wobbleScale;
      float gain = Mth.clamp(
         (cooled ? random.nextFloat(0.85F, 1.0F) : random.nextFloat(0.55F, 0.85F) * (1.0F - cooldown * 0.35F))
            * (1.0F + Math.min(Math.abs(yawDelta), 90.0F) / 300.0F)
            * closeness,
         0.1F,
         1.0F
      );
      float maxYawStep = random.nextFloat(55.0F, 80.0F) * closeness;
      float yawStep = Mth.clamp((yawDelta + wobbleYaw) * gain, -maxYawStep, maxYawStep);
      if (attackReady && !box.contains(eye)
         && HitboxAimPoint.rayIntersection(eye, new Vector2f(yaw + yawStep, pitch), box, reach + 1.0).isEmpty()) {
         yawStep = yawDelta;
      }

      float pitchStep = cooled
         ? pitchDelta * random.nextFloat(0.8F, 0.95F)
         : wobblePitch * 0.35F + pitchDelta * (Math.abs(pitchDelta) > 18.0F ? 0.3F : 0.15F);
      if (!attackReady && charged) {
         yawStep *= 0.35F;
         pitchStep *= 0.35F;
      }
      return step(current, yaw + yawStep, Mth.clamp(pitch + pitchStep, -89.0F, 89.0F), above ? 8.0F : 35.0F, 22.0F);
   }

   /** Deluxe {@code AttackController.hasAttackCooldown(-30)}: удар почти готов. */
   private boolean attackCharged(Aura aura) {
      Player player = f_11537.player;
      long ticksSinceAttack = (System.nanoTime() - aura.getLastAuraAttackNanos()) / 50_000_000L;
      boolean itemReady = !player.getCooldowns().isOnCooldown(player.getMainHandItem());
      if (player.fallDistance > 1.5) {
         return itemReady && ticksSinceAttack > 3L;
      }
      float charge = player.getAttackStrengthScale(1.1F);
      return player.getMainHandItem().is(Items.MACE) ? itemReady && charge >= 0.9F : charge >= 0.9F && ticksSinceAttack >= 10L;
   }

   private boolean isPvpArenaOrBoss() {
      Objective sidebar = f_11537.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
      if (sidebar != null) {
         String[] parts = sidebar.getDisplayName().getString().split("-");
         if (parts.length > 1 && parts[1].replaceAll("\\D", "").matches("70[24]")) {
            return true;
         }
      }
      if (!f_11537.level.dimension().identifier().getPath().equals("arenas") || f_11537.gui.hud == null) {
         return false;
      }
      for (LerpingBossEvent bar : ((BossHealthOverlayMixin_2)f_11537.gui.hud.getBossOverlay()).getBossBars().values()) {
         Matcher matcher = BOSS_TIMER.matcher(bar.getName().getString().replaceAll("(?i)§[0-9a-fk-or]", ""));
         if (bar.getProgress() > 0.05F && matcher.find() && Integer.parseInt(matcher.group(1)) / bar.getProgress() < 60.0F) {
            return true;
         }
      }
      return false;
   }

   /** Шаг как в Deluxe RotationManager: ограничение скорости + квантование под сенсу. */
   private static Vector2f step(Vector2f current, float yaw, float pitch, float yawSpeed, float pitchSpeed) {
      float yawDelta = Mth.wrapDegrees(yaw - current.x);
      float pitchDelta = pitch - current.y;
      float yawLimit = Math.min(Math.abs(yawDelta), yawSpeed);
      float pitchLimit = Math.min(Math.abs(pitchDelta), pitchSpeed);
      float newYaw = current.x + RotationSensitivity.quantize(Mth.clamp(yawDelta, -yawLimit, yawLimit));
      float newPitch = Mth.clamp(current.y + RotationSensitivity.quantize(Mth.clamp(pitchDelta, -pitchLimit, pitchLimit)), -90.0F, 90.0F);
      return new Vector2f(newYaw, newPitch);
   }

   private static float speedLimit(float delta, float min, float max) {
      return Math.max(RotationSensitivity.currentMinimumStep(), delta / Math.max(1.0F, rnd(min, max)));
   }

   private Vec3 aimPoint(LivingEntity target, double height, double x, double z) {
      double y = Mth.clamp(target.getBbHeight() * height, 0.1, Math.max(0.1, target.getBbHeight() - 0.1));
      return target.position().add(x, y, z);
   }

   private static double distanceToBox(Vec3 point, AABB box) {
      double x = Math.max(Math.max(box.minX - point.x, point.x - box.maxX), 0.0);
      double y = Math.max(Math.max(box.minY - point.y, point.y - box.maxY), 0.0);
      double z = Math.max(Math.max(box.minZ - point.z, point.z - box.maxZ), 0.0);
      return Math.sqrt(x * x + y * y + z * z);
   }

   private static float clampUnit(float value) {
      return Mth.clamp(value, 0.0F, 1.0F);
   }

   private static float rnd(float min, float max) {
      return min + ThreadLocalRandom.current().nextFloat() * (max - min);
   }

   @Override
   public void m_1801() {
      this.snapCharge = 0.0F;
      this.heldYaw = this.heldPitch = 0.0F;
      this.snapMillis = this.holdMillis = 0L;
      this.yawVelocity = this.pitchVelocity = 0.0F;
      this.paramsMillis = this.paramsDuration = 0L;
      this.startMillis = 0L;
      this.onTargetMillis = 0L;
      this.onTargetFactor = 0.0F;
      this.heightFactor = 0.0F;
      this.offsetX = this.offsetZ = 0.0F;
      this.lastTarget = null;
   }
}
