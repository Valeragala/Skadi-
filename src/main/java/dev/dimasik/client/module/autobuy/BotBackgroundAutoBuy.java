package dev.dimasik.client.module.autobuy;

import dev.dimasik.client.module.autobuy.holyworld.AutoBuyContext;
import dev.dimasik.client.module.autobuy.holyworld.HolyWorldBalance;
import dev.dimasik.client.module.autobuy.holyworld.ItemMatcher;
import dev.dimasik.client.module.autobuy.holyworld.Lot;
import dev.dimasik.client.module.autobuy.holyworld.PriceParser;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.core.AhUtils;
import dev.dimasik.client.system.graphics.TextureComponent2;
import java.util.List;
import java.util.Locale;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Independent auction state for a bot while its full client is not being controlled. */
public final class BotBackgroundAutoBuy {
   public record Rule(AutoBuy.EfEV0McZpW4GEOT8 item, long price) {}
   public record Config(AutoBuy owner, String catalog, long refresh, int durability,
                        List<Rule> rules, boolean banEnabled, List<String> banned) {}
   private final BotClient bot;
   private volatile Config config;
   private long nextAction, lastRefresh, pendingAt;
   private boolean previousPage, confirmed;
   private Lot expected;
   private Rule expectedRule;
   private AutoBuyContext context;
   private net.minecraft.world.level.Level contextLevel;

   public BotBackgroundAutoBuy(BotClient bot) { this.bot = bot; }

   public static Config snapshot(AutoBuy owner) {
      return new Config(owner, owner.catalogName(), owner.getRefreshDelayMillis(), owner.getMinDurabilityPercent(),
         owner.m_3908().stream().filter(AutoBuy.EfEV0McZpW4GEOT8::enabled)
            .map(item -> new Rule(item, item.price())).toList(),
         owner.isHolyBanListEnabled(), List.copyOf(owner.holyBannedSellers()));
   }

   public void start(Config config) {
      this.nextAction = this.lastRefresh = this.pendingAt = 0;
      this.expected = null; this.expectedRule = null; this.confirmed = false; this.previousPage = false;
      this.context = null; this.contextLevel = null;
      this.config = config;
   }

   public void stop() { this.config = null; }

   public void onChat(String message) {
      Config c = this.config;
      if (c == null) return;
      long now = System.currentTimeMillis();
      if (AutoSellRules.purchaseConfirmed(message) || AutoSellRules.purchaseFailed(message)) {
         this.pendingAt = 0; this.expected = null; this.expectedRule = null; this.confirmed = false;
         this.nextAction = now + 1000;
      }
      long wait = AutoSellRules.spookyCommandCooldownMillis(AutoSellRules.clean(message));
      if (wait >= 0) this.nextAction = Math.max(this.nextAction, now + Math.max(250, wait));
   }

   public void tick() {
      Config c = this.config;
      BotPlayHandler handler = bot.getPlayHandler();
      BotPlayer player = bot.getPlayer();
      if (c == null || handler == null || player == null || bot.getWorld() == null || c.rules().isEmpty()
         || bot.movementSyncPending || bot.getConnection() == null || bot.getConnection().bridge != null) return;
      long now = System.currentTimeMillis();
      if (now < nextAction) return;
      if (contextLevel != bot.getWorld()) {
         contextLevel = bot.getWorld(); context = new AutoBuyContext(player, contextLevel);
         pendingAt = 0; expected = null; expectedRule = null; confirmed = false;
      }
      if (!handler.hasOpenScreen()) {
         if (pendingAt != 0 && now - pendingAt < 6000) return;
         pendingAt = 0; expected = null; expectedRule = null; confirmed = false;
         handler.sendCommand("ah"); nextAction = now + 1500; return;
      }
      AbstractContainerMenu menu = player.containerMenu;
      if (menu == null || menu.containerId != handler.getCurrentScreenSyncId()) return;
      String title = handler.getCurrentScreenTitle().getString();
      boolean holy = c.catalog().equals("HolyWorld");
      boolean funtime = c.catalog().equals("Funtime");
      if (pendingAt != 0 && now - pendingAt >= 6000
         && (holy ? HolyWorldBuyer.confirmation(title) : AutoSellRules.purchaseConfirmationScreen(title))) {
         player.closeContainer(); pendingAt = 0; expected = null; expectedRule = null; confirmed = false;
         nextAction = now + 1000; return;
      }
      if (holy && HolyWorldBuyer.confirmation(title)) {
         if (handler.lastContainerContentId != menu.containerId) return;
         confirmHoly(c, handler, player, menu, now); return;
      }
      if (!holy && AutoSellRules.purchaseConfirmationScreen(title)) {
         if (pendingAt != 0 && !confirmed && now - pendingAt < 6000 && menu.slots.size() > 1) {
            click(handler, player, menu, 1, ContainerInput.QUICK_MOVE, !funtime); confirmed = true; nextAction = now + 1000;
         }
         return;
      }
      if (!(holy ? HolyWorldBuyer.auction(title) : TextureComponent2.m_6468(title))) return;
      if (pendingAt != 0) {
         if (now - pendingAt < 6000) return;
         pendingAt = 0; expected = null; expectedRule = null; confirmed = false;
      }
      int slots = menu.slots.size() - 36;
      if (slots < 45 || !menu.getCarried().isEmpty() || handler.lastContainerContentId != menu.containerId) return;
      Long balance = holy ? HolyWorldBalance.read(bot.getWorld(), player) : null;
      if (holy && balance == null) return;
      for (int i = 0; i < 45; i++) {
         ItemStack stack = menu.getSlot(i).getItem();
         if (stack.isEmpty()) continue;
         Lot lot = holy ? PriceParser.parse(i, stack, context) : null;
         long cost = holy ? lot == null ? 0 : lot.purchaseCost() : funtime ? AhUtils.readAuctionPrice(stack) : TextureComponent2.m_6475(stack);
         int count = holy && lot != null ? Math.max(1, lot.count) : Math.max(1, stack.getCount());
         if (cost <= 0 || holy && (lot.barrier || cost > balance || lot.seller.isBlank() || banned(c, lot.seller)
            || lot.seller.equalsIgnoreCase(bot.getName()) || lot.durability < c.durability())) continue;
         String seller = holy ? lot.seller : TextureComponent2.m_6483(stack);
         if (seller != null && seller.equalsIgnoreCase(bot.getName())) continue;
         long unit = cost / count + (cost % count == 0 ? 0 : 1);
         for (Rule rule : c.rules()) {
            boolean matches = holy ? rule.item().holyEntry() != null && ItemMatcher.matches(rule.item().holyEntry(), lot)
               : c.owner().matchesParserItem(rule.item(), stack);
            if (unit <= rule.price() && matches && (holy || stack.getMaxDamage() <= 0
               || c.owner().durabilityPercent(stack) >= c.durability())) {
               expected = lot; expectedRule = rule; pendingAt = now; confirmed = false;
               click(handler, player, menu, i, holy ? ContainerInput.PICKUP : ContainerInput.QUICK_MOVE, !holy && !funtime);
               nextAction = now + 250; return;
            }
         }
      }
      if (now - lastRefresh < c.refresh()) return;
      int slot = -1;
      if (holy) {
         for (int i = 45; i < slots; i++) if (menu.getSlot(i).getItem().is(Items.EMERALD)) { slot = i; break; }
      } else if (funtime) {
         slot = FuntimeAuction.pageSlot(menu, !previousPage);
         if (slot < 0) slot = FuntimeAuction.pageSlot(menu, previousPage);
         previousPage = !previousPage;
      } else if (slots > 49) slot = 49;
      if (slot >= 0) { click(handler, player, menu, slot, ContainerInput.PICKUP, !holy && !funtime); lastRefresh = now; }
   }

   private void confirmHoly(Config c, BotPlayHandler handler, BotPlayer player, AbstractContainerMenu menu, long now) {
      if (pendingAt == 0 || confirmed || expected == null || expectedRule == null || now - pendingAt >= 6000) return;
      int slots = menu.slots.size() - 36;
      Lot actual = null;
      for (int i = 0; i < slots; i++) {
         Lot candidate = PriceParser.parse(i, menu.getSlot(i).getItem(), context);
         if (candidate != null && !candidate.barrier && expected.itemId.equals(candidate.itemId)) { actual = candidate; break; }
      }
      Long balance = HolyWorldBalance.read(bot.getWorld(), player);
      boolean valid = actual != null && balance != null && actual.purchaseCost() > 0 && actual.purchaseCost() <= balance
         && actual.purchaseCost() == expected.purchaseCost() && actual.count == expected.count
         && !banned(c, expected.seller) && !banned(c, actual.seller)
         && (actual.seller.isBlank() || actual.seller.equalsIgnoreCase(expected.seller))
         && ItemMatcher.matches(expectedRule.item().holyEntry(), actual);
      for (int i = 0; i < slots; i++) {
         String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(menu.getSlot(i).getItem().getItem()).toString().toLowerCase(Locale.ROOT);
         boolean button = valid ? id.contains("lime_stained_glass") || id.contains("green_stained_glass") || id.contains("lime_concrete") || id.contains("green_wool") || id.contains("lime_wool")
            : id.contains("red_stained_glass") || id.contains("red_concrete") || id.contains("red_wool");
         if (button) { click(handler, player, menu, i, ContainerInput.PICKUP, false); confirmed = true; nextAction = now + 1000; return; }
      }
      if (!valid) { player.closeContainer(); pendingAt = 0; nextAction = now + 1000; }
   }

   private static boolean banned(Config c, String seller) {
      return c.banEnabled() && seller != null && c.banned().stream().anyMatch(s -> s.equalsIgnoreCase(seller.trim()));
   }
   private static void click(BotPlayHandler handler, BotPlayer player, AbstractContainerMenu menu, int slot, ContainerInput action, boolean raw) {
      if (raw) {
         handler.send(new ServerboundContainerClickPacket(menu.containerId, menu.getStateId(), (short)slot, (byte)0, action,
            Int2ObjectMaps.emptyMap(), HashedStack.create(menu.getCarried(), handler.decoratedHashOpsGenenerator())));
      } else {
         handler.gameMode.handleContainerInput(menu.containerId, slot, 0, action, player);
      }
   }
}
