package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.neural.v2.NeuroTraining;
import dev.dimasik.client.system.neural.v2.NeuroV2Mode;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.neural.v2.trajectory.TrajectoryReport;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.nio.file.Files;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class NeuroV2Command extends ClientCommand {
    public NeuroV2Command() { super("neurov2"); }
    @Override public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
        commands(root, NeuroTraining::selected);
        for (NeuroV2Mode mode : NeuroV2Mode.values())
            root.then(commands(m_7628(mode.command), () -> NeuroTraining.forMode(mode)));
        root.then(commands(m_7628("new"), () -> NeuroTraining.forMode(NeuroV2Mode.NEW2)));
    }

    private LiteralArgumentBuilder<ClientSuggestionProvider> commands(LiteralArgumentBuilder<ClientSuggestionProvider> root, Supplier<NeuroTraining> service) {
        root.executes(c -> { service.get().status(); AiTesterUtils.m_6731(".neurov2 [old|new2|new3] start default | save <имя> | recod <имя> | load <имя> | stop | status | list | report; new2/new3 train <запись> <модель>"); return 1; });
        root.then(m_7628("report").executes(c -> report(service.get())));
        root.then(m_7628("start").then(m_7628("default").executes(c -> service.get().startDefault())));
        root.then(m_7628("stop").executes(c -> service.get().stop()));
        root.then(m_7628("save").executes(c -> save(service.get(), null))
            .then(m_7624("profile", StringArgumentType.word()).executes(c -> {
                return save(service.get(), StringArgumentType.getString(c, "profile"));
            })));
        root.then(m_7628("recod").then(m_7624("profile", StringArgumentType.word()).executes(c -> service.get().retrain(StringArgumentType.getString(c, "profile")))));
        root.then(m_7628("load").executes(c -> service.get().load(null)).then(m_7624("profile", StringArgumentType.word()).executes(c -> service.get().load(StringArgumentType.getString(c, "profile")))));
        root.then(m_7628("status").executes(c -> service.get().status()));
        root.then(m_7628("list").executes(c -> service.get().list()));
        root.then(m_7628("train").then(m_7624("recording", StringArgumentType.word())
            .then(m_7624("model", StringArgumentType.word()).executes(c -> service.get().trainExisting(
                StringArgumentType.getString(c, "recording"), StringArgumentType.getString(c, "model"))))));
        return root;
    }

    private static int save(NeuroTraining training, String name) {
        if (training.isRecording() || training.hasDefaultPendingTraining())
            return name == null ? training.trainAndSaveCurrent() : training.trainAndSave(name);
        return training.save(name);
    }

    private static int report(NeuroTraining service) {
        NeuroV2Mode mode = service.mode();
        if (!mode.usesCriteria()) {
            AiTesterUtils.m_6731("Выбери .neurov2 new2 report или .neurov2 new3 report");
            return 0;
        }
        String prefix = "NeuroV2 " + mode.label + ": ";
        var snapshot = DimasikClient.m_9057().m_9049().m_2813().getToshibaNeuroRotation().trajectorySnapshot(mode);
        Path metrics = service.metricsPath();
        if (Files.isRegularFile(metrics)) AiTesterUtils.m_6731(prefix + "отчёт обучения " + metrics.toAbsolutePath());
        if (snapshot == null || snapshot.game().isEmpty()) {
            AiTesterUtils.m_6731("Для отчёта живого наведения включите Aura → Neurov2 → тип " + mode.label + " с обученной моделью и наведитесь на цель.");
            return Files.isRegularFile(metrics) ? 1 : 0;
        }
        Path directory = metrics.getParent().resolve("reports")
            .resolve(Long.toString(System.currentTimeMillis()));
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        AiTesterUtils.m_6731(prefix + "создаётся отчёт...");
        CompletableFuture.runAsync(() -> {
            try {
                Path report = TrajectoryReport.write(directory, snapshot, "live learned " + mode.label + " session (up to first 10 minutes); training metrics: " + metrics, null);
                minecraft.execute(() -> AiTesterUtils.m_6731(prefix + report.toAbsolutePath()));
            } catch (Exception exception) {
                minecraft.execute(() -> AiTesterUtils.m_6731(prefix + "ошибка отчёта: " + exception.getMessage()));
            }
        });
        return 1;
    }
}
