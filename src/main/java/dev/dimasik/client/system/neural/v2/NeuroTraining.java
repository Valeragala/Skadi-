package dev.dimasik.client.system.neural.v2;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.system.feature.AiTesterUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.concurrent.*;

/** Client-thread capture and profile management; training uses a private worker and publishes only saved models. */
public final class NeuroTraining {
    private static final NeuroTraining INSTANCE = new NeuroTraining(NeuroV2Mode.OLD);
    private static final NeuroTraining NEW2 = new NeuroTraining(NeuroV2Mode.NEW2);
    private static final NeuroTraining NEW3 = new NeuroTraining(NeuroV2Mode.NEW3);
    private static final NeuroTraining[] SERVICES = {INSTANCE, NEW2, NEW3};
    public static NeuroTraining get() { return INSTANCE; }
    public static NeuroTraining forMode(NeuroV2Mode mode) {
        return switch (mode) {
            case OLD -> INSTANCE;
            case NEW2 -> NEW2;
            case NEW3 -> NEW3;
        };
    }
    public static boolean anyRecording() {
        for (var service : SERVICES) if (service.isRecording()) return true;
        return false;
    }
    public static boolean anyBusy() {
        for (var service : SERVICES) if (service.isBusy()) return true;
        return false;
    }
    public static NeuroTraining selected() {
        for (var service : SERVICES) if (service.isBusy()) return service;
        return forMode(DimasikClient.m_9057().m_9049().m_2801().m_3576().neuroV2Mode());
    }
    private final NeuroV2Mode mode;
    private final boolean newCriteria;
    private final Path directory;
    private NeuroTraining(NeuroV2Mode mode) {
        this.mode = mode;
        newCriteria = mode.usesCriteria();
        directory = mode.directory(FabricLoader.getInstance().getConfigDir().resolve("skadi/neurov2-mdn"));
    }
    public NeuroV2Mode mode() { return mode; }
    private boolean otherBusy() {
        for (var service : SERVICES) if (service != this && service.isBusy()) return true;
        return false;
    }
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Skadi-NeuroV2-Training"); thread.setDaemon(true); return thread;
    });
    private String profile = "default";
    private volatile NeuroData.Model model;
    private boolean initialized, training, defaultPendingTraining;
    private NeuroFrameRecording recorder;
    private int frameNumber;
    private long previousFrame;
    private Vec3 currentTargetVelocity, currentPlayerVelocity, previousTargetPosition;
    private LivingEntity observedPlayer;
    private static final int HIT_WINDOW_TICKS = 20;
    private int hitWindow() { return mode.learnsTiming() ? 100 : HIT_WINDOW_TICKS; }
    private long recordedAttacks;
    private int lastAttackTick;
    private Entity manualAttack;
    private int selectionTick = Integer.MIN_VALUE;
    private Object selectionWorld;
    private LivingEntity target;
    private final NeuroCaptureSequence sequence = new NeuroCaptureSequence();
    private Object velocityWorld;
    private LivingEntity velocityTarget;
    private Vec3 previousTargetVelocity;
    private Vec3 previousPlayerVelocity;
    private int velocityTick = Integer.MIN_VALUE;
    private long lastHud;
    private String captureStatus = "Остановлено";
    private volatile String pythonProgress;

    public void initialize() {
        if (this == INSTANCE) { NEW2.initialize(); NEW3.initialize(); }
        if (initialized) return;
        initialized = true;
        try {
            if (Files.exists(directory.resolve("active.txt")))
                profile = NeuroData.profile(Files.readString(directory.resolve("active.txt")).trim());
            if (Files.exists(modelPath(profile))) { validateNewReport(profile); model = NeuroData.loadModel(modelPath(profile)); }
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("[NeuroV2] Не удалось загрузить профиль: " + ex.getMessage());
        }
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try { closeRecorder(); } catch (IOException ex) { System.err.println("[NeuroV2] " + ex.getMessage()); }
            worker.shutdownNow();
        });
    }

    public boolean isRecording() { return recorder != null; }
    public boolean isBusy() { return training || isRecording(); }
    public boolean hasDefaultPendingTraining() { return defaultPendingTraining; }
    public int startDefault() {
        int started = start("capture_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        if (started == 1) defaultPendingTraining = true;
        return started;
    }
    public boolean hasModel() { return model != null; }
    public NeuroData.Model model() { return model; }
    private Path samplesPath(String name) { return directory.resolve(name + ".samples"); }
    private Path framesPath(String name) { return directory.resolve(name + ".frames"); }
    private Path sourceDirectory(String name) {
        if (!newCriteria || Files.exists(samplesPath(name)) || Files.exists(framesPath(name))) return directory;
        if (mode == NeuroV2Mode.NEW3 && (Files.exists(NEW2.samplesPath(name)) || Files.exists(NEW2.framesPath(name))))
            return NEW2.directory;
        return INSTANCE.directory;
    }
    private NeuroFrameRecording.Info recordingInfo(String name) throws IOException {
        Path source = sourceDirectory(name);
        return NeuroFrameRecording.info(source.resolve(name + ".samples"), source.resolve(name + ".frames"));
    }
    private Path trainingPath(String name) {
        Path source = sourceDirectory(name), frames = source.resolve(name + ".frames");
        return Files.isDirectory(frames) ? frames : source.resolve(name + ".samples");
    }
    private Path modelPath(String name) { return directory.resolve(name + ".model"); }

    private void notifyUser(String message) {
        Minecraft.getInstance().execute(() -> AiTesterUtils.m_6731((newCriteria ? "[NeuroV2 " + mode.label + "] " : "[NeuroV2] ") + message));
    }

    public Path metricsPath() { return directory.resolve(profile + ".metrics.json"); }
    private void validateNewReport(String name) throws IOException {
        if (!newCriteria) return;
        try {
            var report = com.google.gson.JsonParser.parseString(Files.readString(directory.resolve(name + ".metrics.json"))).getAsJsonObject();
            if (!"human_criteria_v1".equals(report.get("objective").getAsString())) throw new IllegalArgumentException("objective");
            if (report.has("attack_timing") != mode.learnsTiming()) throw new IllegalArgumentException("wrong trainer");
            if (!modelHash(modelPath(name)).equals(report.get("model_sha256").getAsString())) throw new IllegalArgumentException("model/report mismatch");
        } catch (RuntimeException exception) { throw new IOException("Модель не подходит для " + mode.label + ": " + name, exception); }
    }

    private void copyMetrics(Path source, String destination) throws IOException {
        Path target = directory.resolve(destination + ".metrics.json");
        if (source.equals(target)) return;
        Path temporary = Files.createTempFile(directory, "metrics-", ".tmp");
        try {
            var report = com.google.gson.JsonParser.parseString(Files.readString(source)).getAsJsonObject();
            report.addProperty("model_sha256", modelHash(modelPath(destination)));
            Files.writeString(temporary, report.toString());
            NeuroData.replace(temporary, target);
        } finally { Files.deleteIfExists(temporary); }
    }

    private static String modelHash(Path model) throws IOException {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            try (var stream = Files.newInputStream(model)) {
                byte[] buffer = new byte[8192];
                for (int count; (count = stream.read(buffer)) >= 0;) digest.update(buffer, 0, count);
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }

    /** Reuse a recording read-only; no Old model or active profile is changed. */
    public int trainExisting(String source, String destination) {
        if (!newCriteria || isBusy() || otherBusy()) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        try {
            String selected = NeuroData.profile(source);
            if (recordingInfo(selected).count() == 0) {
                String mapped = NeuroSources.read(directory, selected);
                if (mapped == null && mode == NeuroV2Mode.NEW3) mapped = NeuroSources.read(NEW2.directory, selected);
                if (mapped == null) mapped = NeuroSources.read(INSTANCE.directory, selected);
                if (mapped != null) selected = mapped;
            }
            return train(NeuroData.profile(destination), selected, true);
        } catch (IOException | IllegalArgumentException exception) { notifyUser(exception.getMessage()); return 0; }
    }

    // Keep only idle ticks. Switching targets during active capture must not duplicate recorded time.
    private record LeadFrame(int tick, long time, float yaw, float pitch, Vec3 playerVelocity,
                             java.util.Map<LivingEntity, LeadTarget> targets) {}
    private record LeadTarget(Vec3 position, Vec3 velocity, float[] features) {}
    private final java.util.ArrayDeque<LeadFrame> lead = new java.util.ArrayDeque<>();
    private Object leadWorld, leadPlayer;

    private void bufferLead(Minecraft mc, int tick) {
        LeadFrame last = lead.peekLast();
        long now = System.nanoTime();
        if (leadWorld != mc.level || leadPlayer != mc.player || last == null ||
                tick < last.tick || tick > last.tick + 1 || now - last.time >= NeuroCaptureSequence.MAX_GAP_NANOS) {
            lead.clear();
            leadWorld = mc.level;
            leadPlayer = mc.player;
            last = null;
        }
        if (last != null && last.tick == tick) return;
        float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
        var candidates = mc.level.getEntitiesOfClass(LivingEntity.class,
                mc.player.getBoundingBox().inflate(6), e -> e != mc.player && e.isAlive() && !e.isSpectator());
        candidates.sort(java.util.Comparator.comparingDouble(e -> mc.player.distanceToSqr(e)));
        var entries = new java.util.IdentityHashMap<LivingEntity, LeadTarget>();
        for (LivingEntity e : candidates) {
            if (entries.size() >= 8) break;
            if (!validTarget(mc, e)) continue;
            LeadTarget old = last == null ? null : last.targets.get(e);
            Vec3 pos = e.position(), velocity = old == null ? Vec3.ZERO : pos.subtract(old.position);
            float[] angles = targetAngles(mc, e);
            float[] x = featuresAt(mc, e, angles[0], angles[1], yaw, pitch, 0, 0, velocity,
                    old == null ? null : old.velocity, last == null ? null : last.playerVelocity, old != null);
            entries.put(e, new LeadTarget(pos, velocity, x));
        }
        if (lead.size() == 12) lead.removeFirst();
        lead.addLast(new LeadFrame(tick, now, yaw, pitch, mc.player.getDeltaMovement(), entries));
    }

    private void replayLead(Minecraft mc, LivingEntity living) throws IOException {
        if (leadPlayer != mc.player || leadWorld != mc.level || lead.isEmpty()
                || mc.player.tickCount < lead.getLast().tick || mc.player.tickCount > lead.getLast().tick + 1
                || System.nanoTime() - lead.getLast().time >= NeuroCaptureSequence.MAX_GAP_NANOS) return;
        // Use only the contiguous visible suffix for the entity that was actually selected.
        int first = Integer.MIN_VALUE;
        for (LeadFrame f : lead) if (!f.targets.containsKey(living)) first = f.tick;
        for (LeadFrame f : lead) {
            if (f.tick <= first) continue;
            LeadTarget entry = f.targets.get(living);
            var sample = sequence.observe(mc.level, living, ++frameNumber, f.time, f.yaw, f.pitch, (dy, dp) -> {
                float[] x = entry.features;
                x[2] = dy / 30; x[3] = dp / 20;
                return x;
            });
            if (sample != null) recorder.append(sample, f.time - previousFrame, f.time);
            previousFrame = f.time;
            previousTargetPosition = entry.position;
            currentTargetVelocity = entry.velocity;
            currentPlayerVelocity = f.playerVelocity;
            velocityTick = f.tick;
            velocityWorld = mc.level;
            velocityTarget = living;
        }
    }

    private void resetObservation() {
        lead.clear();
        leadWorld = leadPlayer = null;
        target = null;
        observedPlayer = null;
        selectionWorld = null;
        selectionTick = Integer.MIN_VALUE;
        currentPlayerVelocity = currentTargetVelocity = previousTargetPosition = null;
        sequence.reset();
        velocityWorld = null;
        velocityTarget = null;
        previousTargetVelocity = null;
        previousPlayerVelocity = null;
        velocityTick = Integer.MIN_VALUE;
    }

    private void rememberProfile(String name) throws IOException {
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, "active-", ".tmp");
        try { Files.writeString(temp, name); NeuroData.replace(temp, directory.resolve("active.txt")); }
        finally { Files.deleteIfExists(temp); }
    }

    public int start(String name) {
        if (training || isRecording() || otherBusy() || dev.dimasik.client.system.neural.NeuroTraining.get().isBusy()) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { notifyUser("Сначала зайди в мир."); return 0; }
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            NeuroData.Model next = null;
            if (Files.exists(modelPath(selected))) {
                try { validateNewReport(selected); next = NeuroData.loadModel(modelPath(selected)); }
                catch (IOException ex) {
                    // An old v1 model must not block recording the v2 data set that replaces it.
                    notifyUser("Модель " + selected + " несовместима; после записи обучи её заново.");
                }
            }
            // Open successfully before changing the active profile or disabling Aura.
            NeuroFrameRecording opened = new NeuroFrameRecording(samplesPath(selected), framesPath(selected), mode.learnsTiming());
            try { rememberProfile(selected); } catch (IOException ex) { opened.close(); throw ex; }
            profile = selected; model = next; recorder = opened;
            recordedAttacks = 0;
            Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
            if (aura.m_776()) aura.m_777();
            var manager = DimasikClient.m_9057().m_9052().m_6342();
            manager.releaseKeepingView(manager.getActiveStrategy());
            resetObservation(); captureStatus = "Ударь живую цель вручную";
            notifyUser("Запись " + profile + " начата; семплов: " + recorder.count()
                + (newCriteria ? ". Aura выключена. Наводись и бей вручную. Для обучения выполни .neurov2 " + mode.command + " save <имя>"
                               : ". Aura выключена: наводись вручную. .neurov2 save <имя> — остановить, обучить и сохранить модель."));
            return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    private long closeRecorder() throws IOException {
        if (recorder == null) return 0;
        NeuroFrameRecording closing = recorder; recorder = null;
        long count = closing.count();
        try { closing.close(); } finally { resetObservation(); captureStatus = "Остановлено"; }
        return count;
    }

    public int stop() {
        if (training) { notifyUser("Дождись проверки или окончания обучения."); return 0; }
        if (!isRecording()) { notifyUser("Запись уже остановлена."); return 0; }
        try { long count = closeRecorder(); notifyUser("Сохранено " + count + " семплов: " + profile
            + ". .neurov2 save <имя> — обучить и сохранить модель."); return 1; }
        catch (IOException ex) { notifyUser("Ошибка сохранения: " + ex.getMessage()); return 0; }
    }

    public int preparePython() {
        if (training) { notifyUser("Дождись окончания обучения."); return 0; }
        try {
            Path runtime = NeuroPythonTrainer.prepare(directory);
            notifyUser("Python-тренер: " + runtime);
            notifyUser(NeuroPythonTrainer.isInstalled(runtime)
                ? ".neurov2 train python — обучение активного профиля через PyTorch."
                : "Сначала запусти setup.ps1 из этой папки, затем .neurov2 train python.");
            return 1;
        } catch (IOException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int train() { return train(null); }
    public int trainPython() { return train(null); }
    public int trainAndSave(String name) {
        if (recorder != null && recorder.nanos() / NeuroFrameRecording.TICK < (newCriteria ? 256 : NeuroData.MIN_SAMPLES)) {
            notifyUser("Недостаточно данных для обучения. Продолжай ручное наведение; запись продолжается.");
            return 0;
        }
        try {
            return train(NeuroData.profile(name));
        }
        catch (IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int trainAndSaveCurrent() { return trainAndSave(profile); }

    public int retrain(String name) {
        if (isBusy() || otherBusy() || dev.dimasik.client.system.neural.NeuroTraining.get().isBusy()) {
            notifyUser("Сначала останови запись или дождись обучения."); return 0;
        }
        try {
            String selected = NeuroData.profile(name);
            if (!Files.isRegularFile(modelPath(selected))) {
                notifyUser("Модель Neuro не найдена: " + selected); return 0;
            }
            String source = NeuroSources.read(directory, selected);
            if (source == null || recordingInfo(source).count() == 0) {
                notifyUser("Не найдена запись семплов для модели " + selected + "; обучение не запущено."); return 0;
            }
            notifyUser("Повторное обучение " + selected + " по записи " + source + ". Прежняя модель будет сохранена в резервную копию.");
            return train(selected, source, true);
        } catch (IOException | IllegalArgumentException ex) {
            notifyUser("Не удалось найти запись: " + ex.getMessage()); return 0;
        }
    }

    private int train(String outputName) {
        return train(outputName, profile, false);
    }

    private int train(String outputName, String sourceName, boolean backup) {
        if (training || otherBusy() || dev.dimasik.client.system.neural.NeuroTraining.get().isBusy()) { notifyUser("Останови запись v2 или дождись окончания обучения."); return 0; }
        try {
            if (isRecording()) recorder.flush();
            var info = recordingInfo(sourceName);
            if (info.nanos() / NeuroFrameRecording.TICK < (newCriteria ? 256 : NeuroData.MIN_SAMPLES)) {
                notifyUser("Недостаточно данных для обучения GRU. Запиши немного ручного наведения.");
                return 0;
            }
            training = true;
            pythonProgress = null;
            resetObservation();
            String selected = sourceName;
            String destination = outputName == null ? selected : outputName;
            double quantum = newCriteria ? dev.dimasik.client.system.rotation.RotationSensitivity.currentMinimumStep() : 0.15;
            notifyUser(String.format(Locale.ROOT, "Проверка записи GRU %s: %.1f мин; запись временно приостановлена.",
                selected, info.nanos() / 60_000_000_000.0));
            worker.submit(() -> {
                try {
                    java.util.function.Consumer<String> progress = update -> {
                        pythonProgress = update;
                        notifyUser(update);
                    };
                    NeuroPythonTrainer.run(directory, trainingPath(selected), progress, true, mode, quantum);
                    CompletableFuture<Void> closed = new CompletableFuture<>();
                    Minecraft.getInstance().execute(() -> {
                        try { closeRecorder(); closed.complete(null); }
                        catch (IOException ex) { closed.completeExceptionally(ex); }
                    });
                    closed.get();
                    notifyUser("Запись проверена. Обучение GRU: до 350 эпох.");
                    NeuroData.Model candidate = NeuroPythonTrainer.run(directory, trainingPath(selected), progress, false, mode, quantum);
                    if (Thread.currentThread().isInterrupted()) return;
                    if (backup && Files.exists(modelPath(destination))) {
                        Path previous = directory.resolve(destination + ".model.backup-" + java.util.UUID.randomUUID());
                        Files.copy(modelPath(destination), previous);
                        notifyUser("Резервная копия: " + previous.getFileName());
                    }
                    NeuroData.saveModel(modelPath(destination), candidate);
                    if (newCriteria) copyMetrics(directory.resolve("last-new-report.json"), destination);
                    NeuroSources.write(directory, destination, selected);
                    rememberProfile(destination);
                    Minecraft.getInstance().execute(() -> {
                        profile = destination; model = candidate; training = false;
                        if (outputName != null) defaultPendingTraining = false;
                        notifyUser("Модель GRU " + destination + " обучена и сохранена. Проверочный NLL: "
                            + String.format(Locale.ROOT, "%.3f", candidate.validationError())
                            + " (Python/PyTorch)"
                            + ". Выбери Aura → Neurov2 и включи Aura.");
                        if (newCriteria) notifyUser((mode.learnsTiming() ? timingStatus(candidate) + ". " : "") + "Отчёт " + metricsPath());
                    });
                } catch (Exception ex) {
                    Minecraft.getInstance().execute(() -> {
                        training = false;
                        resetObservation();
                        notifyUser("Ошибка проверки или обучения: " + ex.getMessage()
                            + (isRecording() ? ". Запись продолжается." : ""));
                    });
                }
            });
            return 1;
        } catch (IOException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int save(String name) {
        if (training || otherBusy() || dev.dimasik.client.system.neural.NeuroTraining.get().isBusy()) { notifyUser("Останови запись v2 или дождись окончания обучения."); return 0; }
        try {
            if (recorder != null) recorder.flush();
            String selected = NeuroData.profile(name == null ? profile : name);
            if (model == null) {
                notifyUser("Модели нет. Начни запись: .neurov2 start default, затем .neurov2 save <имя>."); return 0;
            }
            NeuroData.saveModel(modelPath(selected), model);
            if (newCriteria) copyMetrics(metricsPath(), selected);
            String source = NeuroSources.read(directory, profile);
            if (source != null) NeuroSources.write(directory, selected, source);
            else if (!selected.equals(profile)) Files.deleteIfExists(directory.resolve(selected + ".source"));
            notifyUser("Модель сохранена: " + selected + ".model"); return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int load(String name) {
        if (training || isRecording() || otherBusy() || dev.dimasik.client.system.neural.NeuroTraining.get().isBusy()) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            validateNewReport(selected);
            NeuroData.Model loaded = NeuroData.loadModel(modelPath(selected));
            rememberProfile(selected);
            profile = selected; model = loaded; resetObservation();
            notifyUser("Загружена модель: " + profile + (mode.learnsTiming() ? " | " + timingStatus(loaded) : "")); return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser("Не удалось загрузить модель: " + ex.getMessage()); return 0; }
    }

    public int list() {
        try {
            Files.createDirectories(directory);
            try (var files = Files.list(directory)) {
                String names = files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".model") || n.endsWith(".samples") || n.endsWith(".frames"))
                    .sorted().collect(java.util.stream.Collectors.joining(", "));
                notifyUser(names.isEmpty() ? "Профилей пока нет." : names);
            }
            notifyUser("Папка: " + directory); return 1;
        } catch (IOException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    private static String timingStatus(NeuroData.Model loaded) {
        return loaded.timing() == null ? "Удары по правилам Aura. Для обучения тайминга запиши ручные атаки в New3"
                                       : "Тайминг ударов обучен на ручных атаках";
    }

    public int status() {
        try {
            String source = NeuroSources.read(directory, profile);
            var info = recorder != null ? new NeuroFrameRecording.Info(recorder.count(), recorder.nanos())
                : recordingInfo(source == null ? profile : source);
            long count = info.count();
            notifyUser(profile + " | семплов: " + count + " | запись: " + formatDuration(info.nanos()) + " | " + (training ? "обучение" : captureStatus)
                + " | " + (model == null ? "модели нет — NeuroV2 ожидает обучение" : "модель загружена"));
            if (training && pythonProgress != null) notifyUser(progressBar(pythonProgress));
            if (mode.learnsTiming() && !training && recorder == null && model != null) notifyUser(timingStatus(model));
        } catch (IOException ex) { notifyUser(ex.getMessage()); }
        return 1;
    }

    private static String formatDuration(long nanos) {
        long seconds = nanos / 1_000_000_000L;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private static String progressBar(String progress) {
        var matcher = java.util.regex.Pattern.compile("EPOCH (\\d+)/(\\d+).*?track=([^ ]+).*?best_score=([^ ]+)").matcher(progress);
        if (!matcher.find()) return progress;
        int epoch = Integer.parseInt(matcher.group(1)), total = Integer.parseInt(matcher.group(2));
        int filled = Math.min(20, epoch * 20 / Math.max(1, total));
        return "[" + "#".repeat(filled) + "-".repeat(20 - filled) + "] " + epoch + "/" + total
            + " | track°=" + matcher.group(3) + " | best-score=" + matcher.group(4);
    }

    private boolean validTarget(Minecraft mc, LivingEntity entity) {
        return entity != mc.player && entity.isAlive() && !entity.isRemoved() && !entity.isSpectator()
            && mc.player.distanceToSqr(entity) <= 36 && mc.player.hasLineOfSight(entity);
    }

    public void setManualAttack(Entity entity) {
        if (this == INSTANCE) { NEW2.setManualAttack(entity); NEW3.setManualAttack(entity); }
        manualAttack = isRecording() ? entity : null;
    }

    public void onAttackCompleted(Entity attacker, Entity victim) {
        if (this == INSTANCE) { NEW2.onAttackCompleted(attacker, victim); NEW3.onAttackCompleted(attacker, victim); }
        if (training || recorder == null || victim != manualAttack || !(victim instanceof LivingEntity living)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || attacker != mc.player || mc.player.isSpectator() || !validTarget(mc, living)) return;
        if (target == null) {
            try { replayLead(mc, living); }
            catch (IOException | IllegalArgumentException ex) {
                try { closeRecorder(); } catch (IOException failure) { ex.addSuppressed(failure); }
                notifyUser("Ошибка записи: " + ex.getMessage());
                return;
            } finally {
                lead.clear();
                leadWorld = leadPlayer = null;
            }
        } else if (target != living || observedPlayer != mc.player || mc.level != selectionWorld
                || mc.player.tickCount - lastAttackTick >= hitWindow()) resetObservation();
        target = living;
        observedPlayer = mc.player;
        selectionWorld = mc.level;
        selectionTick = lastAttackTick = mc.player.tickCount;
        // Close the interval at the manual click, using the pre-click observation as input.
        if (mode.learnsTiming()) captureFrame(mc, true);
    }

    public static float[] targetAngles(Minecraft mc, LivingEntity entity) {
        Vec3 delta = entity.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
        return new float[]{(float)Math.toDegrees(Math.atan2(-delta.x, delta.z)),
            (float)-Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)))};
    }

    /**
     * Same feature vector for capture and inference. Radial/lateral values are the target's velocity
     * relative to the player projected on the line of sight; lateral acceleration is the part that
     * makes strafing targets hard to track.
     */
    public static float[] featuresAt(Minecraft mc, LivingEntity entity, float targetYaw, float targetPitch,
                                     float yaw, float pitch, float previousYawStep, float previousPitchStep,
                                     Vec3 targetVelocity, Vec3 previousTargetVelocity, Vec3 previousPlayerVelocity,
                                     boolean velocityContinuous) {
        Vec3 playerVelocity = mc.player.getDeltaMovement();
        Vec3 relative = entity.position().subtract(mc.player.position());
        double horizontalDistance = Math.hypot(relative.x, relative.z);
        double ux = 0.0, uz = 0.0;
        if (horizontalDistance > 1.0E-6) {
            ux = relative.x / horizontalDistance;
            uz = relative.z / horizontalDistance;
        }
        double relativeX = targetVelocity.x - playerVelocity.x;
        double relativeZ = targetVelocity.z - playerVelocity.z;
        double radial = relativeX * ux + relativeZ * uz;
        double lateral = -relativeX * uz + relativeZ * ux;
        double lateralAcceleration = 0.0;
        if (velocityContinuous && previousTargetVelocity != null && previousPlayerVelocity != null) {
            double previousX = previousTargetVelocity.x - previousPlayerVelocity.x;
            double previousZ = previousTargetVelocity.z - previousPlayerVelocity.z;
            lateralAcceleration = lateral - (-previousX * uz + previousZ * ux);
        }
        float attackCharge = mc.player.getAttackStrengthScale(0.5F);
        return NeuroData.features(targetYaw - yaw, targetPitch - pitch, previousYawStep, previousPitchStep,
            (float)playerVelocity.horizontalDistance(), (float)playerVelocity.y, mc.player.distanceTo(entity),
            (float)radial, (float)lateral, (float)targetVelocity.y, (float)lateralAcceleration,
            attackCharge, !mc.player.onGround(), mc.player.isSprinting(), entity.hurtTime, entity.getHealth(),
            (float)(entity.getBoundingBox().getCenter().y - mc.player.getEyePosition().y),
            entity.getBbWidth(), entity.getBbHeight(), !entity.onGround(), entity.isSprinting(), mc.player.getHealth());
    }

    public void captureFrame(Minecraft mc) {
        if (this == INSTANCE) { NEW2.captureFrame(mc); NEW3.captureFrame(mc); }
        captureFrame(mc, false);
    }

    private void captureFrame(Minecraft mc, boolean attack) {
        if (recorder == null || training) return;
        if (mc.player == null || mc.level == null) { stop(); return; }
        try {
            if (mc.gui.screen() != null || mc.isPaused()) {
                resetObservation(); captureStatus = "Пауза: закрой меню";
            } else if (DimasikClient.m_9057().m_9049().m_2801().m_3576().m_776()
                    || DimasikClient.m_9057().m_9052().m_6342().getActiveStrategy() != null) {
                resetObservation(); captureStatus = "Пауза: выключи автоматическое наведение / Aura";
            } else {
                int tick = mc.player.tickCount;
                if (target != null && (observedPlayer != mc.player || mc.level != selectionWorld
                        || tick < selectionTick || tick - lastAttackTick >= hitWindow()
                        || target.isRemoved() || !target.isAlive()
                        || (tick != selectionTick && !validTarget(mc, target)))) resetObservation();
                selectionTick = tick;
                LivingEntity next = target;
                if (next == null) {
                    bufferLead(mc, tick);
                    captureStatus = "Ожидание ручного удара по живой цели";
                } else {
                    float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
                    float[] angles = targetAngles(mc, next);
                    if (velocityTick != tick || next != velocityTarget || velocityWorld != mc.level) {
                        boolean adjacent = next == velocityTarget && mc.level == velocityWorld && tick == velocityTick + 1;
                        previousTargetVelocity = adjacent ? currentTargetVelocity : null;
                        previousPlayerVelocity = adjacent ? currentPlayerVelocity : null;
                        Vec3 position = next.position();
                        currentTargetVelocity = adjacent && previousTargetPosition != null ? position.subtract(previousTargetPosition) : Vec3.ZERO;
                        previousTargetPosition = position;
                        currentPlayerVelocity = mc.player.getDeltaMovement();
                        velocityTick = tick;
                        velocityTarget = next;
                        velocityWorld = mc.level;
                    }
                    long now = System.nanoTime();
                    NeuroData.Sample sample = sequence.observe(mc.level, next, ++frameNumber, now, yaw, pitch,
                        (dy, dp) -> featuresAt(mc, next, angles[0], angles[1], yaw, pitch, dy, dp,
                            currentTargetVelocity, previousTargetVelocity, previousPlayerVelocity, previousTargetVelocity != null));
                    if (sample != null) {
                        recorder.append(sample, now - previousFrame, now, attack);
                        if (attack) recordedAttacks++;
                    }
                    previousFrame = now;
                    captureStatus = "Запись: " + next.getName().getString();
                }
            }
            if (System.nanoTime() - lastHud >= 1_000_000_000L) {
                lastHud = System.nanoTime();
                String hits = mode.learnsTiming() ? " | ручных атак: " + recordedAttacks : "";
                mc.gui.hud.setOverlayMessage(Component.literal("NeuroV2 [" + profile + "] " + recorder.count() + " семплов" + hits + " | запись: " + formatDuration(recorder.nanos()) + " | " + captureStatus), false);
            }
        } catch (IOException | IllegalArgumentException ex) {
            try { closeRecorder(); } catch (IOException closeError) { ex.addSuppressed(closeError); }
            notifyUser("Запись остановлена из-за ошибки: " + ex.getMessage());
        }
    }
}
