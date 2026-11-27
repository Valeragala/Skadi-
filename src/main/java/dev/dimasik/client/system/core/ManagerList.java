package dev.dimasik.client.system.core;


import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ManagerList extends CopyOnWriteArrayList<ClientActionState> {
   public List<String> m_8351() {
      ArrayList var1 = new ArrayList();

      for (ClientActionState var3 : this) {
         var1.add(ManagerUtils.f_5178.get(var3.m_8326()));
      }

      return var1;
   }
}
