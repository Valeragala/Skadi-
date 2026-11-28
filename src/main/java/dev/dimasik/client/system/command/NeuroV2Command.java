package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.neural.v2.NeuroTraining;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class NeuroV2Command extends ClientCommand {
    public NeuroV2Command() { super("neurov2"); }
    @Override public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
        NeuroTraining training = NeuroTraining.get();
        root.executes(c -> { training.status(); AiTesterUtils.m_6731(".neurov2 start default | save <имя> | recod <имя> | load <имя> | stop | status | list"); return 1; });
        root.then(m_7628("start").then(m_7628("default").executes(c -> training.startDefault())));
        root.then(m_7628("stop").executes(c -> training.stop()));
        root.then(m_7628("save").executes(c -> training.isRecording() || training.hasDefaultPendingTraining() ? training.trainAndSaveCurrent() : training.save(null))
            .then(m_7624("profile", StringArgumentType.word()).executes(c -> {
                String name = StringArgumentType.getString(c, "profile");
                return training.isRecording() || training.hasDefaultPendingTraining() ? training.trainAndSave(name) : training.save(name);
            })));
        root.then(m_7628("recod").then(m_7624("profile", StringArgumentType.word()).executes(c -> training.retrain(StringArgumentType.getString(c, "profile")))));
        root.then(m_7628("load").executes(c -> training.load(null)).then(m_7624("profile", StringArgumentType.word()).executes(c -> training.load(StringArgumentType.getString(c, "profile")))));
        root.then(m_7628("status").executes(c -> training.status()));
        root.then(m_7628("list").executes(c -> training.list()));
    }
}
