package dev.dimasik.client.system.combat.systemaim;

import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.system.core.ModuleEntry;

import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public abstract class AimMode {
   private final String text;

   protected AimMode(String text2) {
      this.text = text2;
   }

   public double getDouble() {
      return 15.0;
   }

   public abstract void update();

   public abstract void update2();

   public abstract double[] getDoubleArrayByEntity(Entity entity2);

   public abstract double[] getDoubleArrayByDoubleLongDoubleDoubleDoubleDoubleDoubleLongPlayerEntityDouble(
      double value, long time, double value2, double value3, double value4, double value5, double value6, long time2, Player playerEntity, double value7
   );

   private static Boolean getBooleanByStringListSetting(String text, MultiChoiceSetting listSetting) {
      return text.equals(listSetting.m_7564().m_1181());
   }

   public String getText() {
      return this.text;
   }

   public List<Setting<?>> getList() {
      return Collections.emptyList();
   }

   public void onStringListSetting(String text, MultiChoiceSetting listSetting) {
      for (Setting setting : this.getList()) {
         setting.m_822(() -> AimMode.getBooleanByStringListSetting(text, listSetting));
      }
   }

   public abstract void onDoubleLongEntity(double value, long time, Entity entity2);

   public abstract double getDouble2();
}
