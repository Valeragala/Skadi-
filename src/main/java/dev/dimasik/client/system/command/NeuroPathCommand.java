package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.system.neuralpath.NeuroPath;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class NeuroPathCommand extends ClientCommand {
    public NeuroPathCommand() { super("npath", "neurobaritone"); NeuroPath.get().initialize(); }

    @Override public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
        NeuroPath path = NeuroPath.get();
        root.executes(c -> path.status());
        root.then(m_7628("record").executes(c -> path.record()));
        root.then(m_7628("stop").executes(c -> path.stop()));
        root.then(m_7628("train").executes(c -> path.train()));
        root.then(m_7628("status").executes(c -> path.status()));
        root.then(m_7628("go").then(m_7624("x", IntegerArgumentType.integer())
            .then(m_7624("y", IntegerArgumentType.integer())
            .then(m_7624("z", IntegerArgumentType.integer()).executes(c -> path.go(
                IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "y"), IntegerArgumentType.getInteger(c, "z")))))));
    }
}
