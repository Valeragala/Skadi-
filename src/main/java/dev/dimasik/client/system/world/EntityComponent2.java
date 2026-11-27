package dev.dimasik.client.system.world;

import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.core.AutoJoinerProfile;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.graphics.ResourceData;
import dev.dimasik.client.system.graphics.TextureComponent4;
import dev.dimasik.client.system.visual.HatsMode;
import dev.dimasik.client.system.visual.WingsLayerUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

public final class EntityComponent2 extends AutoJoinerProfile {
   private final Map<UUID, TextureComponent4> f_2212 = new HashMap<>();
   private final Map<UUID, ResourceData> f_2213 = new HashMap<>();
   private final AhEvent2<AhEvent3> f_2214 = this::m_1386;
   private final AhEvent2<AimAssistEvent3> f_2215 = this::m_1385;
   private static final float f_2216 = 0.01F;

   private ResourceData m_1384(Player var1) {
      ResourceData var2 = WingsLayerUtils.m_8477(var1, HatsMode.PETS);
      return var2 != null && var2.attach().m_3629() ? var2 : null;
   }

   private void m_1385(AimAssistEvent3 var1) {
      if (f_11537.level != null) {
         for (Player var3 : f_11537.level.players()) {
            if (var3 != null && !var3.isRemoved() && this.m_1387(var3)) {
               TextureComponent4 var4 = this.f_2212.get(var3.getUUID());
               ResourceData var5 = this.f_2213.get(var3.getUUID());
               if (var4 != null && var5 != null) {
                  float var6 = f_11537.player != null && var3.getUUID().equals(f_11537.player.getUUID()) ? WingsLayerUtils.m_8519() : 1.0F;
                  if (!(var6 < f_2216)) {
                     var4.m_7053(var1.m_5006(), var1.m_5008(), var1.m_5010(), var1.m_5004(), var5, var6);
                  }
               }
            }
         }
      }
   }

   private void m_1386(AhEvent3 var1) {
      if (f_11537.level == null) {
         this.f_2212.values().forEach(TextureComponent4::m_7045);
         this.f_2212.clear();
         this.f_2213.clear();
      } else {
         HashSet var2 = new HashSet();

         for (Player var4 : f_11537.level.players()) {
            if (var4 != null && !var4.isRemoved() && this.m_1387(var4)) {
               ResourceData var5 = this.m_1384(var4);
               if (var5 != null) {
                  var2.add(var4.getUUID());
                  this.f_2213.put(var4.getUUID(), var5);
                  this.f_2212.computeIfAbsent(var4.getUUID(), var0 -> new TextureComponent4()).m_7054(var4);
               }
            }
         }

         this.f_2212.entrySet().removeIf(var2x -> {
            if (var2.contains(var2x.getKey())) {
               return false;
            }

            var2x.getValue().m_7045();
            this.f_2213.remove(var2x.getKey());
            return true;
         });
      }
   }

   private boolean m_1387(Player var1) {
      return WingsLayerUtils.m_8489(var1, f_11537);
   }
}
