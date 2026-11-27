package dev.dimasik.client.module.misc;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.Settings.Setting;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalBlock;
import baritone.api.pathing.goals.GoalTwoBlocks;
import baritone.utils.accessor.IPlayerControllerMP;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.StringSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.feature.AutoWardenUtils2;
import dev.dimasik.client.system.rotation.zenith.MiningAim;
import dev.dimasik.client.system.world.WorldMode2;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** FunTime's /warp mine workflow from Zenith. */
public final class AutoMineFT extends Module {
   private static final Logger LOGGER = LoggerFactory.getLogger(AutoMineFT.class);
   private static final BlockPos MINE_MIN = new BlockPos(69, 76, -9);
   private static final BlockPos MINE_MAX = new BlockPos(89, 84, 11);
   private static final AABB WARP_AREA = new AABB(55, 72, -23, 104, 96, 26);
   private static final AABB DROP_AREA = new AABB(68, 75, -10, 91, 87, 13);
   private static final Vec3 TIMER_CENTER = new Vec3(71.5, 86, 1.5);
   private static final AABB TIMER_AREA = AABB.ofSize(TIMER_CENTER, 3, 5, 3);
   private static final long RESET_PERIOD = 210_000;
   private static final long ESTIMATED_TRAVEL_TIME = 9_500;
   private static final Pattern TIMER = Pattern.compile("^(\\d{1,2}):([0-5]\\d)$");
   private static final Pattern NEXT_MINE = Pattern.compile("Следующая:\\s*(.+)");
   private static final Set<Item> JUNK = Set.of(Items.STONE, Items.COBBLESTONE, Items.GRANITE,
      Items.DIORITE, Items.ANDESITE, Items.DEEPSLATE, Items.COBBLED_DEEPSLATE, Items.TUFF,
      Items.GRAVEL, Items.DIRT, Items.CALCITE, Items.NETHERRACK, Items.BLACKSTONE, Items.SMOOTH_BASALT, Items.FLINT);
   private static final String AUTO = "Авто";
   private static final String NORMAL = "Обычная";
   private static final String BULLDOZER = "Бульдозер";
   private static final String BC_ERROR = "BcError";
   private static final String INSTANT = "Мгновенная";
   private static final String NONE = "Нет";
   private static final String DIAMONDS_ONLY = "Только алмазы";
   private static volatile PathScope boundedPath;

   private final Map<Ore, ModuleEntry> oreEntries = new EnumMap<>(Ore.class);
   private final Map<Block, Ore> oresByBlock = new HashMap<>();
   private final MultiChoiceSetting pickaxe = new MultiChoiceSetting("Кирка", new ModuleEntry(AUTO),
      new ModuleEntry(NORMAL), new ModuleEntry(BULLDOZER));
   private final SliderSetting bulldozerMin = new SliderSetting("Бульдозер от (руд)", 3, 1, 12).m_828(1)
      .m_822(() -> pickaxe.m_7568(AUTO));
   private final CheckboxSetting bulldozerSmelt = new CheckboxSetting("Плавить бульдозером", true)
      .m_822(() -> pickaxe.m_7568(AUTO));
   private final MultiChoiceSetting rotation = new MultiChoiceSetting("Ротация", new ModuleEntry(BC_ERROR),
      new ModuleEntry(INSTANT), new ModuleEntry(NONE));
   private final SliderSetting breakDelay = new SliderSetting("Задержка ломания (тики)", 2, 0, 5).m_828(1);
   private final SliderSetting minDurability = new SliderSetting("Мин. прочность", 40, 5, 500).m_828(5);
   private final StringSetting anarchies = new StringSetting("Анархии");
   private final SliderSetting waitReset = new SliderSetting("Ждать обновления (сек)", 45, 0, 210).m_828(5);
   private final CheckboxSetting rarePriority = new CheckboxSetting("Редкие шахты", true);
   private final CheckboxSetting autoSell = new CheckboxSetting("Авто-скупка (Q)", true);
   private final CheckboxSetting dropJunk = new CheckboxSetting("Выкидывать мусор", true);
   private final SliderSetting keepFree = new SliderSetting("Свободных слотов", 2, 1, 9).m_828(1);
   private final MultiChoiceSetting loot = new MultiChoiceSetting("Подбирать", new ModuleEntry("Всё ценное"),
      new ModuleEntry(DIAMONDS_ONLY), new ModuleEntry(NONE));
   private final SliderSetting mineReach = new SliderSetting("Дальность копания", 3, 1.5f, 4.5f).m_828(0.25f);
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AntiServerSwapEvent> packetListener = this::onPacket;
   private final MiningAim aim = new MiningAim();

   private final Map<Integer, MineInfo> mines = new HashMap<>();
   private final Map<BlockPos, Integer> bulldozerPending = new HashMap<>();
   private final Set<BlockPos> deniedBlocks = new HashSet<>();
   private final Map<BlockPos, Long> ignoredOres = new HashMap<>();
   private final Map<Integer, Long> ignoredDrops = new HashMap<>();
   private final List<Runnable> restoreBaritone = new ArrayList<>();
   private final Set<String> configuredBuyers = new TreeSet<>();

   private ClientPacketListener connection;
   private ClientLevel level;
   private State state = State.MINE;
   private long stateSince;
   private int ticks;
   private int stationaryTicks;
   private int currentAnarchy = -1;
   private int destinationAnarchy = -1;
   private long lastJoinCommand;
   private long lastWarpCommand;
   private String lastNotice = "";
   private Target breaking;
   private boolean clearingPath;
   private Goal ownedGoal;
   private BlockPos pathTarget;
   private long pathStarted;
   private long lastPathAttempt;
   private int pathAttempts;
   private int dropTarget = -1;
   private long dropStarted;

   private int buyerAttempts;
   private long lastBuyerAction;
   private long retryBuyerAt;
   private boolean buyerLoaded;
   private AbstractContainerMenu buyerMenu;
   private int pendingBuyerSlot = -1;
   private Item pendingBuyerItem;
   private boolean buyerConfirmed;
   private final Map<Integer, Integer> buyerSlotAttempts = new HashMap<>();

   public AutoMineFT() {
      super("AutoMineFT", "Автошахта FunTime через /warp mine", Category.MISC);
      for (Ore ore : Ore.values()) {
         oreEntries.put(ore, new ModuleEntry(ore.label, ore.enabledByDefault));
         for (Block block : ore.blocks) {
            oresByBlock.put(block, ore);
         }
      }
      m_795(new ItemListSetting("Руды", oreEntries.values().toArray(ModuleEntry[]::new)), pickaxe,
         bulldozerMin, bulldozerSmelt, rotation, breakDelay, minDurability, anarchies, waitReset,
         rarePriority, autoSell, dropJunk, keepFree, loot, mineReach);
   }

   @Override
   public void m_778() {
      if (rotation.m_7568(BC_ERROR)) {
         aim.prepare();
      }
      loadConfiguredBuyers();
      lastNotice = "";
   }

   @Override
   public void m_732() {
      disconnect();
   }

   public void disconnect() {
      resetMine();
      closeBuyer();
      connection = null;
      level = null;
      mines.clear();
      currentAnarchy = destinationAnarchy = -1;
      ticks = stationaryTicks = 0;
      lastJoinCommand = lastWarpCommand = retryBuyerAt = 0;
      state = State.MINE;
   }

   private void onTick(AhEvent3 event) {
      LocalPlayer player = f_11537.player;
      ClientPacketListener liveConnection = f_11537.getConnection();
      if (player == null || f_11537.level == null || f_11537.gameMode == null || liveConnection == null
         || WorldMode2.m_7620() != WorldMode2.FUNTIME) {
         if (connection != null) {
            disconnect();
         }
         return;
      }

      long now = System.currentTimeMillis();
      if (connection != liveConnection) {
         disconnect();
         connection = liveConnection;
      }
      if (level != f_11537.level) {
         resetMine();
         level = f_11537.level;
         buyerMenu = null;
         if (state == State.BUYER) {
            changeState(State.MINE, now);
         }
      }
      ticks++;
      if (updateTravel(now)) {
         return;
      }
      if (!WARP_AREA.contains(player.position())) {
         resetMine();
         closeBuyer();
         changeState(State.WARP, now);
         if (now - lastWarpCommand >= 15_000) {
            lastWarpCommand = now;
            connection.sendCommand("warp mine");
         }
         return;
      }

      if (ticks % 10 == 0) {
         observeTimer(now);
      }
      if (state == State.BUYER) {
         if (autoSell.m_8768()) {
            tickBuyer(now);
         } else {
            finishBuyer(now, false);
         }
         return;
      }
      if (f_11537.gui.screen() instanceof AbstractContainerScreen<?> && !(f_11537.gui.screen() instanceof InventoryScreen)) {
         stopMining();
         forgetPath();
         return;
      }
      if (autoSell.m_8768() && now >= retryBuyerAt && !configuredBuyers.contains(buyerKey())) {
         if (f_11537.gui.screen() == null) {
            startBuyer(now);
         }
         return;
      }

      var input = player.input.keyPresses;
      stationaryTicks = input.forward() || input.backward() || input.left() || input.right()
         || input.jump() || player.isSprinting() || pathRunning() ? 0 : stationaryTicks + 1;
      if (manageInventory(player)) {
         stopMining();
         return;
      }
      if (mineChunksLoaded()) {
         mine(now);
      } else {
         stopMining();
         forgetPath();
      }
   }

   private boolean updateTravel(long now) {
      int detected = AutoWardenUtils2.m_9441();
      if (detected < 1) {
         stopMining();
         forgetPath();
         closeBuyer();
         currentAnarchy = -1;
         changeState(State.TRAVEL, now);
         if (destinationAnarchy < 1) {
            destinationAnarchy = configuredAnarchies().stream().findFirst().orElse(-1);
         }
         if (destinationAnarchy > 0) {
            joinAnarchy(destinationAnarchy, now);
         } else {
            notice("Зайди на анархию или заполни настройку «Анархии».");
         }
         return true;
      }
      if (detected != currentAnarchy) {
         resetMine();
         if (state == State.BUYER) {
            closeBuyer();
            changeState(State.MINE, now);
         }
         currentAnarchy = detected;
         lastWarpCommand = 0;
         retryBuyerAt = 0;
      }
      if (destinationAnarchy > 0 && detected != destinationAnarchy) {
         changeState(State.TRAVEL, now);
         if (now - stateSince <= 30_000) {
            joinAnarchy(destinationAnarchy, now);
            return true;
         }
         notice("Не удалось перейти на " + destinationAnarchy + ", остаюсь на " + detected);
      }
      destinationAnarchy = -1;
      if (state == State.TRAVEL) {
         changeState(State.WARP, now);
      }
      return false;
   }

   private List<Integer> configuredAnarchies() {
      Set<Integer> servers = new LinkedHashSet<>();
      for (String value : anarchies.m_8768().split("[,;\\s]+")) {
         try {
            int number = Integer.parseInt(value);
            if (number > 0) {
               servers.add(number);
            }
         } catch (NumberFormatException ignored) {
            // An empty list means waiting on the current anarchy.
         }
      }
      return List.copyOf(servers);
   }

   private void joinAnarchy(int anarchy, long now) {
      if (now - lastJoinCommand >= 5_000) {
         lastJoinCommand = now;
         connection.sendCommand("an" + anarchy);
      }
   }

   private void observeTimer(long now) {
      if (f_11537.player.position().distanceToSqr(TIMER_CENTER) > 64 * 64) {
         return;
      }
      MineInfo mine = mines.computeIfAbsent(currentAnarchy, ignored -> new MineInfo());
      for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, TIMER_AREA)) {
         Component name = stand.getCustomName();
         if (name == null) {
            continue;
         }
         String line = name.getString().trim();
         var nextMine = NEXT_MINE.matcher(line);
         var timer = TIMER.matcher(line);
         if (nextMine.find()) {
            mine.nextType = nextMine.group(1).trim();
         } else if (timer.matches()) {
            int seconds = Integer.parseInt(timer.group(1)) * 60 + Integer.parseInt(timer.group(2));
            mine.resetAt = now + seconds * 1_000L;
            if (mine.lastSeconds >= 0 && seconds > mine.lastSeconds + 20) {
               resetMine();
               if (state == State.WAIT) {
                  changeState(State.MINE, now);
               }
               notice("Шахта обновилась.");
            }
            mine.lastSeconds = seconds;
         }
      }
   }

   private void waitOrSwitch(long now) {
      stopMining();
      forgetPath();
      MineInfo current = mines.computeIfAbsent(currentAnarchy, ignored -> new MineInfo());
      if (state != State.WAIT) {
         current.depletedAt = now;
      }
      long reset = current.nextReset(now);
      if (reset == 0 || reset - now > waitReset.m_8768() * 1_000) {
         int destination = currentAnarchy;
         double cost = travelCost(currentAnarchy, now, 0);
         for (int server : configuredAnarchies()) {
            double estimate = travelCost(server, now, ESTIMATED_TRAVEL_TIME);
            if (server != currentAnarchy && estimate + 5_000 < cost) {
               destination = server;
               cost = estimate;
            }
         }
         if (destination != currentAnarchy) {
            notice("Шахта выкопана, перехожу на " + destination);
            destinationAnarchy = destination;
            changeState(State.TRAVEL, now);
            joinAnarchy(destination, now);
            return;
         }
      }
      if (state != State.WAIT) {
         notice("Шахта выкопана, жду обновления" + (reset == 0 ? "." : " (" + (reset - now) / 1000 + " с)."));
      }
      changeState(State.WAIT, now);
   }

   private double travelCost(int anarchy, long now, long travel) {
      MineInfo mine = mines.get(anarchy);
      if (mine == null || mine.resetAt == 0) {
         if (mine != null && mine.depletedAt != 0 && mine.depletedAt + RESET_PERIOD > now + travel) {
            return mine.depletedAt + RESET_PERIOD - now;
         }
         return travel + (anarchy == currentAnarchy ? 40_000 : 25_000);
      }
      long arrival = now + travel;
      long reset = mine.nextReset(arrival);
      long lastReset = reset - RESET_PERIOD;
      if (mine.depletedAt < lastReset) {
         return travel + (arrival - lastReset) * 0.35;
      }
      double cost = reset - now;
      if (rarePriority.m_8768() && !mine.nextType.isEmpty() && !mine.nextType.toLowerCase(Locale.ROOT).contains("обычн")) {
         cost *= 0.5;
      }
      return cost;
   }

   private void mine(long now) {
      updateCompletedBlock();
      bulldozerPending.values().removeIf(expiry -> expiry < ticks);
      ignoredOres.values().removeIf(expiry -> expiry < now);
      List<BlockPos> targets = new ArrayList<>();
      boolean pending = false;
      for (BlockPos pos : BlockPos.betweenClosed(MINE_MIN, MINE_MAX)) {
         if (selectedOre(level.getBlockState(pos)) != null && !deniedBlocks.contains(pos)) {
            if (bulldozerPending.containsKey(pos)) {
               pending = true;
            } else {
               targets.add(pos.immutable());
            }
         }
      }

      int normal = bestPickaxe(false);
      int bulldozer = bestPickaxe(true);
      int pathPickaxe = normal >= 0 ? normal : bulldozer;
      if (targets.isEmpty()) {
         if (collectDrops(pathPickaxe, now) || pending) {
            stopMining();
         } else {
            waitOrSwitch(now);
         }
         return;
      }
      changeState(State.MINE, now);
      if (pathPickaxe < 0) {
         notice("Нет кирки с прочностью выше " + (int)minDurability.m_8768().floatValue());
         m_777();
         return;
      }

      Target target = aimedOre(normal, bulldozer);
      if (target == null) {
         target = bestReachableOre(targets, normal, bulldozer);
      }
      if (target != null) {
         if (ownedGoal instanceof GoalBlock) {
            forgetPath();
         } else {
            pausePath();
         }
         clearingPath = false;
         mineBlock(target, target.bulldozer ? bulldozer : normal);
      } else if (collectDrops(pathPickaxe, now)) {
         stopMining();
      } else if (clearingPath && breaking != null && distanceToBlock(f_11537.player.getEyePosition(), breaking.pos)
         <= Mth.square(f_11537.player.blockInteractionRange() - 0.25)) {
         int slot = breaking.bulldozer ? bulldozer : normal;
         mineBlock(slot >= 0 ? breaking : new Target(breaking.pos, breaking.side, breaking.point, bulldozer >= 0), slot >= 0 ? slot : pathPickaxe);
      } else {
         stopMining();
         approachOre(targets, pathPickaxe, now);
      }
   }

   private Target aimedOre(int normal, int bulldozer) {
      if (rotation.m_7568(NONE)) {
         return null;
      }
      BlockHitResult hit = lookHit();
      BlockPos pos = hit.getBlockPos();
      if (hit.getType() != HitResult.Type.BLOCK || !insideMine(pos) || deniedBlocks.contains(pos)
         || bulldozerPending.containsKey(pos) || distanceToBlock(f_11537.player.getEyePosition(), pos) > Mth.square(mineRange())) {
         return null;
      }
      Ore ore = selectedOre(level.getBlockState(pos));
      if (ore == null || breaking != null && !breaking.pos.equals(pos) && ownsDig(f_11537.gameMode)) {
         return null;
      }
      return new Target(pos, hit.getDirection(), hit.getLocation(), useBulldozer(pos, ore, normal, bulldozer));
   }

   private Target bestReachableOre(List<BlockPos> targets, int normal, int bulldozer) {
      LocalPlayer player = f_11537.player;
      Vec3 eye = player.getEyePosition();
      double reach = mineRange();
      Target best = null;
      double bestScore = -Double.MAX_VALUE;
      for (BlockPos orePos : targets) {
         if (distanceToBlock(eye, orePos) > reach * reach) {
            continue;
         }
         Ore ore = selectedOre(level.getBlockState(orePos));
         BlockPos pos = orePos;
         BlockHitResult hit = reachableFace(pos, eye, reach);
         double score = ore.value;
         if (hit == null) {
            BlockHitResult obstruction = ray(eye, Vec3.atCenterOf(orePos));
            pos = obstruction.getBlockPos();
            if (obstruction.getType() != HitResult.Type.BLOCK || !insideMine(pos) || deniedBlocks.contains(pos)
               || bulldozerPending.containsKey(pos) || distanceToBlock(eye, pos) > reach * reach
               || level.getBlockState(pos).getDestroySpeed(level, pos) < 0) {
               continue;
            }
            hit = reachableFace(pos, eye, reach);
            if (hit == null) {
               continue;
            }
            score *= 0.5;
         }
         boolean useBulldozer = useBulldozer(pos, pos.equals(orePos) ? ore : null, normal, bulldozer);
         if (useBulldozer) {
            score += nearbyOreValue(pos, false) * 0.5;
         }
         score -= Math.sqrt(distanceToBlock(eye, pos)) * 10;
         if (!rotation.m_7568(NONE)) {
            Vec2 angles = MiningAim.angles(eye, hit.getLocation());
            score -= Math.hypot(Mth.wrapDegrees(angles.y - player.getYRot()), angles.x - player.getXRot()) * 12;
         }
         if (breaking != null && breaking.pos.equals(pos)) {
            score += 1_000_000;
         }
         if (score > bestScore) {
            best = new Target(pos.immutable(), hit.getDirection(), hit.getLocation(), useBulldozer);
            bestScore = score;
         }
      }
      return best;
   }

   private void mineBlock(Target target, int slot) {
      LocalPlayer player = f_11537.player;
      MultiPlayerGameMode mode = f_11537.gameMode;
      Inventory inventory = player.getInventory();
      boolean sameTarget = breaking != null && breaking.pos.equals(target.pos);
      if (!sameTarget || inventory.getSelectedSlot() != slot) {
         stopDig(mode);
      }
      breaking = target;
      if (inventory.getSelectedSlot() != slot) {
         inventory.setSelectedSlot(slot);
         return;
      }

      Direction side = target.side;
      MultiPlayerGameModeMixin access = (MultiPlayerGameModeMixin) mode;
      if (!rotation.m_7568(NONE)) {
         BlockHitResult hit = lookHit();
         if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(target.pos)) {
            aim.turn(player, target.pos, target.point, rotation.m_7568(BC_ERROR));
            if (access.getBlockBreakingCooldown() > 0) {
               access.setBlockBreakingCooldown(access.getBlockBreakingCooldown() - 1);
            }
            return;
         }
         side = hit.getDirection();
      }

      ItemStack held = player.getMainHandItem();
      if (ownsDig(mode) && access.getDestroyingItem().is(held.getItem())) {
         access.setDestroyingItem(held);
      }
      if (mode.continueDestroyBlock(target.pos, side)) {
         player.swing(InteractionHand.MAIN_HAND);
      }
      access.setBlockBreakingCooldown(Math.min(access.getBlockBreakingCooldown(), (int)breakDelay.m_8768().floatValue()));
   }

   public boolean ownsDig(MultiPlayerGameMode mode) {
      return breaking != null && mode != null && mode.isDestroying()
         && breaking.pos.equals(((IPlayerControllerMP) mode).getCurrentBlock());
   }

   private void stopDig(MultiPlayerGameMode mode) {
      if (ownsDig(mode)) {
         mode.stopDestroyBlock();
      }
   }

   private void stopMining() {
      stopDig(f_11537.gameMode);
      breaking = null;
      clearingPath = false;
      aim.clear();
   }

   private void updateCompletedBlock() {
      if (breaking == null || !level.getBlockState(breaking.pos).isAir()) {
         return;
      }
      if (breaking.bulldozer) {
         var info = connection.getPlayerInfo(f_11537.player.getUUID());
         int latency = info == null ? 100 : info.getLatency();
         int delay = Mth.clamp(latency * 2 / 50 + 4, 4, 30);
         for (BlockPos pos : surrounding(breaking.pos)) {
            if (insideMine(pos) && !level.getBlockState(pos).isAir()) {
               bulldozerPending.put(pos.immutable(), ticks + delay);
            }
         }
      }
      if (clearingPath) {
         forgetPath();
      }
      breaking = null;
      clearingPath = false;
   }

   private void approachOre(List<BlockPos> targets, int slot, long now) {
      BlockPos feet = f_11537.player.blockPosition();
      BlockPos best = null;
      double bestScore = 0;
      double currentScore = 0;
      for (BlockPos pos : targets) {
         if (ignoredOres.containsKey(pos)) {
            continue;
         }
         double score = selectedOre(level.getBlockState(pos)).value / (Math.sqrt(feet.distSqr(pos)) + 4);
         if (pos.equals(pathTarget)) {
            currentScore = score;
         }
         if (score > bestScore) {
            best = pos;
            bestScore = score;
         }
      }
      if (best == null) {
         forgetPath();
         return;
      }
      if (currentScore > 0 && bestScore < currentScore * 1.5) {
         best = pathTarget;
      }
      if (!selectPathPickaxe(slot)) {
         return;
      }
      if (best.equals(pathTarget)) {
         if (now - lastPathAttempt > 10_000 || now - pathStarted > 40_000) {
            ignoredOres.put(best, now + 30_000);
            forgetPath();
            return;
         }
         if (pathRunning() || now - lastPathAttempt < 400) {
            return;
         }
         if (pathAttempts >= 2) {
            if (clearPathBlock(best, slot)) {
               return;
            }
            ignoredOres.put(best, now + 30_000);
            forgetPath();
            return;
         }
      } else {
         pathTarget = best;
         pathStarted = now;
         pathAttempts = 0;
      }
      navigate(new GoalTwoBlocks(best), now);
      pathAttempts++;
   }

   private boolean clearPathBlock(BlockPos ore, int slot) {
      LocalPlayer player = f_11537.player;
      BlockPos feet = player.blockPosition();
      int dx = ore.getX() - feet.getX();
      int dz = ore.getZ() - feet.getZ();
      Direction direction = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST)
         : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
      List<BlockPos> blocks = new ArrayList<>(3);
      if (ore.getY() < feet.getY()) {
         blocks.add(feet.below());
      }
      blocks.add(feet.above().relative(direction));
      blocks.add(feet.relative(direction));
      double reach = player.blockInteractionRange() - 0.25;
      for (BlockPos pos : blocks) {
         BlockState block = level.getBlockState(pos);
         if (!insideMine(pos) || block.isAir() || deniedBlocks.contains(pos) || block.getDestroySpeed(level, pos) < 0
            || distanceToBlock(player.getEyePosition(), pos) > reach * reach) {
            continue;
         }
         BlockHitResult hit = reachableFace(pos, player.getEyePosition(), reach);
         if (hit != null) {
            pausePath();
            boolean bulldozer = isBulldozer(player.getInventory().getItem(slot));
            mineBlock(new Target(pos, hit.getDirection(), hit.getLocation(), bulldozer), slot);
            clearingPath = true;
            return true;
         }
      }
      return false;
   }

   private boolean collectDrops(int slot, long now) {
      if (loot.m_7568(NONE)) {
         return false;
      }
      ignoredDrops.values().removeIf(expiry -> expiry < now);
      LocalPlayer player = f_11537.player;
      ItemEntity best = null;
      double bestScore = 0;
      for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, DROP_AREA)) {
         if (!entity.isAlive() || ignoredDrops.containsKey(entity.getId())) {
            continue;
         }
         ItemStack stack = entity.getItem();
         double score = dropValue(stack) / (player.distanceTo(entity) + 2);
         if (score > bestScore && hasRoom(player.getInventory(), stack)) {
            best = entity;
            bestScore = score;
         }
      }
      if (best == null) {
         dropTarget = -1;
         if (ownedGoal instanceof GoalBlock) {
            forgetPath();
         }
         return false;
      }
      if (best.getId() != dropTarget) {
         dropTarget = best.getId();
         dropStarted = now;
      }
      if (now - dropStarted > 8_000) {
         ignoredDrops.put(dropTarget, now + 30_000);
         dropTarget = -1;
         forgetPath();
         return false;
      }
      Vec3 delta = best.position().subtract(player.position());
      if (delta.horizontalDistanceSqr() < 0.6 && delta.y > -1 && delta.y < 1.5) {
         forgetPath();
         return true;
      }
      if (slot >= 0 && !selectPathPickaxe(slot)) {
         return true;
      }
      BlockPos pos = best.blockPosition();
      if (!pos.equals(pathTarget) || !(ownedGoal instanceof GoalBlock) || !pathRunning() && now - lastPathAttempt > 1_000) {
         pathTarget = pos;
         navigate(new GoalBlock(pos), now);
      }
      return true;
   }

   private boolean manageInventory(LocalPlayer player) {
      if (player.containerMenu != player.inventoryMenu || stationaryTicks == 0
         || !player.inventoryMenu.getCarried().isEmpty()) {
         return false;
      }
      Inventory inventory = player.getInventory();
      for (boolean bulldozer : new boolean[]{false, true}) {
         if (bestPickaxe(bulldozer) >= 0) {
            continue;
         }
         for (int slot = 9; slot < 36; slot++) {
            if (usablePickaxe(inventory.getItem(slot), bulldozer)) {
               int hotbar = freeHotbar(inventory);
               if (hotbar >= 0) {
                  click(player.inventoryMenu, slot, hotbar, ContainerInput.SWAP);
                  return true;
               }
               break;
            }
         }
      }
      int free = 0;
      int toDrop = -1;
      for (int slot = 35; slot >= 0; slot--) {
         ItemStack stack = inventory.getItem(slot);
         if (stack.isEmpty()) {
            free++;
         } else if (slot != inventory.getSelectedSlot() && isJunk(stack)
            && (toDrop < 0 || (slot >= 9) == (toDrop >= 9) && stack.getCount() > inventory.getItem(toDrop).getCount())) {
            toDrop = slot;
         }
      }
      if (free < keepFree.m_8768() && dropJunk.m_8768() && toDrop >= 0) {
         click(player.inventoryMenu, toDrop < 9 ? toDrop + 36 : toDrop, 1, ContainerInput.THROW);
         return true;
      }
      if (free == 0) {
         notice("Инвентарь заполнен. Освободи место для добычи.");
      }
      return false;
   }

   private int bestPickaxe(boolean bulldozer) {
      Inventory inventory = f_11537.player.getInventory();
      int best = -1;
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (usablePickaxe(stack, bulldozer) && (best < 0 || durability(stack) > durability(inventory.getItem(best)))) {
            best = slot;
         }
      }
      return best;
   }

   private boolean usablePickaxe(ItemStack stack, boolean bulldozer) {
      return stack.is(ItemTags.PICKAXES) && isBulldozer(stack) == bulldozer
         && (!stack.isDamageableItem() || durability(stack) > minDurability.m_8768());
   }

   private static int durability(ItemStack stack) {
      return stack.getMaxDamage() - stack.getDamageValue();
   }

   private static boolean isBulldozer(ItemStack stack) {
      var data = stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.copyTag().toString().contains("buldozing") || loreContains(stack, "бульдозер");
   }

   private boolean useBulldozer(BlockPos pos, Ore ore, int normal, int bulldozer) {
      if (bulldozer < 0) {
         return false;
      }
      if (normal < 0 || pickaxe.m_7568(BULLDOZER)) {
         return true;
      }
      return !pickaxe.m_7568(NORMAL) && (ore != null && ore.smelt && bulldozerSmelt.m_8768()
         || nearbyOreValue(pos, true) >= bulldozerMin.m_8768());
   }

   private int nearbyOreValue(BlockPos center, boolean count) {
      int value = 0;
      for (BlockPos pos : surrounding(center)) {
         if (!insideMine(pos) || count && bulldozerPending.containsKey(pos) || !count && pos.equals(center)) {
            continue;
         }
         Ore ore = selectedOre(level.getBlockState(pos));
         if (ore != null) {
            value += count ? 1 : ore.value;
         }
      }
      return value;
   }

   private Ore selectedOre(BlockState state) {
      Ore ore = oresByBlock.get(state.getBlock());
      return ore != null && oreEntries.get(ore).m_1187() ? ore : null;
   }

   private double dropValue(ItemStack stack) {
      if (stack.isEmpty() || stack.has(DataComponents.CUSTOM_NAME)) {
         return 0;
      }
      boolean diamond = stack.is(Items.DIAMOND) || stack.is(Items.DIAMOND_BLOCK);
      if (loot.m_7568(DIAMONDS_ONLY) && !diamond) {
         return 0;
      }
      for (Ore ore : Ore.values()) {
         if ((diamond || oreEntries.get(ore).m_1187()) && ore.drops.contains(stack.getItem())) {
            boolean resourceBlock = ore.blocks.stream().anyMatch(block -> block.asItem() == stack.getItem());
            return ore.value * stack.getCount() * (resourceBlock ? 9 : 1);
         }
      }
      return 0;
   }

   private static boolean isJunk(ItemStack stack) {
      return JUNK.contains(stack.getItem()) && !stack.has(DataComponents.CUSTOM_NAME);
   }

   private static int freeHotbar(Inventory inventory) {
      int fallback = -1;
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (stack.isEmpty() || isJunk(stack)) {
            return slot;
         }
         if (fallback < 0 && !stack.is(ItemTags.PICKAXES)) {
            fallback = slot;
         }
      }
      return fallback;
   }

   private static boolean hasRoom(Inventory inventory, ItemStack stack) {
      for (int slot = 0; slot < 36; slot++) {
         ItemStack inSlot = inventory.getItem(slot);
         if (inSlot.isEmpty() || ItemStack.isSameItemSameComponents(inSlot, stack)
            && inSlot.getCount() < inSlot.getMaxStackSize()) {
            return true;
         }
      }
      return false;
   }

   private void startBuyer(long now) {
      stopMining();
      forgetPath();
      changeState(State.BUYER, now);
      buyerMenu = null;
      buyerAttempts = 1;
      pendingBuyerSlot = -1;
      buyerConfirmed = false;
      buyerSlotAttempts.clear();
      lastBuyerAction = now;
      notice("Включаю авто-скупку на анархии " + currentAnarchy);
      connection.sendCommand("buyer");
   }

   private void tickBuyer(long now) {
      if (now - stateSince > 25_000) {
         finishBuyer(now, false);
         return;
      }
      if (!(f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen)
         || screen.getMenu() == f_11537.player.inventoryMenu) {
         if (now - lastBuyerAction > 4_000) {
            if (buyerAttempts >= 3) {
               finishBuyer(now, false);
            } else if (f_11537.gui.screen() == null) {
               buyerAttempts++;
               lastBuyerAction = now;
               connection.sendCommand("buyer");
            }
         }
         return;
      }

      AbstractContainerMenu menu = screen.getMenu();
      int shopSlots = Math.max(0, menu.slots.size() - 36);
      int category = -1;
      boolean minerOffers = false;
      int disabled = -1;
      for (int slot = 0; slot < shopSlots; slot++) {
         ItemStack item = menu.getSlot(slot).getItem();
         if (item.isEmpty()) {
            continue;
         }
         if (item.getHoverName().getString().contains("Шахтёр")) {
            category = slot;
         }
         boolean off = loreContains(item, "авто-скупка: выключена");
         minerOffers |= off || loreContains(item, "авто-скупка: включена") || loreContains(item, "чтобы продать");
         if (off && disabled < 0) {
            disabled = slot;
         }
      }
      String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
      boolean buyerTitle = title.contains("скупщик") || title.contains("шахтёр");
      if (category < 0 && !buyerTitle && buyerMenu == null) {
         return;
      }
      if (!minerOffers && category < 0) {
         return;
      }
      if (!menu.getCarried().isEmpty()) {
         return;
      }
      buyerMenu = menu;
      if (pendingBuyerSlot >= 0) {
         ItemStack pending = pendingBuyerSlot < shopSlots ? menu.getSlot(pendingBuyerSlot).getItem() : ItemStack.EMPTY;
         boolean changed = !pending.is(pendingBuyerItem) || !loreContains(pending, "авто-скупка: выключена");
         if (!buyerConfirmed && !changed && now - lastBuyerAction < 2_500) {
            return;
         }
         pendingBuyerSlot = -1;
         buyerConfirmed = false;
      }
      if (now - lastBuyerAction < 350) {
         return;
      }
      if (!minerOffers) {
         click(menu, category, 0, ContainerInput.PICKUP);
      } else if (disabled < 0) {
         finishBuyer(now, true);
         return;
      } else {
         if (buyerSlotAttempts.merge(disabled, 1, Integer::sum) > 2) {
            finishBuyer(now, false);
            return;
         }
         pendingBuyerSlot = disabled;
         pendingBuyerItem = menu.getSlot(disabled).getItem().getItem();
         click(menu, disabled, 0, ContainerInput.THROW);
      }
      lastBuyerAction = now;
   }

   private void finishBuyer(long now, boolean success) {
      closeBuyer();
      changeState(State.MINE, now);
      if (success) {
         configuredBuyers.add(buyerKey());
         Path file = buyerFile();
         try {
            Files.createDirectories(file.getParent());
            Files.write(file, configuredBuyers);
         } catch (IOException error) {
            LOGGER.warn("Could not save FunTime buyer settings", error);
         }
         notice("Авто-скупка на анархии " + currentAnarchy + " включена.");
      } else {
         retryBuyerAt = now + 120_000;
         notice("Скупщик не подтвердил настройку. Повторю через 2 минуты.");
      }
   }

   private void closeBuyer() {
      LocalPlayer player = f_11537.player;
      if (buyerMenu != null && player != null && player.containerMenu == buyerMenu) {
         player.closeContainer();
      }
      buyerMenu = null;
      pendingBuyerSlot = -1;
      buyerConfirmed = false;
   }

   private void loadConfiguredBuyers() {
      if (buyerLoaded) {
         return;
      }
      buyerLoaded = true;
      try {
         if (Files.isRegularFile(buyerFile())) {
            for (String entry : Files.readAllLines(buyerFile())) {
               if (!entry.isBlank()) {
                  configuredBuyers.add(entry.trim());
               }
            }
         }
      } catch (IOException error) {
         LOGGER.warn("Could not read FunTime buyer settings", error);
      }
   }

   private static Path buyerFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("skadi/ftmine/autosell.txt");
   }

   private String buyerKey() {
      return f_11537.player.getGameProfile().name() + ":" + currentAnarchy;
   }

   private static boolean loreContains(ItemStack item, String query) {
      var lore = item.get(DataComponents.LORE);
      return lore != null && lore.lines().stream().anyMatch(line -> line.getString().toLowerCase(Locale.ROOT).contains(query));
   }

   private void onPacket(AntiServerSwapEvent event) {
      String chat;
      if (event.m_5619() instanceof ClientboundSystemChatPacket packet && !packet.overlay()) {
         chat = packet.content().getString();
      } else if (event.m_5619() instanceof ClientboundDisguisedChatPacket packet) {
         chat = packet.message().getString();
      } else {
         return;
      }
      boolean denied = chat.contains("не можете ломать блоки");
      boolean confirmed = chat.contains("Авто-скупка") && chat.contains("включена");
      if (denied || confirmed) {
         ClientPacketListener source = f_11537.getConnection();
         f_11537.execute(() -> {
            if (!m_776() || connection == null || connection != source || level != f_11537.level) {
               return;
            }
            if (denied) {
               if (breaking != null) {
                  deniedBlocks.add(breaking.pos);
                  stopMining();
               }
               if (pathTarget != null) {
                  ignoredOres.put(pathTarget, System.currentTimeMillis() + 60_000);
                  forgetPath();
               }
            } else if (state == State.BUYER) {
               buyerConfirmed = true;
            }
         });
      }
   }

   private void click(AbstractContainerMenu menu, int slot, int button, ContainerInput input) {
      f_11537.gameMode.handleContainerInput(menu.containerId, slot, button, input, f_11537.player);
   }

   private void navigate(Goal goal, long now) {
      IBaritone baritone = primaryBaritone();
      if (restoreBaritone.isEmpty()) {
         configureBaritone();
      }
      boundedPath = new PathScope(baritone, level);
      ownedGoal = goal;
      lastPathAttempt = now;
      baritone.getCustomGoalProcess().setGoalAndPath(goal);
   }

   private boolean selectPathPickaxe(int slot) {
      var inventory = f_11537.player.getInventory();
      if (inventory.getSelectedSlot() == slot) {
         return true;
      }
      pausePath();
      inventory.setSelectedSlot(slot);
      return false;
   }

   private boolean pathRunning() {
      if (ownedGoal == null) {
         return false;
      }
      IBaritone baritone = primaryBaritone();
      if (baritone.getCustomGoalProcess().getGoal() != ownedGoal) {
         return false;
      }
      var pathing = baritone.getPathingBehavior();
      return baritone.getCustomGoalProcess().isActive() || pathing.hasPath() || pathing.getInProgress().isPresent();
   }

   private void pausePath() {
      if (ownedGoal != null) {
         IBaritone baritone = primaryBaritone();
         if (baritone.getCustomGoalProcess().getGoal() == ownedGoal) {
            baritone.getPathingBehavior().cancelEverything();
         }
         ownedGoal = null;
         boundedPath = null;
         restoreBaritone.forEach(Runnable::run);
         restoreBaritone.clear();
      }
   }

   private void forgetPath() {
      pausePath();
      pathTarget = null;
      pathAttempts = 0;
   }

   private void configureBaritone() {
      Settings settings = BaritoneAPI.getSettings();
      setBaritone(settings.allowPlace, false);
      setBaritone(settings.allowBreak, true);
      setBaritone(settings.autoTool, false);
      setBaritone(settings.allowSprint, true);
      setBaritone(settings.allowParkour, true);
      setBaritone(settings.disconnectOnArrival, false);
      setBaritone(settings.maxFallHeightNoWater, 5);
      setBaritone(settings.blockFreeLook, true);
      setBaritone(settings.randomLooking, 0.0);
      setBaritone(settings.randomLooking113, 0.0);
      setBaritone(settings.primaryTimeoutMS, 250L);
      setBaritone(settings.failureTimeoutMS, 1_000L);
      setBaritone(settings.planAheadPrimaryTimeoutMS, 500L);
      setBaritone(settings.planAheadFailureTimeoutMS, 1_500L);
   }

   private <T> void setBaritone(Setting<T> setting, T value) {
      T previous = setting.value;
      setting.value = value;
      restoreBaritone.add(() -> {
         if (value.equals(setting.value)) {
            setting.value = previous;
         }
      });
   }

   private static IBaritone primaryBaritone() {
      return BaritoneAPI.getProvider().getPrimaryBaritone();
   }

   public static boolean restrictBreaking(IBaritone baritone, Level world) {
      PathScope scope = boundedPath;
      return scope != null && baritone == scope.baritone && world == scope.level;
   }

   public static boolean outsideMine(int x, int y, int z, BlockState state) {
      return (x < MINE_MIN.getX() || x > MINE_MAX.getX() || y < MINE_MIN.getY() || y > MINE_MAX.getY()
         || z < MINE_MIN.getZ() || z > MINE_MAX.getZ())
         && !state.is(Blocks.LADDER) && !state.is(Blocks.VINE) && !state.is(Blocks.SCAFFOLDING);
   }

   private void resetMine() {
      stopMining();
      forgetPath();
      deniedBlocks.clear();
      bulldozerPending.clear();
      ignoredOres.clear();
      ignoredDrops.clear();
      dropTarget = -1;
   }

   private void changeState(State next, long now) {
      if (state != next) {
         state = next;
         stateSince = now;
      }
   }

   private void notice(String message) {
      if (!message.equals(lastNotice)) {
         lastNotice = message;
         AiTesterUtils.m_6731("[AutoMineFT] " + message);
      }
   }

   private boolean mineChunksLoaded() {
      for (int x = MINE_MIN.getX() >> 4; x <= MINE_MAX.getX() >> 4; x++) {
         for (int z = MINE_MIN.getZ() >> 4; z <= MINE_MAX.getZ() >> 4; z++) {
            if (!level.hasChunk(x, z)) {
               return false;
            }
         }
      }
      return true;
   }

   private double mineRange() {
      return Math.min(mineReach.m_8768(), f_11537.player.blockInteractionRange() - 0.25);
   }

   private BlockHitResult lookHit() {
      LocalPlayer player = f_11537.player;
      Vec3 eye = player.getEyePosition();
      return ray(eye, eye.add(player.getLookAngle().scale(player.blockInteractionRange())));
   }

   private BlockHitResult reachableFace(BlockPos pos, Vec3 eye, double range) {
      Vec3 center = Vec3.atCenterOf(pos);
      BlockHitResult best = null;
      double bestDistance = range * range;
      for (Direction side : Direction.values()) {
         if (level.getBlockState(pos.relative(side)).isSolidRender()) {
            continue;
         }
         Vec3 point = center.add(side.getStepX() * 0.48, side.getStepY() * 0.48, side.getStepZ() * 0.48);
         double distance = eye.distanceToSqr(point);
         if (distance < bestDistance) {
            BlockHitResult hit = ray(eye, point);
            if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) {
               best = new BlockHitResult(point, hit.getDirection(), pos, false);
               bestDistance = distance;
            }
         }
      }
      return best;
   }

   private BlockHitResult ray(Vec3 start, Vec3 end) {
      return level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player));
   }

   private static double distanceToBlock(Vec3 eye, BlockPos pos) {
      return eye.distanceToSqr(Mth.clamp(eye.x, pos.getX(), pos.getX() + 1),
         Mth.clamp(eye.y, pos.getY(), pos.getY() + 1), Mth.clamp(eye.z, pos.getZ(), pos.getZ() + 1));
   }

   private static boolean insideMine(BlockPos pos) {
      return pos.getX() >= MINE_MIN.getX() && pos.getX() <= MINE_MAX.getX()
         && pos.getY() >= MINE_MIN.getY() && pos.getY() <= MINE_MAX.getY()
         && pos.getZ() >= MINE_MIN.getZ() && pos.getZ() <= MINE_MAX.getZ();
   }

   private static Iterable<BlockPos> surrounding(BlockPos pos) {
      return BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1));
   }

   private enum State { TRAVEL, WARP, MINE, WAIT, BUYER }

   private record Target(BlockPos pos, Direction side, Vec3 point, boolean bulldozer) {}

   private record PathScope(IBaritone baritone, ClientLevel level) {}

   private static final class MineInfo {
      private long resetAt;
      private long depletedAt;
      private int lastSeconds = -1;
      private String nextType = "";

      private long nextReset(long now) {
         if (resetAt == 0) {
            return 0;
         }
         return now + Math.floorMod(resetAt - now, RESET_PERIOD);
      }
   }

   private enum Ore {
      DIAMOND("Алмазы", 4400, true, false, List.of(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.DIAMOND_BLOCK),
         List.of(Items.DIAMOND, Items.DIAMOND_BLOCK)),
      EMERALD("Изумруды", 2000, true, false, List.of(Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, Blocks.EMERALD_BLOCK),
         List.of(Items.EMERALD, Items.EMERALD_BLOCK)),
      GOLD("Золото", 570, true, true, List.of(Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.GOLD_BLOCK, Blocks.RAW_GOLD_BLOCK),
         List.of(Items.GOLD_INGOT, Items.RAW_GOLD, Items.GOLD_BLOCK, Items.RAW_GOLD_BLOCK)),
      IRON("Железо", 440, true, true, List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.IRON_BLOCK, Blocks.RAW_IRON_BLOCK),
         List.of(Items.IRON_INGOT, Items.RAW_IRON, Items.IRON_BLOCK, Items.RAW_IRON_BLOCK)),
      COPPER("Медь", 400, true, true, List.of(Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.RAW_COPPER_BLOCK),
         List.of(Items.COPPER_INGOT, Items.RAW_COPPER, Items.RAW_COPPER_BLOCK)),
      QUARTZ("Кварц", 220, false, false, List.of(Blocks.NETHER_QUARTZ_ORE), List.of(Items.QUARTZ)),
      LAPIS("Лазурит", 120, false, false, List.of(Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, Blocks.LAPIS_BLOCK),
         List.of(Items.LAPIS_LAZULI, Items.LAPIS_BLOCK)),
      REDSTONE("Редстоун", 90, false, false, List.of(Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.REDSTONE_BLOCK),
         List.of(Items.REDSTONE, Items.REDSTONE_BLOCK)),
      COAL("Уголь", 45, false, false, List.of(Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, Blocks.COAL_BLOCK),
         List.of(Items.COAL, Items.COAL_BLOCK));

      private final String label;
      private final int value;
      private final boolean enabledByDefault;
      private final boolean smelt;
      private final List<Block> blocks;
      private final List<Item> drops;

      Ore(String label, int value, boolean enabledByDefault, boolean smelt, List<Block> blocks, List<Item> drops) {
         this.label = label;
         this.value = value;
         this.enabledByDefault = enabledByDefault;
         this.smelt = smelt;
         this.blocks = blocks;
         this.drops = drops;
      }
   }
}
