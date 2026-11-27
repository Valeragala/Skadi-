package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.core.MinecraftContext;

import it.unimi.dsi.fastutil.objects.Object2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Прогон будущих тиков локального игрока без отправки пакетов — порт
 * {@code SimulatedPlayer} из Relevant (Toshiba {@code Spooky2SimPlayer}).
 * Используется крит-системой spooky2 для предсказания, наступит ли в ближайшие
 * N тиков крит-окно ({@code fallDistance > 0, !onGround, velocity.y < 0}).
 */
public final class Spooky2SimPlayer implements MinecraftContext {
   private static final double STEP_HEIGHT = 0.5;

   public final Player player;
   public final Spooky2SimInput input;
   public Vec3 pos;
   public Vec3 velocity;
   public AABB boundingBox;
   public float yaw;
   public float pitch;
   public boolean sprinting;
   public float fallDistance;
   public int jumpingCooldown;
   public boolean isJumping;
   public boolean isFallFlying;
   public boolean onGround;
   public boolean horizontalCollision;
   public boolean verticalCollision;
   public boolean touchingWater;
   public boolean isSwimming;
   public boolean submergedInWater;
   private final boolean inLavaInitial;

   private final Object2DoubleMap<TagKey<Fluid>> fluidHeight;
   private final HashSet<TagKey<Fluid>> submergedFluidTag;

   private int simulatedTicks = 0;

   public Spooky2SimPlayer(Player player, Spooky2SimInput input, Vec3 pos, Vec3 velocity, AABB boundingBox,
                           float yaw, float pitch, boolean sprinting, float fallDistance, int jumpingCooldown,
                           boolean isJumping, boolean isFallFlying, boolean onGround, boolean horizontalCollision,
                           boolean verticalCollision, boolean touchingWater, boolean isSwimming, boolean submergedInWater,
                           boolean inLavaInitial,
                           Object2DoubleMap<TagKey<Fluid>> fluidHeight, HashSet<TagKey<Fluid>> submergedFluidTag) {
      this.player = player;
      this.input = input;
      this.pos = pos;
      this.velocity = velocity;
      this.boundingBox = boundingBox;
      this.yaw = yaw;
      this.pitch = pitch;
      this.sprinting = sprinting;
      this.fallDistance = fallDistance;
      this.jumpingCooldown = jumpingCooldown;
      this.isJumping = isJumping;
      this.isFallFlying = isFallFlying;
      this.onGround = onGround;
      this.horizontalCollision = horizontalCollision;
      this.verticalCollision = verticalCollision;
      this.touchingWater = touchingWater;
      this.isSwimming = isSwimming;
      this.submergedInWater = submergedInWater;
      this.inLavaInitial = inLavaInitial;
      this.fluidHeight = fluidHeight;
      this.submergedFluidTag = submergedFluidTag;
   }

   public static Spooky2SimPlayer simulateLocalPlayer(int ticks) {
      Spooky2SimPlayer simulated = fromClientPlayer(Spooky2SimInput.fromClientPlayer());
      for (int i = 0; i < ticks; i++) {
         simulated.tick();
      }
      return simulated;
   }

   public static Spooky2SimPlayer fromClientPlayer(Spooky2SimInput input) {
      Player player = f_11537.player;
      if (player == null) {
         return null;
      }
      int jumpCd = player.noJumpDelay;
      return new Spooky2SimPlayer(
            player,
            input,
            player.position(),
            player.getDeltaMovement(),
            player.getBoundingBox(),
            player.getYRot(),
            player.getXRot(),
            player.isSprinting(),
            (float) player.fallDistance,
            jumpCd,
            input.jumping,
            player.isFallFlying(),
            player.onGround(),
            player.horizontalCollision,
            player.verticalCollision,
            player.isInWater(),
            player.isSwimming(),
            player.isUnderWater(),
            player.isInLava(),
            new Object2DoubleArrayMap<>(),
            new HashSet<>()
      );
   }

   public Vec3 pos() {
      return this.pos;
   }

   public void tick() {
      this.simulatedTicks++;
      if (this.pos.y <= -70.0) {
         return;
      }
      if (f_11537.level == null) {
         return;
      }

      this.input.update();
      this.checkWaterState();
      this.updateSubmergedInWaterState();
      this.updateSwimming();

      if (this.jumpingCooldown > 0) {
         this.jumpingCooldown--;
      }

      this.isJumping = this.input.jumping;
      double newX = this.velocity.x;
      double newY = this.velocity.y;
      double newZ = this.velocity.z;
      if (Math.abs(this.velocity.x) < 0.003) {
         newX = 0.0;
      }
      if (Math.abs(this.velocity.y) < 0.003) {
         newY = 0.0;
      }
      if (Math.abs(this.velocity.z) < 0.003) {
         newZ = 0.0;
      }
      if (this.onGround) {
         this.isFallFlying = false;
      }

      this.velocity = new Vec3(newX, newY, newZ);

      if (this.isJumping) {
         double fluidLevel = this.isInLava() ? this.getFluidHeight(FluidTags.LAVA) : this.getFluidHeight(FluidTags.WATER);
         boolean inWater = this.isTouchingWater() && fluidLevel > 0.0;
         double swimHeight = this.getSwimHeight();
         if (inWater && (!this.onGround || fluidLevel > swimHeight)) {
            this.swimUpward();
         } else if (this.isInLava() && (!this.onGround || fluidLevel > swimHeight)) {
            this.swimUpward();
         } else if ((this.onGround || (inWater && fluidLevel <= swimHeight)) && this.jumpingCooldown == 0) {
            this.jump();
         }
      }

      float sidewaysSpeed = this.input.movementSideways * 0.98F;
      float forwardSpeed = this.input.movementForward * 0.98F;
      float upwardsSpeed = 0.0F;

      if (this.hasStatusEffect(MobEffects.SLOW_FALLING) || this.hasStatusEffect(MobEffects.LEVITATION)) {
         this.onLanding();
      }

      this.travel(new Vec3(sidewaysSpeed, upwardsSpeed, forwardSpeed));
   }

   private void travel(Vec3 movementInput) {
      if (this.isSwimming && !this.player.isPassenger()) {
         double rotY = this.getRotationVector().y;
         double swimAdjust = rotY < -0.2 ? 0.085 : 0.06;
         BlockPos posAbove = new BlockPos(Mth.floor(this.pos.x), Mth.floor(this.pos.y + 1.0 - 0.1), Mth.floor(this.pos.z));
         if (rotY <= 0.0 || this.input.jumping || !f_11537.level.getBlockState(posAbove).getFluidState().isEmpty()) {
            this.velocity = this.velocity.add(0.0, (rotY - this.velocity.y) * swimAdjust, 0.0);
         }
      }

      double beforeTravelVelocityY = this.velocity.y;
      double gravity = 0.08;
      boolean falling = this.velocity.y <= 0.0;
      if (this.velocity.y <= 0.0 && this.hasStatusEffect(MobEffects.SLOW_FALLING)) {
         gravity = 0.01;
         this.onLanding();
      }

      if (this.isTouchingWater() && this.player.isAffectedByFluids()) {
         double startY = this.pos.y;
         float waterDrag = this.isSprinting() ? 0.9F : 0.8F;
         float speed = 0.02F;
         float waterEfficiency = (float) this.player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
         if (!this.onGround) {
            waterEfficiency *= 0.5F;
         }
         if (waterEfficiency > 0.0F) {
            waterDrag += (0.54600006F - waterDrag) * waterEfficiency / 3.0F;
            speed += (this.getMovementSpeed() - speed) * waterEfficiency / 3.0F;
         }
         if (this.hasStatusEffect(MobEffects.DOLPHINS_GRACE)) {
            waterDrag = 0.96F;
         }

         this.updateVelocity(speed, movementInput);
         this.move(this.velocity);
         Vec3 tempVel = this.velocity;
         if (this.horizontalCollision && this.isClimbing()) {
            tempVel = new Vec3(tempVel.x, 0.2, tempVel.z);
         }

         this.velocity = tempVel.multiply(waterDrag, 0.8, waterDrag);
         Vec3 adjusted = this.applyFluidMovingSpeed(gravity, falling, this.velocity);
         this.velocity = adjusted;
         if (this.horizontalCollision && this.doesNotCollide(adjusted.x, adjusted.y + 0.6 - this.pos.y + startY, adjusted.z)) {
            this.velocity = new Vec3(adjusted.x, 0.3, adjusted.z);
         }
      } else if (this.isInLava() && this.player.isAffectedByFluids()) {
         this.travelInLava(movementInput, gravity, falling);
      } else if (this.isFallFlying) {
         this.travelFallFlying(gravity);
      } else {
         this.travelNormal(movementInput, gravity, falling, beforeTravelVelocityY);
      }
   }

   private void travelInLava(Vec3 movementInput, double gravity, boolean falling) {
      double startY = this.pos.y;
      this.updateVelocity(0.02F, movementInput);
      this.move(this.velocity);
      if (this.getFluidHeight(FluidTags.LAVA) <= this.getSwimHeight()) {
         this.velocity = this.velocity.multiply(0.5, 0.8, 0.5);
         this.velocity = this.applyFluidMovingSpeed(gravity, falling, this.velocity);
      } else {
         this.velocity = this.velocity.scale(0.5);
      }

      if (!this.player.isNoGravity()) {
         this.velocity = this.velocity.add(0.0, -gravity / 4.0, 0.0);
      }

      if (this.horizontalCollision && this.doesNotCollide(this.velocity.x, this.velocity.y + 0.6 - this.pos.y + startY, this.velocity.z)) {
         this.velocity = new Vec3(this.velocity.x, 0.3, this.velocity.z);
      }
   }

   private void travelFallFlying(double gravity) {
      Vec3 vel = this.velocity;
      if (vel.y > -0.5) {
         this.fallDistance = 1.0F;
      }

      Vec3 rotationVec = this.getRotationVector();
      float pitchRad = this.pitch * ((float) Math.PI / 180.0F);
      double horizontalLook = Math.sqrt(rotationVec.x * rotationVec.x + rotationVec.z * rotationVec.z);
      double horizontalSpeed = this.velocity.horizontalDistance();
      double rotationLen = rotationVec.length();
      float cosPitch = Mth.cos(pitchRad);
      cosPitch = (float) (cosPitch * (cosPitch * Math.min(1.0, rotationLen / 0.4)));
      vel = this.velocity.add(0.0, gravity * (-1.0 + cosPitch * 0.75), 0.0);
      if (vel.y < 0.0 && horizontalLook > 0.0) {
         double pull = vel.y * -0.1 * cosPitch;
         vel = vel.add(rotationVec.x * pull / horizontalLook, pull, rotationVec.z * pull / horizontalLook);
      }

      if (pitchRad < 0.0F && horizontalLook > 0.0) {
         double riseAdjust = horizontalSpeed * (-Mth.sin(pitchRad)) * 0.04;
         vel = vel.add(-rotationVec.x * riseAdjust / horizontalLook, riseAdjust * 3.2, -rotationVec.z * riseAdjust / horizontalLook);
      }

      if (horizontalLook > 0.0) {
         vel = vel.add(
               (rotationVec.x / horizontalLook * horizontalSpeed - vel.x) * 0.1,
               0.0,
               (rotationVec.z / horizontalLook * horizontalSpeed - vel.z) * 0.1
         );
      }

      this.velocity = vel.multiply(0.99, 0.98, 0.99);
      this.move(this.velocity);
   }

   private void travelNormal(Vec3 movementInput, double gravity, boolean falling, double beforeTravelVelocityY) {
      BlockPos blockPos = this.getVelocityAffectingPos();
      float slipperiness = f_11537.level.getBlockState(blockPos).getBlock().getFriction();
      float friction = this.onGround ? slipperiness * 0.91F : 0.91F;
      Vec3 afterInput = this.applyMovementInput(movementInput, slipperiness);
      double newY = afterInput.y;
      if (this.hasStatusEffect(MobEffects.LEVITATION)) {
         MobEffectInstance levitation = this.getStatusEffect(MobEffects.LEVITATION);
         if (levitation != null) {
            newY += (0.05 * (levitation.getAmplifier() + 1) - afterInput.y) * 0.2;
         }
      } else if (f_11537.level.isClientSide() && !f_11537.level.hasChunkAt(blockPos)) {
         newY = this.pos.y > f_11537.level.getMinY() ? -0.1 : 0.0;
      } else if (!this.player.isNoGravity()) {
         newY -= gravity;
      }

      this.velocity = new Vec3(afterInput.x * friction, newY * 0.9800000190734863, afterInput.z * friction);

      if (this.player.getAbilities().flying && !this.player.isPassenger()) {
         this.velocity = new Vec3(this.velocity.x, beforeTravelVelocityY * 0.6, this.velocity.z);
         this.onLanding();
      }
   }

   private Vec3 applyMovementInput(Vec3 movementInput, float slipperiness) {
      this.updateVelocity(this.getMovementSpeed(slipperiness), movementInput);
      this.velocity = this.applyClimbingSpeed(this.velocity);
      this.move(this.velocity);
      Vec3 result = this.velocity;
      BlockPos posBlock = this.posToBlockPos(this.pos);
      BlockState state = this.getState(posBlock);
      if ((this.horizontalCollision || this.isJumping)
            && (this.isClimbing()
            || state != null && state.is(Blocks.POWDER_SNOW) && PowderSnowBlock.canEntityWalkOnPowderSnow(this.player))) {
         result = new Vec3(result.x, 0.2, result.z);
      }
      return result;
   }

   /** Инлайн-порт Entity#applyFluidMovingSpeed (без widener). */
   private Vec3 applyFluidMovingSpeed(double gravity, boolean falling, Vec3 motion) {
      if (!this.player.isNoGravity() && !this.sprinting) {
         double y;
         if (falling && Math.abs(motion.y - 0.005) >= 0.003 && Math.abs(motion.y - gravity / 16.0) < 0.003) {
            y = -0.005;
         } else {
            y = motion.y - gravity / 16.0;
         }
         return new Vec3(motion.x, y, motion.z);
      }
      return motion;
   }

   private void updateVelocity(float speed, Vec3 movementInput) {
      Vec3 delta = movementInputToVelocity(movementInput, speed, this.yaw);
      this.velocity = this.velocity.add(delta);
   }

   private static Vec3 movementInputToVelocity(Vec3 movementInput, float speed, float yaw) {
      double lenSqr = movementInput.lengthSqr();
      if (lenSqr < 1.0E-7) {
         return Vec3.ZERO;
      }

      Vec3 normalized = (lenSqr > 1.0 ? movementInput.normalize() : movementInput).scale(speed);
      float sin = Mth.sin(yaw * ((float) Math.PI / 180.0F));
      float cos = Mth.cos(yaw * ((float) Math.PI / 180.0F));
      return new Vec3(normalized.x * cos - normalized.z * sin, normalized.y, normalized.z * cos + normalized.x * sin);
   }

   private float getMovementSpeed(float slipperiness) {
      return this.onGround
            ? this.getMovementSpeed() * (0.21600002F / (slipperiness * slipperiness * slipperiness))
            : this.getAirStrafingSpeed();
   }

   private float getAirStrafingSpeed() {
      float airSpeed = 0.02F;
      if (this.input.sprinting) {
         return airSpeed + 0.005999999865889549F;
      }
      return airSpeed;
   }

   private float getMovementSpeed() {
      return 0.10000000149011612F;
   }

   private void move(Vec3 movement) {
      Vec3 adjustedSneak = this.adjustMovementForSneaking(movement);
      Vec3 adjusted = this.adjustMovementForCollisions(adjustedSneak);
      if (adjusted.lengthSqr() > 1.0E-7) {
         this.pos = this.pos.add(adjusted);
         this.boundingBox = this.player.getDimensions(this.player.getPose()).makeBoundingBox(this.pos);
      }

      boolean xCollision = !Mth.equal(movement.x, adjusted.x);
      boolean zCollision = !Mth.equal(movement.z, adjusted.z);
      this.horizontalCollision = xCollision || zCollision;
      this.verticalCollision = movement.y != adjusted.y;
      this.onGround = this.verticalCollision && movement.y < 0.0;
      if (!this.isTouchingWater()) {
         this.checkWaterState();
      }

      if (this.onGround) {
         this.onLanding();
      } else if (movement.y < 0.0) {
         this.fallDistance -= (float) movement.y;
      }

      Vec3 currentVel = this.velocity;
      if (this.horizontalCollision || this.verticalCollision) {
         this.velocity = new Vec3(
               xCollision ? 0.0 : currentVel.x,
               this.onGround ? 0.0 : currentVel.y,
               zCollision ? 0.0 : currentVel.z
         );
      }
   }

   private Vec3 adjustMovementForCollisions(Vec3 movement) {
      AABB box = new AABB(-0.3, 0.0, -0.3, 0.3, 1.8, 0.3).move(this.pos);
      List<VoxelShape> collisionShapes = Collections.emptyList();
      Vec3 adjusted;
      if (movement.lengthSqr() == 0.0) {
         adjusted = movement;
      } else {
         adjusted = Entity.collideBoundingBox(this.player, movement, box, f_11537.level, collisionShapes);
      }

      boolean xCollide = movement.x != adjusted.x;
      boolean yCollide = movement.y != adjusted.y;
      boolean zCollide = movement.z != adjusted.z;
      boolean stepPossible = this.onGround || (yCollide && movement.y < 0.0);
      if (this.player.maxUpStep() > 0.0F && stepPossible && (xCollide || zCollide)) {
         Vec3 stepAdjust = Entity.collideBoundingBox(
               this.player,
               new Vec3(movement.x, this.player.maxUpStep(), movement.z),
               box,
               f_11537.level,
               collisionShapes
         );
         Vec3 stepOffset = Entity.collideBoundingBox(
               this.player,
               new Vec3(0.0, this.player.maxUpStep(), 0.0),
               box.expandTowards(movement.x, 0.0, movement.z),
               f_11537.level,
               collisionShapes
         );
         Vec3 combined = Entity.collideBoundingBox(
               this.player,
               new Vec3(movement.x, 0.0, movement.z),
               box.move(stepOffset),
               f_11537.level,
               collisionShapes
         ).add(stepOffset);
         if (stepOffset.y < this.player.maxUpStep() && combined.horizontalDistanceSqr() > stepAdjust.horizontalDistanceSqr()) {
            stepAdjust = combined;
         }

         if (stepAdjust.horizontalDistanceSqr() > adjusted.horizontalDistanceSqr()) {
            return stepAdjust.add(
                  Entity.collideBoundingBox(
                        this.player,
                        new Vec3(0.0, -stepAdjust.y + movement.y, 0.0),
                        box.move(stepAdjust),
                        f_11537.level,
                        collisionShapes
                  )
            );
         }
      }

      return adjusted;
   }

   private void onLanding() {
      this.fallDistance = 0.0F;
   }

   public void jump() {
      this.velocity = this.velocity.add(0.0, this.getJumpVelocity() - this.velocity.y, 0.0);
      if (this.isSprinting()) {
         float yawRad = (float) Math.toRadians(this.yaw);
         this.velocity = this.velocity.add(-Mth.sin(yawRad) * 0.2, 0.0, Mth.cos(yawRad) * 0.2);
      }
   }

   private Vec3 applyClimbingSpeed(Vec3 motion) {
      if (!this.isClimbing()) {
         return motion;
      }

      this.onLanding();
      double clampedX = Mth.clamp(motion.x, -0.15000000596046448, 0.15000000596046448);
      double clampedZ = Mth.clamp(motion.z, -0.15000000596046448, 0.15000000596046448);
      double clampedY = Math.max(motion.y, -0.15000000596046448);
      if (clampedY < 0.0 && !this.getState(this.posToBlockPos(this.pos)).is(Blocks.SCAFFOLDING)
            && this.player.isSuppressingSlidingDownLadder()) {
         clampedY = 0.0;
      }

      return new Vec3(clampedX, clampedY, clampedZ);
   }

   public boolean isClimbing() {
      BlockPos posBlock = this.posToBlockPos(this.pos);
      BlockState state = this.getState(posBlock);
      if (state.is(BlockTags.CLIMBABLE)) {
         return true;
      }

      return state.getBlock() instanceof TrapDoorBlock && this.canEnterTrapdoor(posBlock, state);
   }

   private boolean canEnterTrapdoor(BlockPos pos, BlockState state) {
      if (!state.getValue(TrapDoorBlock.OPEN)) {
         return false;
      }

      BlockState below = f_11537.level.getBlockState(pos.below());
      return below.is(Blocks.LADDER) && below.getValue(LadderBlock.FACING).equals(state.getValue(TrapDoorBlock.FACING));
   }

   private Vec3 adjustMovementForSneaking(Vec3 movement) {
      if (movement.y <= 0.0 && this.canStepOff()) {
         double dx = movement.x;
         double dz = movement.z;
         double step = 0.05;
         while (dx != 0.0 && f_11537.level.noCollision(this.player, this.boundingBox.move(dx, -STEP_HEIGHT, 0.0))) {
            if (dx < step && dx >= -step) {
               dx = 0.0;
               break;
            }
            dx += dx > 0.0 ? -step : step;
         }

         while (dz != 0.0 && f_11537.level.noCollision(this.player, this.boundingBox.move(0.0, -STEP_HEIGHT, dz))) {
            if (dz < step && dz >= -step) {
               dz = 0.0;
               break;
            }
            dz += dz > 0.0 ? -step : step;
         }

         while (dx != 0.0 && dz != 0.0 && f_11537.level.noCollision(this.player, this.boundingBox.move(dx, -STEP_HEIGHT, dz))) {
            dx = dx < step && dx >= -step ? 0.0 : (dx > 0.0 ? dx - step : dx + step);
            if (dz < step && dz >= -step) {
               dz = 0.0;
               break;
            }
            dz += dz > 0.0 ? -step : step;
         }

         if (this.shouldClipAtLedge()) {
            movement = new Vec3(dx, movement.y, dz);
         }
      }

      return movement;
   }

   protected boolean shouldClipAtLedge() {
      return this.input.sneaking || this.input.forceSafeWalk;
   }

   private boolean canStepOff() {
      return this.onGround
            || this.fallDistance < STEP_HEIGHT
            && !f_11537.level.noCollision(this.player, this.boundingBox.move(0.0, this.fallDistance - STEP_HEIGHT, 0.0));
   }

   private boolean isSprinting() {
      return this.sprinting;
   }

   private float getJumpVelocity() {
      return 0.42F * this.getJumpVelocityMultiplier() + this.getJumpBoostVelocityModifier();
   }

   private float getJumpBoostVelocityModifier() {
      if (this.hasStatusEffect(MobEffects.JUMP_BOOST)) {
         MobEffectInstance boost = this.getStatusEffect(MobEffects.JUMP_BOOST);
         if (boost != null) {
            return 0.1F * (boost.getAmplifier() + 1);
         }
      }
      return 0.0F;
   }

   private float getJumpVelocityMultiplier() {
      float onBlock = 0.0F;
      Block block = this.getState(this.posToBlockPos(this.pos)).getBlock();
      if (block != null) {
         onBlock = block.getJumpFactor();
      }

      float fromBelow = 0.0F;
      Block blockBelow = this.getState(this.getVelocityAffectingPos()).getBlock();
      if (blockBelow != null) {
         fromBelow = blockBelow.getJumpFactor();
      }

      return onBlock == 1.0F ? fromBelow : onBlock;
   }

   private boolean doesNotCollide(double offsetX, double offsetY, double offsetZ) {
      return this.doesNotCollide(this.boundingBox.move(offsetX, offsetY, offsetZ));
   }

   private boolean doesNotCollide(AABB box) {
      return f_11537.level.noCollision(this.player, box) && !f_11537.level.containsAnyLiquid(box);
   }

   private void swimUpward() {
      this.velocity = this.velocity.add(0.0, 0.03999999910593033, 0.0);
   }

   private BlockPos getVelocityAffectingPos() {
      return BlockPos.containing(this.pos.x, this.boundingBox.minY - 0.5000001, this.pos.z);
   }

   private double getSwimHeight() {
      return this.player.getEyeHeight(Pose.STANDING) < 0.4F ? 0.0 : 0.4;
   }

   private boolean isTouchingWater() {
      return this.touchingWater;
   }

   public boolean isInLava() {
      return this.fluidHeight.getDouble(FluidTags.LAVA) > 0.0 || (this.simulatedTicks == 0 && this.inLavaInitial);
   }

   private void checkWaterState() {
      if (this.updateMovementInFluid(FluidTags.WATER, 0.014)) {
         this.onLanding();
         this.touchingWater = true;
      } else {
         this.touchingWater = false;
      }
   }

   private void updateSwimming() {
      if (this.isSwimming) {
         this.isSwimming = this.isSprinting() && this.isTouchingWater() && !this.player.isPassenger();
      } else {
         this.isSwimming = this.isSprinting()
               && this.isSubmergedInWater()
               && !this.player.isPassenger()
               && f_11537.level.getFluidState(this.posToBlockPos(this.pos)).is(FluidTags.WATER);
      }
   }

   private void updateSubmergedInWaterState() {
      this.submergedInWater = this.submergedFluidTag.contains(FluidTags.WATER);
      this.submergedFluidTag.clear();
      double eyeLevel = this.getEyeY() - 0.1111111119389534;
      BlockPos posEye = BlockPos.containing(this.pos.x, eyeLevel, this.pos.z);
      FluidState fluidState = f_11537.level.getFluidState(posEye);
      double height = posEye.getY() + fluidState.getHeight(f_11537.level, posEye);
      if (height > eyeLevel) {
         this.submergedFluidTag.addAll(fluidState.tags().toList());
      }
   }

   private double getEyeY() {
      return this.pos.y + this.player.getEyeHeight(Pose.STANDING);
   }

   public boolean isSubmergedInWater() {
      return this.submergedInWater && this.isTouchingWater();
   }

   private double getFluidHeight(TagKey<Fluid> tag) {
      return this.fluidHeight.getDouble(tag);
   }

   private boolean updateMovementInFluid(TagKey<Fluid> tag, double speed) {
      if (this.isRegionUnloaded()) {
         return false;
      }

      AABB box = this.boundingBox.deflate(0.001);
      int minX = Mth.floor(box.minX);
      int maxX = Mth.ceil(box.maxX);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.ceil(box.maxY);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.ceil(box.maxZ);
      double maxFluidHeight = 0.0;
      boolean foundFluid = false;
      Vec3 fluidVelocity = Vec3.ZERO;
      int count = 0;
      BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

      for (int x = minX; x < maxX; x++) {
         for (int y = minY; y < maxY; y++) {
            for (int z = minZ; z < maxZ; z++) {
               mutable.set(x, y, z);
               FluidState fluidState = f_11537.level.getFluidState(mutable);
               if (fluidState.is(tag)) {
                  double topOfFluid = y + fluidState.getHeight(f_11537.level, mutable);
                  if (topOfFluid >= box.minY) {
                     foundFluid = true;
                     maxFluidHeight = Math.max(topOfFluid - box.minY, maxFluidHeight);
                     Vec3 velocityHere = fluidState.getFlow(f_11537.level, mutable);
                     if (maxFluidHeight < 0.4) {
                        velocityHere = velocityHere.scale(maxFluidHeight);
                     }
                     fluidVelocity = fluidVelocity.add(velocityHere);
                     count++;
                  }
               }
            }
         }
      }

      if (fluidVelocity.length() > 0.0) {
         if (count > 0) {
            fluidVelocity = fluidVelocity.scale(1.0 / count);
         }

         fluidVelocity = fluidVelocity.scale(speed);
         if (Math.abs(this.velocity.x) < 0.003 && Math.abs(this.velocity.z) < 0.003 && fluidVelocity.length() < 0.0045) {
            fluidVelocity = fluidVelocity.normalize().scale(0.0045);
         }

         this.velocity = this.velocity.add(fluidVelocity);
      }

      this.fluidHeight.put(tag, maxFluidHeight);
      return foundFluid;
   }

   private boolean isRegionUnloaded() {
      AABB box = this.boundingBox.inflate(1.0);
      int minX = Mth.floor(box.minX);
      int maxX = Mth.ceil(box.maxX);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.ceil(box.maxZ);
      return !f_11537.level.hasChunksAt(minX, minZ, maxX, maxZ);
   }

   private Vec3 getRotationVector() {
      return this.getRotationVector(this.pitch, this.yaw);
   }

   private Vec3 getRotationVector(float pitch, float yaw) {
      float pitchRad = (float) (pitch * Math.PI / 180.0);
      float negYawRad = (float) (-yaw * Math.PI / 180.0);
      float cosYaw = Mth.cos(negYawRad);
      float sinYaw = Mth.sin(negYawRad);
      float cosPitch = Mth.cos(pitchRad);
      float sinPitch = Mth.sin(pitchRad);
      return new Vec3(sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
   }

   public boolean hasStatusEffect(Holder<MobEffect> effect) {
      MobEffectInstance instance = this.player.getEffect(effect);
      return instance != null && instance.getDuration() >= this.simulatedTicks;
   }

   private MobEffectInstance getStatusEffect(Holder<MobEffect> effect) {
      MobEffectInstance instance = this.player.getEffect(effect);
      if (instance == null || instance.getDuration() < this.simulatedTicks) {
         return null;
      }
      return instance;
   }

   public double getAttributeValue(Holder<Attribute> attribute) {
      return this.player.getAttributeValue(attribute);
   }

   public BlockPos posToBlockPos(Vec3 pos) {
      return new BlockPos(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
   }

   public BlockState getState(BlockPos pos) {
      return f_11537.level.getBlockState(pos);
   }
}
