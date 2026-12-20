package dev.dimasik.client.module.misc;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.rotation.AppleFarmerRotation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Crafts the server's emerald armour four pieces at a time and merges every four into one on an
 * anvil: Protection 3 + 3 = 4, then 4 + 4 = 5.
 *
 * <p>Each step starts from what is really in the inventory and the open menu once the server has
 * answered the previous one, so a correction or a resumed run needs no special handling.
 */
public final class AutoCraft extends Module {
   private static final String MODE_BOOK = "Книга рецептов";
   private static final String MODE_MANUAL = "Сам выкладывает";
   private static final int PIECES_PER_TYPE = 4;
   private static final int TARGET_LEVEL = 5;
   /** Levels expected for a merge until the anvil itself shows the real price. */
   private static final int DEFAULT_MERGE_COST = 4;
   private static final int AVERAGE_BOTTLE_XP = 7;
   /** Ticks for the last thrown bottles to break and their orbs to be collected. */
   private static final int XP_SETTLE_TICKS = 25;
   private static final int RESPONSE_TIMEOUT_TICKS = 60;
   /** How long the anvil may ignore a click on the result before the merge counts as refused. */
   private static final int REFUSAL_TICKS = 20;
   private static final int MAX_FAILURES = 3;
   private static final int GRID_START = 1;
   private static final int GRID_END = 10;

   private final MultiChoiceSetting mode = new MultiChoiceSetting("Вид крафта", new ModuleEntry(MODE_BOOK), new ModuleEntry(MODE_MANUAL));
   private final ItemListSetting pieces = new ItemListSetting(
      "Броня",
      new ModuleEntry(Piece.HELMET.title, true),
      new ModuleEntry(Piece.CHESTPLATE.title, true),
      new ModuleEntry(Piece.LEGGINGS.title, true),
      new ModuleEntry(Piece.BOOTS.title, true)
   );
   private final SliderSetting delay = new SliderSetting("Задержка кликов", 50.0F, 0.0F, 500.0F).m_828(10.0F);
   private final CheckboxSetting autoAnvil = new CheckboxSetting("Авто наковальня", true);
   private final CheckboxSetting autoXp = new CheckboxSetting("Авто опыт", true).m_822(this.autoAnvil::m_8768);

   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AppleFarmerRotation rotation = new AppleFarmerRotation();
   private final ElapsedTimer clickTimer = new ElapsedTimer();
   private final Map<Piece, Integer> remaining = new EnumMap<>(Piece.class);
   private final Map<Integer, Integer> mergeCosts = new HashMap<>();

   private boolean started;
   private int clock;
   private int pausedUntil;
   private int failures;
   private String lastNotice;

   private BlockPos target;
   private int alignedTicks;
   private int lastUse;
   private boolean menuOpen;
   private boolean closedUnexpectedly;

   private Piece batchPiece;
   private int batchSize;
   private int batchRequests;
   private int batchBefore;
   private boolean batchTaken;
   private final ArrayDeque<int[]> plannedClicks = new ArrayDeque<>();
   private int since;
   private boolean merging;
   private int levelAfterMerge;
   private int pendingPartner = -1;
   private int placedPieces;

   /** Levels left by our own count, or -1 while the level shown by the client can be trusted. */
   private int countedLevel = -1;
   private int countedSince;
   private int shownLevel;
   private float shownProgress;

   private int burstLeft;
   private int lastThrow;
   private int previousSlot = -1;
   private int bottleSource = -1;
   private int bottleHotbar = -1;

   public AutoCraft() {
      super("AutoCraft", "Крафтит изумрудную броню и соединяет её на наковальне до Защиты 5", Category.MISC);
      this.m_795(this.mode, this.pieces, this.delay, this.autoAnvil, this.autoXp);
   }

   @Override
   public void m_778() {
      super.m_778();
      this.started = false;
   }

   @Override
   public void m_732() {
      DimasikClient.m_9057().m_9049().m_2813().clearRotation(this.rotation);
      if (f_11537.player != null && f_11537.gameMode != null) {
         if (this.menuOpen && isWorkMenu(f_11537.player.containerMenu)) {
            // The server hands back everything left in the grid or the anvil.
            f_11537.player.closeContainer();
         }
         this.putBottlesAway();
      }
      this.menuOpen = false;
      super.m_732();
   }

   private void begin() {
      this.started = true;
      this.clock = 0;
      this.pausedUntil = 0;
      this.failures = 0;
      this.lastNotice = null;
      this.target = null;
      this.alignedTicks = 0;
      this.lastUse = -100;
      this.menuOpen = false;
      this.closedUnexpectedly = false;
      this.batchPiece = null;
      this.merging = false;
      this.pendingPartner = -1;
      this.placedPieces = 0;
      this.countedLevel = -1;
      this.burstLeft = 0;
      this.lastThrow = -100;
      this.previousSlot = -1;
      this.bottleSource = -1;
      this.bottleHotbar = -1;
      this.mergeCosts.clear();
      this.remaining.clear();
      for (Piece piece : Piece.values()) {
         if (this.isSelected(piece)) {
            // Unfinished pieces from an interrupted run count towards the four.
            int ready = this.autoAnvil.m_8768() ? this.unfinishedUnits(piece) : 0;
            this.remaining.put(piece, Math.max(0, PIECES_PER_TYPE - ready));
         }
      }
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null || !f_11537.player.isAlive()) {
         return;
      }
      if (!this.started) {
         this.begin();
      }
      this.clock++;
      if (this.clock < this.pausedUntil) {
         return;
      }

      AbstractContainerMenu menu = f_11537.player.containerMenu;
      if (isWorkMenu(menu)) {
         this.menuOpen = true;
         this.closedUnexpectedly = false;
         if (!this.clickTimer.m_4463(this.delay.m_8768().longValue())) {
            return;
         }
         if (menu instanceof AnvilMenu anvil) {
            this.batchPiece = null;
            this.tickAnvil(anvil);
         } else {
            this.tickCrafting(menu);
         }
         return;
      }

      this.batchPiece = null;
      this.merging = false;
      this.pendingPartner = -1;
      if (this.menuOpen) {
         // A worn out anvil also closes its menu; wait for the block update before blaming the player.
         this.menuOpen = false;
         this.closedUnexpectedly = true;
         this.pause(this.settleTicks());
         return;
      }
      if (this.closedUnexpectedly) {
         this.closedUnexpectedly = false;
         if (this.target == null || isStation(f_11537.level.getBlockState(this.target))) {
            this.stop("Меню закрыто, крафт остановлен");
            return;
         }
      }
      if (f_11537.gui.screen() == null) {
         this.tickWorld();
      }
   }

   // ---------------------------------------------------------------- planning

   private Goal nextGoal() {
      for (Piece piece : Piece.values()) {
         int left = this.remaining.getOrDefault(piece, 0);
         if (left <= 0) {
            continue;
         }
         if (this.countEmeralds() < piece.cells.length) {
            this.remaining.put(piece, 0);
            this.say("Не хватает изумрудов: " + piece.title + " x" + left);
            continue;
         }
         if (this.freeSlots() > 0) {
            return Goal.CRAFT;
         }
         return this.findPair() != null ? Goal.ANVIL : Goal.NO_SPACE;
      }
      return this.findPair() != null ? Goal.ANVIL : Goal.DONE;
   }

   private Piece nextPiece() {
      for (Piece piece : Piece.values()) {
         if (this.remaining.getOrDefault(piece, 0) > 0) {
            return piece;
         }
      }
      return null;
   }

   /** Two selected pieces of the same kind and level that still can be merged. */
   private Slot[] findPair() {
      if (!this.autoAnvil.m_8768()) {
         return null;
      }
      Map<String, Slot> seen = new HashMap<>();
      for (Slot slot : this.inventorySlots()) {
         Piece piece = pieceOf(slot.getItem());
         int level = protection(slot.getItem());
         if (piece == null || level >= TARGET_LEVEL || !this.isSelected(piece)) {
            continue;
         }
         Slot other = seen.putIfAbsent(piece.name() + level, slot);
         if (other != null) {
            return new Slot[]{other, slot};
         }
      }
      return null;
   }

   private int requiredLevels(int level) {
      return this.mergeCosts.getOrDefault(level, DEFAULT_MERGE_COST);
   }

   private boolean canAfford(int cost) {
      return f_11537.player.hasInfiniteMaterials() || this.currentLevel() >= cost;
   }

   /**
    * After a merge some servers leave the old level on the client until the experience changes again,
    * so our own count wins until the server sends something new.
    */
   private int currentLevel() {
      int level = f_11537.player.experienceLevel;
      if (this.countedLevel >= 0 && (level != this.shownLevel || f_11537.player.experienceProgress != this.shownProgress)) {
         this.countedLevel = -1;
      }
      return this.countedLevel < 0 ? level : Math.min(level, this.countedLevel);
   }

   private void countLevel(int level) {
      this.countedLevel = Math.max(0, level);
      this.countedSince = this.clock;
      this.shownLevel = f_11537.player.experienceLevel;
      this.shownProgress = f_11537.player.experienceProgress;
   }

   // ---------------------------------------------------------------- world

   private void tickWorld() {
      Goal goal = this.nextGoal();
      if (goal == Goal.ANVIL) {
         int required = this.requiredLevels(protection(this.findPair()[0].getItem()));
         if (!this.canAfford(required)) {
            this.throwBottles(required);
            return;
         }
      }
      if (this.putBottlesAway()) {
         this.pause(this.settleTicks());
         return;
      }

      switch (goal) {
         case CRAFT -> this.open(state -> state.is(Blocks.CRAFTING_TABLE), "Подойди к верстаку");
         case ANVIL -> this.open(state -> state.is(BlockTags.ANVIL), "Подойди к наковальне");
         case NO_SPACE -> this.stop("Освободи место в инвентаре");
         case DONE -> this.stop("Готово");
      }
   }

   private void open(Predicate<BlockState> wanted, String missing) {
      BlockHitResult visible = this.findStation(wanted);
      if (visible == null) {
         this.target = null;
         this.alignedTicks = 0;
         this.notice(missing);
         return;
      }
      this.lastNotice = null;
      this.target = visible.getBlockPos();
      Vec3 eye = f_11537.player.getEyePosition();
      Vec3 aim = visible.getLocation().subtract(eye);
      this.rotate(
         (float)Math.toDegrees(Math.atan2(-aim.x, aim.z)),
         (float)-Math.toDegrees(Math.atan2(aim.y, Math.sqrt(aim.x * aim.x + aim.z * aim.z)))
      );

      BlockHitResult hit = this.clip(eye, eye.add(f_11537.player.getViewVector(1.0F).scale(f_11537.player.blockInteractionRange())));
      if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(this.target)) {
         this.alignedTicks = 0;
         return;
      }
      // The server must have received the turn before the click; a sneaking click would not open it.
      if (++this.alignedTicks < 2 || this.clock - this.lastUse < 20 || f_11537.player.isSecondaryUseActive()) {
         return;
      }
      f_11537.gameMode.useItemOn(f_11537.player, InteractionHand.MAIN_HAND, hit);
      f_11537.player.swing(InteractionHand.MAIN_HAND);
      this.lastUse = this.clock;
   }

   /** Nearest matching block in reach that is not hidden behind another one. */
   private BlockHitResult findStation(Predicate<BlockState> wanted) {
      Vec3 eye = f_11537.player.getEyePosition();
      double range = f_11537.player.blockInteractionRange();
      int radius = Mth.ceil(range);
      BlockPos center = BlockPos.containing(eye);
      BlockHitResult best = null;
      double bestDistance = range * range;
      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
         BlockState state = f_11537.level.getBlockState(pos);
         if (!wanted.test(state)) {
            continue;
         }
         Vec3 middle = state.getShape(f_11537.level, pos).bounds().getCenter().add(pos.getX(), pos.getY(), pos.getZ());
         BlockHitResult hit = this.clip(eye, middle);
         double distance = hit.getLocation().distanceToSqr(eye);
         if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos) && distance < bestDistance) {
            bestDistance = distance;
            best = new BlockHitResult(middle, hit.getDirection(), pos.immutable(), false);
         }
      }
      return best;
   }

   private BlockHitResult clip(Vec3 from, Vec3 to) {
      return f_11537.level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player));
   }

   private void rotate(float yaw, float pitch) {
      this.rotation.m_2950(yaw, pitch);
      DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.rotation, 3, 1);
   }

   // ---------------------------------------------------------------- experience

   /** Looks straight down and throws one bottle per tick, no more of them than the missing levels need. */
   private void throwBottles(int required) {
      if (!this.autoXp.m_8768()) {
         this.stop("Нужно " + required + " ур. опыта для наковальни");
         return;
      }
      boolean settled = this.clock - this.lastThrow > XP_SETTLE_TICKS;
      if (this.burstLeft <= 0) {
         if (!settled) {
            return;
         }
         if (this.countedLevel >= 0 && this.lastThrow > this.countedSince) {
            // A whole burst has landed and nothing changed: the shown level was right after all.
            this.countedLevel = -1;
            return;
         }
         this.burstLeft = Math.max(1, Mth.ceil(this.missingExperience(required) / AVERAGE_BOTTLE_XP));
      }
      if (!this.holdBottle()) {
         if (settled) {
            this.stop("Нет пузырьков опыта, нужно " + required + " ур.");
         }
         return;
      }
      this.rotate(f_11537.player.getYRot(), 90.0F);
      if (!f_11537.player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE) || f_11537.player.getXRot() < 85.0F) {
         return;
      }
      f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
      f_11537.player.swing(InteractionHand.MAIN_HAND);
      this.burstLeft--;
      this.lastThrow = this.clock;
   }

   private float missingExperience(int required) {
      int level = this.currentLevel();
      float points = -f_11537.player.experienceProgress * experienceForLevel(level);
      for (int next = level; next < required; next++) {
         points += experienceForLevel(next);
      }
      return points;
   }

   private static int experienceForLevel(int level) {
      if (level >= 30) {
         return 112 + (level - 30) * 9;
      }
      return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
   }

   private boolean holdBottle() {
      var inventory = f_11537.player.getInventory();
      int found = -1;
      for (int slot = 0; slot < 36 && found < 0; slot++) {
         if (inventory.getItem(slot).is(Items.EXPERIENCE_BOTTLE)) {
            found = slot;
         }
      }
      if (found < 0) {
         return false;
      }
      if (this.previousSlot < 0) {
         this.previousSlot = inventory.selected;
      }
      if (found >= 9) {
         // An emptied bottle slot is refilled in place; only the first swap displaces an item.
         if (this.bottleHotbar < 0) {
            this.bottleHotbar = inventory.selected;
            for (int slot = 0; slot < 9; slot++) {
               if (inventory.getItem(slot).isEmpty()) {
                  this.bottleHotbar = slot;
                  break;
               }
            }
            this.bottleSource = found;
         }
         this.swapWithHotbar(found, this.bottleHotbar);
         found = this.bottleHotbar;
      }
      inventory.selected = found;
      return true;
   }

   /** Restores the held slot and the hotbar item the bottles replaced; true when it clicked. */
   private boolean putBottlesAway() {
      this.burstLeft = 0;
      boolean swapped = this.bottleHotbar >= 0 && f_11537.player.containerMenu == f_11537.player.inventoryMenu;
      if (swapped) {
         this.swapWithHotbar(this.bottleSource, this.bottleHotbar);
      }
      this.bottleHotbar = -1;
      this.bottleSource = -1;
      if (this.previousSlot >= 0) {
         f_11537.player.getInventory().selected = this.previousSlot;
         this.previousSlot = -1;
      }
      return swapped;
   }

   private void swapWithHotbar(int slot, int hotbar) {
      f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, f_11537.player);
   }

   // ---------------------------------------------------------------- crafting table

   private void tickCrafting(AbstractContainerMenu menu) {
      if (this.batchPiece == null) {
         if (this.stashCarried(menu) || this.clearSlots(menu, GRID_START, GRID_END)) {
            return;
         }
         if (this.nextGoal() != Goal.CRAFT) {
            this.leaveMenu();
            return;
         }
         this.batchPiece = this.nextPiece();
         this.batchSize = Math.min(
            this.remaining.get(this.batchPiece), Math.min(this.freeSlots(), this.countEmeralds() / this.batchPiece.cells.length)
         );
         this.batchRequests = 0;
         this.batchTaken = false;
         this.since = this.clock;
         this.plannedClicks.clear();
         if (this.mode.m_7568(MODE_MANUAL)) {
            this.planLayout();
         }
      }

      if (this.batchTaken) {
         this.finishBatch();
      } else if (this.mode.m_7568(MODE_MANUAL) ? this.layOut(menu) : this.requestRecipe(menu)) {
         this.takeResult(menu);
      }
   }

   /** Asks the server to place the recipe from the book; every request adds one more set to the grid. */
   private boolean requestRecipe(AbstractContainerMenu menu) {
      if (this.batchRequests >= this.batchSize) {
         return true;
      }
      RecipeDisplayId recipe = this.findRecipe(this.batchPiece);
      if (recipe == null) {
         this.stop("В книге нет рецепта: " + this.batchPiece.title + ". Включи режим «" + MODE_MANUAL + "»");
         return false;
      }
      f_11537.gameMode.handlePlaceRecipe(menu.containerId, recipe, false);
      this.batchRequests++;
      this.since = this.clock;
      this.clickTimer.m_4459();
      return false;
   }

   /** Plays the planned clicks one by one; true when all of them are sent. */
   private boolean layOut(AbstractContainerMenu menu) {
      if (this.plannedClicks.isEmpty()) {
         return true;
      }
      int[] next = this.plannedClicks.removeFirst();
      this.since = this.clock;
      this.click(menu, next[0], next[1], ContainerInput.PICKUP);
      return false;
   }

   /**
    * Plans the whole layout up front: take a stack, right click one emerald at a time, return the rest.
    * While clicking fast the client briefly shows older server states, so the grid cannot be trusted
    * until the last click has been answered.
    */
   private void planLayout() {
      List<Slot> stacks = new ArrayList<>(this.inventorySlots().stream().filter(slot -> isEmerald(slot.getItem())).toList());
      stacks.sort(Comparator.comparingInt((Slot slot) -> slot.getItem().getCount()).reversed());
      int held = 0;
      int source = -1;
      for (int cell : this.batchPiece.cells) {
         for (int placed = 0; placed < this.batchSize; placed++) {
            if (held == 0) {
               Slot stack = stacks.removeFirst();
               held = stack.getItem().getCount();
               source = stack.index;
               this.plannedClicks.add(new int[]{source, 0});
            }
            this.plannedClicks.add(new int[]{GRID_START + cell, 1});
            held--;
         }
      }
      if (held > 0) {
         this.plannedClicks.add(new int[]{source, 0});
      }
   }

   private void takeResult(AbstractContainerMenu menu) {
      ItemStack result = menu.getSlot(CraftingMenu.RESULT_SLOT).getItem();
      int waited = this.clock - this.since;
      if (pieceOf(result) == this.batchPiece) {
         // Normally all sets are in the grid by now; after a while take whatever the server did place.
         if (this.isGridFull(menu) || waited > this.settleTicks() + 15) {
            this.batchBefore = this.countPieces(this.batchPiece);
            this.batchTaken = true;
            this.since = this.clock;
            this.click(menu, CraftingMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE);
         }
      } else if (waited > RESPONSE_TIMEOUT_TICKS + this.settleTicks()) {
         this.stop(result.isEmpty()
            ? "Сервер не принял рецепт: " + this.batchPiece.title
            : "Вместо изумрудной брони получается: " + result.getHoverName().getString());
      }
   }

   private boolean isGridFull(AbstractContainerMenu menu) {
      int filled = 0;
      for (int slot = GRID_START; slot < GRID_END; slot++) {
         int count = menu.getSlot(slot).getItem().getCount();
         if (count != 0 && count < this.batchSize) {
            return false;
         }
         filled += count == 0 ? 0 : 1;
      }
      return filled == this.batchPiece.cells.length;
   }

   private void finishBatch() {
      int waited = this.clock - this.since;
      int gained = this.countPieces(this.batchPiece) - this.batchBefore;
      if (waited < this.settleTicks() || gained < this.batchSize && waited < this.settleTicks() + 15) {
         return;
      }
      if (gained <= 0) {
         this.failBatch("Не получается забрать: " + this.batchPiece.title);
         return;
      }
      this.failures = 0;
      this.remaining.merge(this.batchPiece, -gained, Integer::sum);
      this.batchPiece = null;
   }

   private void failBatch(String reason) {
      this.batchPiece = null;
      this.pause(this.settleTicks());
      if (++this.failures >= MAX_FAILURES) {
         this.stop(reason);
      }
   }

   private RecipeDisplayId findRecipe(Piece piece) {
      ContextMap context = SlotDisplayContext.fromLevel(f_11537.level);
      for (RecipeCollection collection : f_11537.player.getRecipeBook().getCollections()) {
         for (RecipeDisplayEntry entry : collection.getRecipes()) {
            List<SlotDisplay> ingredients;
            if (entry.display() instanceof ShapedCraftingRecipeDisplay shaped) {
               ingredients = shaped.ingredients();
            } else if (entry.display() instanceof ShapelessCraftingRecipeDisplay shapeless) {
               ingredients = shapeless.ingredients();
            } else {
               continue;
            }
            if (slotOf(entry.display().result().resolveForFirstStack(context)) == piece.slot
               && isEmeraldOnly(ingredients, context, piece.cells.length)) {
               return entry.id();
            }
         }
      }
      return null;
   }

   private static boolean isEmeraldOnly(List<SlotDisplay> ingredients, ContextMap context, int expected) {
      int emeralds = 0;
      for (SlotDisplay ingredient : ingredients) {
         List<ItemStack> options = ingredient.resolveForStacks(context).stream().filter(stack -> !stack.isEmpty()).toList();
         if (options.isEmpty()) {
            continue;
         }
         if (options.stream().noneMatch(stack -> stack.is(Items.EMERALD))) {
            return false;
         }
         emeralds++;
      }
      return emeralds == expected;
   }

   // ---------------------------------------------------------------- anvil

   private void tickAnvil(AnvilMenu menu) {
      if (this.pendingPartner >= 0) {
         this.since = this.clock;
         this.click(menu, this.pendingPartner, 0, ContainerInput.QUICK_MOVE);
         this.pendingPartner = -1;
         return;
      }
      if (this.stashCarried(menu)) {
         return;
      }
      Slot left = menu.getSlot(AnvilMenu.INPUT_SLOT);
      Slot right = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT);
      int waited = this.clock - this.since;
      if (this.merging) {
         if (!left.hasItem() && !right.hasItem() && waited >= this.settleTicks()) {
            this.merging = false;
            this.countLevel(this.levelAfterMerge);
         } else if (waited > REFUSAL_TICKS + this.settleTicks()) {
            this.retryMerge();
         }
         return;
      }

      if (!left.hasItem() && !right.hasItem()) {
         // Finish every merge that can be paid for before going back to the crafting table.
         Slot[] pair = this.findPair();
         if (pair == null || !this.canAfford(this.requiredLevels(protection(pair[0].getItem())))) {
            this.leaveMenu();
            return;
         }
         int total = 0;
         for (Piece piece : Piece.values()) {
            total += this.countPieces(piece);
         }
         if (total < this.placedPieces) {
            this.failures = 0;
         }
         this.placedPieces = total;
         this.since = this.clock;
         this.pendingPartner = pair[1].index;
         this.click(menu, pair[0].index, 0, ContainerInput.QUICK_MOVE);
         return;
      }

      // The client guesses the result and the price itself, so give the server time to correct both.
      if (waited < this.settleTicks()) {
         return;
      }
      if (!left.hasItem() || !right.hasItem()) {
         Slot filled = left.hasItem() ? left : right;
         Slot partner = this.findPartner(filled.getItem());
         boolean ready = partner != null && this.canAfford(this.requiredLevels(protection(filled.getItem())));
         this.since = this.clock;
         this.click(menu, ready ? partner.index : filled.index, 0, ContainerInput.QUICK_MOVE);
         return;
      }

      int level = protection(left.getItem());
      if (!isMergeable(left.getItem(), right.getItem())) {
         this.since = this.clock;
         this.click(menu, right.index, 0, ContainerInput.QUICK_MOVE);
         return;
      }
      ItemStack result = menu.getSlot(AnvilMenu.RESULT_SLOT).getItem();
      int cost = menu.getCost();
      if (pieceOf(result) == pieceOf(left.getItem()) && protection(result) == level + 1 && cost > 0) {
         this.mergeCosts.put(level, cost);
         this.since = this.clock;
         if (this.canAfford(cost)) {
            this.merging = true;
            this.levelAfterMerge = this.currentLevel() - cost;
            this.click(menu, AnvilMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE);
         } else {
            this.click(menu, right.index, 0, ContainerInput.QUICK_MOVE);
         }
      } else if (waited > RESPONSE_TIMEOUT_TICKS + this.settleTicks()) {
         this.stop("Наковальня не даёт Защиту " + (level + 1));
      }
   }

   /**
    * The server did not give the result away, nearly always because the real level is lower than the
    * shown one. Reopening the anvil shows what is really left, and a bottle refreshes the level.
    */
   private void retryMerge() {
      this.merging = false;
      System.out.println("[AutoCraft] merge refused: shown level " + f_11537.player.experienceLevel + ", counted " + this.countedLevel
         + ", costs " + this.mergeCosts + ", try " + (this.failures + 1));
      if (++this.failures >= MAX_FAILURES) {
         this.stop("Наковальня не отдаёт предмет");
         return;
      }
      if (this.autoXp.m_8768()) {
         this.countLevel(0);
      }
      this.leaveMenu();
   }

   private Slot findPartner(ItemStack stack) {
      for (Slot slot : this.inventorySlots()) {
         if (isMergeable(stack, slot.getItem())) {
            return slot;
         }
      }
      return null;
   }

   private static boolean isMergeable(ItemStack first, ItemStack second) {
      Piece piece = pieceOf(first);
      return piece != null && piece == pieceOf(second) && protection(first) == protection(second) && protection(first) < TARGET_LEVEL;
   }

   // ---------------------------------------------------------------- menus and inventory

   private void leaveMenu() {
      f_11537.player.closeContainer();
      this.menuOpen = false;
      this.alignedTicks = 0;
      this.pause(this.settleTicks());
   }

   private void click(AbstractContainerMenu menu, int slot, int button, ContainerInput input) {
      f_11537.gameMode.handleContainerInput(menu.containerId, slot, button, input, f_11537.player);
      this.clickTimer.m_4459();
   }

   /** Moves one leftover stack out of the given slots; true when there was one. */
   private boolean clearSlots(AbstractContainerMenu menu, int from, int to) {
      for (int slot = from; slot < to; slot++) {
         if (menu.getSlot(slot).hasItem()) {
            if (this.freeSlots() == 0) {
               this.stop("Освободи место в инвентаре");
            } else {
               this.click(menu, slot, 0, ContainerInput.QUICK_MOVE);
            }
            return true;
         }
      }
      return false;
   }

   /** Puts the stack on the cursor back; true while there is one. */
   private boolean stashCarried(AbstractContainerMenu menu) {
      ItemStack carried = menu.getCarried();
      if (carried.isEmpty()) {
         return false;
      }
      Slot place = null;
      for (Slot slot : this.inventorySlots()) {
         ItemStack stack = slot.getItem();
         if (ItemStack.isSameItemSameComponents(stack, carried) && stack.getCount() < stack.getMaxStackSize()) {
            place = slot;
            break;
         }
         if (place == null && stack.isEmpty()) {
            place = slot;
         }
      }
      if (place == null) {
         this.stop("Освободи место в инвентаре");
      } else {
         this.click(menu, place.index, 0, ContainerInput.PICKUP);
      }
      return true;
   }

   /** Main inventory and hotbar slots of the open menu; worn armour and the offhand are never touched. */
   private List<Slot> inventorySlots() {
      List<Slot> slots = new ArrayList<>(36);
      for (Slot slot : f_11537.player.containerMenu.slots) {
         if (slot.container == f_11537.player.getInventory() && slot.getContainerSlot() < 36) {
            slots.add(slot);
         }
      }
      return slots;
   }

   private int freeSlots() {
      return (int)this.inventorySlots().stream().filter(slot -> !slot.hasItem()).count();
   }

   private int countEmeralds() {
      return this.inventorySlots().stream().map(Slot::getItem).filter(AutoCraft::isEmerald).mapToInt(ItemStack::getCount).sum();
   }

   private int countPieces(Piece piece) {
      return (int)this.inventorySlots().stream().filter(slot -> pieceOf(slot.getItem()) == piece).count();
   }

   /** How many freshly crafted pieces the unfinished ones in the inventory are worth. */
   private int unfinishedUnits(Piece piece) {
      int units = 0;
      for (Slot slot : this.inventorySlots()) {
         int level = protection(slot.getItem());
         if (pieceOf(slot.getItem()) == piece && level < TARGET_LEVEL) {
            units += level == TARGET_LEVEL - 1 ? 2 : 1;
         }
      }
      return units;
   }

   private boolean isSelected(Piece piece) {
      return this.pieces.m_7145(piece.title);
   }

   private static boolean isWorkMenu(AbstractContainerMenu menu) {
      return menu instanceof CraftingMenu || menu instanceof AnvilMenu;
   }

   private static boolean isStation(BlockState state) {
      return state.is(Blocks.CRAFTING_TABLE) || state.is(BlockTags.ANVIL);
   }

   private static boolean isEmerald(ItemStack stack) {
      return stack.is(Items.EMERALD) && !stack.has(DataComponents.CUSTOM_NAME) && !stack.isEnchanted();
   }

   /**
    * The armour piece if the stack is untouched emerald armour. Any other enchantment or wear means
    * the item is the player's own gear, which must never go into the anvil.
    */
   private static Piece pieceOf(ItemStack stack) {
      if (stack.isEmpty() || stack.isDamaged() || protection(stack) <= 0 || !isEmeraldArmor(stack)) {
         return null;
      }
      EquipmentSlot slot = slotOf(stack);
      for (Piece piece : Piece.values()) {
         if (piece.slot == slot) {
            return piece;
         }
      }
      return null;
   }

   private static boolean isEmeraldArmor(ItemStack stack) {
      var trim = stack.get(DataComponents.TRIM);
      if (trim != null && trim.material().is(TrimMaterials.EMERALD)) {
         return true;
      }
      String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
      return name.contains("изумруд") || name.contains("смарагд") || name.contains("emerald");
   }

   private static EquipmentSlot slotOf(ItemStack stack) {
      var equippable = stack.get(DataComponents.EQUIPPABLE);
      return equippable == null ? null : equippable.slot();
   }

   /** Protection level when it is the only enchantment, otherwise 0. */
   private static int protection(ItemStack stack) {
      var enchantments = stack.getEnchantments();
      if (enchantments.size() != 1) {
         return 0;
      }
      var entry = enchantments.entrySet().iterator().next();
      return entry.getKey().is(Enchantments.PROTECTION) ? entry.getIntValue() : 0;
   }

   // ---------------------------------------------------------------- misc

   /** Ticks to wait for the server's answer to a click at the current ping. */
   private int settleTicks() {
      var connection = f_11537.getConnection();
      var info = connection == null ? null : connection.getPlayerInfo(f_11537.player.getUUID());
      return 4 + Mth.clamp(info == null ? 0 : info.getLatency() / 50, 0, 20);
   }

   private void pause(int ticks) {
      this.pausedUntil = this.clock + ticks;
   }

   private void say(String text) {
      AiTesterUtils.m_6731("AutoCraft: " + text);
   }

   private void notice(String text) {
      if (!text.equals(this.lastNotice)) {
         this.lastNotice = text;
         this.say(text);
      }
   }

   private void stop(String reason) {
      this.say(reason);
      if (this.m_776()) {
         this.m_777();
      }
   }

   private enum Goal {
      CRAFT,
      ANVIL,
      NO_SPACE,
      DONE
   }

   private enum Piece {
      HELMET("Шлем", EquipmentSlot.HEAD, 0, 1, 2, 3, 5),
      CHESTPLATE("Нагрудник", EquipmentSlot.CHEST, 0, 2, 3, 4, 5, 6, 7, 8),
      LEGGINGS("Поножи", EquipmentSlot.LEGS, 0, 1, 2, 3, 5, 6, 8),
      BOOTS("Ботинки", EquipmentSlot.FEET, 0, 2, 3, 5);

      private final String title;
      private final EquipmentSlot slot;
      /** Cells of the 3x3 grid, same shapes as diamond armour. */
      private final int[] cells;

      Piece(String title, EquipmentSlot slot, int... cells) {
         this.title = title;
         this.slot = slot;
         this.cells = cells;
      }
   }
}
