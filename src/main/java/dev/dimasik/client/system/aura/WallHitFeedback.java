package dev.dimasik.client.system.aura;

/** Tracks a bounded observation window without postponing it on repeated attacks. */
public final class WallHitFeedback {
   private int targetId = -1;
   private int attackerId = -1;
   private long startedAt;
   private long lastWarning;
   private boolean pending;
   private boolean warned;

   public void attempted(int targetId, int attackerId, long now) {
      if (this.pending && this.targetId == targetId && this.attackerId == attackerId) return;
      this.targetId = targetId;
      this.attackerId = attackerId;
      this.startedAt = now;
      this.pending = true;
   }

   public void damage(int targetId, int attackerId, int directId) {
      if (this.pending && this.targetId == targetId && this.attackerId == attackerId
            && this.attackerId == directId) {
         this.pending = false;
      }
   }

   public boolean shouldReport(int currentTargetId, long now) {
      if (this.targetId != currentTargetId) {
         this.pending = false;
      }
      if (!this.pending || now - this.startedAt < 3_000_000_000L) return false;
      this.pending = false;
      if (this.warned && now - this.lastWarning < 10_000_000_000L) return false;
      this.lastWarning = now;
      this.warned = true;
      return true;
   }

   public void reset() {
      this.targetId = -1;
      this.attackerId = -1;
      this.pending = false;
      this.warned = false;
   }
}
