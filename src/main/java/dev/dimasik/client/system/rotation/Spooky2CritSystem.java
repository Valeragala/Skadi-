package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.core.MinecraftContext;

import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Крит-система spooky2 — порт крит-логики SpookyTime из Relevant (Toshiba
 * {@code Spooky2CritSystem}). Отвечает за гейт «Только криты»,
 * рандом пропуска критов и защиты воды/зажимки.
 */
public final class Spooky2CritSystem implements MinecraftContext {
   // ── Конфиг (пушится из Aura каждый тик) ───────────────────────────────────
   public static boolean cfgOnlyCritical = false;
   public static float cfgCritRandom = 0.0F;

   private Spooky2CritSystem() {
   }

   public static void configure(boolean onlyCritical, float critRandom) {
      cfgOnlyCritical = onlyCritical;
      cfgCritRandom = critRandom;
   }

   /** Per-tick хук (совместимость с вызовом из Aura). */
   public static void tick() {
   }

   /** Обратная связь после удара. */
   public static void onAttack() {
   }

   /** Полный сброс. */
   public static void reset() {
   }

   /**
    * Главное решение: бить ли сейчас (крит-гейт SpookyTime). true — бить,
    * false — придержать (ждём крит-окно).
    */
   public static boolean shouldCritAttack() {
      if (f_11537.player == null) {
         return false;
      }
      // Вода: клиент/сервер расходятся, удар «над водой» уходит как крит.
      if (isOnWaterSurface()) {
         return false;
      }
      // Под водой / лава / лестница / паутина / левитация / slow-fall / слепота /
      // элитры / транспорт / полёт — крит физически невозможен → бьём обычным.
      if (isCritImpossible()) {
         return true;
      }
      try {
         return shouldCritAttackSim();
      } catch (Throwable t) {
         return reactiveCritDecision();
      }
   }

   private static boolean shouldCritAttackSim() {
      boolean lowCeilingMode = isLowCeiling() && !f_11537.player.isInWater();

      boolean canCrit;
      if (lowCeilingMode || cfgOnlyCritical) {
         canCrit = canCrit(0);
      } else {
         canCrit = canAttack(2);
      }

      if (canCrit) {
         float chance = cfgCritRandom;
         if (chance > 0.0F && ThreadLocalRandom.current().nextFloat() * 100.0F < chance) {
            return false;
         }
      }
      return canCrit;
   }

   private static boolean reactiveCritDecision() {
      if (f_11537.player == null) {
         return false;
      }
      boolean onGround = f_11537.player.onGround();
      double velY = f_11537.player.getDeltaMovement().y;
      boolean fall = f_11537.player.fallDistance > 0.0F;
      boolean critNow = !onGround && velY < 0.0 && fall;

      if (cfgOnlyCritical) {
         return critNow;
      }
      return true;
   }

   // ── CORE: canCrit / canAttack / crit-state ────────────────────────────────

   public static boolean canAttack(int ticks) {
      for (int i = 0; i <= ticks; i++) {
         if (canCrit(i)) {
            return true;
         }
      }
      return false;
   }

   public static boolean canCrit(int ticks) {
      Spooky2SimPlayer simulated = Spooky2SimPlayer.simulateLocalPlayer(ticks);
      if (simulated == null) {
         return false;
      }

      boolean spookyLowCeilingOverride = !cfgOnlyCritical
            && isLowCeiling()
            && !simulated.isSubmergedInWater()
            && !simulated.player.isInWater();
      if (spookyLowCeilingOverride) {
         return true;
      }

      if (cfgOnlyCritical && !hasMovementRestrictions(simulated)) {
         if (simulated.onGround && isLowCeiling() && !simulated.player.isInWater()) {
            return false;
         }
         return isPlayerInCriticalState(simulated, ticks);
      }

      if (isLowCeiling() && !simulated.isSubmergedInWater() && !simulated.player.isInWater()) {
         if (simulated.onGround) {
            return false;
         }
         return isPlayerInCriticalState(simulated, ticks);
      }

      return true;
   }

   private static boolean hasMovementRestrictions(Spooky2SimPlayer simulated) {
      return simulated.hasStatusEffect(MobEffects.BLINDNESS)
            || simulated.hasStatusEffect(MobEffects.LEVITATION)
            || isBoxInBlock(simulated.boundingBox.inflate(-1.0E-3), Blocks.COBWEB)
            || simulated.isSubmergedInWater()
            || simulated.isInLava()
            || simulated.isClimbing()
            || (!canChangeIntoPose(Pose.STANDING, simulated.pos) && !isLowCeiling())
            || simulated.player.getAbilities().flying;
   }

   private static boolean isPlayerInCriticalState(Spooky2SimPlayer simulated, int ticks) {
      Spooky2SimPlayer next = Spooky2SimPlayer.simulateLocalPlayer(ticks + 1);
      boolean fall = simulated.fallDistance > 0.0F
            && (simulated.fallDistance < 0.08F || next == null || !next.onGround);
      boolean lowCeiling = isLowCeiling() && simulated.fallDistance > 0.0F;
      boolean descending = simulated.velocity == null || simulated.velocity.y < 0.0;
      return !simulated.onGround && (fall && descending || lowCeiling);
   }

   // ── Защиты воды / зажимки (порт IdealHitUtils) ────────────────────────────

   /** Точный порт {@code IdealHitUtils.isLowCeiling} — детект «2-блочки». */
   public static boolean isLowCeiling() {
      if (f_11537.player == null || f_11537.level == null) {
         return false;
      }
      double topY = f_11537.player.getY() + f_11537.player.getBbHeight();
      double x = f_11537.player.getX();
      double z = f_11537.player.getZ();
      if (!f_11537.level.getBlockState(BlockPos.containing(x, topY + 0.01, z)).isAir()) {
         return true;
      }
      if (!f_11537.level.getBlockState(BlockPos.containing(x, topY + 0.33, z)).isAir()) {
         return true;
      }
      if (!f_11537.level.getBlockState(BlockPos.containing(x, topY + 0.42, z)).isAir()) {
         return true;
      }
      AABB box = f_11537.player.getBoundingBox();
      Vec3 adjusted33 = Entity.collideBoundingBox(
            f_11537.player, new Vec3(0.0, 0.33, 0.0), box, f_11537.level, Collections.emptyList()
      );
      if (adjusted33.y < 0.3) {
         return true;
      }
      Vec3 adjusted42 = Entity.collideBoundingBox(
            f_11537.player, new Vec3(0.0, 0.42, 0.0), box, f_11537.level, Collections.emptyList()
      );
      return adjusted42.y < 0.4;
   }

   public static boolean isInCobweb() {
      if (f_11537.player == null || f_11537.level == null) {
         return false;
      }
      AABB box = f_11537.player.getBoundingBox();
      return isBoxInBlock(box, Blocks.COBWEB);
   }

   public static boolean isCritImpossible() {
      if (f_11537.player == null) {
         return true;
      }
      return f_11537.player.onClimbable()
            || f_11537.player.isInLava()
            || f_11537.player.isSwimming()
            || f_11537.player.isInWater()
            || f_11537.player.hasEffect(MobEffects.LEVITATION)
            || f_11537.player.hasEffect(MobEffects.SLOW_FALLING)
            || f_11537.player.hasEffect(MobEffects.BLINDNESS)
            || isInCobweb()
            || f_11537.player.isFallFlying()
            || f_11537.player.isPassenger()
            || f_11537.player.getAbilities().flying;
   }

   public static boolean isOnWaterSurface() {
      if (f_11537.player == null || f_11537.level == null) {
         return false;
      }
      if (f_11537.player.isUnderWater()) {
         return false;
      }
      BlockPos posBelow = BlockPos.containing(f_11537.player.getX(), f_11537.player.getY() - 0.4, f_11537.player.getZ());
      if (f_11537.level.getBlockState(posBelow).is(Blocks.WATER)) {
         return true;
      }
      return f_11537.player.isInWater() && !f_11537.player.isSwimming();
   }

   private static boolean isBoxInBlock(AABB box, Block block) {
      if (f_11537.level == null) {
         return false;
      }
      for (BlockPos pos : BlockPos.betweenClosed(
            (int) Math.floor(box.minX), (int) Math.floor(box.minY), (int) Math.floor(box.minZ),
            (int) Math.floor(box.maxX), (int) Math.floor(box.maxY), (int) Math.floor(box.maxZ))) {
         if (f_11537.level.getBlockState(pos).is(block)) {
            return true;
         }
      }
      return false;
   }

   private static boolean canChangeIntoPose(Pose pose, Vec3 pos) {
      if (f_11537.player == null || f_11537.level == null) {
         return true;
      }
      AABB box = f_11537.player.getDimensions(pose).makeBoundingBox(pos).deflate(1.0E-7);
      return f_11537.level.noCollision(f_11537.player, box);
   }
}
