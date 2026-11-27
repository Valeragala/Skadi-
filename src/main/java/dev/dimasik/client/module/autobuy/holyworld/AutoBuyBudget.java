package dev.dimasik.client.module.autobuy.holyworld;

public final class AutoBuyBudget {
   private Long lastBalance;
   private long reserved;
   private Long rejectedBalance;

   public Long available(Long balance) {
      if (balance != null && balance >= 0L) {
         if (this.rejectedBalance != null) {
            if (this.rejectedBalance.equals(balance)) {
               return 0L;
            }

            this.rejectedBalance = null;
         }

         if (this.lastBalance != null && balance < this.lastBalance) {
            this.reserved = Math.max(0L, this.reserved - (this.lastBalance - balance));
         }

         this.lastBalance = balance;
         return Math.max(0L, balance - this.reserved);
      } else {
         return null;
      }
   }

   public boolean canAfford(Long balance, long cost) {
      Long available = this.available(balance);
      return available != null && cost > 0L && cost <= available;
   }

   public void reserve(long cost) {
      this.reserved = Math.addExact(this.reserved, cost);
   }

   public void release(long cost) {
      this.reserved = Math.max(0L, this.reserved - cost);
   }

   public void reset() {
      this.lastBalance = null;
      this.reserved = 0L;
      this.rejectedBalance = null;
   }

   public void reject(Long balance) {
      this.rejectedBalance = balance;
   }
}

