package dev.dimasik.client.system.bot.world;

import dev.dimasik.client.system.bot.net.BotPlayHandler;
import com.mojang.authlib.GameProfile;
import java.util.Objects;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientAvatarState;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.parrot.Parrot.Variant;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class BotPlayer extends Player implements ClientAvatarEntity {
   public final BotPlayHandler networkHandler;
   public final BotPlayHandler connection;
   private final ClientAvatarState renderState = new ClientAvatarState();
   public double lastX;
   public double lastBaseY;
   public double lastZ;
   public float lastYaw;
   public float lastPitch;
   public boolean lastOnGround;
   public boolean lastHorizontalCollision;
   public boolean inSneakingPose;
   public boolean lastSneaking;
   public boolean lastSprinting;
   public int ticksSinceLastPositionPacketSent;
   public boolean healthInitialized;
   public BotInput input = new BotInput();
   public Input lastPlayerInput = Input.EMPTY;
   public int debugMovePackets;
   public boolean loadedSent;
   public int clientPermissionLevel = 0;
   public boolean usingItem;
   public InteractionHand activeHand;
   public boolean riding;
   public boolean falling;
   public boolean lastJumpPressed;
   public int abilityResyncCountdown;
   private boolean loaded;
   public InteractionHand preferredHand = InteractionHand.MAIN_HAND;

   public BotPlayer(BotWorld var1, BotPlayHandler var2, boolean var3, boolean var4) {
      super(var1, var2.getProfile());
      this.networkHandler = var2;
      this.connection = var2;
      this.lastSneaking = var3;
      this.lastSprinting = var4;
      this.reapplyPosition();
   }

   public BotPlayer(BotWorld var1, GameProfile var2) {
      super(var1, var2);
      this.networkHandler = var1.connection;
      this.connection = var1.connection;
      this.reapplyPosition();
   }

   public BotWorld getBotWorld() {
      return this.getWorld();
   }

   public void syncPosition(double x, double y, double z, float yaw, float pitch) {
      this.setPos(x, y, z);
      this.setYRot(yaw);
      this.setXRot(pitch);
      this.setOldPosAndRot();
      this.xRotO = pitch;
      this.yRotO = yaw;
      this.lastX = x;
      this.lastBaseY = y;
      this.lastZ = z;
      this.lastYaw = yaw;
      this.lastPitch = pitch;
      this.ticksSinceLastPositionPacketSent = 0;
   }

   public BotWorld getWorld() {
      return (BotWorld)this.level();
   }

   public boolean isLoaded() {
      return this.loaded;
   }

   public void setLoaded(boolean loaded) {
      this.loaded = loaded;
   }

   @Override
   public GameType gameMode() {
      return this.connection.gameMode.getCurrentGameMode();
   }

   public void respawn() {
      this.connection.send(new ServerboundClientCommandPacket(Action.PERFORM_RESPAWN));
   }

   public void setGameMode(GameType mode) {
      if (this.connection != null && this.connection.gameMode != null) {
         this.connection.gameMode.setGameMode(mode);
      }
   }

   public GameType getGameMode() {
      return this.gameMode();
   }

   @Override
   public void heal(float amount) {
   }

   public void dismountVehicle() {
      this.removeVehicle();
      this.riding = false;
   }

   public float getPitch(float tickDelta) {
      return this.getXRot();
   }

   public float getYaw(float tickDelta) {
      return this.isPassenger() ? super.getYRot(tickDelta) : this.getYRot();
   }

   @Override
   public void tick() {
      this.setOldPosAndRot();
      this.reapplyPosition();
      this.tickCount++;
      if (!this.isLoaded()) {
         this.setLoaded(true);
      }

      this.input.tick();
      if (this.level().hasChunk(SectionPos.blockToSectionCoord(this.getBlockX()), SectionPos.blockToSectionCoord(this.getBlockZ()))) {
         this.processPortalCooldown();
         this.yHeadRotO = this.yHeadRot;
         this.yHeadRot = this.getYRot();
         this.yBodyRotO = this.yBodyRot;
         this.yBodyRot = this.getYRot();
         int chunkX = this.blockPosition().getX() >> 4;
         int chunkZ = this.blockPosition().getZ() >> 4;
         if (this.getWorld() != null
            && this.getWorld().getChunkSource() != null
            && this.getWorld().getChunkSource().chunks != null
            && (chunkX != this.getWorld().getChunkSource().chunks.centerChunkX || chunkZ != this.getWorld().getChunkSource().chunks.centerChunkZ)) {
            this.getWorld().getChunkSource().setChunkMapCenter(chunkX, chunkZ);
         }

         super.tick();
         if (!this.loadedSent
            && this.connection != null
            && !this.connection.isMuted()
            && this.level().hasChunk(SectionPos.blockToSectionCoord(this.getBlockX()), SectionPos.blockToSectionCoord(this.getBlockZ()))) {
            this.loadedSent = true;
            this.connection.send(new ServerboundPlayerLoadedPacket());
         }

         this.renderState.tick(this.position(), this.getDeltaMovement());
         this.calculateEntityAnimation(false);
         if (this.isPassenger()) {
            this.connection.send(new Rot(this.getYRot(), this.getXRot(), this.onGround(), this.horizontalCollision));
            Entity entity = this.getRootVehicle();
            if (entity != this && entity.isClientAuthoritative()) {
               this.connection.send(ServerboundMoveVehiclePacket.fromEntity(entity));
               this.sendSprintingPacket();
            }
         } else {
            this.sendMovementPackets();
         }
      }
   }

   public void sendMovementPackets() {
      if (!this.lastPlayerInput.equals(this.input.keyPresses)) {
         this.connection.send(new ServerboundPlayerInputPacket(this.input.keyPresses));
         this.lastPlayerInput = this.input.keyPresses;
      }

      this.sendSneakingPacket();
      this.sendSprintingPacket();
      double d0 = this.getX() - this.lastX;
      double d1 = this.getY() - this.lastBaseY;
      double d2 = this.getZ() - this.lastZ;
      double d3 = this.getYRot() - this.lastYaw;
      double d4 = this.getXRot() - this.lastPitch;
      this.ticksSinceLastPositionPacketSent++;
      boolean flag = Mth.lengthSquared(d0, d1, d2) > Mth.square(2.0E-4) || this.ticksSinceLastPositionPacketSent >= 20;
      boolean flag1 = d3 != 0.0 || d4 != 0.0;
      if (flag && flag1) {
         this.connection.send(new PosRot(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot(), this.onGround(), this.horizontalCollision));
      } else if (flag) {
         this.connection.send(new Pos(this.getX(), this.getY(), this.getZ(), this.onGround(), this.horizontalCollision));
      } else if (flag1) {
         this.connection.send(new Rot(this.getYRot(), this.getXRot(), this.onGround(), this.horizontalCollision));
      } else if (this.lastOnGround != this.onGround() || this.lastHorizontalCollision != this.horizontalCollision) {
         this.connection.send(new StatusOnly(this.onGround(), this.horizontalCollision));
      }

      if (flag) {
         this.debugMovePackets++;
         this.lastX = this.getX();
         this.lastBaseY = this.getY();
         this.lastZ = this.getZ();
         this.ticksSinceLastPositionPacketSent = 0;
      }

      if (flag1) {
         this.lastYaw = this.getYRot();
         this.lastPitch = this.getXRot();
      }

      this.lastOnGround = this.onGround();
      this.lastHorizontalCollision = this.horizontalCollision;
   }

   public final void sendSneakingPacket() {
      boolean flag = this.isShiftKeyDown();
      if (flag != this.lastSneaking) {
         this.lastSneaking = flag;
      }
   }

   public final void sendSprintingPacket() {
      boolean flag = this.isSprinting();
      if (flag != this.lastSprinting) {
         net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action action = flag
            ? net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_SPRINTING
            : net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING;
         this.connection.send(new ServerboundPlayerCommandPacket(this, action));
         this.lastSprinting = flag;
      }
   }

   public boolean dropSelectedItem(boolean var1) {
      net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action action = var1
         ? net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS
         : net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.DROP_ITEM;
      ItemStack itemstack = this.getInventory().removeFromSelected(var1);
      this.connection.send(new ServerboundPlayerActionPacket(action, BlockPos.ZERO, Direction.DOWN));
      return !itemstack.isEmpty();
   }

   public void swingHand(InteractionHand hand) {
      super.swing(hand, false);
      this.connection.send(new ServerboundSwingPacket(hand));
   }

   public void swing(InteractionHand hand) {
      this.swingHand(hand);
   }

   @Override
   public HumanoidArm getMainArm() {
      return HumanoidArm.RIGHT;
   }

   public HumanoidArm mainHand() {
      return this.getMainArm();
   }

   public void requestRespawn() {
      this.connection.send(new ServerboundClientCommandPacket(Action.PERFORM_RESPAWN));
   }

   public void closeHandledScreen() {
      this.closeContainer();
   }

   public void closeScreen() {
      super.closeContainer();
      this.networkHandler.currentScreenSyncId = -1;
      this.networkHandler.currentScreenTitle = Component.empty();
   }

   @Override
   public void closeContainer() {
      if (this.containerMenu != this.inventoryMenu) {
         this.connection.send(new ServerboundContainerClosePacket(this.containerMenu.containerId));
      }
      this.closeScreen();
   }

   public void updateHealth(float var1) {
      if (this.healthInitialized) {
         float f = this.getHealth() - var1;
         if (f <= 0.0F) {
            this.setHealth(var1);
            if (f < 0.0F) {
               this.invulnerableTime = 10;
            }
         } else {
            this.lastHurt = f;
            this.invulnerableTime = 20;
            this.setHealth(var1);
            this.hurtDuration = 10;
            this.hurtTime = this.hurtDuration;
         }
      } else {
         this.setHealth(var1);
         this.healthInitialized = true;
      }
   }

   public void sendAbilitiesUpdate() {
      this.connection.send(new ServerboundPlayerAbilitiesPacket(this.getAbilities()));
   }

   public boolean isMainPlayer() {
      return true;
   }

   public boolean isHoldingSneak() {
      return this.input != null && this.input.keyPresses.shift();
   }

   public boolean isSneakingUnderneathBlock() {
      return this.inSneakingPose;
   }

   public boolean isHeadDown() {
      return this.isShiftKeyDown();
   }

   public int getPermissionLevel() {
      return this.clientPermissionLevel;
   }

   public void setClientPermissionLevel(int var1) {
      this.clientPermissionLevel = var1;
   }

   public void sendMessage(Component message, boolean overlay) {
   }

   public void pushOutOfBlocks(double x, double z) {
      BlockPos blockpos = BlockPos.containing(x, this.getY(), z);
      if (this.wouldCollideAt(blockpos)) {
         double d0 = x - blockpos.getX();
         double d1 = z - blockpos.getZ();
         Direction direction = null;
         double d2 = Double.MAX_VALUE;
         Direction[] adirection = new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};

         for (Direction direction1 : adirection) {
            double d3 = direction1.getAxis().choose(d0, 0.0, d1);
            double d4 = direction1.getAxisDirection() == AxisDirection.POSITIVE ? 1.0 - d3 : d3;
            if (d4 < d2 && !this.wouldCollideAt(blockpos.relative(direction1))) {
               d2 = d4;
               direction = direction1;
            }
         }

         if (direction != null) {
            Vec3 vec3d = this.getDeltaMovement();
            if (direction.getAxis() == Axis.X) {
               this.setDeltaMovement(0.1 * direction.getStepX(), vec3d.y, vec3d.z);
            } else {
               this.setDeltaMovement(vec3d.x, vec3d.y, 0.1 * direction.getStepZ());
            }
         }
      }
   }

   public boolean wouldCollideAt(BlockPos pos) {
      AABB box = this.getBoundingBox();
      AABB box1 = new AABB(pos.getX(), box.minY, pos.getZ(), pos.getX() + 1.0, box.maxY, pos.getZ() + 1.0).deflate(1.0E-7);
      return !this.getWorld().noCollision(this, box1);
   }

   public void setExperience(float var1, int var2, int var3) {
      this.experienceProgress = var1;
      this.experienceLevel = var2;
      this.totalExperience = var3;
   }

   public void handleStatus(byte status) {
      if (status >= 24 && status <= 28) {
         this.setClientPermissionLevel(status - 24);
      } else {
         super.handleEntityEvent(status);
      }
   }

   @Override
   public void playSound(SoundEvent sound, float volume, float pitch) {
   }

   public void playSoundToPlayer(SoundEvent sound, SoundSource category, float volume, float pitch) {
   }

   public boolean canMoveVoluntarily() {
      return true;
   }

   public void setCurrentHand(InteractionHand hand) {
      ItemStack itemstack = this.getItemInHand(hand);
      if (!itemstack.isEmpty() && !this.isUsingItem()) {
         super.startUsingItem(hand);
         this.usingItem = true;
         this.activeHand = hand;
      }
   }

   @Override
   public boolean isUsingItem() {
      return this.usingItem;
   }

   public void clearActiveItem() {
      super.releaseUsingItem();
      this.usingItem = false;
   }

   public InteractionHand getActiveHand() {
      return Objects.requireNonNullElse(this.activeHand, InteractionHand.MAIN_HAND);
   }

   @Override
   public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
      super.onSyncedDataUpdated(data);
      if (DATA_LIVING_ENTITY_FLAGS.equals(data)) {
         boolean flag = (this.entityData.get(DATA_LIVING_ENTITY_FLAGS) & 1) > 0;
         InteractionHand hand = (this.entityData.get(DATA_LIVING_ENTITY_FLAGS) & 2) > 0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         if (flag && !this.usingItem) {
            this.setCurrentHand(hand);
         } else if (!flag && this.usingItem) {
            this.clearActiveItem();
         }
      }
   }

   public PlayerRideableJumping getJumpingMount() {
      return this.getControlledVehicle() instanceof PlayerRideableJumping jumpingmount && jumpingmount.canJump() ? jumpingmount : null;
   }

   public boolean isSneaking() {
      return this.input.keyPresses.shift();
   }

   public boolean isInSneakingPose() {
      return this.inSneakingPose;
   }

   public boolean shouldSlowDown() {
      return this.isInSneakingPose() || this.isVisuallyCrawling();
   }

   public void onTeleport(double x, double y, double z, float yaw, float pitch) {
      this.lastX = x;
      this.lastBaseY = y;
      this.lastZ = z;
      this.lastYaw = yaw;
      this.lastPitch = pitch;
      this.ticksSinceLastPositionPacketSent = 0;
   }

   protected void tickMovementInput() {
      Vec2 vec2 = this.input.getMoveVector();
      vec2 = this.applyMovementSpeedFactors(vec2);
      this.xxa = vec2.x;
      this.zza = vec2.y;
      this.jumping = this.input.keyPresses.jump();
   }

   @Override
   public void applyInput() {
      this.tickMovementInput();
   }

   private Vec2 applyMovementSpeedFactors(Vec2 vec2) {
      if (vec2.lengthSquared() == 0.0F) {
         return vec2;
      } else {
         Vec2 vec22 = vec2.scale(0.98F);
         if (this.isUsingItem() && !this.isPassenger()) {
            vec22 = vec22.scale(this.getActiveItemSpeedMultiplier());
         }

         if (this.shouldSlowDown()) {
            vec22 = vec22.scale((float)this.getAttributeValue(Attributes.SNEAKING_SPEED));
         }

         return applyDirectionalMovementSpeedFactors(vec22);
      }
   }

   private static Vec2 applyDirectionalMovementSpeedFactors(Vec2 vec2) {
      float length = vec2.length();
      if (length <= 0.0F) {
         return vec2;
      } else {
         Vec2 normalized = vec2.normalized();
         float factor = getDirectionalMovementSpeedMultiplier(normalized);
         float min = Math.min(length * factor, 1.0F);
         return normalized.scale(min);
      }
   }

   private static float getDirectionalMovementSpeedMultiplier(Vec2 vec2) {
      float x = Math.abs(vec2.x);
      float y = Math.abs(vec2.y);
      float ratio = y > x ? x / y : y / x;
      return Mth.sqrt(1.0F + Mth.square(ratio));
   }

   private float getActiveItemSpeedMultiplier() {
      return 1.0F;
   }

   @Override
   protected boolean isLocalClientAuthoritative() {
      return true;
   }

   @Override
   public boolean isLocalPlayer() {
      return true;
   }

   @Override
   public boolean isEffectiveAi() {
      return true;
   }

   @Override
   public void aiStep() {
      boolean prevJumping = this.lastJumpPressed;
      boolean currentJump = this.input.keyPresses.jump();
      this.lastJumpPressed = currentJump;
      boolean jumpRisingEdge = currentJump && !prevJumping;
      Abilities playerabilities = this.getAbilities();
      this.inSneakingPose = !playerabilities.flying
         && !this.isSwimming()
         && !this.isPassenger()
         && this.canPlayerFitWithinBlocksAndEntitiesWhen(Pose.CROUCHING)
         && (this.input.keyPresses.shift() || !this.isSleeping() && !this.canPlayerFitWithinBlocksAndEntitiesWhen(Pose.STANDING));
      this.setShiftKeyDown(this.inSneakingPose);
      if (this.canStartSprinting() && this.input.keyPresses.sprint()) {
         this.setSprinting(true);
      }

      if (this.isSprinting()) {
         if (this.isSwimming()) {
            if (this.shouldStopSwimSprinting()) {
               this.setSprinting(false);
            }
         } else if (this.shouldStopSprinting()) {
            this.setSprinting(false);
         }
      }

      boolean flag8 = false;
      if (playerabilities.mayfly) {
         if (this.connection.gameMode.isFlyingLocked()) {
            if (!playerabilities.flying) {
               playerabilities.flying = true;
               flag8 = true;
               this.sendAbilitiesUpdate();
            }
         } else if (!prevJumping && this.input.keyPresses.jump()) {
            if (this.abilityResyncCountdown == 0) {
               this.abilityResyncCountdown = 7;
            } else if (!this.isSwimming()) {
               playerabilities.flying = !playerabilities.flying;
               if (playerabilities.flying && this.onGround()) {
                  this.jumpFromGround();
               }

               flag8 = true;
               this.sendAbilitiesUpdate();
               this.abilityResyncCountdown = 0;
            }
         }
      }

      if (jumpRisingEdge && !flag8 && !this.onClimbable() && this.checkGliding()) {
         this.connection
            .send(new ServerboundPlayerCommandPacket(this, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
      }

      this.falling = this.isFallFlying();
      if (this.onGround() && this.isFallFlying()) {
         this.stopFallFlying();
      }

      if (this.isInWater() && this.input.keyPresses.shift() && this.isAffectedByFluids()) {
         this.goDownInWater();
      }

      if (playerabilities.flying) {
         int i = 0;
         if (this.input.keyPresses.shift()) {
            i--;
         }

         if (this.input.keyPresses.jump()) {
            i++;
         }

         if (i != 0) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, i * playerabilities.getFlyingSpeed() * 3.0F, 0.0));
         }
      }

      super.aiStep();
      if (this.onGround() && playerabilities.flying && !this.connection.gameMode.isFlyingLocked()) {
         playerabilities.flying = false;
         this.sendAbilitiesUpdate();
      }

      this.pushOutOfBlocks(this.getX() - this.getBbWidth() * 0.35, this.getZ() + this.getBbWidth() * 0.35);
      this.pushOutOfBlocks(this.getX() - this.getBbWidth() * 0.35, this.getZ() - this.getBbWidth() * 0.35);
      this.pushOutOfBlocks(this.getX() + this.getBbWidth() * 0.35, this.getZ() - this.getBbWidth() * 0.35);
      this.pushOutOfBlocks(this.getX() + this.getBbWidth() * 0.35, this.getZ() + this.getBbWidth() * 0.35);
   }

   public boolean checkGliding() {
      if (!this.onGround() && !this.isFallFlying() && !this.isInWater() && !this.hasEffect(MobEffects.LEVITATION)) {
         ItemStack itemstack = this.getItemBySlot(EquipmentSlot.CHEST);
         if (itemstack.is(Items.ELYTRA)) {
            this.startFallFlying();
            return true;
         }
      }

      return false;
   }

   public boolean canSprint(boolean flying) {
      if (this.isBlind()) {
         return false;
      } else if (this.isPassenger()) {
         return this.canVehicleSprint(this.getVehicle());
      } else {
         return !this.canSprintOrFly() ? false : flying || !this.isInWater() || this.isUnderWater();
      }
   }

   @Override
   public boolean canSprint() {
      return this.canSprint(this.getAbilities().flying);
   }

   protected boolean canSprintOrFly() {
      return this.hasEnoughFoodToDoExhaustiveManoeuvres() || this.getAbilities().mayfly;
   }

   public boolean canVehicleSprint(Entity var1) {
      return var1.canSprint() && var1.isClientAuthoritative();
   }

   public boolean isBlockedFromSprinting() {
      return this.isFallFlying()
         || this.isBlind()
         || this.shouldSlowDown()
         || this.isPassenger() && !this.isRidingCamel()
         || this.isUsingItem() && !this.isPassenger() && !this.isUnderWater();
   }

   public boolean canStartSprinting() {
      return !this.isSprinting()
         && this.input.movementForward > 0.0F
         && this.canSprint(this.getAbilities().flying)
         && !this.isBlockedFromSprinting()
         && (!this.isFallFlying() || this.isUnderWater())
         && (!this.shouldSlowDown() || this.isUnderWater());
   }

   public boolean shouldStopSprinting() {
      return !this.canSprint(this.getAbilities().flying) || !(this.input.movementForward > 0.0F) || this.horizontalCollision && !this.minorHorizontalCollision;
   }

   public boolean shouldStopSwimSprinting() {
      return !this.canSprint(true) || !this.onGround() && this.input.keyPresses.shift() || !this.isInWater();
   }

   public boolean isRidingCamel() {
      return this.getVehicle() != null && this.getVehicle().getType() == EntityTypes.CAMEL;
   }

   public final boolean isBlind() {
      return this.hasEffect(MobEffects.BLINDNESS);
   }

   protected void updatePostDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
      }
   }

   public void tickRiding() {
      super.rideTick();
      this.riding = false;
      if (this.getControlledVehicle() instanceof AbstractBoat abstractboat) {
         abstractboat.setInput(this.input.keyPresses.left(), this.input.keyPresses.right(), this.input.keyPresses.forward(), this.input.keyPresses.backward());
         this.riding = this.riding
            | (this.input.keyPresses.left() || this.input.keyPresses.right() || this.input.keyPresses.forward() || this.input.keyPresses.backward());
      }
   }

   public boolean isRiding() {
      return this.riding;
   }

   @Override
   protected boolean isHorizontalCollisionMinor(Vec3 adjustedMovement) {
      float f = this.getYRot() * (float) (Math.PI / 180.0);
      double d0 = Mth.sin(f);
      double d1 = Mth.cos(f);
      double d2 = this.xxa * d1 - this.zza * d0;
      double d3 = this.zza * d1 + this.xxa * d0;
      double d4 = Mth.square(d2) + Mth.square(d3);
      double d5 = Mth.square(adjustedMovement.x) + Mth.square(adjustedMovement.z);
      if (!(d4 < 1.0E-5F) && !(d5 < 1.0E-5F)) {
         double d6 = d2 * adjustedMovement.x + d3 * adjustedMovement.z;
         double d7 = Math.acos(d6 / Math.sqrt(d4 * d5));
         return d7 < 0.13962634F;
      } else {
         return false;
      }
   }

   public final boolean isWalking() {
      return this.input.movementForward > 0.0F;
   }

   public void onGameModeChanged(GameType var1) {
      if (var1 == GameType.SPECTATOR) {
         this.setDeltaMovement(this.getDeltaMovement().with(Axis.Y, 0.0));
      }
   }

   public boolean isSubmergedInWater() {
      return this.isUnderWater();
   }

   public float getBodyYaw() {
      return this.getYRot();
   }

   @Override
   public boolean isSpectator() {
      return this.connection.gameMode.getCurrentGameMode() == GameType.SPECTATOR;
   }

   @Override
   public boolean isCreative() {
      return this.connection.gameMode.getCurrentGameMode() == GameType.CREATIVE;
   }

   public boolean isSubmergedInWaterFlag() {
      return this.isEyeInFluid(FluidTags.WATER);
   }

   @Override
   public ClientAvatarState avatarState() {
      return this.renderState;
   }

   @Override
   public PlayerSkin getSkin() {
      PlayerInfo entry = this.connection.getPlayerInfo(this.getUUID());
      return entry == null ? DefaultPlayerSkin.get(this.getUUID()) : entry.getSkin();
   }

   @Override
   public Variant getParrotVariantOnShoulder(boolean left) {
      return (left ? this.getShoulderParrotLeft() : this.getShoulderParrotRight()).orElse(null);
   }

   public void setExperienceValues(float progress, int total, int level) {
      this.experienceProgress = progress;
      this.totalExperience = total;
      this.experienceLevel = level;
   }

   @Override
   public boolean showExtraEars() {
      return false;
   }
}
