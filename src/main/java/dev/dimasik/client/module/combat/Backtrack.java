package dev.dimasik.client.module.combat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.event.AutoShiftEvent;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Backtrack extends Module {
   private final SliderSetting distance = new SliderSetting("Дистанция", 3.0F, 3.0F, 6.0F).m_828(0.1F);
   private final SliderSetting delay = new SliderSetting("Задержка", 500.0F, 100.0F, 5000.0F).m_828(50.0F);
   private final CheckboxSetting showBoxes = new CheckboxSetting("Отображать боксы", true);
   private final LinkedList<DelayedPacket> packets = new LinkedList<>();
   private final AhEvent2<AutoShiftEvent> attackListener = this::onAttack;
   private final AhEvent2<AntiServerSwapEvent> packetListener = this::onPacket;
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AimAssistEvent3> renderListener = this::onRender;
   private Entity target;
   private Vec3 serverPosition;
   private Vec3 renderPosition;
   private ClientLevel trackedLevel;
   private ClientPacketListener trackedConnection;

   public Backtrack() {
      super("Backtrack", "Задерживает пакеты цели для удара по прошлой позиции", Category.COMBAT);
      this.m_795(distance, delay, showBoxes);
   }

   @Override
   public synchronized void m_778() {
      reset(true);
   }

   @Override
   public synchronized void m_732() {
      reset(true);
   }

   private synchronized void onAttack(AutoShiftEvent event) {
      if (event.m_9372() != AutoShiftEvent.Class_327mRdjAqNoPaemJ.PRE
            || event.m_9371() != f_11537.player || f_11537.isLocalServer()
            || f_11537.player == null || f_11537.level == null) return;
      Entity attacked = event.m_9370();
      if (attacked != null && attacked != target && !attacked.isInvulnerable()) {
         if (!sameWorld()) reset(false);
         else release(true);
         target = attacked;
         serverPosition = renderPosition = attacked.position();
         trackedLevel = f_11537.level;
         trackedConnection = f_11537.getConnection();
      }
   }

   private synchronized void onPacket(AntiServerSwapEvent event) {
      if (event.m_1581()) return;
      Packet<?> packet = event.m_5619();
      if (packet instanceof ClientboundLoginPacket || packet instanceof ClientboundRespawnPacket
            || packet instanceof ClientboundDisconnectPacket) {
         reset(false);
         return;
      }
      if (!sameWorld()) {
         reset(false);
         return;
      }
      if (f_11537.isLocalServer() || f_11537.player == null || !shouldDelay() || bypass(packet)) return;
      if (packet instanceof ClientboundSetEntityMotionPacket motion && motion.id() == f_11537.player.getId()) {
         reset(true);
         return;
      }
      updateServerPosition(packet);
      event.m_1582(true);
      packets.addLast(new DelayedPacket(packet, System.currentTimeMillis()));
   }

   private boolean bypass(Packet<?> packet) {
      return packet instanceof ClientboundSoundPacket
            || packet instanceof ClientboundEntityEventPacket
            || packet instanceof ClientboundSetTimePacket
            || packet instanceof ClientboundLevelParticlesPacket
            || packet instanceof ClientboundAnimatePacket
            || packet instanceof ClientboundSystemChatPacket
            || packet instanceof ClientboundAddEntityPacket
            || packet instanceof ClientboundRemoveEntitiesPacket
            || packet instanceof ClientboundPlayerPositionPacket
            || packet instanceof ClientboundRespawnPacket
            || packet instanceof ClientboundLoginPacket
            || packet instanceof ClientboundDisconnectPacket;
   }

   private void updateServerPosition(Packet<?> packet) {
      if (packet instanceof ClientboundEntityPositionSyncPacket sync && sync.id() == target.getId()) {
         serverPosition = sync.values().position();
      } else if (packet instanceof ClientboundTeleportEntityPacket teleport && teleport.id() == target.getId()) {
         serverPosition = teleport.change().position();
      } else if (packet instanceof ClientboundMoveEntityPacket move && serverPosition != null
            && move.getEntity(f_11537.level) == target) {
         serverPosition = serverPosition.add(move.getXa() / 4096.0, move.getYa() / 4096.0, move.getZa() / 4096.0);
      }
   }

   private synchronized void onTick(AhEvent3 event) {
      if (!sameWorld() || f_11537.player == null || f_11537.isLocalServer()) {
         reset(false);
      } else if (!packets.isEmpty() || target != null || serverPosition != null) {
         if (shouldDelay()) release(false);
         else reset(true);
      }
   }

   private boolean sameWorld() {
      return trackedLevel != null && trackedLevel == f_11537.level
            && trackedConnection == f_11537.getConnection();
   }

   private boolean shouldDelay() {
      return target != null && serverPosition != null && f_11537.player != null
            && target.isAlive() && !target.isInvulnerable()
            && f_11537.player.position().distanceTo(serverPosition) <= distance.m_8768();
   }

   private void release(boolean all) {
      if (!sameWorld() || f_11537.player == null) {
         packets.clear();
         return;
      }
      List<Packet<?>> ready = new ArrayList<>();
      while (!packets.isEmpty()) {
         DelayedPacket next = packets.getFirst();
         double factor = serverPosition == null ? 0.0
               : f_11537.player.position().distanceTo(serverPosition) / distance.m_8768();
         if (!all && next.timestamp() + delay.m_8768() * factor > System.currentTimeMillis()) break;
         ready.add(packets.removeFirst().packet());
      }
      ClientLevel level = trackedLevel;
      ClientPacketListener connection = trackedConnection;
      if (!ready.isEmpty()) {
         f_11537.execute(() -> {
            if (f_11537.level != level || f_11537.getConnection() != connection) return;
            for (Packet<?> packet : ready) replay(packet, connection);
         });
      }
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private static void replay(Packet<?> packet, ClientPacketListener connection) {
      ((Packet) packet).handle(connection);
   }

   private void reset(boolean flush) {
      if (flush) release(true);
      else packets.clear();
      target = null;
      serverPosition = null;
      renderPosition = null;
      trackedLevel = null;
      trackedConnection = null;
   }

   private synchronized void onRender(AimAssistEvent3 event) {
      if (!showBoxes.m_8768() || !sameWorld() || f_11537.isLocalServer()
            || serverPosition == null || !(target instanceof LivingEntity living)) return;
      if (renderPosition == null || serverPosition.distanceTo(renderPosition) >= 1.0) renderPosition = serverPosition;
      float blend = Math.clamp((float) ((f_11537.getFps() > 0 ? 1.0 / f_11537.getFps() : 1.0) * 15.0F), 0.0F, 1.0F);
      renderPosition = renderPosition.lerp(serverPosition, blend);
      double halfWidth = target.getBbWidth() / 2.0;
      AABB box = new AABB(renderPosition.x - halfWidth, renderPosition.y, renderPosition.z - halfWidth,
            renderPosition.x + halfWidth, renderPosition.y + target.getBbHeight(), renderPosition.z + halfWidth);
      int color = AmbienceUtils.m_2312(0xFFFF0000, ThemeEditor.m_3820(ThemeColorRole.MAIN),
            1.0F - living.hurtTime / 10.0F);
      Vec3 camera = event.m_5010();
      VertexConsumer outline = event.m_5008().m_881(AimAssistComponent.f_3818);
      AimAssistUtils.m_6088(event.m_5006(), outline, camera,
            box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
            AmbienceUtils.m_2306(color, 0.11764706F), true);
      VertexConsumer fill = event.m_5008().m_881(AimAssistComponent.f_3816);
      AimAssistUtils.m_6087(event.m_5006(), fill, camera,
            box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
            AmbienceUtils.m_2306(color, 0.7058824F));
   }

   private record DelayedPacket(Packet<?> packet, long timestamp) {}
}
