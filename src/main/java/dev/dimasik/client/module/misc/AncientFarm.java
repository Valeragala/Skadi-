package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.render.Xray;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistEvent2;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.movement.AirStuckEvent2;
import dev.dimasik.client.system.render.BoxHighlightRenderer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ancient debris farming in the Nether, on foot or with server-granted flight. */
public final class AncientFarm extends Module {
   private enum Phase { SEARCH, APPROACH, PLACE, IGNITE, RETREAT, WAIT, INSPECT, MINE, PICKUP }

   /** Known debris this close to the player is worth a flight. */
   private static final int ORE_RANGE = 64;
   /** The strongest server dynamite clears about 20 blocks and reveals a couple more behind them. */
   private static final int CRATER_RANGE = 28;
   private static final int MIN_LAP_TICKS = 700;
   private static final int WARM_UP_TICKS = 30;

   private final MultiChoiceSetting search = new MultiChoiceSetting("Поиск территории",
      new ModuleEntry("Поиск сверху"), new ModuleEntry("Поиск снизу"));
   private final MultiChoiceSetting movement = new MultiChoiceSetting("Передвижение",
      new ModuleEntry("Полёт"), new ModuleEntry("Без флая"));
   private final MultiChoiceSetting aiming = new MultiChoiceSetting("Наведение",
      new ModuleEntry("Живое"), new ModuleEntry("Плавное"));
   private final AhEvent2<AuraEvent2> walkInput = this::walkInput;
   private final AhEvent2<AhEvent3> tick = event -> update();
   private final AhEvent2<AirStuckEvent2> session = event -> checkSession();
   private final AhEvent2<AimAssistEvent2> camera = this::rotateCamera;
   private final AhEvent2<AimAssistEvent3> render = this::draw;
   private final Xray xray;
   private final ArrayDeque<BlockPos> recent = new ArrayDeque<>();
   private final Map<BlockPos, Integer> skipUntil = new HashMap<>();
   private final Map<BlockPos, Integer> misses = new HashMap<>();
   /** Solid cells around the charge. The client drops a burning charge by its own fuse, only their loss proves the blast. */
   private final Map<BlockPos, BlockState> shell = new HashMap<>();
   private final ArrayDeque<BlockPos> lap = new ArrayDeque<>();
   private ClientLevel level;
   private LocalPlayer player;
   private AncientPilot pilot;
   private AncientSupplies supplies;
   private AncientSurvey survey;
   private boolean enabledXray;
   private Phase phase = Phase.SEARCH;
   private BlockPos site, charge, ore;
   private ItemEntity loot;
   private int age, phaseTicks, failures, lastAction, unproven, lapTicks, lapBudget, lookTicks;
   private boolean primed;

   public AncientFarm(Xray xray) {
      super("AncientFarm", "Фарм древних обломков в Незере пешком или с /fly", Category.MISC);
      this.xray = xray;
      m_795(search, movement, aiming);
   }

   private void walkInput(AuraEvent2 event) {
      if (pilot != null && pilot.walker != null) pilot.walker.input(event);
   }

   @Override
   public void m_732() {
      if (pilot != null) pilot.reset();
      if (supplies != null) supplies.restore();
      if (enabledXray && xray.m_776()) xray.m_777();
      enabledXray = primed = false;
      pilot = null;
      supplies = null;
      survey = null;
      player = null;
      level = null;
      site = charge = ore = null;
      loot = null;
      age = phaseTicks = failures = lastAction = unproven = lapTicks = 0;
      phase = Phase.SEARCH;
      recent.clear();
      skipUntil.clear();
      misses.clear();
      shell.clear();
      lap.clear();
      super.m_732();
   }

   public boolean ownsDig(MultiPlayerGameMode mode) {
      return m_776() && pilot != null && pilot.ownsDig(mode);
   }

   private void checkSession() {
      if (player != null && (player != f_11537.player || level != f_11537.level || !player.isAlive())) m_777();
   }

   private void message(String text) {
      player.sendSystemMessage(Component.literal("§6[AncientFarm] §f" + text));
   }

   private void stop(String reason) {
      message(reason);
      m_777();
   }

   private void switchTo(Phase next) {
      pilot.reset();
      phaseTicks = lookTicks = 0;
      phase = next;
   }

   private void update() {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) return;
      if (player == null) {
         player = f_11537.player;
         level = f_11537.level;
         supplies = new AncientSupplies(player);
         pilot = new AncientPilot(player, level, supplies, movement.m_7568("Без флая"));
      }
      if (player != f_11537.player || level != f_11537.level || !player.isAlive()) {
         m_777();
         return;
      }
      if (!level.dimension().equals(Level.NETHER) || player.isSpectator()) {
         stop("Нужен Незер и игровой режим без наблюдателя.");
         return;
      }
      if (phase != Phase.RETREAT && (pilot.walker != null) != movement.m_7568("Без флая")) {
         pilot.reset();
         pilot = new AncientPilot(player, level, supplies, movement.m_7568("Без флая"));
         lap.clear();
         survey = null;
         if (phase == Phase.INSPECT) switchTo(Phase.WAIT);
         else if (phase == Phase.APPROACH) switchTo(Phase.SEARCH);
      }
      pilot.lively = aiming.m_7568("Живое");
      if (pilot.walker == null && !player.getAbilities().mayfly) {
         stop("Нет разрешения /fly. Выберите «Передвижение → Без флая».");
         return;
      }
      if (pilot.walker != null && player.getAbilities().flying) {
         stop("Для режима «Без флая» сначала приземлитесь и выключите полёт.");
         return;
      }
      if (player.tickCount < 20) return;
      if (player.isPassenger() || player.isFallFlying()
         || (phase != Phase.RETREAT && (f_11537.gui.screen() != null || player.containerMenu != player.inventoryMenu))) {
         pilot.stopDig();
         supplies.interrupt();
         return;
      }
      age++;
      if (phase != Phase.RETREAT && phase != Phase.WAIT) {
         var burning = level.getEntitiesOfClass(PrimedTnt.class, player.getBoundingBox().inflate(8));
         if (!burning.isEmpty()) {
            charge = burning.getFirst().blockPosition();
            beginRetreat(pilot.escape(charge), true);
         }
      }
      if (phase == Phase.RETREAT) {
         pilot.beginTick();
         retreat();
         return;
      }
      if (phase == Phase.WAIT) {
         pilot.beginTick();
         pilot.watch(charge);
         examineCrater();
         return;
      }
      if (!xray.m_776()) {
         xray.m_792();
         enabledXray = true;
      }
      // Debris that is already in sight goes first and needs no dynamite, so let the xray read the world.
      if (age <= WARM_UP_TICKS) {
         pilot.beginTick();
         return;
      }
      skipUntil.values().removeIf(expiry -> expiry <= age);
      if ((pilot.walker == null || pilot.walker.standing())
         && (phase == Phase.SEARCH || phase == Phase.APPROACH || phase == Phase.INSPECT && (pilot.walker != null || pilot.onLap()))) {
         if (phase == Phase.SEARCH && survey == null || phase == Phase.INSPECT && pilot.walker != null || age % 6 == 0) {
            ItemEntity drop = nearestDrop();
            if (drop != null) {
               loot = drop;
               switchTo(Phase.PICKUP);
            } else {
               BlockPos found = phase == Phase.INSPECT ? craterOre() : nearestOre(player.blockPosition(), ORE_RANGE);
               if (found != null) startMining(found);
            }
         }
      }
      boolean explosives = phase == Phase.SEARCH || phase == Phase.APPROACH || phase == Phase.PLACE;
      String missing = supplies.check(explosives, explosives || phase == Phase.IGNITE);
      if (missing != null) {
         stop(missing);
         return;
      }
      pilot.beginTick();
      if (supplies.busy(pilot)) {
         pilot.stopDig();
         return;
      }
      pilot.pickaxe = supplies.pickaxe;
      phaseTicks++;
      switch (phase) {
         case SEARCH -> searchArea();
         case APPROACH -> approach();
         case PLACE -> place();
         case IGNITE -> ignite();
         case INSPECT -> inspect();
         case MINE -> mine();
         case PICKUP -> pickup();
         default -> { }
      }
   }

   private void searchArea() {
      if (survey == null) survey = new AncientSurvey(player.blockPosition(), search.m_7568("Поиск сверху"), recent, pilot.walker != null);
      if (!survey.advance(level)) return;
      site = survey.result();
      survey = null;
      if (site == null) {
         stop("Нет подходящей территории в загруженных чанках. Смените место или режим поиска.");
         return;
      }
      message("Найдена территория в " + Math.round(Math.sqrt(site.distSqr(player.blockPosition()))) + " блоках.");
      switchTo(Phase.APPROACH);
   }

   private void approach() {
      switch (pilot.travel(site)) {
         case ARRIVED -> {
            charge = null;
            switchTo(Phase.PLACE);
         }
         case BLOCKED -> skipArea();
         case MOVING -> { }
      }
   }

   private void rememberSite() {
      if (site != null) {
         recent.addLast(site);
         if (recent.size() > 24) recent.removeFirst();
      }
      site = null;
      survey = null;
   }

   private void skipArea() {
      rememberSite();
      charge = null;
      if (++failures >= 5) stop("Пять площадок подряд не подошли: нет пути отхода или взрыв не ломает блоки.");
      else switchTo(Phase.SEARCH);
   }

   private BlockPos pocket() {
      BlockPos feet = player.blockPosition();
      // Prefer existing air, then dig a recess beside the tunnel while keeping the way back clear.
      for (int pass = 0; pass < 2; pass++) {
         for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos pos = feet.relative(dir);
            int low = pilot.cost(pos), high = pilot.cost(pos.above());
            if (low < 0 || high < 0 || (pass == 0) != (low + high == 0)) continue;
            BlockPos below = pos.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
               || player.getBoundingBox().inflate(0.1).intersects(new AABB(pos))) continue;
            if (pilot.canRetreat(pilot.escape(pos), pos)) return pos;
         }
      }
      return null;
   }

   private void place() {
      if (charge == null) charge = pocket();
      if (charge == null || phaseTicks > 180) {
         skipArea();
         return;
      }
      if (!level.getBlockState(charge.above()).isAir() || !level.getBlockState(charge).isAir()) {
         BlockPos obstruction = !level.getBlockState(charge.above()).isAir() ? charge.above() : charge;
         if (pilot.dig(obstruction) == AncientPilot.Result.BLOCKED) skipArea();
         return;
      }
      pilot.stopDig();
      Vec3 top = Vec3.atBottomCenterOf(charge).add(0, -0.01, 0);
      var hit = pilot.aim(charge.below(), top, supplies.tnt);
      if (hit != null && hit.getDirection() == Direction.UP && age - lastAction >= 5) {
         lastAction = age;
         if (f_11537.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            player.swing(InteractionHand.MAIN_HAND);
            switchTo(Phase.IGNITE);
         }
      }
   }

   private void ignite() {
      if (phaseTicks > 50) {
         stop("Не удалось подтвердить установку или поджиг динамита.");
         return;
      }
      if (!level.getBlockState(charge).is(Blocks.TNT) || age - lastAction < 5) return;
      var hit = pilot.aim(charge, Vec3.atCenterOf(charge), supplies.flint);
      if (hit == null) return;
      List<BlockPos> exit = pilot.escape(charge);
      if (!pilot.canRetreat(exit, charge)) {
         stop("Путь отхода перекрыт. Динамит оставлен без поджига.");
         return;
      }
      lastAction = age;
      if (f_11537.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
         player.swing(InteractionHand.MAIN_HAND);
         beginRetreat(exit, false);
      }
   }

   private void beginRetreat(List<BlockPos> route, boolean seen) {
      supplies.interrupt();
      rememberSite();
      lap.clear();
      shell.clear();
      for (BlockPos pos : BlockPos.betweenClosed(charge.offset(-2, -2, -2), charge.offset(2, 2, 2))) {
         BlockState state = level.getBlockState(pos);
         if (pos.distSqr(charge) <= 4 && !pos.equals(charge) && !state.isAir() && state.getFluidState().isEmpty()
            && state.getBlock().getExplosionResistance() < 100) shell.put(pos.immutable(), state);
      }
      switchTo(Phase.RETREAT);
      pilot.retreat(route);
      primed = seen;
      unproven = 0;
   }

   private void retreat() {
      phaseTicks++;
      var burning = level.getEntitiesOfClass(PrimedTnt.class, new AABB(charge).inflate(12));
      if (!burning.isEmpty()) primed = true;
      if (burning.isEmpty() && (primed || phaseTicks >= 90)) {
         if (level.getBlockState(charge).is(Blocks.TNT)) {
            stop("Динамит не сработал.");
            return;
         }
         if (exploded()) {
            failures = 0;
            switchTo(Phase.WAIT);
            return;
         }
         // A lagging server blows the charge up seconds later, a protected region never does.
         if (++unproven > 200) {
            skipArea();
            return;
         }
      }
      if (pilot.flee(charge) == AncientPilot.Result.BLOCKED) pilot.retreat(pilot.escape(charge));
   }

   private boolean exploded() {
      long blown = shell.entrySet().stream().filter(cell -> level.getBlockState(cell.getKey()) != cell.getValue()).count();
      return shell.isEmpty() || blown * 2 > shell.size();
   }

   /** The crater is there, but the ore from its walls can come a few ticks later. */
   private void examineCrater() {
      if (++phaseTicks < 20) return;
      if (pilot.walker != null) {
         message("Осматриваю воронку с земли.");
         switchTo(Phase.INSPECT);
         return;
      }
      lap.addAll(pilot.lap(charge));
      lapTicks = 0;
      lapBudget = Math.max(MIN_LAP_TICKS, (int)Math.ceil(2 * lap.size() / pilot.speed()) + 120);
      if (!lap.isEmpty()) message("Облетаю воронку сверху вниз.");
      switchTo(Phase.INSPECT);
   }

   /** Keep the unvisited spiral while mining and picking up a drop. */
   private void inspect() {
      if (pilot.walker != null && phaseTicks < 360 && lookTicks < 25) {
         if (pilot.walker.inspect(charge) != AncientPilot.Result.MOVING) lookTicks++;
         return;
      }
      if (lap.isEmpty() || ++lapTicks > lapBudget) {
         lap.clear();
         BlockPos found = craterOre();
         if (found != null) {
            startMining(found);
            return;
         }
         charge = null;
         switchTo(Phase.SEARCH);
         return;
      }
      int left = lap.size();
      AncientPilot.Result result = pilot.cruise(lap, charge);
      if (result == AncientPilot.Result.ARRIVED) {
         lap.clear();
      } else if (result == AncientPilot.Result.BLOCKED || phaseTicks > 100) {
         for (int i = 0; i < 6 && !lap.isEmpty(); i++) lap.removeFirst();
         pilot.reset();
      }
      if (lap.size() != left) phaseTicks = 0;
   }

   private boolean isOre(BlockPos pos) {
      return !skipUntil.containsKey(pos) && level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.ANCIENT_DEBRIS)
         && xray.debrisPositions().contains(pos);
   }

   /** Do not dive for a lower find before the spiral has reached its layer. */
   private BlockPos craterOre() {
      return xray.debrisPositions().stream()
         .filter(pos -> (lap.isEmpty() || pos.getY() >= lap.getFirst().getY()) && pos.distSqr(charge) <= CRATER_RANGE * CRATER_RANGE && isOre(pos))
         .min(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed().thenComparingDouble(player.blockPosition()::distSqr))
         .orElse(null);
   }

   /** The debris closest to the player among all that is known around the given point. */
   private BlockPos nearestOre(BlockPos center, int range) {
      return xray.debrisPositions().stream().filter(pos -> pos.distSqr(center) <= range * range && isOre(pos))
         .min(Comparator.comparingDouble(player.blockPosition()::distSqr)).orElse(null);
   }

   /** Unreachable debris stays known, so every new failure doubles the pause before the next attempt. */
   private void postpone(BlockPos pos, int ticks) {
      skipUntil.put(pos, age + (ticks << Math.min(misses.merge(pos, 1, Integer::sum) - 1, 5)));
   }

   private void startMining(BlockPos pos) {
      ore = pos;
      survey = null;
      message("Древние обломки: " + pos.toShortString());
      switchTo(Phase.MINE);
   }

   private void mine() {
      if (!isOre(ore)) {
         // Move to the mined cell for drops that reach the client a few ticks later.
         loot = nearestDrop();
         switchTo(Phase.PICKUP);
         return;
      }
      if (pilot.mine(ore) == AncientPilot.Result.BLOCKED) {
         postpone(ore, 600);
         resume();
      }
   }

   private ItemEntity nearestDrop() {
      return level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16),
         item -> item.isAlive() && item.getItem().is(Items.ANCIENT_DEBRIS) && !skipUntil.containsKey(item.blockPosition()))
         .stream().min(Comparator.comparingDouble(item -> player.distanceToSqr(item))).orElse(null);
   }

   private void pickup() {
      if (loot == null) loot = nearestDrop();
      if (loot != null ? !loot.isAlive() : phaseTicks >= 15) {
         resume();
         return;
      }
      BlockPos target = loot != null ? loot.blockPosition() : ore;
      if (pilot.walker != null && phaseTicks < 40 && (loot == null || !loot.onGround())) return;
      if (phaseTicks > (pilot.walker == null ? 120 : 1200) || !level.hasChunkAt(target) || pilot.travel(target) == AncientPilot.Result.BLOCKED) {
         postpone(target, 200);
         resume();
      }
   }

   private void resume() {
      loot = null;
      ore = null;
      survey = null;
      switchTo(charge == null ? Phase.SEARCH : Phase.INSPECT);
   }

   private void rotateCamera(AimAssistEvent2 event) {
      if (pilot == null || level != f_11537.level || player != f_11537.player || f_11537.getCameraEntity() != player) return;
      if (event.m_6348() != player.getYRot() || event.m_6351() != player.getXRot()) return;
      pilot.look(event, f_11537.gameRenderer.mainCamera().getCameraEntityPartialTicks(f_11537.getDeltaTracker()));
   }

   private void draw(AimAssistEvent3 event) {
      if (pilot == null || level != f_11537.level) return;
      var camera = event.m_5010();
      var route = new ArrayList<>(pilot.remainingPath());
      if (phase == Phase.INSPECT) {
         if (pilot.onLap()) route.clear();
         int cell = 0;
         for (BlockPos pos : lap) if (cell++ % 4 == 0) route.add(pos);
         if (!lap.isEmpty() && !route.getLast().equals(lap.getLast())) route.add(lap.getLast());
      }
      if (!route.isEmpty()) {
         // Requesting a buffer closes the previous one, so all boxes go before the lines.
         var boxes = event.m_5008().m_881(AimAssistComponent.f_3818);
         for (BlockPos pos : route) BoxHighlightRenderer.draw(event.m_5006(), boxes, camera, new AABB(pos), 0x9945D9FF);
         var lines = event.m_5008().m_881(AimAssistComponent.f_3816);
         Vec3 previous = player.position().add(0, 0.1, 0).subtract(camera);
         for (BlockPos pos : route) {
            Vec3 point = AncientFlight.center(pos).add(0, 0.1, 0).subtract(camera);
            AimAssistUtils.m_6086(event.m_5006().last(), lines,
               (float)previous.x, (float)previous.y, (float)previous.z,
               (float)point.x, (float)point.y, (float)point.z, 0xFF45D9FF);
            previous = point;
         }
      }
      BlockPos target = switch (phase) {
         case PLACE, IGNITE, RETREAT, WAIT, INSPECT -> charge;
         case MINE -> ore;
         default -> pilot.highlight();
      };
      if (target == null) return;
      var boxes = event.m_5008().m_881(AimAssistComponent.f_3818);
      BoxHighlightRenderer.draw(event.m_5006(), boxes, camera, new AABB(target), 0xFFE65A46);
   }
}
