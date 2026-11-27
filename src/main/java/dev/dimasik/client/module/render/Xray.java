package dev.dimasik.client.module.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.render.BoxHighlightRenderer;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Highlights ancient debris reported by block update packets. */
public final class Xray extends Module {
   private final ColorSetting color = new ColorSetting("Цвет", false, 0xFFA67554);
   private final CheckboxSetting lines = new CheckboxSetting("Линии", false);
   private final Set<BlockPos> debris = new HashSet<>();
   private final ConcurrentLinkedQueue<BlockUpdate> pending = new ConcurrentLinkedQueue<>();
   private final AhEvent2<AntiServerSwapEvent> packetListener = this::onPacket;
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AimAssistEvent3> renderListener = this::onRender;
   private ClientLevel currentLevel;
   private int pendingNotifications;
   private long lastNotificationTime;

   public Xray() {
      super("Xray", "Подсвечивает древние обломки из обновлений блоков", Category.RENDER);
      this.m_795(color, lines);
   }

   @Override
   public void m_778() {
      reset();
      super.m_778();
   }

   @Override
   public void m_732() {
      reset();
      super.m_732();
   }

   private void reset() {
      debris.clear();
      pending.clear();
      pendingNotifications = 0;
      lastNotificationTime = 0L;
      currentLevel = f_11537.level;
   }

   private void onPacket(AntiServerSwapEvent event) {
      if (event.m_5619() instanceof ClientboundSectionBlocksUpdatePacket packet) {
         packet.runUpdates((pos, state) -> pending.add(new BlockUpdate(pos.immutable(), state.is(Blocks.ANCIENT_DEBRIS))));
      } else if (event.m_5619() instanceof ClientboundBlockUpdatePacket packet) {
         pending.add(new BlockUpdate(packet.getPos().immutable(), packet.getBlockState().is(Blocks.ANCIENT_DEBRIS)));
      }
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.level == null || f_11537.player == null) {
         reset();
         return;
      }
      if (currentLevel != f_11537.level) {
         reset();
         return;
      }
      BlockUpdate update;
      while ((update = pending.poll()) != null) {
         if (update.isDebris()) {
            if (debris.add(update.pos())) pendingNotifications++;
         } else {
            debris.remove(update.pos());
         }
      }
      long now = System.currentTimeMillis();
      if (pendingNotifications > 0 && now - lastNotificationTime > 1000L) {
         ArrowSwapComponent.m_1784("Xray",
            Component.literal("Найдено древних обломков: " + pendingNotifications + " (всего: " + debris.size() + ")"),
            color.m_8768(), HudMode.OTHER);
         pendingNotifications = 0;
         lastNotificationTime = now;
      }
   }

   private void onRender(AimAssistEvent3 event) {
      if (f_11537.level == null || f_11537.player == null || currentLevel != f_11537.level || debris.isEmpty()) return;
      Vec3 cameraPos = event.m_5010();
      int highlightColor = 0xFF000000 | color.m_8768() & 0xFFFFFF;
      VertexConsumer boxes = event.m_5008().m_881(AimAssistComponent.f_3818);
      for (BlockPos pos : debris) {
         BoxHighlightRenderer.draw(event.m_5006(), boxes, cameraPos, new AABB(pos), highlightColor);
      }
      if (!lines.m_8768()) return;

      Camera camera = f_11537.gameRenderer.mainCamera();
      Vec3 start = new Vec3(0.0, 0.0, 0.15)
         .xRot((float)-Math.toRadians(camera.xRot()))
         .yRot((float)-Math.toRadians(camera.yRot()));
      VertexConsumer tracers = event.m_5008().m_881(AimAssistComponent.f_3816);
      for (BlockPos pos : debris) {
         Vec3 target = Vec3.atCenterOf(pos).subtract(cameraPos);
         AimAssistUtils.m_6086(event.m_5006().last(), tracers,
            (float)start.x, (float)start.y, (float)start.z,
            (float)target.x, (float)target.y, (float)target.z, highlightColor);
      }
   }

   private record BlockUpdate(BlockPos pos, boolean isDebris) {}
}
