package dev.dimasik.client.module.misc;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.GoalBlock;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.StringSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import dev.dimasik.mixin.PlayerTabOverlayMixin;
import baritone.utils.accessor.IPlayerControllerMP;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** ReallyWorld miner ported from Skadi's AutoMineRW. */
public final class AutoMineRW extends Module {
   private final MultiChoiceSetting resource = new MultiChoiceSetting("Ресурс",
      new ModuleEntry("Обломки"), new ModuleEntry("Алмазы"), new ModuleEntry("Золото"),
      new ModuleEntry("Железо"), new ModuleEntry("Медь"), new ModuleEntry("Уголь"),
      new ModuleEntry("Редстоун"), new ModuleEntry("Лазурит"), new ModuleEntry("Изумруды"),
      new ModuleEntry("Кварц"), new ModuleEntry("Незеритовое золото"));
   private final CheckboxSetting savePickaxe = new CheckboxSetting("Сохранять кирку", true);
   private final SliderSetting durabilityPercent = new SliderSetting("Міцність кирки (%)", 10, 1, 50).m_828(1).m_822(() -> savePickaxe.m_8768());
   private final CheckboxSetting autoFix = new CheckboxSetting("Авто-фікс командою", true).m_822(() -> savePickaxe.m_8768());
   private final StringSetting fixCommand = new StringSetting("Команда фіксу", () -> autoFix.m_8768() && savePickaxe.m_8768());
   private final SliderSetting fixWait = new SliderSetting("Очікування фіксу (сек)", 5, 1, 30).m_828(1).m_822(() -> autoFix.m_8768() && savePickaxe.m_8768());
   private final CheckboxSetting placeBlocks = new CheckboxSetting("Ставити блоки (мости)", true);
   private final CheckboxSetting antiStuck = new CheckboxSetting("Анти-застрягання", true);
   private final SliderSetting stuckSeconds = new SliderSetting("Застряг (сек)", 10, 3, 60).m_828(1).m_822(() -> antiStuck.m_8768());
   private final CheckboxSetting autoLeave = new CheckboxSetting("Auto Leave (ХП)", true);
   private final SliderSetting leaveHealth = new SliderSetting("Мин. ХП для лива", 8, 1, 20).m_828(.5f);
   private final CheckboxSetting leavePlayers = new CheckboxSetting("Авто-выход (игроки)", true);
   private final SliderSetting playerDistance = new SliderSetting("Дистанция игроков", 8, 8, 128).m_828(1).m_822(() -> leavePlayers.m_8768());
   private final SliderSetting rejoinMinutes = new SliderSetting("Возврат через (мин)", 5, 1, 120).m_828(1).m_822(() -> leavePlayers.m_8768());
   private final CheckboxSetting leaveFull = new CheckboxSetting("Выход при полных стаках", true);
   private final SliderSetting fullStacks = new SliderSetting("Полных стаков ресурса", 27, 1, 36).m_828(1).m_822(() -> leaveFull.m_8768());
   private final CheckboxSetting autoSell = new CheckboxSetting("Авто-продаж (замість виходу)", true);
   private final SliderSetting sellStacks = new SliderSetting("Продавати при (стаків)", 10, 1, 36).m_828(1).m_822(() -> autoSell.m_8768());
   private final SliderSetting keepStacks = new SliderSetting("Залишити стаків", 1, 0, 36).m_828(1).m_822(() -> autoSell.m_8768());
   private final StringSetting marketName = new StringSetting("Назва на маркеті", () -> autoSell.m_8768());
   private final SliderSetting sellDelay = new SliderSetting("Затримка продажу (мс)", 600, 100, 5000).m_828(50).m_822(() -> autoSell.m_8768());
   private final CheckboxSetting autoEat = new CheckboxSetting("Авто-еда", true);
   private final SliderSetting foodLevel = new SliderSetting("Есть при голоде", 16, 1, 20).m_828(1);
   private final CheckboxSetting joiner = new CheckboxSetting("Авто-вход RW", true);
   private final SliderSetting serverNumber = new SliderSetting("Гриф (1-54)", 1, 1, 54).m_828(1);
   private final SliderSetting clickDelay = new SliderSetting("Задержка клика (мс)", 300, 50, 5000).m_828(50);
   private final CheckboxSetting fastBreak = new CheckboxSetting("FastBreak", true);
   private final SliderSetting fastBreakSpeed = new SliderSetting("Скорость копания", 3, 1, 6).m_828(.5f);
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AntiServerSwapEvent> packetListener = this::onPacket;

   private enum SellState { NONE, SEARCH, PARSE, CLOSE_MARKET, SELL, WAIT_SALE }

   private static final Pattern MARKET_PRICE = Pattern.compile("(\\d[\\d\\s,.]*\\d|\\d)");

   private boolean eating;
   private boolean bypassing;
   private boolean wasInHub;
   private boolean usingFood;
   private int oldFoodSlot = -1;
   private int swappedFoodSlot = -1;
   private long rejoinAt = -1;
   private long resumeAt = -1;
   private long bypassUntil = -1;
   private long lastClick;
   private long lastCompassUse;
   private String lastResource = "";
   private SellState sellState = SellState.NONE;
   private int sellPrice;
   private int sellWaitCount;
   private int sellRetries;
   private int sellHandSlot = -1;
   private int sellSwapSlot = -1;
   private int sellPreviousSlot = -1;
   private ItemStack sellPrepared = ItemStack.EMPTY;
   private ItemStack sellDisplaced = ItemStack.EMPTY;
   private long sellSince;
   private long sellNext;
   private long sellCooldown;
   private long sellEquipAt;
   private int sellSearchMenuId = -1;
   private long fixAt = -1;
   private int fixAttempts;
   private BlockPos lastStuckPos;
   private long lastProgress;
   private Boolean previousAllowPlace;
   private Boolean previousAllowInventory;

   public AutoMineRW() {
      super("AutoMineRW", "Автоматически копает ресурсы на ReallyWorld", Category.MISC);
      marketName.m_823("алмаз");
      fixCommand.m_823("repairexp");
      m_795(resource, savePickaxe, durabilityPercent, autoFix, fixCommand, fixWait,
         autoLeave, leaveHealth, leavePlayers, playerDistance,
         rejoinMinutes, leaveFull, fullStacks,
         autoSell, sellStacks, keepStacks, marketName, sellDelay,
         autoEat, foodLevel, joiner, serverNumber,
         clickDelay, fastBreak, fastBreakSpeed, placeBlocks, antiStuck, stuckSeconds);
   }

   @Override public void m_778() {
      eating = bypassing = wasInHub = usingFood = false;
      rejoinAt = resumeAt = bypassUntil = -1;
      sellState = SellState.NONE;
      sellPrice = sellRetries = sellWaitCount = fixAttempts = 0;
      sellCooldown = 0;
      sellHandSlot = sellSwapSlot = -1;
      sellPreviousSlot = -1;
      sellSearchMenuId = -1;
      sellPrepared = ItemStack.EMPTY;
      sellDisplaced = ItemStack.EMPTY;
      fixAt = -1;
      lastStuckPos = null;
      lastProgress = 0;
      lastResource = selectedResource();
      if (marketName.m_8768().isBlank()) marketName.m_823(defaultMarketName(lastResource));
      if (ready()) {
         configurePlacement();
         BaritoneAPI.getSettings().allowBreak.value = true;
         wasInHub = inHub();
         if (wasInHub && joiner.m_8768()) handleJoiner(System.currentTimeMillis());
         else startMining();
         say("Твинк активен, копает: " + lastResource);
      }
   }

   @Override public void m_732() {
      stopBaritone();
      stopEating();
      restoreSellHand();
      restoreSelectedSlot();
      if (previousAllowPlace != null) BaritoneAPI.getSettings().allowPlace.value = previousAllowPlace;
      if (previousAllowInventory != null) BaritoneAPI.getSettings().allowInventory.value = previousAllowInventory;
      previousAllowPlace = previousAllowInventory = null;
      eating = bypassing = wasInHub = false;
      rejoinAt = resumeAt = bypassUntil = -1;
      sellState = SellState.NONE;
      fixAt = -1;
      sellCooldown = 0;
      lastStuckPos = null;
      say("Модуль выключен.");
   }

   private void onTick(AhEvent3 event) {
      if (!ready()) return;
      long now = System.currentTimeMillis();
      if (rejoinAt >= 0) {
         if (now >= rejoinAt && joiner.m_8768()) handleJoiner(now);
         return;
      }

      if (!wasInHub && inHub()) {
         stopBaritone();
         wasInHub = true;
      }
      if (wasInHub && !joiner.m_8768() && !inHub()) {
         wasInHub = false;
         resumeAt = now + 1500;
      }
      if (!wasInHub && resumeAt < 0) {
         if (autoLeave.m_8768() && f_11537.player.getHealth() <= leaveHealth.m_8768()) {
            say("Мало ХП! Спавн и выключаем модуль.");
            stopBaritone();
            f_11537.player.connection.sendCommand("spawn");
            m_777();
            return;
         }
         if (leaveFull.m_8768() && !autoSell.m_8768() && countFullStacks() >= fullStacks.m_8768().intValue()) {
            say("Полные стаки ресурса: " + countFullStacks() + ". Выходим в хаб.");
            stopBaritone();
            f_11537.player.connection.sendCommand("hub");
            m_777();
            return;
         }
         Player near = leavePlayers.m_8768() && sellState == SellState.NONE ? nearbyPlayer() : null;
         if (near != null) {
            int minutes = Math.max(1, rejoinMinutes.m_8768().intValue());
            stopBaritone();
            stopEating();
            eating = bypassing = false;
            rejoinAt = now + minutes * 60_000L;
            wasInHub = true;
            f_11537.player.connection.sendCommand("hub");
            say("Рядом игрок " + near.getName().getString() + ". Возврат через " + minutes + " мин.");
            return;
         }
      }

      if (joiner.m_8768() && (wasInHub || isHubScreen())) handleJoiner(now);
      if (wasInHub) return;
      if (resumeAt >= 0 && now >= resumeAt) {
         resumeAt = -1;
         if (!eating && !bypassing) startMining();
      }
      if (bypassing && now >= bypassUntil) {
         bypassing = false;
         startMining();
      }
      String current = selectedResource();
      if (!lastResource.equals(current) && !eating && !bypassing) {
         String previous = lastResource;
         lastResource = current;
         String market = marketName.m_8768().trim();
         if (market.isEmpty() || market.equalsIgnoreCase(defaultMarketName(previous))) {
            marketName.m_823(defaultMarketName(current));
         }
         startMining();
      }

      configurePlacement();

      // Авто-продаж: інвентар заповнено — зупиняємо копання і виставляємо товар на маркет.
      if (sellState != SellState.NONE) {
         handleSell(now);
         return;
      }
      if (autoEat.m_8768() && handleEat()) return;
      if (!autoEat.m_8768() && eating) { eating = false; stopEating(); startMining(); }
      if (savePickaxe.m_8768() && pickaxeLow()) {
         String command = fixCommand.m_8768().trim();
         if (command.isEmpty()) command = "repairexp";
         if (command.startsWith("/")) command = command.substring(1);
         if (autoFix.m_8768()) {
            if (fixAt < 0) {
               stopBaritone();
               stopEating();
               eating = false;
               f_11537.player.connection.sendCommand(command);
               fixAt = now;
               fixAttempts = 1;
               say("Прочність кирки нижче " + durabilityPercent.m_8768().intValue() + "%! Фікс: /" + command);
            } else if (now - fixAt >= fixWait.m_8768() * 1000f) {
               if (fixAttempts < 3) {
                  f_11537.player.connection.sendCommand(command);
                  fixAt = now;
                  fixAttempts++;
                  say("Кирка доси зношена, повторюємо /" + command);
               } else {
                  // Stay in place with the miner paused; the command may need XP or a cooldown.
                  fixAt = now;
                  fixAttempts = 0;
                  say("Кирка ще зношена. Очікуємо і повторюємо ремонт.");
               }
            }
            return;
         }
         say("Прочність кирки нижче " + durabilityPercent.m_8768().intValue() + "%! Вихід у хаб.");
         stopBaritone();
         f_11537.player.connection.sendCommand("hub");
         m_777();
         return;
      }
      if (fixAt >= 0) {
         fixAt = -1;
         fixAttempts = 0;
         say("Кирку відремонтовано, продовжуємо копання.");
         startMining();
         return;
      }

      if (autoSell.m_8768() && !eating && !bypassing && rejoinAt < 0 && resumeAt < 0
         && now >= sellCooldown && countFullStacks() >= sellStacks.m_8768().intValue()
         && nextSellSlot() >= 0) {
         beginSell(now);
         return;
      }

      // Анти-застрягання: якщо стоїмо на місці занадто довго — перезапускаємо пошук шляху.
      if (antiStuck.m_8768() && !eating && !bypassing && fixAt < 0 && resumeAt < 0 && !wasInHub) {
         BlockPos pos = f_11537.player.blockPosition();
         if (lastStuckPos == null || pos.distSqr(lastStuckPos) > 2.25) {
            lastStuckPos = pos;
            lastProgress = now;
         } else if (now - lastProgress >= stuckSeconds.m_8768() * 1000f) {
            lastStuckPos = pos;
            lastProgress = now;
            say("Застряг, перезапускаємо копання (зі ставленням блоків).");
            startMining();
         }
      } else {
         lastStuckPos = null;
      }
   }

   private void onPacket(AntiServerSwapEvent event) {
      if (rejoinAt >= 0 || !m_776()) return;
      String message = null;
      if (event.m_5619() instanceof ClientboundSystemChatPacket packet) message = packet.content().getString();
      else if (event.m_5619() instanceof ClientboundDisguisedChatPacket packet) message = packet.message().getString();
      if (message == null) return;
      final String text = message;
      if (text.contains("Hey! Sorry, but you can't break that block here.")) {
         f_11537.execute(() -> bypass(false));
      } else if (text.contains("Вы дошли до конца мира")) {
         f_11537.execute(() -> bypass(true));
      }
   }

   private void bypass(boolean border) {
      if (!m_776() || !ready() || bypassing || sellState != SellState.NONE) return;
      stopBaritone();
      bypassing = true;
      BlockPos pos = f_11537.player.blockPosition();
      int x, z;
      if (border) {
         Direction facing = Direction.fromYRot(f_11537.player.getYRot());
         Direction back = facing.getOpposite();
         Direction side = ThreadLocalRandom.current().nextBoolean() ? facing.getClockWise() : facing.getCounterClockWise();
         int distance = ThreadLocalRandom.current().nextInt(70, 91);
         int sideways = ThreadLocalRandom.current().nextInt(20, 41);
         x = pos.getX() + back.getStepX() * distance + side.getStepX() * sideways;
         z = pos.getZ() + back.getStepZ() * distance + side.getStepZ() * sideways;
      } else {
         x = pos.getX() + (ThreadLocalRandom.current().nextBoolean() ? 100 : -100);
         z = pos.getZ() + (ThreadLocalRandom.current().nextBoolean() ? 100 : -100);
      }
      IBaritone bot = bot();
      if (bot != null) bot.getCustomGoalProcess().setGoalAndPath(new GoalBlock(new BlockPos(x, pos.getY(), z)));
      bypassUntil = System.currentTimeMillis() + (border ? 18_000L : 15_000L);
      say((border ? "Край мира" : "Приват") + ". Отходим к X: " + x + " Z: " + z);
   }

   private void beginSell(long now) {
      String query = marketName.m_8768().trim();
      if (query.isEmpty()) query = defaultMarketName(selectedResource());
      stopBaritone();
      stopEating();
      eating = false;
      sellRetries = 0;
      sellPreviousSlot = f_11537.player.getInventory().getSelectedSlot();
      sellSearchMenuId = f_11537.player.containerMenu.containerId;
      sellState = SellState.SEARCH;
      sellSince = now;
      sellNext = 0;
      f_11537.player.connection.sendCommand("market search " + query);
      say("Зібрано " + countFullStacks() + " повних стаків — відкриваємо маркет.");
   }

   private void handleSell(long now) {
      switch (sellState) {
         case SEARCH -> {
             if (f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen
                && (screen.getMenu().containerId != sellSearchMenuId || isMarketScreen())) {
               sellState = SellState.PARSE;
               sellSince = now;
               sellNext = 0;
                say("Маркет відкрився, читаємо мінімальну ціну.");
            } else if (now - sellSince > 10000L) {
               if (++sellRetries >= 2) {
                  say("Маркет не відкрився, продовжуємо копати.");
                  abortSell(now);
               } else {
                  String query = marketName.m_8768().trim();
                  f_11537.player.connection.sendCommand("market search " + (query.isEmpty() ? defaultMarketName(selectedResource()) : query));
                  sellSince = now;
               }
            }
         }
         case PARSE -> {
            if (now < sellNext) return;
            Integer price = parseMarketPrice();
            if (price != null) {
               sellPrice = price;
               f_11537.player.closeContainer();
               sellState = SellState.CLOSE_MARKET;
               sellSince = now;
               say("Мінімальна ціна на маркеті: " + price + ". Виставляємо товар.");
            } else if (now - sellSince > 8000L) {
               say("Не вдалося визначити ціну, продовжуємо копати.");
               abortSell(now);
            } else {
               sellNext = now + 250L;
            }
         }
         case CLOSE_MARKET -> {
            if (f_11537.gui.screen() != null) {
               if (now - sellSince > 3000L) f_11537.player.closeContainer();
            } else {
               sellState = SellState.SELL;
               sellNext = now + 300L;
            }
         }
         case SELL -> {
            if (now < sellNext) return;
             if (f_11537.player.containerMenu != f_11537.player.inventoryMenu
                || f_11537.gui.screen() != null || !f_11537.player.containerMenu.getCarried().isEmpty()) return;
            if (sellEquipAt > 0) {
               ItemStack held = f_11537.player.getMainHandItem();
               if (f_11537.player.getInventory().getSelectedSlot() != sellHandSlot
                   || !ItemStack.isSameItemSameComponents(held, sellPrepared)
                   || held.getCount() != sellPrepared.getCount()) {
                   if (now - sellEquipAt > 3000L) {
                      say("Не вдалося взяти ресурс у руку, зупиняємо продаж.");
                      abortSell(now);
                   }
                   return;
                }
               sellEquipAt = 0;
               sellWaitCount = held.getCount();
               sellRetries = 0;
               f_11537.player.connection.sendCommand("market sell " + sellPrice);
               say("Виставляємо " + sellWaitCount + " шт. за " + sellPrice + ".");
               sellState = SellState.WAIT_SALE;
               sellSince = now;
               return;
            }
            int source = nextSellSlot();
            if (source < 0) {
               finishSell(now);
               return;
            }
            equipSell(source);
            sellNext = now + 250L;
         }
         case WAIT_SALE -> {
            ItemStack held = f_11537.player.getMainHandItem();
             if (f_11537.player.getInventory().getSelectedSlot() == sellHandSlot
                && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, sellPrepared)
                   && held.getCount() < sellWaitCount)) {
               restoreSellHand();
               sellState = SellState.SELL;
               sellNext = now + Math.max(100L, sellDelay.m_8768().longValue());
            } else if (now - sellSince > 8000L) {
               if (++sellRetries <= 1) {
                  f_11537.player.connection.sendCommand("market sell " + sellPrice);
                  sellSince = now;
               } else {
                  say("Сервер не прийняв товар, зупиняємо продаж.");
                  finishSell(now);
               }
            }
         }
         default -> { }
      }
   }

   private void finishSell(long now) {
      if (f_11537.gui.screen() != null) f_11537.player.closeContainer();
      restoreSellHand();
      restoreSelectedSlot();
      sellState = SellState.NONE;
      sellCooldown = now + 5000L;
      sellEquipAt = 0;
      say("Продаж завершено, продовжуємо копати.");
      startMining();
   }

   private void abortSell(long now) {
      if (f_11537.gui.screen() != null) f_11537.player.closeContainer();
      restoreSellHand();
      restoreSelectedSlot();
      sellState = SellState.NONE;
      sellCooldown = now + 30000L;
      sellEquipAt = 0;
      startMining();
   }

   private int nextSellSlot() {
      int keep = keepStacks.m_8768().intValue();
      int full = 0;
      int firstFull = -1;
      int firstPartial = -1;
      for (int i = 0; i < 36; i++) {
         ItemStack stack = f_11537.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.is(resourceItem())) {
            if (stack.getCount() >= stack.getMaxStackSize()) {
               if (firstFull < 0) firstFull = i;
               full++;
            } else if (firstPartial < 0) firstPartial = i;
         }
      }
      if (full > keep) return firstFull;
      return full >= keep && firstPartial >= 0 ? firstPartial : -1;
   }

   private void equipSell(int source) {
      var inventory = f_11537.player.getInventory();
      sellHandSlot = sellPreviousSlot;
      sellPrepared = inventory.getItem(source).copy();
      sellEquipAt = System.currentTimeMillis();
      if (source < 9) {
         sellSwapSlot = -1;
         inventory.setSelectedSlot(source);
         f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(source));
      } else {
         sellSwapSlot = source;
         sellDisplaced = inventory.getItem(sellHandSlot).copy();
         f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
            source, sellHandSlot, ContainerInput.SWAP, f_11537.player);
         inventory.setSelectedSlot(sellHandSlot);
         f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(sellHandSlot));
      }
   }

   private void restoreSellHand() {
      if (sellSwapSlot >= 0 && ready() && f_11537.player.containerMenu == f_11537.player.inventoryMenu
         && f_11537.player.containerMenu.getCarried().isEmpty()
         && ItemStack.isSameItemSameComponents(f_11537.player.getInventory().getItem(sellSwapSlot), sellDisplaced)
         && f_11537.player.getInventory().getItem(sellSwapSlot).getCount() == sellDisplaced.getCount()) {
         f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
            sellSwapSlot, sellHandSlot, ContainerInput.SWAP, f_11537.player);
      }
      sellSwapSlot = -1;
      sellHandSlot = -1;
      sellEquipAt = 0;
      sellPrepared = ItemStack.EMPTY;
      sellDisplaced = ItemStack.EMPTY;
   }

   private void restoreSelectedSlot() {
      if (ready() && sellPreviousSlot >= 0 && sellPreviousSlot < 9) {
         f_11537.player.getInventory().setSelectedSlot(sellPreviousSlot);
         f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(sellPreviousSlot));
      }
      sellPreviousSlot = -1;
   }

   private boolean isMarketScreen() {
      if (!(f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen)) return false;
      String title = screen.getTitle().getString().toLowerCase(Locale.ROOT).replace('\u00A0', ' ');
      return title.contains("рынок") || title.contains("market") || title.contains("пошук")
         || title.contains("поиск") || title.contains("search") || title.contains("маркет");
   }

   /** Мінімальна ціна з лоту на маркеті: шукаємо "Минимальная цена: N" у лорі. */
   private Integer parseMarketPrice() {
      if (!(f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen)) return null;
      // Some market menus expose only their own slots, without the usual 36 player slots.
      int containerSlots = Math.min(54, screen.getMenu().slots.size());
      String query = marketName.m_8768().trim();
      if (query.isEmpty()) query = defaultMarketName(selectedResource());
      query = query.toLowerCase(Locale.ROOT);
      int named = -1;
      for (int i = 0; i < containerSlots; i++) {
         ItemStack stack = screen.getMenu().slots.get(i).getItem();
         ItemLore lore = stack.isEmpty() ? null : stack.get(DataComponents.LORE);
         if (lore == null) continue;
         boolean matches = !query.isEmpty()
            && stripCodes(stack.getHoverName().getString()).toLowerCase(Locale.ROOT).contains(query);
         if (!matches && !stack.is(resourceItem())) continue;
         Integer min = null;
         for (Component line : lore.lines()) {
            String text = stripCodes(line.getString());
            String lower = text.toLowerCase(Locale.ROOT);
            if (min == null && (lower.contains("минимальная цена") || lower.contains("мінімальна ціна") || lower.contains("min price"))) {
                Matcher matcher = MARKET_PRICE.matcher(text.substring(text.indexOf(':') + 1));
               if (matcher.find()) {
                   try {
                      long parsed = Long.parseLong(matcher.group(1).replaceAll("[^0-9]", ""));
                      if (parsed > 0 && parsed <= Integer.MAX_VALUE) min = (int) parsed;
                   } catch (NumberFormatException ignored) { }
               }
            }
         }
         if (min != null && min > 0) {
            if (matches && (named < 0 || min < named)) named = min;
             else if (named < 0) named = min;
         }
      }
      return named > 0 ? named : null;
   }

   private static String stripCodes(String text) {
      return text == null ? "" : text.replace("\u00A7", "§").replaceAll("§.", "");
   }

   private Item resourceItem() {
      return switch (selectedResource()) {
         case "Алмазы" -> Items.DIAMOND;
         case "Золото" -> Items.RAW_GOLD;
         case "Железо" -> Items.RAW_IRON;
         case "Медь" -> Items.RAW_COPPER;
         case "Уголь" -> Items.COAL;
         case "Редстоун" -> Items.REDSTONE;
         case "Лазурит" -> Items.LAPIS_LAZULI;
         case "Изумруды" -> Items.EMERALD;
         case "Кварц" -> Items.QUARTZ;
         case "Незеритовое золото" -> Items.GOLD_NUGGET;
         default -> Items.ANCIENT_DEBRIS;
      };
   }

   private String defaultMarketName(String resource) {
      return switch (resource) {
         case "Алмазы" -> "алмаз";
         case "Золото" -> "сырое золото";
         case "Железо" -> "сырое железо";
         case "Медь" -> "сырая медь";
         case "Уголь" -> "уголь";
         case "Редстоун" -> "редстоун";
         case "Лазурит" -> "лазурит";
         case "Изумруды" -> "изумруд";
         case "Кварц" -> "кварц";
         case "Незеритовое золото" -> "золотой самородок";
         default -> "древние обломки";
      };
   }

   private void startMining() {
      if (!ready() || rejoinAt >= 0 || wasInHub) return;
      configurePlacement();
      IBaritone bot = bot();
      if (bot == null) { say("Baritone недоступен."); return; }
      bot.getPathingBehavior().cancelEverything();
      bot.getMineProcess().mine(oreBlocks());
   }

   private void stopBaritone() {
      IBaritone bot = bot();
      if (bot != null) {
         bot.getMineProcess().cancel();
         bot.getPathingBehavior().cancelEverything();
      }
   }

   private IBaritone bot() {
      return BaritoneAPI.getProvider().getPrimaryBaritone();
   }

   private void configurePlacement() {
      if (previousAllowPlace == null) previousAllowPlace = BaritoneAPI.getSettings().allowPlace.value;
      if (previousAllowInventory == null) previousAllowInventory = BaritoneAPI.getSettings().allowInventory.value;
      boolean enabled = placeBlocks.m_8768();
      BaritoneAPI.getSettings().allowPlace.value = enabled;
      // Baritone only uses its default bridge blocks from the hotbar unless inventory access is enabled.
      BaritoneAPI.getSettings().allowInventory.value = enabled;
   }

   private Block[] oreBlocks() {
      return switch (selectedResource()) {
         case "Алмазы" -> new Block[]{Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE};
         case "Золото" -> new Block[]{Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE};
         case "Железо" -> new Block[]{Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE};
         case "Медь" -> new Block[]{Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE};
         case "Уголь" -> new Block[]{Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE};
         case "Редстоун" -> new Block[]{Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE};
         case "Лазурит" -> new Block[]{Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE};
         case "Изумруды" -> new Block[]{Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE};
         case "Кварц" -> new Block[]{Blocks.NETHER_QUARTZ_ORE};
         case "Незеритовое золото" -> new Block[]{Blocks.NETHER_GOLD_ORE};
         default -> new Block[]{Blocks.ANCIENT_DEBRIS};
      };
   }

   private String selectedResource() {
      return resource.m_7564() == null ? "Обломки" : resource.m_7564().m_1181();
   }

   private int countFullStacks() {
      int count = 0;
      for (int i = 0; i < 36; i++) {
         ItemStack stack = f_11537.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.is(resourceItem()) && stack.getCount() >= stack.getMaxStackSize()) count++;
      }
      return count;
   }

   private boolean isResource(ItemStack stack) {
      for (Block block : oreBlocks()) if (stack.is(block.asItem())) return true;
      return switch (selectedResource()) {
         case "Алмазы" -> stack.is(Items.DIAMOND);
         case "Золото" -> stack.is(Items.RAW_GOLD);
         case "Железо" -> stack.is(Items.RAW_IRON);
         case "Медь" -> stack.is(Items.RAW_COPPER);
         case "Уголь" -> stack.is(Items.COAL);
         case "Редстоун" -> stack.is(Items.REDSTONE);
         case "Лазурит" -> stack.is(Items.LAPIS_LAZULI);
         case "Изумруды" -> stack.is(Items.EMERALD);
         case "Кварц" -> stack.is(Items.QUARTZ);
         case "Незеритовое золото" -> stack.is(Items.GOLD_NUGGET);
         default -> false;
      };
   }

   private Player nearbyPlayer() {
      double distanceSquared = Math.pow(playerDistance.m_8768(), 2);
      for (Player other : f_11537.level.players()) {
         if (other != f_11537.player && other.isAlive() && !other.isSpectator()
            && f_11537.player.distanceToSqr(other) <= distanceSquared
            && !DimasikClient.m_9057().m_9049().m_2804().m_2877(other.getGameProfile().name())) return other;
      }
      return null;
   }

   private boolean pickaxeLow() {
      ItemStack held = f_11537.player.getMainHandItem();
      return held.is(ItemTags.PICKAXES) && held.isDamageableItem()
         && (double)(held.getMaxDamage() - held.getDamageValue()) / held.getMaxDamage()
            < durabilityPercent.m_8768() / 100.0;
   }

   private boolean handleEat() {
      if (f_11537.player.getFoodData().getFoodLevel() >= foodLevel.m_8768()) {
         if (eating) { eating = false; stopEating(); startMining(); }
         return false;
      }
      if (!eating) { stopBaritone(); eating = true; say("Пауза на еду..."); }
      if (swappedFoodSlot >= 0 && !f_11537.player.getMainHandItem().has(DataComponents.FOOD)) {
         stopEating();
      }
      int food = findFood();
      if (food < 0) { stopEating(); return true; }
      if (oldFoodSlot < 0) oldFoodSlot = f_11537.player.getInventory().selected;
      if (food >= 9) {
         if (swappedFoodSlot < 0) {
            swappedFoodSlot = food;
            f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
               food, oldFoodSlot, ContainerInput.SWAP, f_11537.player);
         }
         food = oldFoodSlot;
      }
      f_11537.player.getInventory().setSelectedSlot(food);
      f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(food));
      f_11537.options.keyUse.setDown(true);
      usingFood = true;
      if (!f_11537.player.isUsingItem()) f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
      return true;
   }

   private void stopEating() {
      if (usingFood) f_11537.options.keyUse.setDown(false);
      usingFood = false;
      if (oldFoodSlot >= 0 && ready()) {
         f_11537.player.getInventory().setSelectedSlot(oldFoodSlot);
         f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(oldFoodSlot));
         if (swappedFoodSlot >= 0) {
            f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
               swappedFoodSlot, oldFoodSlot, ContainerInput.SWAP, f_11537.player);
         }
      }
      oldFoodSlot = -1;
      swappedFoodSlot = -1;
   }

   private int findFood() {
      Set<Item> banned = Set.of(Items.CHORUS_FRUIT, Items.PUFFERFISH, Items.DRIED_KELP, Items.ROTTEN_FLESH, Items.SPIDER_EYE);
      Set<Item> raw = Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON, Items.POTATO);
      int best = -1, rank = Integer.MAX_VALUE;
      for (int i = 0; i < 36; i++) {
         ItemStack stack = f_11537.player.getInventory().getItem(i);
         if (stack.has(DataComponents.FOOD) && !banned.contains(stack.getItem()) && !stack.has(DataComponents.CUSTOM_NAME)) {
            int r = stack.is(Items.ENCHANTED_GOLDEN_APPLE) ? 3 : stack.is(Items.GOLDEN_APPLE) ? 2 : raw.contains(stack.getItem()) ? 1 : 0;
            if (r < rank) { rank = r; best = i; }
         }
      }
      return best;
   }

   public void applyFastBreak(BlockPos pos) {
      if (!m_776() || !ready() || !fastBreak.m_8768() || eating || bypassing
         || wasInHub || rejoinAt >= 0 || resumeAt >= 0 || sellState != SellState.NONE
         || fixAt >= 0 || f_11537.gameMode == null) return;
      IBaritone bot = bot();
      if (bot == null || !bot.getMineProcess().isActive()) return;
      int intensity = fastBreakSpeed.m_8768().intValue();
      if (intensity <= 1) return;
      IPlayerControllerMP controller = (IPlayerControllerMP) f_11537.gameMode;
      if (!controller.isHittingBlock() || !pos.equals(controller.getCurrentBlock())) return;
      BlockState state = f_11537.level.getBlockState(pos);
      if (state.isAir() || isTargetOre(state) || f_11537.player.distanceToSqr(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5) > 36) return;
      MultiPlayerGameModeMixin breaking = (MultiPlayerGameModeMixin) f_11537.gameMode;
      float extraProgress = state.getDestroyProgress(f_11537.player, f_11537.level, pos) * (intensity - 1);
      breaking.setCurrentBreakingProgress(Math.min(1.0F, breaking.getCurrentBreakingProgress() + extraProgress));
   }

   private boolean isTargetOre(BlockState state) {
      for (Block block : oreBlocks()) if (state.is(block)) return true;
      return false;
   }

   private boolean isHubScreen() {
      if (!(f_11537.gui.screen() instanceof ContainerScreen screen)) return false;
      String title = screen.getTitle().getString();
      return title.contains("Выбор сервера") || title.contains("Выбор мира") || title.contains("грифа");
   }

   private boolean inHub() {
      if (isHubScreen()) return true;
      if (f_11537.gui.hud == null) return false;
      var header = ((PlayerTabOverlayMixin)f_11537.gui.hud.getTabList()).getHeader();
      if (header != null && !header.getString().isBlank()) return false;
      for (int i = 0; i < 9; i++) if (f_11537.player.getInventory().getItem(i).is(Items.COMPASS)) return true;
      return false;
   }

   private void handleJoiner(long now) {
      if (f_11537.gameMode == null || !ready()) return;
      if (isHubScreen()) wasInHub = true;
      if (f_11537.gui.screen() instanceof ContainerScreen screen && isHubScreen()) {
         if (now - lastClick < clickDelay.m_8768()) return;
         String title = screen.getTitle().getString();
         if (title.contains("Выбор сервера")) {
            click(screen, 21);
            lastClick = now;
            return;
         }
         for (Slot slot : screen.getMenu().slots) {
            if (!slot.hasItem()) continue;
            String name = slot.getItem().getHoverName().getString();
            int number = serverNumber.m_8768().intValue();
            if (name.contains("ГРИФ #" + number) || name.trim().equals(String.valueOf(number))) {
               click(screen, slot.index);
               lastClick = now;
               return;
            }
         }
      } else if (wasInHub && now - lastCompassUse > 1500) {
         for (int i = 0; i < 9; i++) {
            if (f_11537.player.getInventory().getItem(i).is(Items.COMPASS)) {
               f_11537.player.getInventory().setSelectedSlot(i);
               f_11537.player.connection.send(new ServerboundSetCarriedItemPacket(i));
               f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
               lastCompassUse = now;
               return;
            }
         }
         wasInHub = false;
         rejoinAt = -1;
         resumeAt = now + 1500;
         say("Мир прогрузился, возобновляем копание.");
      }
   }

   private void click(ContainerScreen screen, int slot) {
      f_11537.gameMode.handleContainerInput(screen.getMenu().containerId,
         slot, 0, ContainerInput.PICKUP, f_11537.player);
   }

   private boolean ready() { return f_11537.player != null && f_11537.level != null && f_11537.player.connection != null; }
   private void say(String message) { AiTesterUtils.m_6731("[AutoMineRW] " + message); }
}
