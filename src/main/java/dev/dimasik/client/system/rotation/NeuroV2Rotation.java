package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.neural.NeuroAttackResult;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.neural.v2.NeuroData;
import dev.dimasik.client.system.neural.v2.NeuroCaptureSequence;
import dev.dimasik.client.system.neural.v2.NeuroPrediction;
import dev.dimasik.client.system.neural.v2.NeuroTraining;
import dev.dimasik.client.system.neural.v2.NeuroV2Mode;
import dev.dimasik.client.system.neural.v2.NeuroCountQuantizer;
import dev.dimasik.client.system.neural.v2.trajectory.PointerTrajectory;
import java.util.Optional;
import java.util.Random;
import java.util.function.LongSupplier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * Neuro aim driven by a GRU trained with a Gaussian negative log-likelihood.
 *
 * <p>The network predicts the distribution of the next mouse-sized yaw/pitch step. For v4 a step
 * is sampled from that distribution. V5 uses the mixture mean. The GRU hidden state is carried across ticks and reset at
 * exactly the same discontinuities the recorder used (target change, world change, tick gap).
 *
 * <p>Both axes follow the sampled prediction, with mouse sensitivity quantisation.
 *
 * <p>Attacks are committed with the rotation the server has already received. The Aura asks
 * {@link #canAttack} after the movement packet was sent, matching LiquidBounce's clicker order.
 */
public final class NeuroV2Rotation extends RotationStrategy {
    private final Random random = new Random();
    private final LongSupplier clock;
    private LivingEntity target;
    private Object world;
    private int lastTick = Integer.MIN_VALUE;
    private long lastTime;
    private float lastYawStep;
    private float lastPitchStep;
    private float pendingYaw;
    private float pendingPitch;
    private NeuroData.Model previousModel;
    private double[] hidden;
    private dev.dimasik.client.system.neural.v2.NeuroGRU.Workspace workspace;
    private Vec3 previousTargetPosition;
    private float[] previousObservation;
    private final java.util.List<PointerTrajectory.Frame> learnedTrace = new java.util.ArrayList<>();
    private final java.util.List<Double> learnedEvents = new java.util.ArrayList<>();
    private int traceTick;
    private int traceYawSign, tracePitchSign;
    private final java.util.EnumMap<NeuroV2Mode, PointerTrajectory.Snapshot> lastTrajectory =
        new java.util.EnumMap<>(NeuroV2Mode.class);
    private NeuroV2Mode mode = NeuroV2Mode.OLD;
    private int lastAttackTick = Integer.MIN_VALUE;
    private boolean attackRequested;
    private double previousQuantum;
    private NeuroCountQuantizer countQuantizer;

    private LivingEntity velocityTarget;
    private Object velocityWorld;
    private Vec3 previousTargetVelocity;
    private Vec3 previousPlayerVelocity;
    private int velocityTick = Integer.MIN_VALUE;

    public NeuroV2Rotation(Vec3 position) { this(position, System::nanoTime); }
    public NeuroV2Rotation(Vec3 position, LongSupplier clock) {
        super(position, Speed.SLOW);
        this.clock = java.util.Objects.requireNonNull(clock);
    }

    public void m_2670() {
        target = null;
        world = null;
        previousModel = null;
        resetContinuity();
    }

    private void resetContinuity() {
        if (!learnedTrace.isEmpty()) {
            lastTrajectory.put(mode, learnedSnapshot());
            learnedTrace.clear(); learnedEvents.clear();
        }
        traceTick = traceYawSign = tracePitchSign = 0;
        previousQuantum = 0;
        countQuantizer = null;
        lastTick = Integer.MIN_VALUE;
        lastAttackTick = Integer.MIN_VALUE;
        attackRequested = false;
        lastTime = 0;
        lastYawStep = lastPitchStep = 0.0F;
        pendingYaw = pendingPitch = 0.0F;
        hidden = null;
        workspace = null;
        previousTargetPosition = null;
        previousObservation = null;
        velocityTarget = null;
        velocityWorld = null;
        previousTargetVelocity = null;
        previousPlayerVelocity = null;
        velocityTick = Integer.MIN_VALUE;
    }

    public void m_2671() { m_2670(); }
    private NeuroTraining training() { return NeuroTraining.forMode(selectedMode()); }
    public boolean m_2673() { return training().hasModel(); }
    public boolean m_2680() { m_2670(); return training().load(null) == 1; }
    @Override public void m_1801() { m_2670(); }
    @Override public boolean m_2678() { return false; }

    @Override
    public Vector2f calculateRotation(Vector2f current, Vector2f requested) {
        if (f_11537.player == null || f_11537.level == null) {
            m_2670();
            return new Vector2f(current);
        }
        if (NeuroTraining.anyRecording()) {
            m_2670();
            return new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
        }
        if (f_25114) {
            m_2670();
            // RotationManager owns completion and calls finishRotation after this return.
            return new Vector2f(requested);
        }
        if (f_11537.gui.screen() != null || f_11537.isPaused()) {
            m_2670();
            return new Vector2f(current);
        }
        LivingEntity next = DimasikClient.m_9057().m_9049().m_2801().m_3576().m_1114();
        if (next == null || !next.isAlive() || next.isRemoved() || next.isSpectator()) {
            m_2670();
            return new Vector2f(current);
        }
        NeuroV2Mode selected = selectedMode();
        if (mode != selected) {
            m_2670();
            mode = selected;
        }
        NeuroData.Model model = NeuroTraining.forMode(mode).model();
        if (model == null) {
            m_2670();
            return new Vector2f(current);
        }
        if (target != next || world != f_11537.level || previousModel != model) {
            m_2670();
            target = next;
            world = f_11537.level;
            previousModel = model;
        }

        int tick = f_11537.player.tickCount;
        if (lastTick == tick) return new Vector2f(current);
        long now = clock.getAsLong();
        double quantum = mode.usesCriteria() ? RotationSensitivity.currentMinimumStep() : 0;
        if (lastTick != tick - 1 || now <= lastTime || now - lastTime >= NeuroCaptureSequence.MAX_GAP_NANOS)
            resetContinuity();
        else if (mode.usesCriteria() && previousQuantum != 0 && Math.abs(quantum - previousQuantum) > 1e-9) resetContinuity();
        previousQuantum = quantum;
        lastTick = tick;
        lastTime = now;

        float[] angles = NeuroTraining.targetAngles(f_11537, next);
        boolean velocityContinuous = next == velocityTarget && f_11537.level == velocityWorld
            && velocityTick == tick - 1;
        Vec3 position = next.position();
        Vec3 targetVelocity = velocityContinuous && previousTargetPosition != null ? position.subtract(previousTargetPosition) : Vec3.ZERO;
        float[] features = NeuroTraining.featuresAt(f_11537, next, angles[0], angles[1],
            current.x, current.y, lastYawStep, lastPitchStep,
            targetVelocity, previousTargetVelocity, previousPlayerVelocity, velocityContinuous);

        boolean motionModel = model.network().inputs() == NeuroData.MOTION_INPUTS;
        if (motionModel) {
            features = java.util.Arrays.copyOf(features, NeuroData.MOTION_INPUTS);
            if (previousObservation != null) {
                float dy = Mth.wrapDegrees((features[0] - previousObservation[0]) * 180 + features[2] * 30);
                float dp = (features[1] - previousObservation[1]) * 90 + features[3] * 20;
                features[22] = Mth.clamp(dy / 30, -3f, 3f);
                features[23] = Mth.clamp(dp / 20, -3f, 3f);
            }
            previousObservation = features;
        }
        if (hidden == null || hidden.length != model.network().hidden())
            hidden = new double[model.network().hidden()];
        if (workspace == null) workspace = new dev.dimasik.client.system.neural.v2.NeuroGRU.Workspace(model.network().hidden());
        double[] prediction = model.network().forward(features, hidden, workspace);
        if (!NeuroPrediction.valid(prediction)) {
            resetContinuity();
            return new Vector2f(current);
        }
        float[] step = motionModel ? NeuroPrediction.mean(prediction) : NeuroPrediction.sample(prediction, random);
        NeuroCountQuantizer.Counts counts = null;
        float yaw, rawPitch;
        if (mode.usesCriteria()) {
            if (mode.learnsTiming()) {
                int age = lastAttackTick == Integer.MIN_VALUE ? 100 : tick - lastAttackTick;
                attackRequested = model.timing() == null || model.timing().score(hidden, features, age) >= 0;
            }
            if (countQuantizer == null) countQuantizer = new NeuroCountQuantizer(quantum);
            counts = countQuantizer.step(step[0], step[1], current.y);
            yaw = current.x + (float)(counts.yaw() * quantum);
            rawPitch = current.y + (float)(counts.pitch() * quantum);
        } else {
            yaw = current.x + quantizeYaw(step[0]);
            rawPitch = current.y + quantizePitch(step[1]);
        }
        float pitch = Mth.clamp(rawPitch, -90.0F, 90.0F);
        if (pitch != rawPitch) pendingPitch = 0.0F;
        lastYawStep = Mth.wrapDegrees(yaw - current.x);
        lastPitchStep = pitch - current.y;
        if (mode.usesCriteria()) recordLearnedStep(counts, quantum);

        velocityWorld = f_11537.level;
        velocityTarget = next;
        previousTargetVelocity = targetVelocity;
        previousTargetPosition = position;
        previousPlayerVelocity = f_11537.player.getDeltaMovement();
        velocityTick = tick;
        return new Vector2f(yaw, pitch);
    }

    public NeuroV2Rotation() { this(null); }

    private static NeuroV2Mode selectedMode() {
        return DimasikClient.m_9057().m_9049().m_2801().m_3576().neuroV2Mode();
    }

    public PointerTrajectory.Snapshot trajectorySnapshot(NeuroV2Mode requested) {
        return mode == requested && !learnedTrace.isEmpty() ? learnedSnapshot() : lastTrajectory.get(requested);
    }

    private PointerTrajectory.Snapshot learnedSnapshot() {
        return new PointerTrajectory.Snapshot(java.util.List.of(), java.util.List.copyOf(learnedTrace),
            java.util.List.copyOf(learnedEvents), Double.NaN, Double.NaN);
    }

    private void recordLearnedStep(NeuroCountQuantizer.Counts counts, double quantum) {
        if (learnedTrace.size() >= 12000) return;
        int dx = counts.yaw(), dy = counts.pitch();
        double time = ++traceTick / 20.0;
        learnedTrace.add(new PointerTrajectory.Frame(time, dx, dy, quantum));
        int sx = Integer.signum(dx), sy = Integer.signum(dy);
        if ((sx != 0 && traceYawSign != 0 && sx != traceYawSign) || (sy != 0 && tracePitchSign != 0 && sy != tracePitchSign))
            learnedEvents.add(time);
        if (sx != 0) traceYawSign = sx;
        if (sy != 0) tracePitchSign = sy;
    }

    public void recordAttack(LivingEntity entity) {
        if (mode.learnsTiming() && entity == target && previousModel != null && previousModel.timing() != null) {
            lastAttackTick = lastTick;
            attackRequested = false;
        }
    }

    public boolean canAttack(LivingEntity entity, Vec3 eye, Vector2f rotation, double reach, boolean throughWalls, int sentTick) {
        NeuroAttackResult result = attackResult(entity, eye, rotation, reach, sentTick);
        return result == NeuroAttackResult.READY || (throughWalls && result == NeuroAttackResult.WALL);
    }

    /**
     * True only when the rotation the server has already received still raytraces the real hitbox
     * and nothing solid is in the way. This mirrors LiquidBounce's clicker, which attacks with the
     * rotation that was sent in the same tick instead of the previous tick's rotation.
     */
    public boolean canAttack(LivingEntity entity, Vec3 sentEyePosition, Vector2f sentRotation, double reach, int sentTick) {
        return attackResult(entity, sentEyePosition, sentRotation, reach, sentTick) == NeuroAttackResult.READY;
    }

    public NeuroAttackResult attackResult(LivingEntity entity, Vec3 sentEyePosition, Vector2f sentRotation, double reach, int sentTick) {
        if (entity == null || sentEyePosition == null || sentRotation == null
                || f_11537.player == null || f_11537.level == null) {
            return NeuroAttackResult.STATE;
        }
        if (this.target != entity || world != f_11537.level || mode != selectedMode()
                || (lastTick != sentTick && lastTick != f_11537.player.tickCount)
                || NeuroTraining.anyRecording()) return NeuroAttackResult.STATE;
        if (hidden == null || previousModel == null || previousModel != training().model())
            return NeuroAttackResult.STATE;
        if (mode.learnsTiming() && !attackRequested) return NeuroAttackResult.STATE;
        double attackReach = Math.min(reach, f_11537.player.entityInteractionRange());
        Optional<Vec3> hit = HitboxAimPoint.rayIntersection(
                sentEyePosition, sentRotation, entity.getBoundingBox(), attackReach);
        if (hit.isEmpty()) {
            var box = entity.getBoundingBox();
            double distance = sentEyePosition.distanceToSqr(new Vec3(
                Mth.clamp(sentEyePosition.x, box.minX, box.maxX), Mth.clamp(sentEyePosition.y, box.minY, box.maxY),
                Mth.clamp(sentEyePosition.z, box.minZ, box.maxZ)));
            return distance > attackReach * attackReach ? NeuroAttackResult.RANGE : NeuroAttackResult.MISS;
        }
        ClipContext trace = new ClipContext(sentEyePosition, hit.get(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f_11537.player);
        return f_11537.level.clip(trace).getType() == HitResult.Type.MISS ? NeuroAttackResult.READY : NeuroAttackResult.WALL;
    }

    private float quantizeYaw(float step) {
        pendingYaw += step;
        float applied = RotationSensitivity.quantizeDelta(pendingYaw);
        pendingYaw -= applied;
        return applied;
    }

    private float quantizePitch(float step) {
        pendingPitch += step;
        float applied = RotationSensitivity.quantizeDelta(pendingPitch);
        pendingPitch -= applied;
        return applied;
    }
}
