package dev.dimasik.client.system.combat;


import dev.dimasik.client.DimasikClient;

public class AutoTotemComponent {
   private int f_25015 = 0;

   public void m_7442() {
      this.f_25015 = DimasikClient.m_9057().m_9052().m_6340().m_1750();
   }

   public boolean m_7443(int var1) {
      return DimasikClient.m_9057().m_9052().m_6340().m_1750() - this.f_25015 >= var1;
   }
}
