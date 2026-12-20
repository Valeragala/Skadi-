package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.neural.NeuroAttackResult;
import dev.dimasik.client.system.neural.NeuroFeatures;
import dev.dimasik.client.system.neural.NeuroModel;
import dev.dimasik.client.system.neural.NeuroPrediction;
import dev.dimasik.client.system.neural.NeuroStep;
import dev.dimasik.client.system.neural.NeuroTraining;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Neuro aim: the model decides every tick how far the mouse moves, the way the recorded player did.
 *
 * <p>Three things keep it from looking like an aimbot. The target position is read with the model's
 * own reaction delay, slightly randomised per target, so the aim always chases where the opponent
 * was rather than where they are. The predicted spread is injected as a correlated random walk, not
 * as per-tick white noise, so the crosshair drifts the way a hand does. And the step is finally
 * rounded to whole mouse counts at the player's own sensitivity, with the remainder carried over.
 *
 * <p>A small correction kicks in only when the aim has clearly stalled off-target for several ticks
 * — enough to recover from a bad sample, not enough to replace the learned behaviour.
 *
 * <p>Attacks are committed with the rotation the server has already received, and their spacing
 * comes from the gaps between hits found in the recording.
 */
public final class NeuroRotation extends RotationStrategy {
    private static final float MAX_YAW_STEP = 50.0F;
    private static final float MAX_PITCH_STEP = 35.0F;
    private static final float MAX_YAW_APPLIED = 46.0F;
    private static final float MAX_PITCH_APPLIED = 32.0F;
    private static final float DEFAULT_NOISE = 0.35F;

    /** Ornstein-Uhlenbeck-like random walk: smooth hand tremor instead of per-tick jitter. */
    private static final double WHITE_DECAY = 0.5;
    private static final double WALK_DECAY = 0.7;
    private static final double WALK_NORMALIZER = normalizer();

    /** Overshoot recovery: only after the error has stopped shrinking for this many ticks. */
    private static final float STALL_TOLERANCE = 2.0F;
    private static final float STALL_PROGRESS = 0.4F;
    private static final int STALL_TICKS = 3;
    private static final float STALL_GAIN = 0.45F;
    private static final float STALL_YAW_CAP = 25.0F;
    private static final float STALL_PITCH_CAP = 12.0F;

    /** Chance of simply not moving for one tick while already on target. */
    private static final float HOLD_CHANCE = 0.08F;
    private static final float HOLD_YAW = 1.4F;
    private static final float HOLD_PITCH = 0.9F;

    private static final float[] NO_CORRECTION = {0.0F, 0.0F};

    private final Random random = new Random();
    private final List<double[]> history = new ArrayList<>();

    private NeuroModel model;
    private NeuroModel.Inference inference;
    private LivingEntity target;
    private Object world;
    private int reaction = NeuroFeatures.REACTION_TICKS;

    private boolean active;
    private int lastTick = Integer.MIN_VALUE;
    private Vector2f lastResult;

    private double white1, white2, walk1, walk2;
    private float residualYaw, residualPitch;

    private boolean tracking;
    private float lastMagnitude = Float.MAX_VALUE;
    private int stalled;

    private int lastAttackTick = -NeuroFeatures.IDLE_CAP;
    private int attackInterval = -1;
    private boolean warned;

    public NeuroRotation(Vec3 position) {
        super(position, Speed.SLOW);
    }

    // ------------------------------------------------------------------ state

    public void m_2670() {
        active = false;
        target = null;
        world = null;
        history.clear();
        white1 = white2 = walk1 = walk2 = 0.0;
        residualYaw = residualPitch = 0.0F;
        lastResult = null;
        resetStall();
        if (inference != null) inference.clear();
    }

    private void resetStall() {
        tracking = false;
        lastMagnitude = Float.MAX_VALUE;
        stalled = 0;
    }

    public void m_2671() { m_2670(); }
    public boolean m_2673() { return NeuroTraining.get().hasModel(); }
    public boolean m_2680() { m_2670(); return NeuroTraining.get().load(null) == 1; }
    @Override public void m_1801() { m_2670(); }
    @Override public boolean m_2678() { return false; }

    /** Called by the Aura after a hit went out: restarts the idle counter and rolls the next gap. */
    public void onAttack() {
        if (f_11537.player != null) lastAttackTick = f_11537.player.tickCount;
        NeuroModel current = model;
        attackInterval = current == null ? -1 : current.attackInterval(random);
    }

    /** False while the learned gap since the last hit has not elapsed yet. */
    public boolean attackReady() {
        if (attackInterval <= 0 || f_11537.player == null) return true;
        return f_11537.player.tickCount - lastAttackTick >= attackInterval;
    }

    // ------------------------------------------------------------------ aiming

    @Override
    public Vector2f calculateRotation(Vector2f current, Vector2f requested) {
        if (f_11537.player == null || f_11537.level == null) { m_2670(); return new Vector2f(current); }
        if (NeuroTraining.get().isRecording()) {
            m_2670();
            return new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
        }
        if (f_25114) {
            m_2670();
            // RotationManager owns completion and calls finishRotation after this return.
            return new Vector2f(requested);
        }
        if (f_11537.gui.screen() != null || f_11537.isPaused()) { m_2670(); return new Vector2f(current); }

        NeuroModel next = NeuroTraining.get().model();
        if (next == null) {
            if (!warned) {
                warned = true;
                dev.dimasik.client.system.feature.AiTesterUtils.m_6731(
                    "[Neuro] Модель не выбрана: .neuro start default → .neuro save <имя>");
            }
            m_2670();
            return new Vector2f(current);
        }
        warned = false;
        if (next != model) {
            m_2670();
            model = next;
            inference = next.inference();
        }

        LivingEntity entity = DimasikClient.m_9057().m_9049().m_2801().m_3576().m_1114();
        if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.isSpectator()) {
            m_2670();
            return new Vector2f(current);
        }

        int tick = f_11537.player.tickCount;
        if (active && tick == lastTick && lastResult != null) return new Vector2f(lastResult);
        if (!active || tick - lastTick > 2 || tick < lastTick) {
            m_2670();
            active = true;
        }
        lastTick = tick;

        float[] features = features(current, requested, entity, next, tick);
        NeuroPrediction prediction;
        try {
            prediction = next.predict(features, inference);
        } catch (RuntimeException ex) {
            m_2670();
            return new Vector2f(current);
        }
        if (!prediction.valid()) {
            m_2670();
            return new Vector2f(current);
        }

        advanceWalk();
        float gain = noiseGain();
        boolean hasTarget = features[7] > 0.5F;
        float stepYaw = NeuroStep.blend(prediction.yawMean(), prediction.yawSigma(),
            walk1 * WALK_NORMALIZER, gain, features[0], features[5], hasTarget);
        float stepPitch = NeuroStep.blend(prediction.pitchMean(), prediction.pitchSigma(),
            walk2 * WALK_NORMALIZER, gain, features[1], features[5] * 2.0F, hasTarget);
        float[] correction = stallCorrection(features, hasTarget);
        stepYaw = Mth.clamp(stepYaw + correction[0], -MAX_YAW_STEP, MAX_YAW_STEP);
        stepPitch = Mth.clamp(stepPitch + correction[1], -MAX_PITCH_STEP, MAX_PITCH_STEP);

        if (hasTarget && Math.abs(features[0]) < HOLD_YAW && Math.abs(features[1]) < HOLD_PITCH
                && random.nextFloat() < HOLD_CHANCE) {
            lastResult = new Vector2f(current.x, Mth.clamp(current.y, -90.0F, 90.0F));
            return new Vector2f(lastResult);
        }

        float unit = RotationSensitivity.currentMinimumStep();
        if (!Float.isFinite(unit) || unit <= 0.0F) unit = 0.15F;
        float totalYaw = stepYaw + residualYaw;
        float totalPitch = stepPitch + residualPitch;
        float appliedYaw = Mth.clamp(Math.round(totalYaw / unit) * unit, -MAX_YAW_APPLIED, MAX_YAW_APPLIED);
        float appliedPitch = Mth.clamp(Math.round(totalPitch / unit) * unit, -MAX_PITCH_APPLIED, MAX_PITCH_APPLIED);
        residualYaw = totalYaw - appliedYaw;
        residualPitch = totalPitch - appliedPitch;

        float pitch = current.y + appliedPitch;
        if (pitch > 90.0F || pitch < -90.0F) {
            pitch = Mth.clamp(pitch, -90.0F, 90.0F);
            residualPitch = 0.0F;
        }
        lastResult = new Vector2f(current.x + appliedYaw, pitch);
        return new Vector2f(lastResult);
    }

    /**
     * Builds the eight features. The target position comes from the history buffer with the model's
     * reaction delay applied, so the network sees what a player would have seen.
     */
    private float[] features(Vector2f current, Vector2f requested, LivingEntity entity,
                             NeuroModel model, int tick) {
        if (entity != target || f_11537.level != world) {
            target = entity;
            world = f_11537.level;
            history.clear();
            resetStall();
            // A fixed delay would be a fingerprint; a human's varies tick to tick.
            int base = model.reaction();
            int roll = random.nextInt(10);
            reaction = Math.max(2, roll < 6 ? base : (roll < 9 ? base + 1 : base - 1));
        }

        Vec3 eye = f_11537.player.getEyePosition();
        float yawError = 0.0F, pitchError = 0.0F, yawDelta = 0.0F, pitchDelta = 0.0F;
        float distance = 0.0F, halfAngle = 0.0F;
        boolean hasTarget;

        if (entity != null) {
            AABB box = entity.getBoundingBox();
            Vec3 center = box.getCenter();
            history.add(new double[]{center.x, center.y, center.z,
                box.getXsize() / 2.0, entity.getEyePosition().y});
            if (history.size() > reaction + 2) history.remove(0);
            int seen = history.size() - 1 - reaction;
            hasTarget = seen >= 0;
            if (hasTarget) {
                double[] delayed = history.get(seen);
                double aimY = model.aimHead() ? delayed[4] : delayed[1];
                float[] angles = NeuroFeatures.angles(eye.x, eye.y, eye.z, delayed[0], aimY, delayed[2]);
                yawError = NeuroFeatures.wrap(angles[0] - current.x);
                pitchError = angles[1] - current.y;
                distance = (float)NeuroFeatures.distance(eye.x, eye.y, eye.z, delayed[0], aimY, delayed[2]);
                halfAngle = NeuroFeatures.halfAngle(delayed[3], distance);
                if (seen >= 1) {
                    double[] earlier = history.get(seen - 1);
                    double earlierY = model.aimHead() ? earlier[4] : earlier[1];
                    float[] before = NeuroFeatures.angles(eye.x, eye.y, eye.z,
                        earlier[0], earlierY, earlier[2]);
                    yawDelta = NeuroFeatures.wrap(angles[0] - before[0]);
                    pitchDelta = angles[1] - before[1];
                }
            }
        } else {
            hasTarget = requested != null;
            if (hasTarget) {
                yawError = NeuroFeatures.wrap(requested.x - current.x);
                pitchError = requested.y - current.y;
                distance = 3.0F;
                halfAngle = NeuroFeatures.halfAngle(0.3, 3.0);
            }
        }
        return NeuroFeatures.vector(yawError, pitchError, yawDelta, pitchDelta,
            distance, halfAngle, tick - lastAttackTick, hasTarget);
    }

    /** Nudges the aim back only once it has clearly stopped closing on the target. */
    private float[] stallCorrection(float[] features, boolean hasTarget) {
        if (!hasTarget) { resetStall(); return NO_CORRECTION; }
        float yawError = features[0];
        float pitchError = features[1];
        float magnitude = (float)Math.sqrt(yawError * yawError + pitchError * pitchError);
        if (magnitude <= STALL_TOLERANCE || !tracking) {
            tracking = true;
            lastMagnitude = magnitude;
            stalled = 0;
            return NO_CORRECTION;
        }
        float progress = lastMagnitude - magnitude;
        lastMagnitude = magnitude;
        if (progress >= STALL_PROGRESS) { stalled = 0; return NO_CORRECTION; }
        if (++stalled < STALL_TICKS) return NO_CORRECTION;
        return new float[]{
            Mth.clamp(yawError * STALL_GAIN, -STALL_YAW_CAP, STALL_YAW_CAP),
            Mth.clamp(pitchError * STALL_GAIN, -STALL_PITCH_CAP, STALL_PITCH_CAP)};
    }

    private void advanceWalk() {
        double sigma = Math.sqrt(1.0 - WHITE_DECAY * WHITE_DECAY);
        white1 = WHITE_DECAY * white1 + sigma * random.nextGaussian();
        white2 = WHITE_DECAY * white2 + sigma * random.nextGaussian();
        walk1 = WALK_DECAY * walk1 + white1;
        walk2 = WALK_DECAY * walk2 + white2;
    }

    /** Unit variance for the random walk, measured once so the noise slider means the same thing. */
    private static double normalizer() {
        Random random = new Random(7L);
        double sigma = Math.sqrt(1.0 - WHITE_DECAY * WHITE_DECAY);
        double white = 0.0, walk = 0.0, energy = 0.0;
        int steps = 50_192;
        for (int i = 0; i < steps; i++) {
            white = WHITE_DECAY * white + sigma * random.nextGaussian();
            walk = WALK_DECAY * walk + white;
            energy += walk * walk;
        }
        return 1.0 / Math.sqrt(energy / steps);
    }

    private float noiseGain() {
        try {
            return DimasikClient.m_9057().m_9049().m_2801().m_3576().neuroNoise();
        } catch (RuntimeException ex) {
            return DEFAULT_NOISE;
        }
    }

    // ------------------------------------------------------------------ attack checks

    /**
     * True only when the rotation the server has already received still raytraces the real hitbox
     * and nothing solid is in the way. This mirrors LiquidBounce's clicker, which attacks with the
     * rotation that was sent in the same tick instead of the previous tick's rotation.
     */
    public boolean canAttack(LivingEntity entity, Vec3 sentEyePosition, Vector2f sentRotation,
                             double reach, int sentTick) {
        return attackResult(entity, sentEyePosition, sentRotation, reach, sentTick) == NeuroAttackResult.READY;
    }

    public NeuroAttackResult attackResult(LivingEntity entity, Vec3 sentEyePosition, Vector2f sentRotation,
                                          double reach, int sentTick) {
        if (entity == null || sentEyePosition == null || sentRotation == null
                || f_11537.player == null || f_11537.level == null) {
            return NeuroAttackResult.STATE;
        }
        if (this.target != entity || !active || model == null
                || (lastTick != sentTick && lastTick != f_11537.player.tickCount)
                || model != NeuroTraining.get().model()
                || NeuroTraining.get().isRecording()) return NeuroAttackResult.STATE;
        if (!attackReady()) return NeuroAttackResult.COOLDOWN;
        double attackReach = Math.min(reach, f_11537.player.entityInteractionRange());
        Optional<Vec3> hit = HitboxAimPoint.rayIntersection(
                sentEyePosition, sentRotation, entity.getBoundingBox(), attackReach);
        if (hit.isEmpty()) {
            AABB box = entity.getBoundingBox();
            double distance = sentEyePosition.distanceToSqr(new Vec3(
                Mth.clamp(sentEyePosition.x, box.minX, box.maxX),
                Mth.clamp(sentEyePosition.y, box.minY, box.maxY),
                Mth.clamp(sentEyePosition.z, box.minZ, box.maxZ)));
            return distance > attackReach * attackReach ? NeuroAttackResult.RANGE : NeuroAttackResult.MISS;
        }
        ClipContext trace = new ClipContext(sentEyePosition, hit.get(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f_11537.player);
        return f_11537.level.clip(trace).getType() == HitResult.Type.MISS
            ? NeuroAttackResult.READY : NeuroAttackResult.WALL;
    }
}
