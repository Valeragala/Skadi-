package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.core.AutoJoinerProfile;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.integration.VoiceChatUtils;
import dev.dimasik.client.system.movement.AirStuckComponent2;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.Generated;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import org.joml.Vector2f;

public class ItemComponent extends AutoJoinerProfile {
   private final Queue<String> f_3809 = new ConcurrentLinkedQueue<>();
   private int f_3810 = 0;
   private final Vector2f f_3811 = new Vector2f();
   private final AhEvent2<AhEvent3> f_3812 = this::m_1748;
   private final AhEvent2<AntiServerSwapEvent> f_3813 = this::m_1749;

   public void m_1748(AhEvent3 var1) {
      VoiceChatUtils.m_7169();
      this.f_3811.y = this.f_3811.x;
      this.f_3811.x = f_11537.player.getXRot();
      this.f_3810++;

      String var2;
      while ((var2 = this.f_3809.poll()) != null) {
         AiTesterUtils.m_6731(var2);
      }
   }

   public void m_1749(AntiServerSwapEvent var1) {
      if (var1.m_5619() instanceof ServerboundSetCarriedItemPacket var2) {
         AirStuckComponent2.m_2123(var2.getSlot());
      }
   }

   @Generated
   public int m_1750() {
      return this.f_3810;
   }

   @Generated
   public Vector2f m_1751() {
      return this.f_3811;
   }

   @Generated
   public Queue<String> m_1752() {
      return this.f_3809;
   }
}
