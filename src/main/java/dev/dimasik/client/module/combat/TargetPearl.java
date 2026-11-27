package dev.dimasik.client.module.combat;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.misc.RwHelper;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.combat.PearlTrajectory;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Follows the aura target's pearl to its predicted landing position. */
public class TargetPearl extends Module {
   private static final int MAX_ATTEMPTS = 2;
   private static final int RETRY_DELAY = 10;
   private final SliderSetting minimumHealth = new SliderSetting("Мин. здоровье (HP)", 8, 1, 20).m_828(0.5F);
   private final Set<UUID> handled = new HashSet<>();
   private final Map<UUID, Integer> attempts = new HashMap<>();
   private final Map<UUID, Integer> retryAt = new HashMap<>();
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AntiServerSwapEvent> packetListener = this::onPacket;
   private volatile PendingThrow pending;
   private volatile PendingThrow confirmed;
   private ClientLevel level;

   public TargetPearl() {
      super("TargetPearl", "Бросает жемчуг к месту падения жемчуга цели ауры", Category.COMBAT);
      this.m_795(minimumHealth);
   }

   @Override
   public void m_732() {
      reset();
   }

   private void reset() {
      level = null;
      pending = null;
      confirmed = null;
      handled.clear();
      attempts.clear();
      retryAt.clear();
   }

   private void onPacket(AntiServerSwapEvent event) {
      PendingThrow attempt = pending;
      if (attempt == null || event.m_1581()) return;
      boolean accepted = event.m_5619() instanceof ClientboundAddEntityPacket spawn
            && spawn.getType() == EntityTypes.ENDER_PEARL && spawn.getData() == attempt.playerId();
      accepted |= event.m_5619() instanceof ClientboundCooldownPacket cooldown
            && cooldown.duration() > 0 && cooldown.cooldownGroup().equals(attempt.cooldownGroup());
      if (accepted) confirmed = attempt;
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null || !f_11537.player.isAlive()) {
         reset();
         return;
      }
      var pearls = f_11537.level.getEntitiesOfClass(ThrownEnderpearl.class,
            f_11537.player.getBoundingBox().inflate(f_11537.options.getEffectiveRenderDistance() * 16),
            ThrownEnderpearl::isAlive);
      if (level != f_11537.level) {
         reset();
         level = f_11537.level;
         pearls.forEach(pearl -> handled.add(pearl.getUUID()));
      }
      Set<UUID> present = new HashSet<>();
      pearls.forEach(pearl -> present.add(pearl.getUUID()));
      handled.retainAll(present);
      attempts.keySet().retainAll(present);
      retryAt.keySet().retainAll(present);
      int tick = f_11537.player.tickCount;
      if (pending != null) {
         if (confirmed == pending) {
            handled.add(pending.pearlId());
            pending = null;
            confirmed = null;
         } else if (tick < pending.deadline()) {
            return;
         } else {
            UUID pearlId = pending.pearlId();
            pending = null;
            retryAt.put(pearlId, tick + RETRY_DELAY);
         }
      }
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      if (aura == null || !aura.m_776()) return;
      LivingEntity target = aura.m_1114();
      if (!(target instanceof Player) || !target.isAlive()) return;
      if (f_11537.player.getHealth() <= minimumHealth.m_8768()
            || f_11537.gui.screen() != null || f_11537.player.isUsingItem()
            || f_11537.player.isSpectator() || f_11537.options.keyUse.isDown()
            || f_11537.player.containerMenu != f_11537.player.inventoryMenu
            || !f_11537.player.inventoryMenu.getCarried().isEmpty()
            || f_11537.player.getCooldowns().isOnCooldown(Items.ENDER_PEARL.getDefaultInstance())) return;

      ItemStack available = findPearl();
      if (available.isEmpty() || f_11537.player.getCooldowns().isOnCooldown(available)) return;
      for (ThrownEnderpearl pearl : pearls) {
         UUID pearlId = pearl.getUUID();
         if (handled.contains(pearlId) || pearl.tickCount > 60
               || attempts.getOrDefault(pearlId, 0) >= MAX_ATTEMPTS
               || tick < retryAt.getOrDefault(pearlId, 0)
               || pearl.getOwner() == null || !target.getUUID().equals(pearl.getOwner().getUUID())
               || pearl.getDeltaMovement().lengthSqr() < 1.0e-6) continue;
         retryAt.put(pearlId, tick + 2);
         var impact = PearlTrajectory.trace(pearl.position(), pearl.getDeltaMovement(), pearl.getOwner(), pearl);
         if (impact == null) continue;
         PearlTrajectory.Aim aim = PearlTrajectory.aimAt(impact);
         if (aim == null) continue;
         attempts.merge(pearlId, 1, Integer::sum);
         PendingThrow attempt = new PendingThrow(pearlId, f_11537.player.getId(),
               f_11537.player.getCooldowns().getCooldownGroup(available), tick + confirmationTicks());
         pending = attempt;
         if (!usePearl(aim)) {
            pending = null;
            retryAt.put(pearlId, tick + RETRY_DELAY);
         }
         return;
      }
   }

   private ItemStack findPearl() {
      ItemStack offhand = f_11537.player.getOffhandItem();
      if (offhand.is(Items.ENDER_PEARL)) return offhand;
      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = f_11537.player.getInventory().getItem(slot);
         if (stack.is(Items.ENDER_PEARL)) return stack;
      }
      return ItemStack.EMPTY;
   }

   private boolean usePearl(PearlTrajectory.Aim aim) {
      boolean alreadyOffhand = f_11537.player.getOffhandItem().is(Items.ENDER_PEARL);
      int source = -1;
      if (!alreadyOffhand) {
         for (int slot = 0; slot < 36; slot++) {
            if (f_11537.player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
               source = slot;
               break;
            }
         }
         if (source == -1) return false;
      }
      RwHelper rwHelper = DimasikClient.m_9057().m_9049().m_2801().m_3543();
      InteractionHand hand = alreadyOffhand || rwHelper != null && rwHelper.bupas()
            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
      int selected = f_11537.player.getInventory().getSelectedSlot();
      int button = hand == InteractionHand.OFF_HAND ? 40 : selected;
      int menuSlot = source < 9 ? source + 36 : source;
      boolean swapped = !alreadyOffhand && (hand == InteractionHand.OFF_HAND || source != selected);
      float yaw = f_11537.player.getYRot();
      float pitch = f_11537.player.getXRot();
      if (swapped) swap(menuSlot, button);
      try {
         ItemStack held = f_11537.player.getItemInHand(hand);
         if (!held.is(Items.ENDER_PEARL) || f_11537.player.getCooldowns().isOnCooldown(held)) return false;
         f_11537.player.setYRot(aim.yaw());
         f_11537.player.setXRot(aim.pitch());
         AimbotUtils.m_1293(new PosRot(f_11537.player.getX(), f_11537.player.getY(),
               f_11537.player.getZ(), aim.yaw(), aim.pitch(), f_11537.player.onGround(),
               f_11537.player.horizontalCollision));
         boolean accepted = f_11537.gameMode.useItem(f_11537.player, hand).consumesAction();
         if (accepted) f_11537.player.swing(hand);
         return accepted;
      } finally {
         f_11537.player.setYRot(yaw);
         f_11537.player.setXRot(pitch);
         if (swapped) swap(menuSlot, button);
      }
   }

   private void swap(int slot, int button) {
      f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
            slot, button, ContainerInput.SWAP, f_11537.player);
      f_11537.player.connection.send(new ServerboundContainerClosePacket(f_11537.player.inventoryMenu.containerId));
   }

   private int confirmationTicks() {
      var info = f_11537.player.connection.getPlayerInfo(f_11537.player.getUUID());
      int latency = info == null ? 0 : info.getLatency();
      return Math.max(20, Math.min(60, latency / 25 + 10));
   }

   private record PendingThrow(UUID pearlId, int playerId, Identifier cooldownGroup, int deadline) {}
}
