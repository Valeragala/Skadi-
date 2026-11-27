package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.core.AutoJoinerProfile;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AiAimbotEvent;
import dev.dimasik.client.system.event.AntiServerSwapEvent;

import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;

public class PvComponent3 extends AutoJoinerProfile {
   public static final ElapsedTimer f_15352 = new ElapsedTimer();
   public static final ElapsedTimer f_15353 = new ElapsedTimer();
   public static long f_15354;
   public static int f_15355;
   public static boolean f_15356;
   private final AhEvent2<AiAimbotEvent> f_15357 = this::m_5381;
   private final AhEvent2<AntiServerSwapEvent> f_15358 = this::m_5382;
   private static final double f_15359 = 5000.0;
   private static final double f_15360 = 180.0;
   private static final String f_15361 = "w ";

   private void m_5381(AiAimbotEvent var1) {
      if (f_15353.m_4458(f_15359) || f_15356 && f_15353.m_4458(f_15360)) {
         AimbotUtils.m_1295(new ServerboundCommandSuggestionPacket(1337, f_15361));
         f_15354 = System.currentTimeMillis();
         f_15352.m_4459();
         f_15353.m_4459();
         f_15356 = false;
      }
   }

   private void m_5382(AntiServerSwapEvent var1) {
      if (var1.m_5619() instanceof ClientboundCommandSuggestionsPacket var2 && var2.id() == 1337) {
         f_15355 = Math.clamp(System.currentTimeMillis() - f_15354, 0, 1000);
         f_15356 = true;
      }
   }
}
