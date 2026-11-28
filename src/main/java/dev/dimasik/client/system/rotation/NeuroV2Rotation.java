package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.neural.NeuroAttackResult;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.neural.v2.NeuroData;
import dev.dimasik.client.system.neural.v2.NeuroCaptureSequence;
import dev.dimasik.client.system.neural.v2.NeuroPrediction;
import dev.dimasik.client.system.neural.v2.NeuroTracking;
import dev.dimasik.client.system.neural.v2.NeuroTraining;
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
 * <p>The network predicts the distribution of the next mouse-sized yaw/pitch step. Each tick a step
 * is sampled from that distribution. The GRU hidden state is carried across ticks and reset at
 * exactly the same discontinuities the recorder used (target change, world change, tick gap).
 *
 * <p>A bounded yaw catch-up helps when the target moves out of the learned model's reach. Small
 * errors still follow the sampled prediction; pitch and sensitivity quantisation are unchanged.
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
    private float previousTargetYaw;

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
        lastTick = Integer.MIN_VALUE;
        lastTime = 0;
        lastYawStep = lastPitchStep = 0.0F;
        pendingYaw = pendingPitch = 0.0F;
        hidden = null;
        workspace = null;
        previousTargetPosition = null;
        previousTargetYaw = 0.0F;
        velocityTarget = null;
        velocityWorld = null;
        previousTargetVelocity = null;
        previousPlayerVelocity = null;
        velocityTick = Integer.MIN_VALUE;
    }

    public void m_2671() { m_2670(); }
    public boolean m_2673() { return NeuroTraining.get().hasModel(); }
    public boolean m_2680() { m_2670(); return NeuroTraining.get().load(null) == 1; }
    @Override public void m_1801() { m_2670(); }
    @Override public boolean m_2678() { return false; }

    @Override
    public Vector2f calculateRotation(Vector2f current, Vector2f requested) {
        if (f_11537.player == null || f_11537.level == null) {
            m_2670();
            return new Vector2f(current);
        }
        if (NeuroTraining.get().isRecording()) {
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
        NeuroData.Model model = NeuroTraining.get().model();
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
        if (lastTick != tick - 1 || now <= lastTime || now - lastTime >= NeuroCaptureSequence.MAX_GAP_NANOS)
            resetContinuity();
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

        if (hidden == null || hidden.length != model.network().hidden())
            hidden = new double[model.network().hidden()];
        if (workspace == null) workspace = new dev.dimasik.client.system.neural.v2.NeuroGRU.Workspace(model.network().hidden());
        double[] prediction = model.network().forward(features, hidden, workspace);
        if (!NeuroPrediction.valid(prediction)) {
            resetContinuity();
            return new Vector2f(current);
        }
        float[] step = NeuroPrediction.sample(prediction, random);
        float targetYawMovement = velocityContinuous ? Mth.wrapDegrees(angles[0] - previousTargetYaw) : 0.0F;
        float yawStep = NeuroTracking.catchUpYaw(step[0], Mth.wrapDegrees(angles[0] - current.x), targetYawMovement);
        float yaw = current.x + quantizeYaw(yawStep);
        float rawPitch = current.y + quantizePitch(step[1]);
        float pitch = Mth.clamp(rawPitch, -90.0F, 90.0F);
        if (pitch != rawPitch) pendingPitch = 0.0F;
        lastYawStep = Mth.wrapDegrees(yaw - current.x);
        lastPitchStep = pitch - current.y;

        velocityWorld = f_11537.level;
        velocityTarget = next;
        previousTargetVelocity = targetVelocity;
        previousTargetPosition = position;
        previousTargetYaw = angles[0];
        previousPlayerVelocity = f_11537.player.getDeltaMovement();
        velocityTick = tick;
        return new Vector2f(yaw, pitch);
    }

    public NeuroV2Rotation() { this(null); }

    // Aura retains this hook for the legacy rotation; this model needs no attack timestamp.
    public void recordAttack(LivingEntity entity) { }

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
        if (this.target != entity || hidden == null || (lastTick != sentTick && lastTick != f_11537.player.tickCount)
                || previousModel == null || previousModel != NeuroTraining.get().model()
                || NeuroTraining.get().isRecording()) return NeuroAttackResult.STATE;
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
