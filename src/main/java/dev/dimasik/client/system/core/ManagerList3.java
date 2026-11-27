package dev.dimasik.client.system.core;


import java.util.concurrent.CopyOnWriteArrayList;

public class ManagerList3 extends CopyOnWriteArrayList<String> {
   public boolean m_5020(String var1) {
      return var1 != null && this.stream().anyMatch(var1::equalsIgnoreCase);
   }
}
