package dev.dimasik.client.module.autobuy.holyworld;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

final class AutoBuyContext {
    static final AutoBuyContext MAIN = new AutoBuyContext();
    Player player() { return Minecraft.getInstance().player; }
    Level level() { return Minecraft.getInstance().level; }
}
