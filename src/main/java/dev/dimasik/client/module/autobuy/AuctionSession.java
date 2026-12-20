package dev.dimasik.client.module.autobuy;

import dev.dimasik.client.module.autobuy.holyworld.AutoBuyContext;
import dev.dimasik.client.module.autobuy.holyworld.PriceParser;
import dev.dimasik.client.module.autobuy.holyworld.Lot;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.feature.AutoWardenUtils2;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.HashedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Routes auction actions and reads to the account that owns the automation. */
public final class AuctionSession {
    public record Container(AbstractContainerMenu menu, Component title) {}

    private final Minecraft mc = Minecraft.getInstance();
    private final BotClient bot;
    private AutoBuyContext priceContext;
    private Player pricePlayer;

    AuctionSession(BotClient bot) { this.bot = bot; }

    boolean foreground() { return bot == null || BotAttach.isAttached(bot); }
    public Player player() { return foreground() ? mc.player : bot.getPlayer(); }
    public Level level() { return foreground() ? mc.level : bot.getWorld(); }
    public Object connection() {
        if (bot != null) return bot.getConnection();
        return mc.getConnection() == null ? null : mc.getConnection().getConnection();
    }
    public boolean connected() {
        return bot != null ? bot.getConnection() != null && bot.getConnection().isOpen()
            : mc.getConnection() != null && mc.getConnection().getConnection().isConnected();
    }
    public boolean canInteract() {
        return foreground() ? mc.gameMode != null : bot.getPlayHandler() != null && bot.getPlayHandler().gameMode != null;
    }
    public boolean screenOpen() {
        return foreground() ? mc.gui.screen() != null : bot.getPlayHandler() != null && bot.getPlayHandler().hasOpenScreen();
    }
    public Container container() {
        if (foreground()) {
            return mc.gui.screen() instanceof ContainerScreen screen ? new Container(screen.getMenu(), screen.getTitle()) : null;
        }
        var handler = bot.getPlayHandler();
        var player = bot.getPlayer();
        if (handler == null || player == null || !handler.hasOpenScreen()
            || handler.getCurrentScreenSyncId() != player.containerMenu.containerId) return null;
        return new Container(player.containerMenu, handler.getCurrentScreenTitle());
    }
    public void closeContainer() {
        if (foreground() && mc.player != null) mc.player.closeContainer();
        else if (bot != null && bot.getPlayer() != null) bot.getPlayer().closeContainer();
    }
    void closeLocally() {
        if (foreground() && mc.player != null) mc.player.clientSideCloseContainer();
        else if (bot != null && bot.getPlayer() != null) bot.getPlayer().closeScreen();
    }
    public void command(String command) {
        if (foreground()) mc.player.connection.sendCommand(command);
        else bot.getPlayHandler().sendCommand(command);
    }
    public void send(Packet<?> packet) {
        if (foreground()) mc.player.connection.send(packet);
        else bot.getPlayHandler().send(packet);
    }
    HashedStack hash(ItemStack stack) {
        return HashedStack.create(stack, foreground() ? mc.player.connection.decoratedHashOpsGenenerator()
            : bot.getPlayHandler().decoratedHashOpsGenenerator());
    }
    public void click(int container, int slot, int button, ContainerInput action) {
        if (foreground()) mc.gameMode.handleContainerInput(container, slot, button, action, mc.player);
        else bot.getPlayHandler().gameMode.handleContainerInput(container, slot, button, action, bot.getPlayer());
    }
    void useMainHand() {
        if (foreground()) mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        else bot.getPlayHandler().gameMode.useItem(bot.getPlayer(), InteractionHand.MAIN_HAND);
    }
    void movement(boolean forward, boolean back, boolean left, boolean right) {
        var input = foreground() ? mc.player == null ? null : mc.player.input
            : bot.getPlayer() == null ? null : bot.getPlayer().input;
        if (foreground() && mc.options != null) {
            mc.options.keyUp.setDown(forward);
            mc.options.keyDown.setDown(back);
            mc.options.keyLeft.setDown(left);
            mc.options.keyRight.setDown(right);
        }
        if (input != null) {
            Input keys = input.keyPresses;
            input.keyPresses = new Input(forward, back, left, right, keys.jump(), keys.shift(), keys.sprint());
        }
    }
    int funtimeAnarchy() {
        if (foreground()) return AutoWardenUtils2.m_9441();
        var handler = bot.getPlayHandler();
        var sidebar = level().getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR);
        var header = handler.playerListHeader;
        var match = java.util.regex.Pattern.compile("Анархия-\\s*(\\d+)").matcher(header == null ? "" : header.getString());
        if (match.find()) return Integer.parseInt(match.group(1));
        match = java.util.regex.Pattern.compile("(?:-|#)(\\d+)").matcher(sidebar == null ? "" : sidebar.getDisplayName().getString());
        return match.find() ? Integer.parseInt(match.group(1)) : -1;
    }
    public void message(String text) {
        if (bot != null && !foreground()) bot.systemMessage(text);
        else if (mc.player != null) mc.gui.hud.getChat().addClientSystemMessage(Component.literal(text));
    }
    public Lot parseLot(int slot, ItemStack stack) {
        if (foreground()) return PriceParser.parse(slot, stack);
        Player player = player();
        if (priceContext == null || pricePlayer != player) {
            pricePlayer = player;
            priceContext = new AutoBuyContext(player, level());
        }
        return PriceParser.parse(slot, stack, priceContext);
    }
}
