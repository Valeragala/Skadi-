package dev.dimasik.client.system.bot.gui;

import java.util.List;
import net.minecraft.util.FormattedCharSequence;

record BotControlScreen_CachedChat(long seenAt, List<FormattedCharSequence> lines) {
}
