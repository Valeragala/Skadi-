package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.neural.NeuroTraining;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class NeuroCommand extends ClientCommand {
    public NeuroCommand() { super("neuro", "nuro", "neura", "aimcapture"); }

    @Override public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
        NeuroTraining training = NeuroTraining.get();
        root.executes(context -> {
            showStatus(training);
            AiTesterUtils.m_6731(".neuro start default | stop | train [запись] | save [имя] | recod <имя> | load <имя> | list | status");
            return 1;
        });
        root.then(m_7628("start")
            .then(m_7628("default").executes(context -> training.startDefault()))
            .then(m_7628("defalut").executes(context -> training.startDefault())));
        root.then(m_7628("stop").executes(context -> training.stop()));
        root.then(m_7628("train").executes(context -> training.trainRecord(null, null))
            .then(m_7624("record", StringArgumentType.word()).executes(context ->
                training.trainRecord(StringArgumentType.getString(context, "record"), null))));
        root.then(m_7628("recod").then(m_7624("profile", StringArgumentType.word()).executes(context ->
            training.retrain(StringArgumentType.getString(context, "profile")))));
        root.then(m_7628("save").executes(context ->
                training.isRecording() || training.hasDefaultPendingTraining()
                    ? training.trainAndSaveCurrent() : training.save(null))
            .then(m_7624("profile", StringArgumentType.word()).executes(context -> {
                String name = StringArgumentType.getString(context, "profile");
                return training.isRecording() || training.hasDefaultPendingTraining()
                    ? training.trainAndSave(name) : training.save(name);
            })));
        root.then(m_7628("load").executes(context -> training.load(null))
            .then(m_7624("profile", StringArgumentType.word()).executes(context ->
                training.load(StringArgumentType.getString(context, "profile")))));
        root.then(m_7628("status").executes(context -> showStatus(training)));
        root.then(m_7628("list").executes(context -> training.list()));
    }

    private int showStatus(NeuroTraining training) {
        dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2801().m_3576().showNeuroChecks();
        return training.status();
    }
}
