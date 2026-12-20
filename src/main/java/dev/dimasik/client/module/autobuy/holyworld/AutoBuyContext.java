package dev.dimasik.client.module.autobuy.holyworld;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class AutoBuyContext {
    static final AutoBuyContext MAIN = new AutoBuyContext();
    private final Player player;
    private final Level level;
    private AutoBuyContext() { this.player = null; this.level = null; }
    public AutoBuyContext(Player player, Level level) { this.player = player; this.level = level; }
    Player player() { return this == MAIN ? Minecraft.getInstance().player : player; }
    Level level() { return this == MAIN ? Minecraft.getInstance().level : level; }
}
