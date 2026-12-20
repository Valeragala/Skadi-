package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.util.BotMinePatternModel;
import dev.dimasik.client.system.bot.setting.BooleanSetting;
import dev.dimasik.client.system.bot.setting.ModeSetting;
import dev.dimasik.client.system.bot.setting.NumberSetting;
import dev.dimasik.client.system.bot.setting.StringSetting;
import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotInteractionManager;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.BotLog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.slf4j.LoggerFactory;

public class BotAutoMine extends BotModule {
   private static final BotAutoMine.Shaft SHAFT_HELL = new BotAutoMine.Shaft("warp mine2", -147, 51, -161, -127, 62, -141);
   private static final BotAutoMine.Shaft SHAFT_NORMAL = new BotAutoMine.Shaft("warp mine", -174, 52, -188, -154, 61, -168);
   private static final double REACH = 4.5;
   public final ModeSetting shaftType = new ModeSetting("Шахта", "Адская", "Адская", "Обычная");
   public final NumberSetting minFillPercent = new NumberSetting("Мин. заполненность %", 60.0, 10.0, 95.0, 5.0);
   public final StringSetting anarchyList = new StringSetting("Список анархий", "1-36");
   public final StringSetting modelName = new StringSetting("Запись движений", "mine_player");
   public final BooleanSetting dropJunk = new BooleanSetting("Выбрасывать мусор", true);
   private final Random random = new Random();
   private final Map<Long, Long> failed = new HashMap<>();
   private BotMinePatternModel model;
   private BotAutoMine.State state = BotAutoMine.State.WARP;
   private long stateSince;
   private long lastBreakMs;
   private long nextBreakAllowedMs;
   private BlockPos target;
   private long targetSince;
   private int warpTries;
   private int anarchyCursor;
   private float yawVel;
   private float pitchVel;

   public BotAutoMine() {
      super("AutoMine", "Копает шахту по твоей записи движений");
      this.addSettings(this.shaftType, this.minFillPercent, this.anarchyList, this.modelName, this.dropJunk);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.model = this.loadModel();
      this.failed.clear();
      this.target = null;
      this.warpTries = 0;
      this.yawVel = 0.0F;
      this.pitchVel = 0.0F;
      this.setState(BotAutoMine.State.WARP);
      LoggerFactory.getLogger("BotAutoMine")
         .info(
            "[BotAutoMine] запись движений: {}",
            this.model != null ? this.model.getModelName() + " (поворот " + this.model.getAvgYawSpeed() + "°/тик)" : "не найдена, стандартные движения"
         );
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.bot != null && this.bot.getPlayHandler() != null && this.bot.getPlayHandler().gameMode != null) {
         this.bot.getPlayHandler().gameMode.cancelBlockBreaking();
      }

      BotPlayer player = this.bot != null && this.bot.getPlayHandler() != null ? this.bot.getPlayHandler().getPlayer() : null;
      if (player != null) {
         this.stopMoving(player);
      }
   }

   private BotMinePatternModel loadModel() {
      try {
         return BotMinePatternModel.load(this.modelName.get());
      } catch (Exception var3) {
         BotLog.swallow(var3);

         try {
            List<String> models = BotMinePatternModel.listModels();
            if (!models.isEmpty()) {
               return BotMinePatternModel.load(models.get(0));
            }
         } catch (Exception var2) {
            BotLog.swallow(var2);
         }

         return null;
      }
   }

   private void setState(BotAutoMine.State next) {
      this.state = next;
      this.stateSince = System.currentTimeMillis();
   }

   private BotAutoMine.Shaft shaft() {
      return "Обычная".equals(this.shaftType.get()) ? SHAFT_NORMAL : SHAFT_HELL;
   }

   @BotEventTarget
   public void onTick(BotTickEvent event) {
      if (this.isEnabled() && this.bot != null) {
         BotPlayer player = event.getPlayer();
         BotWorld world = event.getWorld();
         BotPlayHandler handler = this.bot.getPlayHandler();
         if (player != null && world != null && handler != null && handler.gameMode != null && player.isAlive()) {
            BotInteractionManager im = handler.gameMode;
            long now = System.currentTimeMillis();
            BotAutoMine.Shaft shaft = this.shaft();
            if (player.tickCount % 20 == 0) {
               LoggerFactory.getLogger("BotAutoMine")
                  .info(
                     "[BotAutoMine] {} этап={} pos={} {} {} шахта={} у шахты={} заполн={} цель={} кирка={} ломаю={} рука={}",
                     player.getGameProfile().name(),
                     this.state,
                     String.format("%.1f", player.getX()),
                     String.format("%.1f", player.getY()),
                     String.format("%.1f", player.getZ()),
                     shaft.warp(),
                     nearShaft(player, shaft),
                     String.format("%.0f%%", fill(world, shaft) * 100.0),
                     this.target != null ? this.target.toShortString() + " " + world.getBlockState(this.target).getBlock().getName().getString() : "нет",
                     isPick(player.getMainHandItem()),
                     im.isBreakingBlock(),
                     player.getMainHandItem().getHoverName().getString()
                  );
            }

            if (this.dropJunk.get() && player.tickCount % 10 == 0) {
               this.dropJunkIfFull(player, im);
            }

            switch (this.state) {
               case WARP:
                  this.stopMoving(player);
                  handler.sendCommand(shaft.warp());
                  this.setState(BotAutoMine.State.WAIT_WARP);
                  break;
               case WAIT_WARP:
                  if (nearShaft(player, shaft) && now - this.stateSince > 1500L) {
                     this.warpTries = 0;
                     this.lastBreakMs = now;
                     if (fill(world, shaft) < this.minFillPercent.get() / 100.0) {
                        this.setState(BotAutoMine.State.SWITCH);
                     } else {
                        this.setState(BotAutoMine.State.MINE);
                     }
                  } else if (now - this.stateSince > 5000L) {
                     this.setState(++this.warpTries >= 3 ? BotAutoMine.State.SWITCH : BotAutoMine.State.WARP);
                  }
                  break;
               case MINE:
                  this.mine(player, world, im, shaft, now);
                  break;
               case SWITCH:
                  this.stopMoving(player);
                  im.cancelBlockBreaking();
                  this.warpTries = 0;
                  this.target = null;
                  this.failed.clear();
                  int an = this.nextAnarchy();
                  if (an > 0) {
                     handler.sendCommand("an" + an);
                  }

                  this.setState(BotAutoMine.State.WAIT_SWITCH);
                  break;
               case WAIT_SWITCH:
                  if (now - this.stateSince > 6000L) {
                     this.setState(BotAutoMine.State.WARP);
                  }
            }
         }
      }
   }

   private void mine(BotPlayer player, BotWorld world, BotInteractionManager im, BotAutoMine.Shaft shaft, long now) {
      if (!this.selectPickaxe(player, im)) {
         this.stopMoving(player);
      } else if (player.tickCount % 20 == 0 && fill(world, shaft) < this.minFillPercent.get() / 100.0) {
         this.setState(BotAutoMine.State.SWITCH);
      } else if (now - this.lastBreakMs > 15000L) {
         this.setState(BotAutoMine.State.SWITCH);
      } else {
         if (this.target != null && world.getBlockState(this.target).isAir()) {
            this.lastBreakMs = now;
            this.target = null;
            this.nextBreakAllowedMs = now + this.breakDelay();
         }

         if (this.target != null && now - this.targetSince > 2500L) {
            this.failed.put(this.target.asLong(), now + 10000L);
            im.cancelBlockBreaking();
            this.target = null;
         }

         if (this.target == null) {
            this.target = this.findTarget(player, world, shaft, now);
            this.targetSince = now;
            if (this.target == null) {
               BlockPos far = this.nearestBlock(player, world, shaft, now);
               if (far == null) {
                  this.setState(BotAutoMine.State.SWITCH);
                  return;
               }

               this.rotateTo(player, Vec3.atCenterOf(far).with(Axis.Y, player.getEyeY()));
               this.move(player, true, player.horizontalCollision && player.onGround());
               return;
            }
         }

         BlockPos pos = this.target;
         Vec3 aim = new Vec3(pos.getX() + 0.5, pos.getY() + this.aimOffsetY(), pos.getZ() + 0.5);
         boolean aimed = this.rotateTo(player, aim);
         double h = Math.hypot(pos.getX() + 0.5 - player.getX(), pos.getZ() + 0.5 - player.getZ());
         this.move(player, h > 1.35 && player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > 3.9, false);
         if (aimed && now >= this.nextBreakAllowedMs) {
            BlockHitResult hit = world.clip(
               new ClipContext(player.getEyePosition(), player.getEyePosition().add(player.getViewVector(1.0F).scale(4.5)), Block.OUTLINE, Fluid.NONE, player)
            );
            if (hit.getType() == Type.BLOCK) {
               BlockPos hitPos = hit.getBlockPos();
               if (!hitPos.equals(pos)) {
                  BlockState hs = world.getBlockState(hitPos);
                  if (!isFarm(hs) || !shaft.contains(hitPos)) {
                     return;
                  }

                  this.target = hitPos;
                  this.targetSince = now;
                  pos = hitPos;
               }

               Direction side = hit.getDirection();
               if (im.isCurrentlyBreaking(pos)) {
                  im.updateBlockBreakingProgress(pos, side);
               } else {
                  im.attackBlock(pos, side);
               }

               player.swing(InteractionHand.MAIN_HAND);
            }
         }
      }
   }

   private boolean rotateTo(BotPlayer player, Vec3 point) {
      Vec3 eye = player.getEyePosition();
      double dx = point.x - eye.x;
      double dy = point.y - eye.y;
      double dz = point.z - eye.z;
      float targetYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float targetPitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
      float yawErr = Mth.wrapDegrees(targetYaw - player.getYRot());
      float pitchErr = targetPitch - player.getXRot();
      float maxYaw = this.model != null ? Math.max(8.0F, this.model.getMaxYawSpeed()) : 40.0F;
      float maxPitch = this.model != null ? Math.max(6.0F, this.model.getMaxPitchSpeed()) : 30.0F;
      float avgYaw = this.model != null ? Math.max(4.0F, this.model.getAvgYawSpeed()) : 18.0F;
      float avgPitch = this.model != null ? Math.max(3.0F, this.model.getAvgPitchSpeed()) : 12.0F;
      float smoothYaw = this.model != null ? Mth.clamp(this.model.getYawSmoothing(), 0.05F, 0.95F) : 0.5F;
      float smoothPitch = this.model != null ? Mth.clamp(this.model.getPitchSmoothing(), 0.05F, 0.95F) : 0.5F;
      float jitter = this.model != null ? this.model.getMicroJitter() : 0.05F;
      float gcd = this.model != null && this.model.getGcdSensitivity() > 0.0F ? this.model.getGcdSensitivity() : 0.15F;
      float wantYaw = Mth.clamp(yawErr * (1.0F - smoothYaw) + Math.signum(yawErr) * Math.min(Math.abs(yawErr), avgYaw) * smoothYaw, -maxYaw, maxYaw);
      float wantPitch = Mth.clamp(
         pitchErr * (1.0F - smoothPitch) + Math.signum(pitchErr) * Math.min(Math.abs(pitchErr), avgPitch) * smoothPitch, -maxPitch, maxPitch
      );
      this.yawVel = this.yawVel * 0.35F + wantYaw * 0.65F;
      this.pitchVel = this.pitchVel * 0.35F + wantPitch * 0.65F;
      if (Math.abs(this.yawVel) > Math.abs(yawErr)) {
         this.yawVel = yawErr;
      }

      if (Math.abs(this.pitchVel) > Math.abs(pitchErr)) {
         this.pitchVel = pitchErr;
      }

      float stepYaw = this.yawVel + (float)this.random.nextGaussian() * jitter;
      float stepPitch = this.pitchVel + (float)this.random.nextGaussian() * jitter;
      stepYaw = Math.round(stepYaw / gcd) * gcd;
      stepPitch = Math.round(stepPitch / gcd) * gcd;
      player.setYRot(player.getYRot() + stepYaw);
      player.setXRot(Mth.clamp(player.getXRot() + stepPitch, -90.0F, 90.0F));
      float tol = this.model != null ? Math.max(2.0F, this.model.getAimTolerance()) : 6.0F;
      return Math.hypot(Mth.wrapDegrees(targetYaw - player.getYRot()), targetPitch - player.getXRot()) <= tol * 3.0F;
   }

   private float aimOffsetY() {
      return this.model != null ? Mth.clamp(this.model.getAimOffsetY(), 0.1F, 0.9F) : 0.5F;
   }

   private long breakDelay() {
      if (this.model != null && this.model.getBreakDelayMeanMs() > 0L) {
         double d = this.model.getBreakDelayMeanMs() + this.random.nextGaussian() * Math.max(1L, this.model.getBreakDelayStdDevMs());
         long min = Math.max(0L, this.model.getBreakDelayMinMs());
         long max = Math.max(min + 1L, this.model.getBreakDelayMaxMs());
         return Math.max(min, Math.min(max, Math.round(d)));
      } else {
         return 40L + this.random.nextInt(60);
      }
   }

   private void move(BotPlayer player, boolean forward, boolean jump) {
      boolean sprint = forward && this.model != null && this.model.isPreferSprint() && !player.horizontalCollision;
      player.input.keyPresses = new Input(forward, false, false, false, jump, false, sprint);
      player.input.movementForward = forward ? 1.0F : 0.0F;
      player.input.movementSideways = 0.0F;
      player.setSprinting(sprint);
   }

   private void stopMoving(BotPlayer player) {
      player.input.keyPresses = Input.EMPTY;
      player.input.movementForward = 0.0F;
      player.input.movementSideways = 0.0F;
      player.setSprinting(false);
   }

   private BlockPos findTarget(BotPlayer player, BotWorld world, BotAutoMine.Shaft shaft, long now) {
      Vec3 eye = player.getEyePosition();
      BlockPos base = player.blockPosition();
      BlockPos best = null;
      double bestScore = Double.MAX_VALUE;
      float yaw = player.getYRot();

      for (int x = -5; x <= 5; x++) {
         for (int y = -1; y <= 4; y++) {
            for (int z = -5; z <= 5; z++) {
               BlockPos p = base.offset(x, y, z);
               if (this.usable(world, shaft, p, now) && (y != -1 || x != 0 || z != 0)) {
                  double d = eye.distanceTo(Vec3.atCenterOf(p));
                  if (!(d > 4.5)) {
                     double ang = Math.abs(Mth.wrapDegrees((float)(Math.toDegrees(Math.atan2(p.getZ() + 0.5 - eye.z, p.getX() + 0.5 - eye.x)) - 90.0) - yaw));
                     boolean ore = BuiltInRegistries.BLOCK.getKey(world.getBlockState(p).getBlock()).getPath().endsWith("_ore");
                     double score = d + ang * 0.02 - (ore ? 2.0 : 0.0) + (p.getY() < player.getBlockY() ? 1.5 : 0.0);
                     if (score < bestScore) {
                        bestScore = score;
                        best = p;
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private BlockPos nearestBlock(BotPlayer player, BotWorld world, BotAutoMine.Shaft shaft, long now) {
      BlockPos best = null;
      double bestD = Double.MAX_VALUE;
      MutableBlockPos p = new MutableBlockPos();

      for (int x = Math.min(shaft.x1(), shaft.x2()); x <= Math.max(shaft.x1(), shaft.x2()); x++) {
         for (int y = Math.min(shaft.y1(), shaft.y2()); y <= Math.max(shaft.y1(), shaft.y2()); y++) {
            for (int z = Math.min(shaft.z1(), shaft.z2()); z <= Math.max(shaft.z1(), shaft.z2()); z++) {
               p.set(x, y, z);
               if (this.usable(world, shaft, p, now)) {
                  double d = player.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                  if (d < bestD) {
                     bestD = d;
                     best = p.immutable();
                  }
               }
            }
         }
      }

      return best;
   }

   private boolean usable(BotWorld world, BotAutoMine.Shaft shaft, BlockPos p, long now) {
      if (!shaft.contains(p)) {
         return false;
      } else {
         Long until = this.failed.get(p.asLong());
         return until != null && until > now ? false : isFarm(world.getBlockState(p));
      }
   }

   private static boolean isFarm(BlockState s) {
      if (s.isAir() || s.is(Blocks.BEDROCK) || s.is(Blocks.BARRIER) || s.is(Blocks.OBSIDIAN)) {
         return false;
      } else {
         return !s.is(Blocks.STONE)
               && !s.is(Blocks.COBBLESTONE)
               && !s.is(Blocks.MOSSY_COBBLESTONE)
               && !s.is(Blocks.SMOOTH_STONE)
               && !s.is(Blocks.DEEPSLATE)
               && !s.is(Blocks.COBBLED_DEEPSLATE)
               && !s.is(Blocks.NETHERRACK)
               && !s.is(Blocks.BLACKSTONE)
               && !s.is(Blocks.BASALT)
               && !s.is(Blocks.ANCIENT_DEBRIS)
            ? BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore")
            : true;
      }
   }

   private static boolean nearShaft(BotPlayer player, BotAutoMine.Shaft s) {
      double dx = player.getX() - s.cx();
      double dz = player.getZ() - s.cz();
      return dx * dx + dz * dz <= 3600.0 && Math.abs(player.getY() - s.cy()) <= 40.0;
   }

   private static double fill(BotWorld world, BotAutoMine.Shaft s) {
      int minX = Math.min(s.x1(), s.x2());
      int maxX = Math.max(s.x1(), s.x2());
      int minZ = Math.min(s.z1(), s.z2());
      int maxZ = Math.max(s.z1(), s.z2());
      if (world.hasChunk(minX >> 4, minZ >> 4) && world.hasChunk(maxX >> 4, maxZ >> 4)) {
         long total = 0L;
         long filled = 0L;
         MutableBlockPos p = new MutableBlockPos();

         for (int x = minX; x <= maxX; x++) {
            for (int y = Math.min(s.y1(), s.y2()); y <= Math.max(s.y1(), s.y2()); y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  total++;
                  if (isFarm(world.getBlockState(p.set(x, y, z)))) {
                     filled++;
                  }
               }
            }
         }

         return total == 0L ? 0.0 : (double)filled / total;
      } else {
         return 1.0;
      }
   }

   private boolean selectPickaxe(BotPlayer player, BotInteractionManager im) {
      if (isPick(player.getMainHandItem())) {
         return true;
      } else {
         for (int i = 0; i < 9; i++) {
            if (isPick(player.getInventory().getItem(i))) {
               player.getInventory().setSelectedSlot(i);
               im.syncSelectedSlot();
               return true;
            }
         }

         return false;
      }
   }

   private static boolean isPick(ItemStack stack) {
      return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_pickaxe");
   }

   private void dropJunkIfFull(BotPlayer player, BotInteractionManager im) {
      if (player.containerMenu == player.inventoryMenu) {
         if (player.getInventory().getFreeSlot() < 0) {
            for (int slot = 9; slot < 45; slot++) {
               ItemStack stack = player.inventoryMenu.getSlot(slot).getItem();
               if (!stack.isEmpty()) {
                  String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                  if (path.equals("cobblestone")
                     || path.equals("stone")
                     || path.equals("netherrack")
                     || path.equals("cobbled_deepslate")
                     || path.equals("deepslate")
                     || path.equals("blackstone")
                     || path.equals("basalt")
                     || path.equals("mossy_cobblestone")) {
                     im.handleContainerInput(player.inventoryMenu.containerId, slot, 1, ContainerInput.THROW, player);
                     return;
                  }
               }
            }
         }
      }
   }

   private int nextAnarchy() {
      List<Integer> list = new ArrayList<>();

      for (String part : this.anarchyList.get().trim().split("[,; ]+")) {
         try {
            if (part.contains("-")) {
               String[] r = part.split("-");
               int a = Integer.parseInt(r[0].trim());
               int b = Integer.parseInt(r[1].trim());

               for (int n = Math.min(a, b); n <= Math.max(a, b); n++) {
                  if (n >= 1 && n <= 36 && !list.contains(n)) {
                     list.add(n);
                  }
               }
            } else if (!part.isBlank()) {
               int nx = Integer.parseInt(part.trim());
               if (nx >= 1 && nx <= 36 && !list.contains(nx)) {
                  list.add(nx);
               }
            }
         } catch (NumberFormatException var10) {
         }
      }

      if (list.isEmpty()) {
         return -1;
      } else {
         this.anarchyCursor = Math.floorMod(this.anarchyCursor, list.size());
         int nx = list.get(this.anarchyCursor);
         this.anarchyCursor++;
         return nx;
      }
   }

   private record Shaft(String warp, int x1, int y1, int z1, int x2, int y2, int z2) {
      double cx() {
         return (this.x1 + this.x2) / 2.0;
      }

      double cy() {
         return (this.y1 + this.y2) / 2.0;
      }

      double cz() {
         return (this.z1 + this.z2) / 2.0;
      }

      boolean contains(BlockPos p) {
         return p.getX() >= Math.min(this.x1, this.x2)
            && p.getX() <= Math.max(this.x1, this.x2)
            && p.getY() >= Math.min(this.y1, this.y2)
            && p.getY() <= Math.max(this.y1, this.y2)
            && p.getZ() >= Math.min(this.z1, this.z2)
            && p.getZ() <= Math.max(this.z1, this.z2);
      }
   }

   private static enum State {
      WARP,
      WAIT_WARP,
      MINE,
      SWITCH,
      WAIT_SWITCH;
   }
}
