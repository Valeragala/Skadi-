package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.neural.NeuroTraining;
import dev.dimasik.client.system.neural.ZenithTraining;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class NeuroCommand extends ClientCommand {
    private boolean lastStartWasV2;
    private boolean statusV2;
    public NeuroCommand() { super("neuro", "nuro", "neura", "aimcapture"); }

    @Override public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
        NeuroTraining training = NeuroTraining.get();
        root.executes(context -> {
            showStatus(training);
            AiTesterUtils.m_6731(".neuro start default | start v2 | save [имя] | recod <имя> | load <имя> | stop | status");
            return 1;
        });
        root.then(m_7628("start")
            .then(m_7628("default").executes(context -> startDefault(training)))
            .then(m_7628("defalut").executes(context -> startDefault(training)))
            .then(m_7628("v2").executes(context -> startV2())));
        root.then(m_7628("stop").executes(context -> ZenithTraining.get().isRecording() ? ZenithTraining.get().stop() : training.stop()));
        root.then(m_7628("recod").then(m_7624("profile", StringArgumentType.word()).executes(context -> {
            int result = training.retrain(StringArgumentType.getString(context, "profile"));
            if (result == 1) statusV2 = false;
            return result;
        })));
        root.then(m_7628("save").executes(context -> {
                if (ZenithTraining.get().isRecording() || (lastStartWasV2 && ZenithTraining.get().hasPending()))
                    return ZenithTraining.get().save("v2_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12));
                if (training.isRecording() || training.hasDefaultPendingTraining()) return training.trainAndSaveCurrent();
                return training.save(null);
            })
            .then(m_7624("profile", StringArgumentType.word()).executes(context -> {
                String name = StringArgumentType.getString(context, "profile");
                if (training.isRecording()) return training.trainAndSave(name);
                if (ZenithTraining.get().isRecording()) return ZenithTraining.get().save(name);
                if (lastStartWasV2 && ZenithTraining.get().hasPending()) return ZenithTraining.get().save(name);
                if (!lastStartWasV2 && training.hasDefaultPendingTraining()) return training.trainAndSave(name);
                return training.save(name);
            })));
        root.then(m_7628("load").executes(context -> {
                int result = training.load(null);
                if (result == 1) statusV2 = false;
                return result;
            })
            .then(m_7624("profile", StringArgumentType.word()).executes(context -> {
                String name = StringArgumentType.getString(context, "profile");
                if (ZenithTraining.get().loadIfPresent(name)) { statusV2 = true; return 1; }
                int result = training.load(name);
                if (result == 1) statusV2 = false;
                return result;
            })));
        root.then(m_7628("status").executes(context -> showStatus(training)));
        root.then(m_7628("list").executes(context -> { int result=training.list(); ZenithTraining.get().list(); return result; }));
    }

    private int showStatus(NeuroTraining training) {
        dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2801().m_3576().showNeuroChecks();
        if (ZenithTraining.get().isBusy()) return ZenithTraining.get().status();
        if (training.isBusy()) return training.status();
        return statusV2 ? ZenithTraining.get().status() : training.status();
    }

    private int startDefault(NeuroTraining training) {
        int result = training.startDefault();
        if (result == 1) { lastStartWasV2 = false; statusV2 = false; }
        return result;
    }

    private int startV2() {
        int result = ZenithTraining.get().start();
        if (result == 1) { lastStartWasV2 = true; statusV2 = true; }
        return result;
    }
}
