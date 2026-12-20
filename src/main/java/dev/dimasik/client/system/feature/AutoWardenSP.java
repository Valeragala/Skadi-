package dev.dimasik.client.system.feature;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalBlock;
import baritone.api.pathing.goals.GoalNear;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.rotation.AppleFarmerRotation;
import dev.dimasik.mixin.BossHealthOverlayMixin_2;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;

/**
 * Режим SP модуля AutoWarden (перенесено з Deluxe): летить на арену по клан-хому,
 * лутає сундуки з таймером під інвізом і здає лут у подвійний сундук на базі.
 * Як і в Deluxe, ходить звичайним (основним) Baritone з налаштуваннями Deluxe, а не форком wardenbaritone.
 */
public final class AutoWardenSP implements MinecraftContext {
   private static final Pattern TIMER = Pattern.compile("(?:(\\d{1,2}):(\\d{2})|(\\d+)\\s*(?:сек|сек\\.|с|s)|(\\d+)\\s*(?:мин|мин\\.|m))");
   private static final Pattern DIGITS = Pattern.compile("\\d+");
   private static final Pattern TELEPORT = Pattern.compile(".*Телепортация через[:\\s]*(\\d+(?:[.,]\\d+)?)\\s*сек.*");
   private static final String COLOR_CODES = "(?i)§[0-9a-fk-or]";
   private static final int ARENA_MIN_X = -2060, ARENA_MAX_X = -1928, ARENA_MIN_Z = -2069, ARENA_MAX_Z = -1936;
   private static final int WALK_MIN_X = -2051, WALK_MAX_X = -1937, WALK_MIN_Z = -2060, WALK_MAX_Z = -1945;

   private final IntSupplier clanHome;
   private final IntSupplier openDistance;
   private final AppleFarmerRotation chestRotation = new AppleFarmerRotation();
   private final AppleFarmerRotation useRotation = new AppleFarmerRotation();
   private final Timer timer = new Timer();
   private final Timer moveTimer = new Timer();
   private final Timer pathTimer = new Timer();
   private final List<BlockPos> lootedChests = new ArrayList<>();
   private final List<BlockPos> skippedChests = new ArrayList<>();
   private final List<Integer> anarchies = new ArrayList<>();
   private final List<BlockPos> recentWalkTargets = new ArrayList<>();
   private final Map<BlockPos, Long> chestReadyAt = new HashMap<>();
   private Stage stage = Stage.DEPOSIT;
   private Stage warpNext = Stage.DEPOSIT;
   private String warpCommand;
   private int warpAnarchy;
   private boolean commandSent;
   private volatile boolean teleported;
   private volatile boolean died;
   private BlockPos chest;
   private BlockPos standPos;
   private BlockPos pathTarget;
   private boolean pathing;
   private boolean chestWasReady;
   private boolean consuming;
   private boolean tookLoot;
   private boolean sneakHeld;
   private int approachTicks;
   private int openTicks;
   private int stuckTicks;
   private int idleClicks;
   private int splitClicks;
   private int bottleThrows;
   private int heldSlot = -1;
   private int homeAnarchy;
   private int rotationIndex;
   private int rounds;
   private int lootedCount;
   private Vec3 lastPos = Vec3.ZERO;
   private long startedAt;
   private long chasedSince;
   private long chasedLast;
   private final Map<Settings.Setting<?>, Object> savedSettings = new LinkedHashMap<>();

   public AutoWardenSP(IntSupplier clanHome, IntSupplier openDistance) {
      this.clanHome = clanHome;
      this.openDistance = openDistance;
   }

   public List<Integer> anarchies() {
      return this.anarchies;
   }

   // ------------------------------------------------------------------ lifecycle

   public void enable() {
      this.lootedChests.clear();
      this.skippedChests.clear();
      this.recentWalkTargets.clear();
      this.chestReadyAt.clear();
      this.chest = null;
      this.standPos = null;
      this.warpAnarchy = 0;
      this.warpCommand = null;
      this.pathing = true;
      this.chestWasReady = false;
      this.consuming = false;
      this.died = false;
      this.lastPos = Vec3.ZERO;
      this.chasedSince = 0L;
      this.chasedLast = 0L;
      this.homeAnarchy = 0;
      this.rotationIndex = 0;
      this.rounds = 0;
      this.lootedCount = 0;
      this.stuckTicks = 0;
      this.startedAt = System.currentTimeMillis();
      this.moveTimer.reset();
      // FT ходить форком wardenbaritone — віддаємо керування звичайному Baritone.
      wardenbaritone.WardenControl.stop();
      wardenbaritone.WardenControl.useOriginal();
      this.applyBaritoneSettings();
      this.warp("home", 0, Stage.DEPOSIT);
   }

   public void disable() {
      this.releaseUse();
      this.releaseSneak();
      this.startedAt = 0L;
      this.stopPath();
      bot().getPathingBehavior().cancelEverything();
      this.restoreBaritoneSettings();
      DimasikClient.m_9057().m_9049().m_2813().clearRotation(this.chestRotation);
      DimasikClient.m_9057().m_9049().m_2813().clearRotation(this.useRotation);
   }

   private static IBaritone bot() {
      return BaritoneAPI.getProvider().getPrimaryBaritone();
   }

   /** Ті самі #set, що Deluxe відправляв у чат при увімкненні AutoWarden. */
   private void applyBaritoneSettings() {
      Settings s = BaritoneAPI.getSettings();
      this.savedSettings.clear();
      this.set(s.allowBreak, false);
      this.set(s.allowPlace, false);
      this.set(s.allowSprint, true);
      this.set(s.sprintInWater, true);
      this.set(s.allowParkour, true);
      this.set(s.allowDiagonalDescend, true);
      this.set(s.allowDownward, true);
      this.set(s.avoidance, true);
      this.set(s.allowVines, false);
      this.set(s.blocksToAvoid, new ArrayList<>(List.of(Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT, Blocks.WEEPING_VINES,
         Blocks.WEEPING_VINES_PLANT, Blocks.SCULK_SENSOR, Blocks.SCULK_SHRIEKER)));
      this.set(s.costHeuristic, 3.5);
      this.set(s.primaryTimeoutMS, 100L);
      this.set(s.movementTimeoutTicks, 40);
      this.set(s.freeLook, true);
      this.set(s.renderPath, true);
      this.set(s.renderPathAsLine, true);
      this.set(s.renderGoal, false);
   }

   private <T> void set(Settings.Setting<T> setting, T value) {
      this.savedSettings.putIfAbsent(setting, setting.value);
      setting.value = value;
   }

   @SuppressWarnings("unchecked")
   private void restoreBaritoneSettings() {
      for (Map.Entry<Settings.Setting<?>, Object> entry : this.savedSettings.entrySet()) {
         ((Settings.Setting<Object>)entry.getKey()).value = entry.getValue();
      }
      this.savedSettings.clear();
   }

   public void onPacket(Packet<?> packet) {
      if (packet instanceof ClientboundPlayerCombatKillPacket) {
         this.died = true;
      }
      if (packet instanceof ClientboundPlayerPositionPacket) {
         this.teleported = true;
      }
   }

   // ------------------------------------------------------------------ main loop

   public void onTick() {
      LocalPlayer p = f_11537.player;
      if (p == null || f_11537.level == null || f_11537.gameMode == null) return;
      if (this.homeAnarchy <= 0) this.homeAnarchy = this.sidebarAnarchy();
      if (p.position().distanceToSqr(this.lastPos) < 0.0025) this.stuckTicks++;
      else this.stuckTicks = 0;
      this.lastPos = p.position();

      if (this.died || f_11537.gui.screen() instanceof DeathScreen) {
         this.handleDeath();
         return;
      }

      this.trackChasers();
      this.updateSneak();
      if (this.isChased()) {
         this.releaseUse();
      } else if (this.handleConsumables() || this.handleHotbar()) {
         return;
      }

      if (!this.inOverworld() && this.stage != Stage.WARP) {
         if (this.homeAnarchy > 0) {
            say("Измерение «" + f_11537.level.dimension().identifier().getPath() + "» вместо оверворлда — ухожу домой сдаваться.");
            this.warp("home", this.homeAnarchy, Stage.DEPOSIT);
         }
         return;
      }

      switch (this.stage) {
         case SUPPLY -> this.tickSupply(p);
         case BUFF -> this.tickBuff(p);
         case WARP -> this.tickWarp(p);
         case HUNT -> this.tickHunt(p);
         case CHEST -> this.tickChest(p);
         case ARENA -> this.tickArena(p);
         case DEPOSIT -> this.tickDeposit();
      }
   }

   private void tickSupply(LocalPlayer p) {
      if (this.inChest()) {
         if (this.takeSupplies() || this.timer.passed(15000L) && p.containerMenu.getCarried().isEmpty()) {
            this.closeChest();
            if (this.chest != null) this.skippedChests.add(this.chest);
            this.setStage(this.findInv(AutoWardenSP::isCarrot) == -1
                  && this.findChest(pos -> isChestType(pos, ChestType.SINGLE) && !this.skippedChests.contains(pos)) != null
               ? Stage.SUPPLY : Stage.BUFF);
         }
         return;
      }
      if (p.tickCount % 20 == 0 && this.hasLootToDeposit() && this.nearDepositChest() != null) {
         this.setStage(Stage.DEPOSIT);
         return;
      }
      if (!this.needsSupplies()) {
         this.setStage(Stage.BUFF);
         return;
      }
      this.approachChest(ChestType.SINGLE, Stage.BUFF);
   }

   private void tickBuff(LocalPlayer p) {
      if (p.getHealth() < 16.0F && p.getFoodData().getFoodLevel() >= 18) return;
      int target = this.targetAnarchy();
      int current = this.sidebarAnarchy();
      String command = "clan home " + this.clanHome.getAsInt();
      if (target > 0 && current > 0 && current != target) {
         this.warp(command, target, Stage.HUNT);
      } else {
         this.warp(command, 0, Stage.HUNT);
      }
   }

   private void tickWarp(LocalPlayer p) {
      if (this.warpAnarchy > 0) {
         if (this.sidebarAnarchy() != this.warpAnarchy) {
            if (this.commandSent && !this.timer.passed(20000L)) return;
            this.closeChest();
            this.stopPath();
            p.connection.sendCommand("an" + this.warpAnarchy);
            this.commandSent = true;
            this.timer.reset();
            return;
         }
         if (this.commandSent && !this.timer.passed(4000L)) return;
         this.warpAnarchy = 0;
         this.commandSent = false;
         this.teleported = false;
         this.timer.reset();
         return;
      }

      if (this.warpCommand == null) {
         this.setStage(this.warpNext);
         return;
      }
      if (!this.commandSent) {
         this.closeChest();
         this.stopPath();
         p.connection.sendCommand(this.warpCommand);
         this.commandSent = true;
         this.timer.reset();
         return;
      }
      if (!this.teleported) {
         if (this.teleportPending()) this.timer.reset();
         if (this.timer.passed(8000L)) this.commandSent = false;
         return;
      }
      if (this.teleportPending() || this.throwBottles()) return;

      if (this.warpNext == Stage.HUNT) {
         int current = this.sidebarAnarchy();
         int target = this.targetAnarchy();
         if (current > 0 && target > 0 && current != target) {
            say("Клан-хом утащил на анархию " + current + " вместо " + target + " — убираю её из списка выездных.");
            this.anarchies.remove(Integer.valueOf(target));
         }
         this.lootedChests.clear();
         this.lootedCount = 0;
         this.chestReadyAt.clear();
      }
      this.setStage(this.warpNext);
   }

   private void tickHunt(LocalPlayer p) {
      if (!inArena(p.blockPosition())) {
         if (p.tickCount % 20 == 0 && this.hasLootToDeposit() && this.nearDepositChest() != null) {
            this.stopPath();
            this.setStage(Stage.DEPOSIT);
            return;
         }
         if (!this.moveTimer.passed(3000L)) return;
         this.moveTimer.reset();
         this.goTo(clampToArena(p.blockPosition()));
         return;
      }

      if (this.inChest()) {
         if (!this.quickMoveAll(true, slot -> !isJunk(slot.getItem()))) return;
         this.closeChest();
         if (this.tookLoot) this.lootedCount++;
         this.tookLoot = false;
         return;
      }

      if (this.lootedCount < 2 && !this.inventoryAlmostFull() && p.getHealth() >= 7.0F && p.getFoodData().getFoodLevel() > 6) {
         if (p.tickCount % 5 == 0) {
            BlockPos target = this.findReadyChest();
            if (target == null) target = this.soonestChest();
            if (target != null) {
               this.chestWasReady = this.chestTimer(target) < 0;
               this.chest = target;
               this.standPos = this.findStandPos(target);
               this.goTo(this.standPos != null ? this.standPos : target);
               this.setStage(Stage.CHEST);
               return;
            }
         }
         this.wander();
         return;
      }

      if (!this.bossBars().isEmpty()) {
         this.wander();
         return;
      }
      this.stopPath();
      this.setStage(Stage.ARENA);
   }

   private void tickChest(LocalPlayer p) {
      if (this.chest == null || !(f_11537.level.getBlockEntity(this.chest) instanceof ChestBlockEntity)) {
         this.stopPath();
         this.setStage(Stage.HUNT);
         return;
      }
      if (this.inChest()) {
         if (!this.quickMoveAll(true, slot -> !isJunk(slot.getItem())) && !this.timer.passed(10000L)) return;
         this.closeChest();
         this.lootedChests.add(this.chest);
         if (this.tookLoot) this.lootedCount++;
         this.setStage(Stage.HUNT);
         return;
      }
      if (this.chestWasReady && this.chestTimer(this.chest) >= 0) {
         // Хтось встиг раніше — сундук знову на таймері.
         this.lootedChests.add(this.chest);
         this.stopPath();
         this.setStage(Stage.HUNT);
         return;
      }
      if (!this.approach(this.chest, this.standPos)) return;
      if (this.chestTimer(this.chest) > 0 && !this.timer.passed(360000L)) {
         this.stopPath();
         return;
      }
      if (this.openTicks++ > 200) {
         this.lootedChests.add(this.chest);
         this.setStage(Stage.HUNT);
         return;
      }
      if (!this.inReach(this.chest)) {
         if (this.openTicks % 20 == 1) this.goTo(this.standPos != null ? this.standPos : this.chest);
         return;
      }
      this.stopPath();
      this.openChest(this.chest);
   }

   private void tickArena(LocalPlayer p) {
      if (this.throwBottles()) return;
      int button = this.arenaButtonSlot();
      if (button != -1) {
         if (p.tickCount % 2 != 0) return;
         this.click(button, 0, ContainerInput.PICKUP);
         this.timer.reset();
         return;
      }
      if (this.teleported) {
         if (!this.timer.passed(1500L)) return;
         this.warp("home home", this.homeAnarchy, Stage.DEPOSIT);
         return;
      }
      if (!this.commandSent) {
         p.connection.sendCommand("darena");
         this.commandSent = true;
         this.timer.reset();
         return;
      }
      if (!this.timer.passed(4000L)) return;
      this.closeChest();
      this.commandSent = false;
   }

   private void tickDeposit() {
      if (this.inChest()) {
         if (!this.quickMoveAll(false, this::shouldDeposit)) {
            if (!(f_11537.player.containerMenu instanceof ChestMenu menu) || this.firstEmptyChestSlot(menu) != -1) return;
            say("Двойной сундук заполнен, ищу следующий.");
            this.skippedChests.add(this.chest);
            this.closeChest();
            this.setStage(Stage.DEPOSIT);
            return;
         }
         if (!this.depositExtraCarrots()) return;
         this.closeChest();
         if (++this.rounds > 2) this.rotationIndex++;
         this.setStage(Stage.SUPPLY);
         return;
      }
      this.approachChest(ChestType.LEFT, Stage.DEPOSIT);
   }

   private void handleDeath() {
      this.died = false;
      this.releaseUse();
      this.stopPath();
      this.lootedChests.clear();
      if (f_11537.gui.screen() instanceof DeathScreen) {
         f_11537.player.respawn();
         f_11537.gui.setScreen(null);
      }
      this.warp("home", this.homeAnarchy, Stage.DEPOSIT);
   }

   // ------------------------------------------------------------------ stage helpers

   private void setStage(Stage next) {
      this.stage = next;
      this.timer.reset();
      this.approachTicks = 0;
      this.openTicks = 0;
      this.idleClicks = 0;
      this.splitClicks = 0;
      this.heldSlot = -1;
      this.tookLoot = false;
      this.commandSent = false;
      this.teleported = false;
      this.releaseUse();
      if (next != Stage.CHEST) {
         this.chest = null;
         this.standPos = null;
      }
      if (next == Stage.BUFF) this.skippedChests.clear();
   }

   private void warp(String command, int anarchy, Stage next) {
      this.warpCommand = command;
      this.warpAnarchy = anarchy;
      this.warpNext = next;
      this.setStage(Stage.WARP);
   }

   private int targetAnarchy() {
      return !this.anarchies.isEmpty() && this.rounds >= 2 ? this.anarchies.get(this.rotationIndex % this.anarchies.size()) : this.homeAnarchy;
   }

   // ------------------------------------------------------------------ movement

   private void goTo(BlockPos pos) {
      if (pos == null) return;
      if (!this.pathing || !pos.equals(this.pathTarget) || this.pathTimer.passed(3000L)) {
         DimasikClient.m_9057().m_9049().m_2813().clearRotation(this.chestRotation);
         this.pathing = true;
         this.pathTarget = pos;
         this.pathTimer.reset();
         Goal goal = f_11537.level.getBlockState(pos).getCollisionShape(f_11537.level, pos).isEmpty()
            ? new GoalBlock(pos.getX(), pos.getY(), pos.getZ())
            : new GoalNear(pos, 2);
         var process = bot().getCustomGoalProcess();
         if (!process.isActive() || !goal.equals(process.getGoal())) process.setGoalAndPath(goal);
      }
   }

   private void stopPath() {
      if (this.pathing) {
         this.pathing = false;
         this.pathTarget = null;
         bot().getPathingBehavior().cancelEverything();
      }
   }

   private boolean moving() {
      return f_11537.player.getDeltaMovement().horizontalDistanceSqr() > 0.001;
   }

   private void wander() {
      if (!this.moveTimer.passed(this.stuckTicks >= 8 ? 1500L : 7000L)) return;
      this.stuckTicks = 0;
      this.moveTimer.reset();
      BlockPos best = null;
      double bestDistance = -1.0;
      for (int i = 0; i < 24; i++) {
         BlockPos candidate = new BlockPos(
            ThreadLocalRandom.current().nextInt(WALK_MIN_X, WALK_MAX_X), f_11537.player.blockPosition().getY(),
            ThreadLocalRandom.current().nextInt(WALK_MIN_Z, WALK_MAX_Z));
         double distance = Math.min(this.distanceToRecent(candidate), this.distanceToEntities(candidate));
         if (distance > bestDistance) {
            bestDistance = distance;
            best = candidate;
            if (distance >= 50.0) break;
         }
      }
      this.recentWalkTargets.add(best);
      if (this.recentWalkTargets.size() > 5) this.recentWalkTargets.remove(0);
      this.goTo(best);
   }

   private double distanceToRecent(BlockPos pos) {
      double min = Double.MAX_VALUE;
      for (BlockPos other : this.recentWalkTargets) {
         min = Math.min(min, Math.hypot(other.getX() - pos.getX(), other.getZ() - pos.getZ()));
      }
      return min;
   }

   private double distanceToEntities(BlockPos pos) {
      double min = Double.MAX_VALUE;
      for (Entity entity : f_11537.level.getEntities(f_11537.player, new AABB(pos).inflate(64.0),
            e -> e instanceof Player || e instanceof Warden)) {
         min = Math.min(min, Math.hypot(entity.getX() - pos.getX(), entity.getZ() - pos.getZ()));
      }
      return min;
   }

   private void updateSneak() {
      Block below = f_11537.level.getBlockState(f_11537.player.blockPosition().below()).getBlock();
      if (below instanceof SlabBlock || below instanceof StairBlock) {
         if (!this.sneakHeld) {
            f_11537.options.keyShift.setDown(true);
            this.sneakHeld = true;
         }
      } else {
         this.releaseSneak();
      }
   }

   private void releaseSneak() {
      if (this.sneakHeld) {
         f_11537.options.keyShift.setDown(false);
         this.sneakHeld = false;
      }
   }

   // ------------------------------------------------------------------ chests

   private boolean approach(BlockPos target, BlockPos stand) {
      LocalPlayer p = f_11537.player;
      if ((stand == null || p.distanceToSqr(Vec3.atBottomCenterOf(stand)) >= 0.6)
            && p.getEyePosition().distanceTo(Vec3.atCenterOf(target)) > 2.5
            && (!this.inReach(target) || stand != null && this.approachTicks <= 80)) {
         this.approachTicks++;
         if (this.approachTicks % 20 == 0) this.goTo(stand != null ? stand : target);
         if (this.approachTicks > 300 || this.approachTicks > 12 && this.stuckTicks > 20) {
            this.stopPath();
            return true;
         }
         return false;
      }
      this.approachTicks = 0;
      return true;
   }

   private void approachChest(ChestType type, Stage fallback) {
      if (this.chest == null) {
         if (f_11537.player.tickCount % 5 != 0) return;
         this.chest = this.findChest(pos -> isChestType(pos, type) && !this.skippedChests.contains(pos));
         if (this.chest == null) {
            if (!this.timer.passed(20000L)) return;
            if (!this.skippedChests.isEmpty()) {
               this.skippedChests.clear();
               this.timer.reset();
               return;
            }
            if (type == ChestType.SINGLE) {
               say("Рядом нет сундука с ресурсами.");
               say("Поставь маленький сундук рядом с собой и заполни его: §7Зелье невидимости§r, §7золотые морковки§r, по желанию §7Зелье скорости§r.");
               say("Ещё на Warden оставь §7/clan home§r с любым названием, а дома — большой сундук, куда бот будет складывать ресурсы.");
            } else if (fallback == this.stage) {
               say("Не вижу двойного сундука для сдачи — он должен стоять там, куда ведёт /home home. Жду.");
               this.timer.reset();
               return;
            }
            this.setStage(fallback);
         } else {
            this.standPos = this.findStandPos(this.chest);
            if (this.stage == Stage.DEPOSIT) say("Сдаю лут: двойной сундук " + this.chest.toShortString() + ".");
            this.goTo(this.standPos != null ? this.standPos : this.chest);
         }
      } else if (this.approach(this.chest, this.standPos)) {
         if (this.openTicks++ > 200) {
            say("Не смог открыть сундук " + this.chest.toShortString() + " за 10с"
               + (this.inReach(this.chest) ? " (стою рядом, но клик не проходит)" : " (не могу подойти)") + ".");
            this.skippedChests.add(this.chest);
            this.setStage(fallback);
         } else if (!this.inReach(this.chest)) {
            if (this.openTicks % 20 == 1) this.goTo(this.standPos != null ? this.standPos : this.chest);
         } else {
            this.stopPath();
            this.openChest(this.chest);
         }
      }
   }

   private void openChest(BlockPos pos) {
      LocalPlayer p = f_11537.player;
      this.releaseSneak();
      Vec3 center = Vec3.atCenterOf(pos);
      Vec3 dir = center.subtract(p.getEyePosition()).normalize();
      float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
      float pitch = (float)Math.toDegrees(-Math.asin(Mth.clamp(dir.y, -1.0, 1.0)));
      float jitter = (float)((Math.sin(p.tickCount * 0.31F) * 0.5 + Math.sin(p.tickCount * 0.73F + 1.1F) * 0.3
         + Math.sin(p.tickCount * 1.7F + 2.6F) * 0.2) * 8.0);
      float targetYaw = yaw + jitter;
      float targetPitch = Mth.clamp(pitch + jitter / 4.0F, -90.0F, 90.0F);
      this.chestRotation.m_2950(targetYaw, targetPitch);
      DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.chestRotation, 3, 1);
      if (p.tickCount % 2 == 0 && (this.openTicks > 60
            || Math.abs(Mth.wrapDegrees(targetYaw - p.getYRot())) <= 5.0F && Math.abs(targetPitch - p.getXRot()) <= 5.0F)) {
         BlockHitResult hit = f_11537.level.clip(new ClipContext(p.getEyePosition(), center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
         if (!this.sameChest(hit.getBlockPos(), pos)) {
            hit = new BlockHitResult(center, Direction.UP, pos, false);
         }
         f_11537.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
         p.swing(InteractionHand.MAIN_HAND);
         this.timer.reset();
      }
   }

   private boolean sameChest(BlockPos hit, BlockPos chest) {
      return hit.equals(chest)
         || hit.distSqr(chest) <= 1.0 && f_11537.level.getBlockEntity(hit) instanceof ChestBlockEntity && !isChestType(chest, ChestType.SINGLE);
   }

   private boolean inReach(BlockPos pos) {
      return pos != null && f_11537.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= f_11537.player.blockInteractionRange() - 1.0;
   }

   private static boolean isChestType(BlockPos pos, ChestType type) {
      BlockState state = f_11537.level.getBlockState(pos);
      if (!state.hasProperty(BlockStateProperties.CHEST_TYPE)) return false;
      ChestType actual = state.getValue(BlockStateProperties.CHEST_TYPE);
      return type == ChestType.SINGLE ? actual == ChestType.SINGLE : actual != ChestType.SINGLE;
   }

   private static boolean inArena(BlockPos pos) {
      return inOverworldStatic() && pos.getX() >= ARENA_MIN_X && pos.getX() <= ARENA_MAX_X && pos.getZ() >= ARENA_MIN_Z && pos.getZ() <= ARENA_MAX_Z;
   }

   private static BlockPos clampToArena(BlockPos pos) {
      return new BlockPos(Mth.clamp(pos.getX(), WALK_MIN_X, WALK_MAX_X), pos.getY(), Mth.clamp(pos.getZ(), WALK_MIN_Z, WALK_MAX_Z));
   }

   private interface ChestVisitor {
      void visit(BlockPos pos);
   }

   private void forEachChest(int radiusChunks, ChestVisitor visitor) {
      LocalPlayer p = f_11537.player;
      int cx = p.blockPosition().getX() >> 4;
      int cz = p.blockPosition().getZ() >> 4;
      for (int x = cx - radiusChunks; x <= cx + radiusChunks; x++) {
         for (int z = cz - radiusChunks; z <= cz + radiusChunks; z++) {
            if (!f_11537.level.hasChunk(x, z)) continue;
            if (!(f_11537.level.getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;
            for (BlockEntity be : List.copyOf(chunk.getBlockEntities().values())) {
               if (be instanceof ChestBlockEntity && !(be instanceof TrappedChestBlockEntity)) {
                  visitor.visit(be.getBlockPos().immutable());
               }
            }
         }
      }
   }

   private BlockPos findChest(Predicate<BlockPos> filter) {
      BlockPos[] best = {null};
      double[] bestDistance = {Double.MAX_VALUE};
      this.forEachChest(9, pos -> {
         double distance = f_11537.player.distanceToSqr(Vec3.atCenterOf(pos));
         if (distance <= 16384.0 && distance < bestDistance[0] && filter.test(pos)) {
            bestDistance[0] = distance;
            best[0] = pos;
         }
      });
      return best[0];
   }

   private BlockPos nearDepositChest() {
      return this.findChest(pos -> isChestType(pos, ChestType.LEFT) && !this.skippedChests.contains(pos)
         && f_11537.player.distanceToSqr(Vec3.atCenterOf(pos)) < 1024.0);
   }

   private BlockPos findReadyChest() {
      BlockPos[] best = {null};
      double[] bestDistance = {Double.MAX_VALUE};
      int open = this.openDistance.getAsInt();
      this.forEachChest(9, pos -> {
         if (!inArena(pos) || !isChestType(pos, ChestType.SINGLE)) return;
         int seconds = this.chestTimer(pos);
         if (seconds >= 0) this.chestReadyAt.put(pos, System.currentTimeMillis() + seconds * 1000L);
         else this.chestReadyAt.remove(pos);
         double distance = f_11537.player.distanceToSqr(Vec3.atCenterOf(pos));
         if (!this.lootedChests.contains(pos) && seconds <= open && !this.isDangerous(pos)
               && (seconds >= 0 || distance <= 225.0) && distance < bestDistance[0]) {
            bestDistance[0] = distance;
            best[0] = pos;
         }
      });
      return best[0];
   }

   private BlockPos soonestChest() {
      BlockPos best = null;
      long limit = System.currentTimeMillis() + this.openDistance.getAsInt() * 1000L;
      for (Map.Entry<BlockPos, Long> entry : this.chestReadyAt.entrySet()) {
         if (f_11537.level.getBlockEntity(entry.getKey()) instanceof ChestBlockEntity
               && !this.lootedChests.contains(entry.getKey()) && entry.getValue() < limit) {
            limit = entry.getValue();
            best = entry.getKey();
         }
      }
      return best;
   }

   private boolean isDangerous(BlockPos pos) {
      if (!f_11537.level.getEntitiesOfClass(Warden.class, new AABB(pos).inflate(6.0), Warden::isAlive).isEmpty()) return true;
      for (Player player : f_11537.level.players()) {
         if (player != f_11537.player && player.position().distanceToSqr(Vec3.atCenterOf(pos)) <= 25.0 && hasArmor(player)) return true;
      }
      return false;
   }

   private static boolean hasArmor(Player player) {
      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         if (!player.getItemBySlot(slot).isEmpty()) return true;
      }
      return false;
   }

   private int chestTimer(BlockPos pos) {
      if (pos == null || f_11537.level == null) return -1;
      for (Entity entity : f_11537.level.getEntities(f_11537.player, new AABB(pos).inflate(3.0, 4.0, 3.0),
            e -> e instanceof ArmorStand stand && stand.hasCustomName() || e instanceof Display.TextDisplay)) {
         String text = (entity instanceof Display.TextDisplay display ? display.getText() : entity.getName())
            .getString().replaceAll(COLOR_CODES, "").trim();
         Matcher m = TIMER.matcher(text);
         if (m.find()) {
            if (m.group(1) != null) return Integer.parseInt(m.group(1)) * 60 + Integer.parseInt(m.group(2));
            if (m.group(3) != null) return Integer.parseInt(m.group(3));
            return Integer.parseInt(m.group(4)) * 60;
         }
      }
      return -1;
   }

   private boolean standable(BlockPos pos) {
      var level = f_11537.level;
      return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
         && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
         && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
         && !isHazard(pos) && !isHazard(pos.above()) && !isHazard(pos.below());
   }

   private static boolean isHazard(BlockPos pos) {
      BlockState state = f_11537.level.getBlockState(pos);
      return state.is(Blocks.TWISTING_VINES) || state.is(Blocks.TWISTING_VINES_PLANT) || state.is(Blocks.WEEPING_VINES)
         || state.is(Blocks.WEEPING_VINES_PLANT) || state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.SCULK_SHRIEKER);
   }

   private BlockPos findStandPos(BlockPos chest) {
      BlockPos best = null;
      double bestDistance = Double.MAX_VALUE;
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
               if (dx == 0 && dz == 0) continue;
               BlockPos candidate = chest.offset(dx, dy, dz);
               double distance = f_11537.player.distanceToSqr(Vec3.atBottomCenterOf(candidate));
               if (distance < bestDistance && this.standable(candidate)) {
                  bestDistance = distance;
                  best = candidate;
               }
            }
         }
      }
      return best;
   }

   // ------------------------------------------------------------------ inventory

   private boolean inChest() {
      return f_11537.gui.screen() instanceof AbstractContainerScreen<?> && f_11537.player.containerMenu instanceof ChestMenu;
   }

   private void closeChest() {
      if (f_11537.gui.screen() != null) f_11537.player.closeContainer();
   }

   private void click(int slotId, int button, ContainerInput input) {
      if (slotId < 0) return;
      LocalPlayer p = f_11537.player;
      f_11537.gameMode.handleContainerInput(p.containerMenu.containerId, slotId, button, input, p);
   }

   /** Inventory index (0-35) → slot id in the currently open menu. */
   private int screenSlot(int inventoryIndex) {
      if (inventoryIndex < 0) return -1;
      LocalPlayer p = f_11537.player;
      for (Slot slot : p.containerMenu.slots) {
         if (slot.container == p.getInventory() && slot.getContainerSlot() == inventoryIndex) return slot.index;
      }
      return -1;
   }

   private void swapToHotbar(int inventoryIndex, int hotbarSlot) {
      LocalPlayer p = f_11537.player;
      if (inventoryIndex < 0 || hotbarSlot < 0 || hotbarSlot > 8 || p.containerMenu != p.inventoryMenu) return;
      int slotId = this.screenSlot(inventoryIndex);
      if (slotId < 0) return;
      f_11537.gameMode.handleContainerInput(p.inventoryMenu.containerId, slotId, hotbarSlot, ContainerInput.SWAP, p);
   }

   private int findRange(Predicate<ItemStack> filter, int from, int to) {
      for (int i = to; i >= from; i--) {
         if (filter.test(f_11537.player.getInventory().getItem(i))) return i;
      }
      return -1;
   }

   private int findInv(Predicate<ItemStack> filter) {
      return this.findRange(filter, 0, 35);
   }

   private int findEmpty(int from, int to) {
      return this.findRange(ItemStack::isEmpty, from, to);
   }

   private int findItem(Item item, int from, int to) {
      return this.findRange(stack -> stack.is(item), from, to);
   }

   private void selectSlot(int slot) {
      if (slot >= 0 && slot <= 8) f_11537.player.getInventory().setSelectedSlot(slot);
   }

   private int selectedSlot() {
      return f_11537.player.getInventory().getSelectedSlot();
   }

   private int firstEmptyChestSlot(ChestMenu menu) {
      for (Slot slot : menu.slots) {
         if (slot.index < menu.getRowCount() * 9 && !slot.hasItem()) return slot.index;
      }
      return -1;
   }

   private static boolean hasEffect(ItemStack stack, Holder<MobEffect> effect) {
      if (!stack.is(Items.POTION)) return false;
      PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
      if (contents == null) return false;
      for (MobEffectInstance instance : contents.getAllEffects()) {
         if (instance.getEffect().value() == effect.value()) return true;
      }
      return false;
   }

   private static boolean isInvisibility(ItemStack stack) {
      return hasEffect(stack, MobEffects.INVISIBILITY);
   }

   private static boolean isSpeed(ItemStack stack) {
      return hasEffect(stack, MobEffects.SPEED);
   }

   private static boolean isCarrot(ItemStack stack) {
      return stack.is(Items.GOLDEN_CARROT);
   }

   private static boolean isSupply(ItemStack stack) {
      return isCarrot(stack) || isInvisibility(stack) || isSpeed(stack);
   }

   /** Предмети з сундуків арени, які не варто брати. */
   private static boolean isJunk(ItemStack stack) {
      return stack.is(Items.PIGLIN_HEAD) || stack.is(Items.ZOMBIE_HEAD) || stack.is(Items.DISC_FRAGMENT_5) || stack.is(Items.ENDER_CHEST)
         || stack.is(Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE) || stack.is(Items.PUFFERFISH) || stack.is(Items.ECHO_SHARD)
         || stack.is(Items.SCULK) || stack.is(Items.CREEPER_HEAD) || stack.is(Items.SKULL_BANNER_PATTERN) || stack.is(Items.NAUTILUS_SHELL)
         || stack.is(Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE) || stack.is(Items.COOKED_MUTTON) || stack.is(Items.SCULK_SENSOR)
         || stack.is(Items.GHAST_TEAR) || stack.is(Items.BLAZE_SPAWN_EGG) || stack.is(Items.ENCHANTING_TABLE)
         || stack.has(DataComponents.JUKEBOX_PLAYABLE);
   }

   private boolean isNeededSupply(ItemStack stack) {
      return isInvisibility(stack) && this.findInv(AutoWardenSP::isInvisibility) == -1
         || isSpeed(stack) && this.findInv(AutoWardenSP::isSpeed) == -1
         || isCarrot(stack) && this.findInv(AutoWardenSP::isCarrot) == -1;
   }

   private boolean shouldDeposit(Slot slot) {
      ItemStack stack = slot.getItem();
      if (isInvisibility(stack)) return slot.getContainerSlot() != this.findInv(AutoWardenSP::isInvisibility);
      if (isSpeed(stack)) return slot.getContainerSlot() != this.findInv(AutoWardenSP::isSpeed);
      if (isCarrot(stack)) return slot.getContainerSlot() != this.findInv(AutoWardenSP::isCarrot);
      return true;
   }

   private boolean needsSupplies() {
      return this.findInv(AutoWardenSP::isInvisibility) == -1 || this.findInv(AutoWardenSP::isCarrot) == -1;
   }

   private boolean inventoryAlmostFull() {
      int used = 0;
      for (int i = 0; i < 36; i++) {
         if (!f_11537.player.getInventory().getItem(i).isEmpty() && ++used >= 24) return true;
      }
      return false;
   }

   private boolean hasLootToDeposit() {
      int carrots = 0;
      for (int i = 0; i < 36; i++) {
         ItemStack stack = f_11537.player.getInventory().getItem(i);
         if (stack.isEmpty()) continue;
         if (isCarrot(stack)) carrots += stack.getCount();
         else if (!isSupply(stack)) return true;
      }
      return carrots > 1;
   }

   /** Shift-click every matching stack (chest side when fromChest, else player side). Returns true when done. */
   private boolean quickMoveAll(boolean fromChest, Predicate<Slot> filter) {
      if (!(f_11537.player.containerMenu instanceof ChestMenu menu)) return true;
      this.stopPath();
      for (Slot slot : menu.slots) {
         if (slot.index >= menu.getRowCount() * 9 != fromChest && slot.hasItem() && filter.test(slot)) {
            this.idleClicks = 0;
            this.tookLoot = true;
            if (f_11537.player.tickCount % 2 == 0) this.click(slot.index, 0, ContainerInput.QUICK_MOVE);
            return false;
         }
      }
      return ++this.idleClicks >= 3;
   }

   /** Бере з сундука по одному зіллю невидимості/швидкості та золоту морквину. Returns true when done. */
   private boolean takeSupplies() {
      if (!(f_11537.player.containerMenu instanceof ChestMenu menu)) return true;
      this.stopPath();
      if (f_11537.player.tickCount % 2 != 0) return false;
      if (!menu.getCarried().isEmpty()) {
         if (this.isNeededSupply(menu.getCarried()) && this.findEmpty(0, 35) != -1) {
            this.click(this.screenSlot(this.findEmpty(0, 35)), this.splitClicks++ < 4 ? 1 : 0, ContainerInput.PICKUP);
         } else {
            int target = this.heldSlot != -1 ? this.heldSlot
               : (this.firstEmptyChestSlot(menu) != -1 ? this.firstEmptyChestSlot(menu) : this.screenSlot(this.findEmpty(0, 35)));
            this.click(target, 0, ContainerInput.PICKUP);
            this.heldSlot = -1;
         }
         return false;
      }
      this.heldSlot = -1;
      this.splitClicks = 0;
      if (this.findEmpty(0, 35) == -1) return true;
      for (Slot slot : menu.slots) {
         if (slot.index < menu.getRowCount() * 9 && slot.hasItem() && this.isNeededSupply(slot.getItem())) {
            this.idleClicks = 0;
            if (slot.getItem().getCount() == 1) {
               this.click(slot.index, 0, ContainerInput.QUICK_MOVE);
               return false;
            }
            this.heldSlot = slot.index;
            this.click(slot.index, 0, ContainerInput.PICKUP);
            return false;
         }
      }
      return ++this.idleClicks >= 3;
   }

   /** Здає зайві золоті морквини, залишаючи одну. Returns true when done. */
   private boolean depositExtraCarrots() {
      if (!(f_11537.player.containerMenu instanceof ChestMenu menu)) return true;
      if (f_11537.player.tickCount % 2 != 0) return false;
      ItemStack carried = menu.getCarried();
      if (!carried.isEmpty()) {
         if (!isCarrot(carried)) return true;
         if (this.heldSlot != -1 && !menu.slots.get(this.heldSlot).hasItem()) {
            this.click(this.heldSlot, 1, ContainerInput.PICKUP);
            return false;
         }
         int empty = this.firstEmptyChestSlot(menu);
         if (empty == -1) {
            this.click(this.heldSlot, 0, ContainerInput.PICKUP);
            this.heldSlot = -1;
            say("Двойной сундук полон — излишек морковки остаётся с собой.");
            return true;
         }
         this.click(empty, 0, ContainerInput.PICKUP);
         return false;
      }
      int carrots = 0;
      for (Slot slot : menu.slots) {
         if (slot.index >= menu.getRowCount() * 9 && slot.hasItem() && isCarrot(slot.getItem())) carrots += slot.getItem().getCount();
      }
      if (carrots <= 1) return true;
      for (Slot slot : menu.slots) {
         if (slot.index >= menu.getRowCount() * 9 && slot.hasItem() && isCarrot(slot.getItem())) {
            this.heldSlot = slot.index;
            this.click(slot.index, 0, ContainerInput.PICKUP);
            return false;
         }
      }
      return true;
   }

   /** Викидає порожні пляшки з інвентаря. Returns true while busy. */
   private boolean throwBottles() {
      LocalPlayer p = f_11537.player;
      if (p.containerMenu != p.inventoryMenu || this.findItem(Items.GLASS_BOTTLE, 0, 35) == -1) {
         this.bottleThrows = 0;
         return false;
      }
      if (this.bottleThrows >= 5) return false;
      if (p.tickCount % 5 != 0) return true;
      this.bottleThrows++;
      this.click(this.screenSlot(this.findItem(Items.GLASS_BOTTLE, 0, 35)), 1, ContainerInput.THROW);
      return true;
   }

   private int arenaButtonSlot() {
      if (!(f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen)) return -1;
      var slots = screen.getMenu().slots;
      if (slots.size() > 24 && slots.get(24).hasItem() && slots.get(24).getItem().is(Items.PUFFERFISH)) return 24;
      for (Slot slot : slots) {
         if (slot.hasItem() && slot.getItem().getHoverName().getString().replaceAll(COLOR_CODES, "").contains("На Смотровую")) return slot.index;
      }
      return -1;
   }

   /** Тримає руку порожньою та прибирає пляшки з хотбару. Returns true when movement must wait. */
   private boolean handleHotbar() {
      LocalPlayer p = f_11537.player;
      if (f_11537.gui.screen() instanceof AbstractContainerScreen || this.consuming || p.isUsingItem() || p.tickCount % 5 != 0) return false;
      boolean hunting = this.stage == Stage.HUNT || this.stage == Stage.CHEST;
      int hotbarBottle = this.findItem(Items.GLASS_BOTTLE, 0, 8);
      if (hunting && hotbarBottle != -1) {
         if (this.selectedSlot() != hotbarBottle) this.selectSlot(hotbarBottle);
         else p.drop(true);
         return false;
      }
      if (hunting && this.findItem(Items.GLASS_BOTTLE, 0, 35) != -1 && this.findEmpty(0, 8) != -1) {
         this.swapToHotbar(this.findItem(Items.GLASS_BOTTLE, 0, 35), this.findEmpty(0, 8));
         return false;
      }
      if (p.getMainHandItem().isEmpty()) return false;
      if (this.findEmpty(0, 8) != -1) {
         this.selectSlot(this.findEmpty(0, 8));
         return false;
      }
      int junk = this.findRange(stack -> !stack.isEmpty() && !isSupply(stack), 0, 8);
      if (junk != -1 && this.findEmpty(9, 35) != -1) {
         this.stopPath();
         if (this.moving()) return true;
         this.swapToHotbar(this.findEmpty(9, 35), junk);
         return true;
      }
      return false;
   }

   // ------------------------------------------------------------------ consumables

   private boolean handleConsumables() {
      this.consuming = false;
      if (f_11537.gui.screen() instanceof AbstractContainerScreen) {
         this.releaseUse();
         return false;
      }
      LocalPlayer p = f_11537.player;
      boolean buffTime = this.stage == Stage.HUNT
         || this.stage == Stage.BUFF && this.sidebarAnarchy() == this.targetAnarchy() && !this.timer.passed(20000L);
      if (buffTime && effectMillis(MobEffects.INVISIBILITY) <= 240000L && this.findInv(AutoWardenSP::isInvisibility) != -1) {
         return this.useConsumable(AutoWardenSP::isInvisibility, 90.0F);
      }
      if (buffTime && effectMillis(MobEffects.SPEED) <= 50000L && this.findInv(AutoWardenSP::isSpeed) != -1) {
         return this.useConsumable(AutoWardenSP::isSpeed, 90.0F);
      }
      if (this.stage != Stage.HUNT && this.stage != Stage.CHEST && p.getFoodData().getFoodLevel() < 19
            && this.findInv(AutoWardenSP::isCarrot) != -1) {
         return this.useConsumable(AutoWardenSP::isCarrot, -90.0F);
      }
      this.releaseUse();
      return false;
   }

   private boolean useConsumable(Predicate<ItemStack> filter, float pitch) {
      LocalPlayer p = f_11537.player;
      this.consuming = true;
      if (this.moving()) {
         this.stopPath();
         return true;
      }
      this.useRotation.m_2950(p.getYRot(), pitch);
      DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.useRotation, 10, 1);
      if (Math.abs(p.getXRot() - pitch) > 15.0F) return true;
      int hotbar = this.findRange(filter, 0, 8);
      if (hotbar == -1) {
         if (p.tickCount % 4 == 0) this.swapToHotbar(this.findInv(filter), 8);
         return true;
      }
      if (this.selectedSlot() != hotbar) {
         this.selectSlot(hotbar);
         return true;
      }
      if (f_11537.gui.screen() == null) {
         f_11537.options.keyUse.setDown(true);
         return true;
      }
      if (!p.isUsingItem()) f_11537.gameMode.useItem(p, InteractionHand.MAIN_HAND);
      return true;
   }

   private void releaseUse() {
      if (f_11537.options != null) f_11537.options.keyUse.setDown(false);
   }

   private static long effectMillis(Holder<MobEffect> effect) {
      MobEffectInstance instance = f_11537.player.getEffect(effect);
      return instance == null ? 0L : instance.getDuration() * 50L;
   }

   // ------------------------------------------------------------------ world info

   private void trackChasers() {
      LocalPlayer me = f_11537.player;
      long now = System.currentTimeMillis();
      for (Player other : f_11537.level.players()) {
         if (other == me || me.distanceToSqr(other) > 900.0) continue;
         float towardsMe = (float)Math.toDegrees(Math.atan2(other.getX() - me.getX(), me.getZ() - other.getZ()));
         boolean looking = Math.abs(Mth.wrapDegrees(other.getYHeadRot() - towardsMe)) <= 25.0F;
         boolean approaching = (me.getX() - other.getX()) * (other.getX() - other.xo) + (me.getZ() - other.getZ()) * (other.getZ() - other.zo) > 0.01;
         if (looking && approaching) {
            this.chasedLast = now;
            if (this.chasedSince == 0L) this.chasedSince = now;
            return;
         }
      }
      if (now - this.chasedLast > 1500L) this.chasedSince = 0L;
   }

   private boolean isChased() {
      return this.chasedSince != 0L && System.currentTimeMillis() - this.chasedSince > 2500L;
   }

   private boolean inOverworld() {
      return inOverworldStatic();
   }

   private static boolean inOverworldStatic() {
      return f_11537.level != null && f_11537.level.dimension().identifier().getPath().equals("overworld");
   }

   private int sidebarAnarchy() {
      if (f_11537.level == null) return -1;
      Objective objective = f_11537.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
      if (objective == null) return -1;
      Matcher m = DIGITS.matcher(objective.getDisplayName().getString().replaceAll(COLOR_CODES, ""));
      int result = -1;
      while (m.find()) result = Integer.parseInt(m.group());
      return result;
   }

   private Map<java.util.UUID, LerpingBossEvent> bossBars() {
      Map<java.util.UUID, LerpingBossEvent> bars = ((BossHealthOverlayMixin_2)f_11537.gui.hud.getBossOverlay()).getBossBars();
      return bars == null ? Map.of() : bars;
   }

   private boolean teleportPending() {
      for (LerpingBossEvent bar : this.bossBars().values()) {
         if (TELEPORT.matcher(bar.getName().getString().replaceAll(COLOR_CODES, "").trim()).matches()) return true;
      }
      return false;
   }

   private static void say(String message) {
      AiTesterUtils.m_6731("[AutoWarden SP] " + message);
   }

   // ------------------------------------------------------------------ HUD

   public void renderHud(GuiGraphicsExtractor graphics) {
      if (graphics == null || f_11537.player == null || f_11537.level == null) return;
      int centerX = f_11537.getWindow().getGuiScaledWidth() / 2;
      int y = 2 + this.bossBars().size() * 19;
      long elapsed = this.startedAt > 0L ? System.currentTimeMillis() - this.startedAt : 0L;
      List<String> lines = new ArrayList<>();
      lines.add("AutoWarden SP — Информация");
      lines.add("Стадия: " + this.stage.name());
      lines.add("Время работы: " + String.format("%02d:%02d:%02d", elapsed / 3600000L, elapsed / 60000L % 60L, elapsed / 1000L % 60L));
      if (this.stage == Stage.CHEST && this.chest != null) {
         int seconds = this.chestTimer(this.chest);
         if (seconds >= 0) lines.add("Жду сундук: " + seconds + "с");
      }
      if (this.stage == Stage.HUNT) lines.add("Слутано сундуков: " + this.lootedCount);
      for (String line : lines) {
         graphics.text(f_11537.font, line, centerX - f_11537.font.width(line) / 2, y, -1, true);
         y += 10;
      }
   }

   private enum Stage {
      SUPPLY,
      BUFF,
      WARP,
      HUNT,
      CHEST,
      ARENA,
      DEPOSIT
   }

   private static final class Timer {
      private long start = System.currentTimeMillis();

      void reset() {
         this.start = System.currentTimeMillis();
      }

      boolean passed(long millis) {
         return System.currentTimeMillis() - this.start >= millis;
      }
   }
}
