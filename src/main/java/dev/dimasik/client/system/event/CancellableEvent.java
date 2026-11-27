package dev.dimasik.client.system.event;


public abstract class CancellableEvent implements ClientEvent, Cancellable {
   private boolean f_3030;

   @Override
   public boolean m_1581() {
      return this.f_3030;
   }

   @Override
   public void m_1582(boolean var1) {
      this.f_3030 = var1;
   }
}
