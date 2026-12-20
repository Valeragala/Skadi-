package dev.dimasik.client.system.bot.client;

import dev.dimasik.client.system.bot.event.BotEvent;
import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotPriority;
import dev.dimasik.client.system.bot.BotLog;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public final class BotEventBus {
   private static final Class<BotEventTarget> TARGET_ANNOTATION = BotEventTarget.class;
   private final Map<Object, List<BotEventBus_MethodData>> preparedObjects = new IdentityHashMap<>();
   public final Map<Class<? extends BotEvent>, List<BotEventBus_MethodData>> registry = new HashMap<>();

   public BotEvent call(BotEvent var1) {
      try {
         List<BotEventBus_MethodData> list = this.registry.get(var1.getClass());
         if (list == null) {
            return var1;
         }

         for (BotEventBus_MethodData methodData : list) {
            try {
               methodData.target().invoke(methodData.source(), var1);
            } catch (Exception var6) {
               BotLog.error(var6);
            }
         }
      } catch (Exception var7) {
         BotLog.error(var7);
      }

      return var1;
   }

   public void prepare(Object var1) {
      if (!this.preparedObjects.containsKey(var1)) {
         List<BotEventBus_MethodData> methods = new ArrayList<>();

         for (Method method : var1.getClass().getDeclaredMethods()) {
            BotEventTarget target = method.getAnnotation(TARGET_ANNOTATION);
            if (target != null && method.getParameterCount() == 1 && BotEvent.class.isAssignableFrom(method.getParameterTypes()[0])) {
               if (!method.canAccess(var1)) {
                  method.setAccessible(true);
               }

               methods.add(new BotEventBus_MethodData(var1, method, target.value()));
            }
         }

         this.preparedObjects.put(var1, List.copyOf(methods));
      }
   }

   public void register(Object var1) {
      this.prepare(var1);

      for (BotEventBus_MethodData data : this.preparedObjects.get(var1)) {
         Class<? extends BotEvent> eventClass = (Class<? extends BotEvent>)data.target().getParameterTypes()[0];
         List<BotEventBus_MethodData> list = this.registry.computeIfAbsent(eventClass, key -> new CopyOnWriteArrayList<>());
         if (!list.contains(data)) {
            list.add(data);
            this.sortListValue(eventClass);
         }
      }
   }

   public void unregister(Object var1) {
      for (List<BotEventBus_MethodData> list : this.registry.values()) {
         list.removeIf(m -> m.source() == var1);
      }
   }

   public void register(Method var1, Object var2) {
      if (var1.getParameterCount() == 1) {
         Class<?> paramType = var1.getParameterTypes()[0];
         if (BotEvent.class.isAssignableFrom(paramType)) {
            BotEventTarget target = var1.getAnnotation(TARGET_ANNOTATION);
            byte priority = target != null ? target.value() : 2;
            BotEventBus_MethodData methodData = new BotEventBus_MethodData(var2, var1, priority);
            if (!methodData.target().canAccess(var2)) {
               methodData.target().setAccessible(true);
            }

            this.registry.computeIfAbsent((Class<? extends BotEvent>)paramType, k -> new CopyOnWriteArrayList<>());
            List<BotEventBus_MethodData> list = this.registry.get(paramType);
            if (!list.contains(methodData)) {
               list.add(methodData);
               this.sortListValue((Class<? extends BotEvent>)paramType);
            }
         }
      }
   }

   public void sortListValue(Class<? extends BotEvent> var1) {
      List<BotEventBus_MethodData> list = this.registry.get(var1);
      if (list != null) {
         CopyOnWriteArrayList<BotEventBus_MethodData> sorted = new CopyOnWriteArrayList<>();

         for (byte b0 : BotPriority.VALUE_ARRAY) {
            for (BotEventBus_MethodData methodData : list) {
               if (methodData.priority() == b0) {
                  sorted.add(methodData);
               }
            }
         }

         this.registry.put(var1, sorted);
      }
   }
}
