package dev.dimasik.client.system.neural;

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
    private static final NeuroTraining INSTANCE = new NeuroTraining();
    public static NeuroTraining get() { return INSTANCE; }
    private final Path directory = FabricLoader.getInstance().getConfigDir().resolve("skadi/neuro");
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Skadi-Neuro-Training"); thread.setDaemon(true); return thread;
    });
    private String profile = "default";
    private volatile NeuroData.Model model;
    private boolean initialized, training, defaultPendingTraining;
    private NeuroFrameRecording recorder;
    private int frameNumber;
    private long previousFrame;
    private Vec3 currentTargetVelocity, currentPlayerVelocity;
    private LivingEntity observedPlayer;
    private static final int HIT_WINDOW_TICKS = 20;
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
        if (initialized) return;
        initialized = true;
        try {
            if (Files.exists(directory.resolve("active.txt")))
                profile = NeuroData.profile(Files.readString(directory.resolve("active.txt")).trim());
            if (Files.exists(modelPath(profile))) model = NeuroData.loadModel(modelPath(profile));
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("[Neuro] Не удалось загрузить профиль: " + ex.getMessage());
        }
        ZenithTraining.get().initialize();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try { closeRecorder(); } catch (IOException ex) { System.err.println("[Neuro] " + ex.getMessage()); }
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
    private NeuroFrameRecording.Info recordingInfo(String name) throws IOException {
        return NeuroFrameRecording.info(samplesPath(name), framesPath(name));
    }
    private Path trainingPath(String name) {
        return Files.isDirectory(framesPath(name)) ? framesPath(name) : samplesPath(name);
    }
    private Path modelPath(String name) { return directory.resolve(name + ".model"); }

    private void notifyUser(String message) {
        Minecraft.getInstance().execute(() -> AiTesterUtils.m_6731("[Neuro] " + message));
    }

    private void resetObservation() {
        target = null;
        observedPlayer = null;
        selectionWorld = null;
        selectionTick = Integer.MIN_VALUE;
        currentPlayerVelocity = currentTargetVelocity = null;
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
        if (training || isRecording() || (ZenithTraining.get().isBusy() || dev.dimasik.client.system.neural.v2.NeuroTraining.get().isBusy())) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { notifyUser("Сначала зайди в мир."); return 0; }
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            NeuroData.Model next = null;
            if (Files.exists(modelPath(selected))) {
                try { next = NeuroData.loadModel(modelPath(selected)); }
                catch (IOException ex) {
                    // An old v1 model must not block recording the v2 data set that replaces it.
                    notifyUser("Модель " + selected + " несовместима; после записи обучи её заново.");
                }
            }
            // Open successfully before changing the active profile or disabling Aura.
            Path legacySamples = NeuroData.preserveLegacySamples(samplesPath(selected));
            NeuroFrameRecording opened = new NeuroFrameRecording(samplesPath(selected), framesPath(selected));
            try { rememberProfile(selected); } catch (IOException ex) { opened.close(); throw ex; }
            profile = selected; model = next; recorder = opened;
            Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
            if (aura.m_776()) aura.m_777();
            var manager = DimasikClient.m_9057().m_9052().m_6342();
            manager.releaseKeepingView(manager.getActiveStrategy());
            resetObservation(); captureStatus = "Ударь живую цель вручную";
            if (legacySamples != null) notifyUser("Старые несовместимые семплы сохранены: " + legacySamples.getFileName()
                + ". Начата новая запись; старые данные нельзя смешивать с новой моделью.");
            notifyUser("Запись " + profile + " начата; семплов: " + recorder.count()
                + ". Aura выключена: наводись вручную. .neuro save <имя> — остановить, обучить и сохранить модель.");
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
        if (!isRecording()) { notifyUser("Запись уже остановлена."); return 0; }
        try { long count = closeRecorder(); notifyUser("Сохранено " + count + " семплов: " + profile
            + ". .neuro save <имя> — обучить и сохранить модель."); return 1; }
        catch (IOException ex) { notifyUser("Ошибка сохранения: " + ex.getMessage()); return 0; }
    }

    public int preparePython() {
        if (training) { notifyUser("Дождись окончания обучения."); return 0; }
        try {
            Path runtime = NeuroPythonTrainer.prepare(directory);
            notifyUser("Python-тренер: " + runtime);
            notifyUser(NeuroPythonTrainer.isInstalled(runtime)
                ? ".neuro train python — обучение активного профиля через PyTorch."
                : "Сначала запусти setup.ps1 из этой папки, затем .neuro train python.");
            return 1;
        } catch (IOException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int train() { return train(null); }
    public int trainPython() { return train(null); }
    public int trainAndSave(String name) {
        if (recorder != null && recorder.nanos() / NeuroFrameRecording.TICK < NeuroData.MIN_SAMPLES) {
            notifyUser("Нужно минимум 50 секунд ручного наведения. Запись продолжается.");
            return 0;
        }
        try {
            return train(NeuroData.profile(name));
        }
        catch (IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int trainAndSaveCurrent() { return trainAndSave(profile); }

    public int retrain(String name) {
        if (isBusy() || (ZenithTraining.get().isBusy() || dev.dimasik.client.system.neural.v2.NeuroTraining.get().isBusy())) {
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
        if (training || (ZenithTraining.get().isBusy() || dev.dimasik.client.system.neural.v2.NeuroTraining.get().isBusy())) { notifyUser("Останови запись v2 или дождись окончания обучения."); return 0; }
        try {
            if (isRecording()) closeRecorder();
            var info = recordingInfo(sourceName);
            if (info.nanos() / NeuroFrameRecording.TICK < NeuroData.MIN_SAMPLES) {
                notifyUser("Нужно минимум 50 секунд ручного наведения для обучения GRU.");
                return 0;
            }
            training = true;
            pythonProgress = null;
            String selected = sourceName;
            String destination = outputName == null ? selected : outputName;
            notifyUser(String.format(Locale.ROOT, "Обучение GRU %s: %.1f мин записи, 1000 эпох.",
                selected, info.nanos() / 60_000_000_000.0));
            worker.submit(() -> {
                try {
                    NeuroData.Model candidate = NeuroPythonTrainer.train(directory, trainingPath(selected), update -> {
                        pythonProgress = update;
                        notifyUser(update);
                    });
                    if (Thread.currentThread().isInterrupted()) return;
                    if (backup && Files.exists(modelPath(destination))) {
                        Path previous = directory.resolve(destination + ".model.backup-" + java.util.UUID.randomUUID());
                        Files.copy(modelPath(destination), previous);
                        notifyUser("Резервная копия: " + previous.getFileName());
                    }
                    NeuroData.saveModel(modelPath(destination), candidate);
                    NeuroSources.write(directory, destination, selected);
                    rememberProfile(destination);
                    Minecraft.getInstance().execute(() -> {
                        profile = destination; model = candidate; training = false;
                        if (outputName != null) defaultPendingTraining = false;
                        notifyUser("Модель GRU " + destination + " обучена и сохранена. Проверочный NLL: "
                            + String.format(Locale.ROOT, "%.3f", candidate.validationError())
                            + " (Python/PyTorch)"
                            + ". Выбери Aura → Neuro и включи Aura.");
                    });
                } catch (Exception ex) {
                    Minecraft.getInstance().execute(() -> { training = false; notifyUser("Ошибка обучения: " + ex.getMessage()); });
                }
            });
            return 1;
        } catch (IOException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int save(String name) {
        if (training || (ZenithTraining.get().isBusy() || dev.dimasik.client.system.neural.v2.NeuroTraining.get().isBusy())) { notifyUser("Останови запись v2 или дождись окончания обучения."); return 0; }
        try {
            if (recorder != null) recorder.flush();
            String selected = NeuroData.profile(name == null ? profile : name);
            if (model == null) {
                notifyUser("Модели нет. Начни запись: .neuro start default, затем .neuro save <имя>."); return 0;
            }
            NeuroData.saveModel(modelPath(selected), model);
            String source = NeuroSources.read(directory, profile);
            if (source != null) NeuroSources.write(directory, selected, source);
            else if (!selected.equals(profile)) Files.deleteIfExists(directory.resolve(selected + ".source"));
            notifyUser("Модель сохранена: " + selected + ".model"); return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int load(String name) {
        if (training || isRecording() || (ZenithTraining.get().isBusy() || dev.dimasik.client.system.neural.v2.NeuroTraining.get().isBusy())) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            NeuroData.Model loaded = NeuroData.loadModel(modelPath(selected));
            rememberProfile(selected);
            profile = selected; model = loaded; resetObservation();
            notifyUser("Загружена модель: " + profile); return 1;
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

    public int status() {
        try {
            String source = NeuroSources.read(directory, profile);
            var info = recorder != null ? new NeuroFrameRecording.Info(recorder.count(), recorder.nanos())
                : recordingInfo(source == null ? profile : source);
            long count = info.count();
            notifyUser(profile + " | семплов: " + count + " | " + (training ? "обучение" : captureStatus)
                + " | " + (model == null ? "модели нет — Neuro ожидает обучение" : "модель загружена"));
            notifyUser(String.format(Locale.ROOT, "Ручное наведение: %.2f мин.", info.nanos() / 60_000_000_000.0));
            if (training && pythonProgress != null) notifyUser(pythonProgress);
        } catch (IOException ex) { notifyUser(ex.getMessage()); }
        return 1;
    }

    private boolean validTarget(Minecraft mc, LivingEntity entity) {
        return entity != mc.player && entity.isAlive() && !entity.isRemoved() && !entity.isSpectator()
            && mc.player.distanceToSqr(entity) <= 36 && mc.player.hasLineOfSight(entity);
    }

    public void setManualAttack(Entity entity) {
        manualAttack = isRecording() ? entity : null;
    }

    public void onAttackCompleted(Entity attacker, Entity victim) {
        if (recorder == null || victim != manualAttack || !(victim instanceof LivingEntity living)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || attacker != mc.player || mc.player.isSpectator() || !validTarget(mc, living)) return;
        if (target != living || observedPlayer != mc.player || mc.level != selectionWorld
                || mc.player.tickCount - lastAttackTick >= HIT_WINDOW_TICKS) resetObservation();
        target = living;
        observedPlayer = mc.player;
        selectionWorld = mc.level;
        selectionTick = lastAttackTick = mc.player.tickCount;
    }

    public static float[] targetAngles(Minecraft mc, LivingEntity entity) {
        Vec3 delta = entity.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
        return new float[]{(float)Math.toDegrees(Math.atan2(-delta.x, delta.z)),
            (float)-Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)))};
    }

    public static float[] features(Minecraft mc, LivingEntity entity, float yaw, float pitch,
                                   float previousYawStep, float previousPitchStep,
                                   Vec3 previousTargetVelocity, Vec3 previousPlayerVelocity,
                                   boolean velocityContinuous) {
        float[] angles = targetAngles(mc, entity);
        return featuresAt(mc, entity, angles[0], angles[1], yaw, pitch, previousYawStep, previousPitchStep,
            previousTargetVelocity, previousPlayerVelocity, velocityContinuous);
    }

    /**
     * Same feature vector for capture and inference. Radial/lateral values are the target's velocity
     * relative to the player projected on the line of sight; lateral acceleration is the part that
     * makes strafing targets hard to track.
     */
    public static float[] featuresAt(Minecraft mc, LivingEntity entity, float targetYaw, float targetPitch,
                                     float yaw, float pitch, float previousYawStep, float previousPitchStep,
                                     Vec3 previousTargetVelocity, Vec3 previousPlayerVelocity,
                                     boolean velocityContinuous) {
        Vec3 playerVelocity = mc.player.getDeltaMovement();
        Vec3 targetVelocity = entity.getDeltaMovement();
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
            attackCharge, !mc.player.onGround(), mc.player.isSprinting(), entity.hurtTime, entity.getHealth());
    }

    public void captureFrame(Minecraft mc) {
        if (recorder == null) return;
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
                        || tick < selectionTick || tick - lastAttackTick >= HIT_WINDOW_TICKS
                        || target.isRemoved() || !target.isAlive()
                        || (tick != selectionTick && !validTarget(mc, target)))) resetObservation();
                selectionTick = tick;
                LivingEntity next = target;
                if (next == null) {
                    captureStatus = "Ожидание ручного удара по живой цели";
                } else {
                    float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
                    float[] angles = targetAngles(mc, next);
                    if (velocityTick != tick || next != velocityTarget || velocityWorld != mc.level) {
                        boolean adjacent = next == velocityTarget && mc.level == velocityWorld && tick == velocityTick + 1;
                        previousTargetVelocity = adjacent ? currentTargetVelocity : null;
                        previousPlayerVelocity = adjacent ? currentPlayerVelocity : null;
                        currentTargetVelocity = next.getDeltaMovement();
                        currentPlayerVelocity = mc.player.getDeltaMovement();
                        velocityTick = tick;
                        velocityTarget = next;
                        velocityWorld = mc.level;
                    }
                    long now = System.nanoTime();
                    NeuroData.Sample sample = sequence.observe(mc.level, next, ++frameNumber, now, yaw, pitch,
                        (dy, dp) -> featuresAt(mc, next, angles[0], angles[1], yaw, pitch, dy, dp,
                            previousTargetVelocity, previousPlayerVelocity, previousTargetVelocity != null));
                    if (sample != null) recorder.append(sample, now - previousFrame, now);
                    previousFrame = now;
                    captureStatus = "Запись: " + next.getName().getString();
                }
            }
            if (System.nanoTime() - lastHud >= 1_000_000_000L) {
                lastHud = System.nanoTime();
                mc.gui.hud.setOverlayMessage(Component.literal("Neuro [" + profile + "] " + recorder.count() + " семплов | " + captureStatus), false);
            }
        } catch (IOException | IllegalArgumentException ex) {
            try { closeRecorder(); } catch (IOException closeError) { ex.addSuppressed(closeError); }
            notifyUser("Запись остановлена из-за ошибки: " + ex.getMessage());
        }
    }
}
