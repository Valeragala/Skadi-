package dev.dimasik.client.module.combat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AutoLeaveEvent;
import dev.dimasik.client.system.event.AutoShiftEvent;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.PvEvent;
import dev.dimasik.client.system.combat.CriticalsAccess;
import dev.dimasik.client.system.aura.SlowFallingAttackTiming;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Criticals extends Module {
    private static Criticals instance;
    private final SlowFallingAttackTiming timing = new SlowFallingAttackTiming();
    private LocalPlayer trackedPlayer;
    private ClientLevel trackedLevel;
    private boolean sendingMovement;
    private boolean movementPending;
    private LivingEntity pendingTarget;
    private ItemStack pendingWeapon;
    private int pendingTick;

    private final ItemListSetting workWhen = new ItemListSetting("Работать если",
            new ModuleEntry("В паутине", true), new ModuleEntry("С плавным падением", true));
    private final AhEvent2<AutoLeaveEvent> attackListener = new AhEvent2<>() {
        @Override public void m_1781(AutoLeaveEvent event) { onAttack(event); }
        @Override public int m_1780() { return -4; }
    };
    private final AhEvent2<AutoShiftEvent> webAttackListener = this::onWebAttack;
    private final AhEvent2<PvEvent> movementListener = this::onMovementPacket;
    private final AhEvent2<AntiServerSwapEvent> correctionListener = this::onServerPacket;
    private final AhEvent2<AhEvent3> tickListener = this::onTick;

    public Criticals() {
        super("Criticals", "Критические удары при плавном падении после пакета спуска", Category.COMBAT);
        instance = this;
        m_795(workWhen);
    }

    public boolean m_5013() {
        return handlesSlowFalling();
    }

    public boolean handlesSlowFalling() {
        return m_776() && workWhen.m_7145("С плавным падением") && f_11537.player != null && f_11537.level != null
                && f_11537.player.hasEffect(MobEffects.SLOW_FALLING) && !f_11537.player.onGround();
    }

    public static boolean shouldSuppressSprint() {
        return instance != null && instance.handlesSlowFalling() && instance.hasCombatTarget();
    }

    public boolean canSlowFallingCritical() {
        if (!handlesSlowFalling() || !timing.ready(f_11537.player.tickCount)) return false;
        var player = f_11537.player;
        return criticalConditions() && !player.isMobilityRestricted() && player.getDeltaMovement().y < 0.0
                && !player.isSprinting() && !player.wasSprinting
                && !player.getCooldowns().isOnCooldown(player.getMainHandItem())
                && player.getAttackStrengthScale(0.5F) > 0.9F;
    }

    public static void beforeMovement() {
        if (instance == null || !instance.m_776() || f_11537.player == null) return;
        instance.ensureContext();
        instance.timing.beginMovement();
        instance.sendingMovement = true;
    }

    public static void afterMovement() {
        if (instance != null && instance.m_776() && instance.sendingMovement) {
            instance.sendingMovement = false;
            instance.movementPending = true;
        }
    }

    /** Process the previous descending movement before this tick sends another movement. */
    public static void beforePlayerTick() {
        if (instance == null || !instance.m_776() || !instance.movementPending) return;
        instance.movementPending = false;
        instance.ensureContext();
        instance.finishMovement();
    }

    private void finishMovement() {
        sendingMovement = false;
        if (!handlesSlowFalling() || !timing.openWindow(f_11537.player.tickCount)) return;
        try {
            if (pendingTarget != null && canSlowFallingCritical()) {
                LivingEntity target = pendingTarget;
                boolean valid = target.isAlive() && !target.isInvulnerable() && target.level() == f_11537.level
                        && f_11537.player.tickCount - pendingTick <= 2
                        && ItemStack.matches(pendingWeapon, f_11537.player.getMainHandItem())
                        && manualTargetInReach(target);
                clearPending();
                if (valid && f_11537.gameMode != null) {
                    f_11537.gameMode.attack(f_11537.player, target);
                    f_11537.player.swing(InteractionHand.MAIN_HAND);
                }
            }
            var aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
            if (aura != null && aura.m_776() && canSlowFallingCritical()) aura.attackAfterMovement();
        } finally {
            timing.closeWindow();
        }
    }

    public void onAttack(AutoLeaveEvent event) {
        if (event.m_1581() || !(event.m_5904() instanceof LivingEntity living) || !handlesSlowFalling()) return;
        var aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
        if (aura != null && aura.isMaceHelperManaging(living)) return;
        if (canSlowFallingCritical()) {
            timing.consume();
            clearPending();
            return;
        }
        // Manual clicks are retried after vanilla sends the next real descending position.
        event.m_1582(true);
        if (!criticalConditions() || f_11537.player.isMobilityRestricted() || f_11537.player.getDeltaMovement().y >= 0.0) return;
        pendingTarget = living;
        pendingWeapon = f_11537.player.getMainHandItem().copy();
        pendingTick = f_11537.player.tickCount;
        // Sprint is stopped in aiStep before physics, never after movement was calculated.
    }

    private boolean hasCombatTarget() {
        var aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
        return pendingTarget != null || (aura != null && aura.m_776() && aura.m_1114() != null);
    }

    private void onServerPacket(AntiServerSwapEvent event) {
        if (event.m_5619() instanceof ClientboundPlayerPositionPacket
                || event.m_5619() instanceof ClientboundDisconnectPacket || event.m_5619() instanceof ClientboundLoginPacket
                || event.m_5619() instanceof ClientboundRespawnPacket) {
            f_11537.execute(this::reset);
        }
    }

    private void onMovementPacket(PvEvent event) {
        // PvEvent is dispatched only after all cancellable outgoing packet listeners.
        if (!sendingMovement || f_11537.player == null
                || !(event.packet() instanceof ServerboundMovePlayerPacket packet)) return;
        if (packet.hasPosition()) timing.position(packet.getY(f_11537.player.getY()), packet.isOnGround(), f_11537.player.tickCount);
        else timing.groundOnly(packet.isOnGround());
    }

    public void onTick(AhEvent3 event) {
        ensureContext();
        if (!handlesSlowFalling() || (pendingTarget != null && f_11537.player.tickCount - pendingTick > 2)) clearPending();
    }

    private void ensureContext() {
        if (trackedPlayer != f_11537.player || trackedLevel != f_11537.level) {
            reset();
            trackedPlayer = f_11537.player;
            trackedLevel = f_11537.level;
        }
    }

    private void clearPending() {
        pendingTarget = null;
        pendingWeapon = null;
    }

    private void reset() {
        timing.reset();
        sendingMovement = false;
        movementPending = false;
        trackedPlayer = null;
        trackedLevel = null;
        clearPending();
    }

    @Override public void m_778() {
        reset();
        super.m_778();
    }

    @Override public void m_732() {
        reset();
        super.m_732();
    }

    private static boolean criticalConditions() {
        var player = f_11537.player;
        return player != null && player.level() != null
                && !player.hasEffect(MobEffects.LEVITATION) && !player.hasEffect(MobEffects.BLINDNESS)
                && !player.isInWater() && !player.isInLava() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.onClimbable() && !player.isPassenger();
    }

    private static boolean manualTargetInReach(LivingEntity target) {
        var player = f_11537.player;
        Vec3 origin = player.getEyePosition();
        Vec3 direction = Vec3.directionFromRotation(new net.minecraft.world.phys.Vec2(player.getXRot(), player.getYRot()))
                .scale(player.entityInteractionRange());
        var hit = target.getBoundingBox().contains(origin) ? java.util.Optional.of(origin)
                : target.getBoundingBox().clip(origin, origin.add(direction));
        return hit.isPresent() && f_11537.level.clip(new ClipContext(origin, hit.get(),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private void onWebAttack(AutoShiftEvent event) {
        if (event.m_9372() != AutoShiftEvent.Class_327mRdjAqNoPaemJ.PRE || handlesSlowFalling()
                || f_11537.player == null || f_11537.level == null || !(event.m_9370() instanceof LivingEntity)
                || f_11537.player.isFallFlying() || f_11537.player.isInWater() || f_11537.player.isInLava()
                || !workWhen.m_7145("В паутине") || !m_5016()) return;
        var player = f_11537.player;
        player.connection.send(new ServerboundMovePlayerPacket.Pos(player.getX(), player.getY() - 1.0E-9,
                player.getZ(), false, player.horizontalCollision));
        if (player.fallDistance <= 0.0) player.fallDistance = 0.001F;
    }

   private boolean m_5016() {
      if (f_11537.player != null && f_11537.level != null) {
         if (((CriticalsAccess)f_11537.player).dimas$isInWeb()) {
            return true;
         }

         AABB var1 = f_11537.player.getBoundingBox();
         int var2 = Mth.floor(var1.minX);
         int var3 = Mth.floor(var1.minY);
         int var4 = Mth.floor(var1.minZ);
         int var5 = Mth.floor(var1.maxX);
         int var6 = Mth.floor(var1.maxY);
         int var7 = Mth.floor(var1.maxZ);
         MutableBlockPos var8 = new MutableBlockPos();

         for (int var9 = var2; var9 <= var5; var9++) {
            for (int var10 = var3; var10 <= var6; var10++) {
               for (int var11 = var4; var11 <= var7; var11++) {
                  if (f_11537.level.getBlockState(var8.set(var9, var10, var11)).is(Blocks.COBWEB)) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

}
