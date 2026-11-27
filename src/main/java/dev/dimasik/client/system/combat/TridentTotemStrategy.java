package dev.dimasik.client.system.combat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;

final class TridentTotemStrategy extends AutoTotemStrategy {
   @Override
   public boolean m_1753() {
      return this.f_34675.isTridentProtectionEnabled() && isTridentNearby(f_11537.level, f_11537.player);
   }

   static boolean isTridentNearby(ClientLevel level, LocalPlayer player) {
      return !level.getEntitiesOfClass(ThrownTrident.class, player.getBoundingBox().inflate(5.0),
         trident -> trident.isAlive() && trident.getOwner() != player && trident.getDeltaMovement().lengthSqr() > 0.1
      ).isEmpty();
   }
}
