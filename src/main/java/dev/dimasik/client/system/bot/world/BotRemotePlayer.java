package dev.dimasik.client.system.bot.world;

import dev.dimasik.client.system.bot.net.BotPlayHandler;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientAvatarState;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.parrot.Parrot.Variant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public class BotRemotePlayer extends Player implements ClientAvatarEntity {
   public final BotPlayHandler networkHandler;
   public final BotPlayHandler connection;
   private final ClientAvatarState renderState = new ClientAvatarState();
   public Vec3 clientVelocity = Vec3.ZERO;
   public int velocityLerpDivisor;

   public BotRemotePlayer(BotWorld var1, BotPlayHandler var2, GameProfile var3) {
      super(var1, var3);
      this.networkHandler = var2;
      this.connection = var2;
      this.noPhysics = true;
   }

   public GameType getListedGameMode() {
      PlayerInfo playerlistentry = this.connection.getPlayerInfo(this.getUUID());
      return playerlistentry == null ? null : playerlistentry.getGameMode();
   }

   @Override
   public GameType gameMode() {
      GameType gameMode = this.getListedGameMode();
      return gameMode == null ? GameType.SURVIVAL : gameMode;
   }

   public GameType getGameMode() {
      return this.gameMode();
   }

   public BotWorld getWorld() {
      return (BotWorld)this.level();
   }

   @Override
   public boolean isSpectator() {
      return this.getListedGameMode() == GameType.SPECTATOR;
   }

   @Override
   public boolean isCreative() {
      return this.getListedGameMode() == GameType.CREATIVE;
   }

   @Override
   public boolean hurtClient(DamageSource source) {
      return true;
   }

   @Override
   public void tick() {
      this.renderState.tick(this.position(), this.getDeltaMovement());
      super.tick();
      this.calculateEntityAnimation(false);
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

   @Override
   public boolean showExtraEars() {
      return false;
   }

   @Override
   public void aiStep() {
      if (this.isInterpolating()) {
         this.getInterpolation().interpolate();
      }

      if (this.lerpHeadSteps > 0) {
         this.lerpHeadRotationStep(this.lerpHeadSteps, this.lerpYHeadRot);
         this.lerpHeadSteps--;
      }

      if (this.velocityLerpDivisor > 0) {
         this.addDeltaMovement(
            new Vec3(
               (this.clientVelocity.x - this.getDeltaMovement().x) / this.velocityLerpDivisor,
               (this.clientVelocity.y - this.getDeltaMovement().y) / this.velocityLerpDivisor,
               (this.clientVelocity.z - this.getDeltaMovement().z) / this.velocityLerpDivisor
            )
         );
         this.velocityLerpDivisor--;
      }

      float f;
      if (this.onGround() && !this.isDeadOrDying()) {
         f = Math.min(0.1F, (float)this.getDeltaMovement().horizontalDistance());
      } else {
         f = 0.0F;
      }

      this.renderState.addWalkDistance(f);
      this.pushEntities();
   }

   public void setVelocityClient(Vec3 velocity) {
      this.clientVelocity = velocity;
      this.velocityLerpDivisor = this.getType().updateInterval() + 1;
   }

   public void setVelocityClient(double x, double y, double z) {
      this.setVelocityClient(new Vec3(x, y, z));
   }

   @Override
   protected void updatePlayerPose() {
   }

   @Override
   public void recreateFromPacket(ClientboundAddEntityPacket packet) {
      super.recreateFromPacket(packet);
      this.setOldPosAndRot();
   }
}
