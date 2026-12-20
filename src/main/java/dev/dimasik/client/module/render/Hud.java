package dev.dimasik.client.module.render;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.hud.RenderMode;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.hud.HudAppearance;
import dev.dimasik.client.system.hud.AnchoredHudElement;
import dev.dimasik.client.system.hud.KillCardsUtils;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.graphics.TextureSession;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.movement.AirStuckComponent3;
import dev.dimasik.client.system.hud.BotHud;
import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ScreenComponent5;
import java.util.ArrayList;
import java.util.List;
import lombok.Generated;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Hud extends Module {
   private static final EquipmentSlot[] f_18166 = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private final TextureSession.Class_6SoEwLZCu5bs5f6U[] f_18167 = new TextureSession.Class_6SoEwLZCu5bs5f6U[f_18166.length];
   private final TextureSession.Class_6SoEwLZCu5bs5f6U f_18168 = new TextureSession.Class_6SoEwLZCu5bs5f6U();
   private ItemStack f_18169;
   public ItemListSetting f_18170;
   private final SliderSetting f_18171;
   public CheckboxSetting f_18172;
   public CheckboxSetting f_18173;
   private final CheckboxSetting f_18174;
   private final CheckboxSetting f_18175;
   private final ItemListSetting f_18176;
   private final ItemListSetting f_18177;
   private final CheckboxSetting f_18178;
   private final CheckboxSetting f_18179;
   private final MultiChoiceSetting f_18180;
   private final CheckboxSetting f_18290;
   private final CheckboxSetting f_18291;
   private final MultiChoiceSetting watermarkStyle;
   private final MultiChoiceSetting hudAppearance;
   private final MultiChoiceSetting hudShader = HudAppearance.createShaderSetting();
   /** Per-element "Вид ..." settings; reset to "По HUD" whenever the global style is switched. */
   private final List<MultiChoiceSetting> elementAppearances = new ArrayList<>();
   private final AnchoredHudElement armorWidget = new AnchoredHudElement("Броня");
   private final AnchoredHudElement totemWidget = new AnchoredHudElement("Кол-во тотемов");
   private final MultiChoiceSetting f_18181;
   private final SliderSetting f_18182;
   private final MultiChoiceSetting f_18183;
   private final CheckboxSetting f_18184;
   private final CheckboxSetting f_18185;
   private final SliderSetting f_18186;
   private final SliderSetting f_18187;
   private final SliderSetting f_18188;
   private final SliderSetting f_18189;
   private final SliderSetting f_18190;
   private final SliderSetting f_18191;
   private final CheckboxSetting f_18192;
   private AhEvent2<AimAssistEvent> f_18193;
   private BoundedAnimation f_18194;
   private static final String f_18195 = "Hud";
   private static final String f_18196 = "Интерфейс клиента";
   private static final String f_18197 = "Элементы";
   private static final String f_18198 = "Логотип";
   private static final String f_18199 = "Горячие клавиши";
   private static final String f_18200 = "Активные зелья";
   private static final String f_18201 = "Персонал";
   private static final String f_18202 = "Задержки";
   private static final String f_18203 = "Информация о цели";
   private static final String f_18204 = "Кол-во тотемов";
   private static final String f_18205 = "Броня";
   private static final String f_18206 = "Скорость";
   private static final String f_18207 = "Координаты";
   private static final String f_18208 = "Таймер";
   private static final String f_18209 = "Индикатор предметов";
   private static final String f_18210 = "Инвентарь";
   private static final String f_18211 = "PvP помощник";
   private static final String f_18212 = "Уведомления";
   private static final String f_18213 = "Размер";
   private static final float f_18214 = 4.0F;
   private static final String f_18215 = "Свечение";
   private static final String f_18216 = "Размытие";
   private static final String f_18217 = "Стекло";
   private static final String f_18218 = "Показ Перемещения";
   private static final String f_18219 = "От головы";
   private static final String f_18220 = "От полоски";
   private static final String f_18221 = "TargetHUD";
   private static final String f_18222 = "1";
   private static final String f_18223 = "2";
   private static final String f_18292 = "3";
   private static final String f_18293 = "Визуализация предметов";
   private static final String f_18294 = "Золотое здоровье";
   private static final String f_18224 = "Potions";
   private static final String f_18225 = "1";
   private static final String f_18226 = "2";
   private static final String f_18227 = "Количество частиц";
   private static final float f_18228 = 16.0F;
   private static final float f_18229 = 67.0F;
   private static final String f_18230 = "Партиклы цели";
   private static final String f_18231 = "Классика";
   private static final String f_18232 = "Светлячки";
   private static final String f_18233 = "Заменить Скин";
   private static final String f_18234 = "3D модель";
   private static final String f_18235 = "Размер 3D";
   private static final float f_18236 = 0.6F;
   private static final float f_18237 = 0.05F;
   private static final String f_18238 = "Порог брони";
   private static final float f_18239 = 35.0F;
   private static final float f_18240 = 5.0F;
   private static final float f_18241 = 90.0F;
   private static final String f_18242 = "Смена подсказок";
   private static final float f_18243 = 2.5F;
   private static final float f_18244 = 0.5F;
   private static final float f_18245 = 10.0F;
   private static final float f_18246 = 0.5F;
   private static final String f_18247 = "Размер PvP помощника";
   private static final float f_18248 = 0.6F;
   private static final float f_18249 = 0.05F;
   private static final String f_18250 = "Размер лут трекера";
   private static final float f_18251 = 0.6F;
   private static final float f_18252 = 0.05F;
   private static final String f_18253 = "Размер индикатора предметов";
   private static final float f_18254 = 1.9F;
   private static final float f_18255 = 0.6F;
   private static final float f_18256 = 0.05F;
   private static final String f_18257 = "Закрепить хотбар";
   private static final float f_18258 = 15.0F;
   private static final float f_18259 = 0.5F;
   private static final float f_18260 = 0.25F;
   private static final String f_18261 = "Кол-во тотемов";
   private static final float f_18262 = 0.01F;
   private static final float f_18263 = 8.0F;
   private static final float f_18264 = 8.0F;
   private static final float f_18265 = 8.0F;
   private static final float f_18266 = 8.0F;
   private static final float f_18267 = 8.0F;
   private static final float f_18268 = 8.0F;
   private static final float f_18269 = 9.0F;
   private static final float f_18270 = 17.0F;
   private static final float f_18271 = 17.0F;
   private static final String f_18272 = "Броня";
   private static final float f_18273 = 16.0F;
   private static final float f_18274 = 3.0F;
   private static final float f_18275 = 17.0F;
   private static final float f_18276 = 56.0F;
   private static final float f_18277 = 0.5F;
   private static final float f_18278 = 0.5F;
   private static final float f_18279 = 56.0F;
   private static final String f_18280 = "Хотбар";
   private static final String f_18281 = "Индикатор предметов";
   private static final String f_18282 = "PvP помощник";
   private static final String f_18283 = "PvP помощник";
   private static final String f_18284 = "PvP помощник";
   private static final String f_18285 = "Информация о цели";
   private static final String f_18286 = "Информация о цели";
   private static final String f_18287 = "Информация о цели";
   private static final String f_18288 = "Активные зелья";
   private static final String f_18289 = "Информация о цели";

   @Generated
   public SliderSetting m_6156() {
      return this.f_18190;
   }

   @Generated
   public CheckboxSetting m_6157() {
      return this.f_18172;
   }

   @Generated
   public ItemListSetting m_6159() {
      return this.f_18176;
   }

   @Generated
   public SliderSetting m_6160() {
      return this.f_18191;
   }

   @Generated
   public CheckboxSetting m_6162() {
      return this.f_18174;
   }

   @Generated
   public MultiChoiceSetting m_6164() {
      return this.f_18183;
   }

   public float m_6165() {
      return f_18259 + this.f_18171.m_8768() * f_18260;
   }

   public Hud() {
      super(f_18195, f_18196, Category.RENDER);
      this.f_18170 = new ItemListSetting(
         f_18197,
         new ModuleEntry(f_18198, true),
         new ModuleEntry(f_18199, true),
         new ModuleEntry(f_18200, true),
         new ModuleEntry(f_18201, true),
         new ModuleEntry(f_18202, true),
         new ModuleEntry(f_18203, true),
         new ModuleEntry(f_18204, true),
         new ModuleEntry(f_18205, true),
         new ModuleEntry(f_18206, true),
         new ModuleEntry(f_18207, true),
         new ModuleEntry(f_18208, false),
         new ModuleEntry(f_18209, true),
         new ModuleEntry(f_18210, false),
         new ModuleEntry(f_18211, true),
         new ModuleEntry(f_18212, true)
      );
      this.f_18171 = new SliderSetting(f_18213, 1.0F, 1.0F, f_18214).m_828(1.0F);
      this.f_18172 = new CheckboxSetting(f_18215, true) {
         public void m_6155(Boolean var1) {
            super.m_823(var1);
            if (Boolean.TRUE.equals(var1)) {
               Hud.this.f_18174.m_823(false);
            }
         }
      };
      this.f_18173 = new CheckboxSetting(f_18216, false) {
         public void m_6154(Boolean var1) {
            super.m_823(var1);
            if (Boolean.TRUE.equals(var1)) {
               Hud.this.f_18174.m_823(false);
            }
         }
      };
      this.f_18174 = new CheckboxSetting(f_18217, true) {
         public void m_6153(Boolean var1) {
            super.m_823(var1);
            if (Boolean.TRUE.equals(var1)) {
               Hud.this.f_18173.m_823(false);
               Hud.this.f_18172.m_823(false);
            }
         }
      };
      this.f_18175 = new CheckboxSetting(f_18218, true);
      this.f_18176 = HudMode.m_3888();
      this.f_18177 = RenderMode.m_1986();
      this.f_18178 = new CheckboxSetting(f_18219, true);
      this.f_18179 = new CheckboxSetting(f_18220, true);
      this.f_18180 = new MultiChoiceSetting(f_18221, 1, new ModuleEntry(f_18222), new ModuleEntry(f_18223), new ModuleEntry(f_18292),
         new ModuleEntry(HudAppearance.AMBER_TARGET))
         .m_822(() -> this.f_18170.m_7145(f_18289));
      this.f_18290 = new CheckboxSetting(f_18293, true).m_822(() -> this.f_18170.m_7145(f_18289) && this.f_18180.m_7568(f_18292));
      this.f_18291 = new CheckboxSetting(f_18294, true).m_822(() -> this.f_18170.m_7145(f_18289)
         && (this.f_18180.m_7568(f_18292) || this.f_18180.m_7568(HudAppearance.AMBER_TARGET)));
      this.watermarkStyle = new MultiChoiceSetting(
         "Watermark", 5, new ModuleEntry("1"), new ModuleEntry("2"), new ModuleEntry("3"), new ModuleEntry(HudAppearance.PRISM),
         new ModuleEntry(HudAppearance.AMBER),
         new ModuleEntry(HudAppearance.INHERIT), new ModuleEntry(HudAppearance.VOLT), new ModuleEntry(HudAppearance.NEBULA)
      ).m_822(() -> false);
      this.hudAppearance = new MultiChoiceSetting("Вид HUD", new ModuleEntry(HudAppearance.CLASSIC), new ModuleEntry(HudAppearance.PRISM),
         new ModuleEntry(HudAppearance.AMBER_PRESET), new ModuleEntry(HudAppearance.VOLT), new ModuleEntry(HudAppearance.NEBULA)) {
         // Only user picks go through here (config loading selects by name), so a switch makes every element follow it.
         @Override
         public void m_1767(ModuleEntry entry) {
            super.m_1767(entry);
            Hud.this.resetElementAppearances();
         }
      };
      this.f_18181 = new MultiChoiceSetting(f_18224, new ModuleEntry(f_18225), new ModuleEntry(f_18226), new ModuleEntry(HudAppearance.AMBER_POTIONS))
         .m_822(() -> this.f_18170.m_7145(f_18288));
      this.f_18182 = new SliderSetting(f_18227, f_18228, 1.0F, f_18229).m_828(1.0F).m_822(this::m_6174);
      this.f_18183 = new MultiChoiceSetting(f_18230, 1, new ModuleEntry(f_18231), new ModuleEntry(f_18232)).m_822(this::m_6174);
      this.f_18184 = new CheckboxSetting(f_18233, false).m_822(() -> this.f_18170.m_7145(f_18287));
      this.f_18185 = new CheckboxSetting(f_18234, false).m_822(() -> this.f_18170.m_7145(f_18286));
      this.f_18186 = new SliderSetting(f_18235, 1.0F, f_18236, 2.0F).m_828(f_18237).m_822(() -> this.f_18170.m_7145(f_18285) && this.f_18185.m_8768());
      this.f_18187 = new SliderSetting(f_18238, f_18239, f_18240, f_18241).m_828(1.0F).m_822(() -> this.f_18170.m_7145(f_18284));
      this.f_18188 = new SliderSetting(f_18242, f_18243, f_18244, f_18245).m_828(f_18246).m_822(() -> this.f_18170.m_7145(f_18283));
      this.f_18189 = new SliderSetting(f_18247, 1.0F, f_18248, 2.0F).m_828(f_18249).m_822(() -> this.f_18170.m_7145(f_18282));
      this.f_18190 = new SliderSetting(f_18250, 1.0F, f_18251, 2.0F).m_828(f_18252);
      this.f_18191 = new SliderSetting(f_18253, f_18254, f_18255, 2.0F).m_828(f_18256).m_822(() -> this.f_18170.m_7145(f_18281));
      this.f_18192 = new CheckboxSetting(f_18257, false).m_822(() -> this.f_18170.m_7145(f_18280));
      this.f_18193 = this::m_6176;
      this.f_18194 = new BoundedAnimation(0.0F, f_18258);

      for (int var1 = 0; var1 < this.f_18167.length; var1++) {
         this.f_18167[var1] = new TextureSession.Class_6SoEwLZCu5bs5f6U();
      }

      this.m_795(
         this.f_18170,
         this.f_18171,
         this.f_18172,
         this.f_18173,
         this.f_18174,
         this.f_18175,
         this.f_18177,
         this.f_18178,
         this.f_18179,
         this.watermarkStyle,
         this.hudAppearance,
         this.hudShader,
         this.f_18180,
         this.f_18290,
         this.f_18291,
         this.f_18181,
         this.f_18182,
         this.f_18183,
         this.f_18184,
         this.f_18185,
         this.f_18186,
         this.f_18187,
         this.f_18188,
         this.f_18189,
         this.f_18190,
         this.f_18191,
         this.f_18192,
         this.f_18176
      );
   }

   @Generated
   public SliderSetting m_6168() {
      return this.f_18189;
   }

   @Generated
   public MultiChoiceSetting m_6169() {
      return this.f_18180;
   }

   @Generated
   public CheckboxSetting m_6192() {
      return this.f_18290;
   }

   @Generated
   public CheckboxSetting m_6193() {
      return this.f_18291;
   }

   public MultiChoiceSetting watermarkStyle() {
      return this.watermarkStyle;
   }

   public MultiChoiceSetting hudShader() {
      return this.hudShader;
   }

   public MultiChoiceSetting hudAppearance() {
      return this.hudAppearance;
   }

   public void registerElementAppearance(MultiChoiceSetting appearance) {
      this.elementAppearances.add(appearance);
   }

   private void resetElementAppearances() {
      this.watermarkStyle.m_1766(HudAppearance.INHERIT);
      for (MultiChoiceSetting appearance : this.elementAppearances) {
         appearance.m_1766(HudAppearance.INHERIT);
      }
   }

   public AnchoredHudElement armorWidget() {
      return this.armorWidget;
   }

   public AnchoredHudElement totemWidget() {
      return this.totemWidget;
   }

   @Generated
   public CheckboxSetting m_6170() {
      return this.f_18179;
   }

   @Generated
   public SliderSetting m_6171() {
      return this.f_18187;
   }

   @Override
   public void m_732() {
      DimasikClient.m_9057().m_9049().m_2808().m_5374();
   }

   @Generated
   public CheckboxSetting m_6172() {
      return this.f_18185;
   }

   public boolean m_6174() {
      return this.f_18178.m_8768() || this.f_18179.m_8768();
   }

   @Generated
   public CheckboxSetting m_6175() {
      return this.f_18192;
   }

   public void m_6176(AimAssistEvent var1) {
      this.armorWidget.clearBounds();
      this.totemWidget.clearBounds();
      // The Nebula armour plate can be dragged like any other element; the other styles stay pinned above the hotbar.
      this.armorWidget.setFree(this.armorWidget.usesNebula());
      if (BotHud.player() != null) {
         if (this.f_18170.m_7145(f_18261)) {
            boolean var2 = (
                  f_11537.gui.screen() != null && f_11537.gui.screen() instanceof ChatScreen || totemCount() > 0
               )
               && !BotHud.player().isCreative();
            this.f_18194.m_9283(var2 ? 1.0F : 0.0F);
            float var3 = this.f_18194.m_9288();
            if (var3 > f_18262) {
               if (this.f_18169 == null) {
                  this.f_18169 = Items.TOTEM_OF_UNDYING.getDefaultInstance();
               }

               float var4 = f_11537.getWindow().getGuiScale();
               if (this.totemWidget.usesAmber()) {
                  this.renderAmberTotem(var3, var4);
               } else if (this.totemWidget.usesVolt()) {
                  this.renderVoltTotem(var3, var4);
               } else if (this.totemWidget.usesNebula()) {
                  this.renderNebulaTotem(var3, var4);
               } else {
                  float var5 = (f_11537.getWindow().getGuiScaledWidth() / 2 - 8 + (f_18263 - f_18264 * var3)) * var4;
                  float var6 = (f_11537.getWindow().getGuiScaledHeight() - 58 + (f_18265 - f_18266 * var3)) * var4;
                  float var7 = var5 + f_18267 * var3 * var4;
                  float var8 = var6 + f_18268 * var3 * var4;
                  AimbotComponent5.m_4862(var7, var8);
                  ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588());

                  try {
                     float size = 16.0F * var3 * var4;
                     float padding = this.totemWidget.usesPrism() ? 2.0F * var4 : 0.0F;
                     this.totemWidget.setPanelBounds(var5 - padding, var6 - padding, size + padding * 2.0F, size + padding * 2.0F, var7, var8);
                     if (this.totemWidget.usesPrism() || HudAppearance.hasShader()) {
                        HudAppearance.drawPanel(var5 - padding, var6 - padding, size + padding * 2.0F, size + padding * 2.0F,
                           4.0F * var4, false, var3);
                     }
                     ArrowsUtils2.m_5197(this.f_18169, var5, var6, var3 * var4, false, this.f_18168);
                     String var9 = totemCount() + "";
                     int var10 = Math.max(7, Math.round(f_18269 * var3 * var4));
                     float var11 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var9, var10);
                     ArrowsUtils2.m_5186(
                        ArmorDurabilityUtils.m_9588(), var9, var5 + f_18270 * var3 * var4 - var11, var6 + f_18271 * var3 * var4 - var10, var10, -1
                     );
                  } finally {
                     ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588());
                     AimbotComponent5.m_4831();
                  }
               }
            }
         }

         if (this.f_18170.m_7145(f_18272)) {
            if (this.armorWidget.usesAmber()) {
               this.renderAmberArmor();
               return;
            }
            if (this.armorWidget.usesVolt()) {
               this.renderVoltArmor();
               return;
            }
            if (this.armorWidget.usesNebula()) {
               this.renderNebulaArmor();
               return;
            }
            float var21 = f_18273;
            float var22 = f_18274;
            int var23 = f_11537.getWindow().getGuiScaledWidth() / 2;
            int var24 = f_11537.getWindow().getGuiScaledHeight();
            if (BotHud.player().isCreative()) {
               var24 = (int)(var24 + f_18275);
            }

            float var25 = f_11537.getWindow().getGuiScale();
            float var26 = (var23 + 74 - (f_18166.length - 1) * (var21 + var22)) * var25;
            float var27 = (var23 + 74 + var21) * var25;
            float var28 = (var24 - f_18276) * var25;
            float anchorX = (var26 + var27) * f_18277;
            float anchorY = var28 + var21 * var25 * f_18278;
            AimbotComponent5.m_4862(anchorX, anchorY);
            ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588());

            try {
               boolean prism = this.armorWidget.usesPrism();
               boolean hasArmor = false;
               for (EquipmentSlot slot : f_18166) {
                  hasArmor |= !BotHud.player().getItemBySlot(slot).isEmpty();
               }
               float padding = prism ? 2.0F * var25 : 0.0F;
               if (hasArmor || prism && f_11537.gui.screen() instanceof ChatScreen) {
                  float x = var26 - padding;
                  float y = var28 - padding;
                  float width = var27 - var26 + padding * 2.0F;
                  float height = var21 * var25 + padding * 2.0F;
                  this.armorWidget.setPanelBounds(x, y, width, height, anchorX, anchorY);
                  if (prism || HudAppearance.hasShader()) {
                     HudAppearance.drawPanel(x, y, width, height, 4.0F * var25, false);
                  }
               }
               for (int var29 = 0; var29 < f_18166.length; var29++) {
                  ItemStack var30 = BotHud.player().getItemBySlot(f_18166[var29]);
                  if (!var30.isEmpty()) {
                     float var12 = (var23 + 74 - var29 * (var21 + var22)) * var25;
                     float var13 = (var24 - f_18279) * var25;
                     ArrowsUtils2.m_5197(var30, var12, var13, var25, true, this.f_18167[var29]);
                  }
               }
            } finally {
               ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588());
               AimbotComponent5.m_4831();
            }
         }
      }
   }

   private int totemCount() {
      if (!BotHud.viewingBot()) return AirStuckComponent3.m_7078(Items.TOTEM_OF_UNDYING);
      var inventory = BotHud.player().getInventory();
      int count = 0;
      for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
      }
      return count;
   }

   private void renderAmberTotem(float opacity, float scale) {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      String count = "×" + totemCount();
      int size = Math.round(10.0F * scale);
      float width = 25.0F * scale + AimbotComponent5.m_4847(font, count, size);
      float height = 19.0F * scale;
      float hudScale = KillCardsUtils.m_8354();
      float desiredX = (f_11537.getWindow().getGuiScaledWidth() / 2.0F + 96.0F) * scale;
      float x = Math.max(0.0F, Math.min(desiredX, f_11537.getWindow().getScreenWidth() - width * hudScale - 2.0F * scale));
      float y = (f_11537.getWindow().getGuiScaledHeight() - 22.0F) * scale;
      if (x < desiredX) {
         y -= 22.0F * scale;
      }
      this.totemWidget.setPanelBounds(x, y, width, height, x, y);
      AimbotComponent5.m_4862(x, y);
      AimbotComponent5.m_4864(255.0F * opacity);
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.Style.AMBER.drawPanel(x, y, width, height, 0.0F, false);
         ArrowsUtils2.m_5197(this.f_18169, x + 3.0F * scale, y + 1.5F * scale, scale, false, this.f_18168);
         ArrowsUtils2.m_5186(font, count, x + 20.0F * scale, y + 4.0F * scale, size, HudAppearance.AMBER_TEXT);
      } finally {
         ArrowsUtils2.m_5193(font);
         AimbotComponent5.m_4844();
         AimbotComponent5.m_4831();
      }
   }

   private void renderVoltTotem(float opacity, float scale) {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      String count = Integer.toString(totemCount());
      int size = Math.round(13.0F * scale);
      int markSize = Math.round(10.0F * scale);
      float countWidth = AimbotComponent5.m_4847(font, count, size);
      float markWidth = AimbotComponent5.m_4847(font, "x", markSize);
      float height = HudAppearance.VOLT_CHIP * scale;
      float width = 36.0F * scale + markWidth + countWidth;
      float hudScale = KillCardsUtils.m_8354();
      float desiredX = (f_11537.getWindow().getGuiScaledWidth() / 2.0F + 96.0F) * scale;
      float x = Math.max(0.0F, Math.min(desiredX, f_11537.getWindow().getScreenWidth() - width * hudScale - 2.0F * scale));
      float y = (f_11537.getWindow().getGuiScaledHeight() - 2.0F - HudAppearance.VOLT_CHIP) * scale;
      if (x < desiredX) {
         y -= (HudAppearance.VOLT_CHIP + 3.0F) * scale;
      }
      float center = y + height * 0.5F;
      this.totemWidget.setPanelBounds(x, y, width, height, x, y);
      AimbotComponent5.m_4862(x, y);
      AimbotComponent5.m_4864(255.0F * opacity);
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.drawVoltChip(x, y, width, height, 1.0F);
         ArrowsUtils2.m_5197(this.f_18169, x + 6.0F * scale, center - 8.0F * scale, scale, false, this.f_18168);
         float textX = x + 26.0F * scale;
         ArrowsUtils2.m_5186(font, "x", textX, center - markSize * 0.5F, markSize, HudAppearance.VOLT_MUTED);
         ArrowsUtils2.m_5186(font, count, textX + markWidth + 2.0F * scale, center - size * 0.5F - 0.5F * scale, size, HudAppearance.VOLT_TEXT);
      } finally {
         ArrowsUtils2.m_5193(font);
         AimbotComponent5.m_4844();
         AimbotComponent5.m_4831();
      }
   }

   private void renderNebulaTotem(float opacity, float scale) {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      String count = Integer.toString(totemCount());
      int size = Math.round(13.0F * scale);
      float countWidth = AimbotComponent5.m_4847(font, count, size);
      float height = 24.0F * scale;
      float width = 34.0F * scale + countWidth;
      float hudScale = KillCardsUtils.m_8354();
      float desiredX = (f_11537.getWindow().getGuiScaledWidth() / 2.0F + 96.0F) * scale;
      float x = Math.max(0.0F, Math.min(desiredX, f_11537.getWindow().getScreenWidth() - width * hudScale - 2.0F * scale));
      float y = (f_11537.getWindow().getGuiScaledHeight() - 26.0F) * scale;
      if (x < desiredX) {
         y -= 28.0F * scale;
      }
      float center = y + height * 0.5F;
      this.totemWidget.setPanelBounds(x, y, width, height, x, y);
      AimbotComponent5.m_4862(x, y);
      AimbotComponent5.m_4864(255.0F * opacity);
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.drawNebulaChip(x, y, width, height, 1.0F);
         ArrowsUtils2.m_5197(this.f_18169, x + 6.0F * scale, center - 8.0F * scale, scale, false, this.f_18168);
         ArrowsUtils2.m_5186(font, count, x + 26.0F * scale, center - size * 0.5F - 0.5F * scale, size, HudAppearance.NEBULA_TEXT);
      } finally {
         ArrowsUtils2.m_5193(font);
         AimbotComponent5.m_4844();
         AimbotComponent5.m_4831();
      }
   }

   private void renderNebulaArmor() {
      boolean visible = f_11537.gui.screen() instanceof ChatScreen;
      for (EquipmentSlot slot : f_18166) {
         visible |= !BotHud.player().getItemBySlot(slot).isEmpty();
      }
      if (!visible) {
         return;
      }
      // Compact strip: items drawn at 3/4 size with a hairline durability bar under each.
      float scale = f_11537.getWindow().getGuiScale();
      float itemScale = 0.75F * scale;
      float item = 16.0F * itemScale;
      float cell = 13.0F * scale;
      float gap = 2.0F * scale;
      float pad = 4.0F * scale;
      float width = cell * f_18166.length + gap * (f_18166.length - 1) + pad * 2.0F;
      float height = 18.0F * scale;
      // First placement: centred above the hotbar, where the pinned styles sit.
      float hudScale = KillCardsUtils.m_8354();
      float defaultX = (f_11537.getWindow().getScreenWidth() - width * hudScale) / 2.0F;
      float defaultY = (f_11537.getWindow().getGuiScaledHeight() - 55.0F) * scale - height * hudScale;
      this.armorWidget.placeFree(defaultX, defaultY, width, height);
      float x = this.armorWidget.m_3998();
      float y = this.armorWidget.m_3999();
      AimbotComponent5.m_4862(x, y);
      ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588());
      try {
         HudAppearance.drawNebula(x, y, width, height, 6.0F * scale, 1.0F);
         float barY = y + height - 3.5F * scale;
         float barHeight = 1.5F * scale;
         for (int i = 0; i < f_18166.length; i++) {
            ItemStack stack = BotHud.player().getItemBySlot(f_18166[i]);
            float left = x + pad + i * (cell + gap);
            if (stack.isEmpty()) {
               ArrowsUtils2.m_5199(left + cell / 2.0F - 1.5F * scale, y + 6.0F * scale, 3.0F * scale, 3.0F * scale, 1.5F * scale,
                  HudAppearance.NEBULA_TRACK);
               HudAppearance.drawNebulaBar(left + 1.5F * scale, barY, cell - 3.0F * scale, barHeight, 0.0F);
               continue;
            }
            ArrowsUtils2.m_5197(stack, left + (cell - item) / 2.0F, y + 2.0F * scale, itemScale, false, this.f_18167[i]);
            float ratio = stack.isDamageableItem()
               ? Math.clamp(1.0F - (float) stack.getDamageValue() / Math.max(1, stack.getMaxDamage()), 0.0F, 1.0F) : 1.0F;
            if (ratio < 0.3F) {
               HudAppearance.drawNebulaBar(left + 1.5F * scale, barY, cell - 3.0F * scale, barHeight, ratio,
                  HudAppearance.NEBULA_WARN, HudAppearance.NEBULA_WARN);
            } else {
               HudAppearance.drawNebulaBar(left + 1.5F * scale, barY, cell - 3.0F * scale, barHeight, ratio);
            }
         }
      } finally {
         ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588());
         AimbotComponent5.m_4831();
      }
   }

   private void renderVoltArmor() {
      boolean visible = f_11537.gui.screen() instanceof ChatScreen;
      for (EquipmentSlot slot : f_18166) {
         visible |= !BotHud.player().getItemBySlot(slot).isEmpty();
      }
      if (!visible) {
         return;
      }
      float scale = f_11537.getWindow().getGuiScale();
      float cell = 20.0F * scale;
      float gap = 3.0F * scale;
      float pad = 5.0F * scale;
      float width = cell * f_18166.length + gap * (f_18166.length - 1) + pad * 2.0F;
      float height = 28.0F * scale;
      float center = f_11537.getWindow().getScreenWidth() / 2.0F;
      float x = center - width / 2.0F;
      float bottom = (f_11537.getWindow().getGuiScaledHeight() - 55.0F) * scale;
      float anchorY = bottom - height * KillCardsUtils.m_8354() / 2.0F;
      float y = anchorY - height / 2.0F;
      this.armorWidget.setPanelBounds(x, y, width, height, center, anchorY);
      AimbotComponent5.m_4862(center, anchorY);
      ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588());
      try {
         HudAppearance.drawVolt(x, y, width, height, 0.0F, 1.0F);
         for (int i = 0; i < f_18166.length; i++) {
            // Helmet on the left, boots on the right — reading order instead of the vanilla slot order.
            ItemStack stack = BotHud.player().getItemBySlot(f_18166[i]);
            float left = x + pad + i * (cell + gap);
            float barY = y + height - 6.0F * scale;
            if (stack.isEmpty()) {
               ArrowsUtils2.m_5199(left + cell / 2.0F - 2.0F * scale, y + 10.0F * scale, 4.0F * scale, 4.0F * scale, 2.0F * scale,
                  HudAppearance.VOLT_TRACK);
               HudAppearance.drawVoltBar(left + 2.0F * scale, barY, cell - 4.0F * scale, 2.0F * scale, 0.0F, HudAppearance.VOLT_TRACK);
               continue;
            }
            ArrowsUtils2.m_5197(stack, left + (cell - 16.0F * scale) / 2.0F, y + 3.0F * scale, scale, false, this.f_18167[i]);
            float ratio = stack.isDamageableItem()
               ? Math.clamp(1.0F - (float) stack.getDamageValue() / Math.max(1, stack.getMaxDamage()), 0.0F, 1.0F) : 1.0F;
            int tone = ratio < 0.3F ? HudAppearance.VOLT_WARN : HudAppearance.VOLT_ACCENT;
            HudAppearance.drawVoltBar(left + 2.0F * scale, barY, cell - 4.0F * scale, 2.0F * scale, ratio, tone);
         }
      } finally {
         ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588());
         AimbotComponent5.m_4831();
      }
   }

   private void renderAmberArmor() {
      boolean visible = f_11537.gui.screen() instanceof ChatScreen;
      for (EquipmentSlot slot : f_18166) {
         visible |= !BotHud.player().getItemBySlot(slot).isEmpty();
      }
      if (!visible) {
         return;
      }
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      float scale = f_11537.getWindow().getGuiScale();
      float cell = 23.0F * scale;
      float width = cell * f_18166.length + 8.0F * scale;
      float height = 30.0F * scale;
      float center = f_11537.getWindow().getScreenWidth() / 2.0F;
      float x = center - width / 2.0F;
      float bottom = (f_11537.getWindow().getGuiScaledHeight() - 55.0F) * scale;
      float anchorY = bottom - height * KillCardsUtils.m_8354() / 2.0F;
      float y = anchorY - height / 2.0F;
      this.armorWidget.setPanelBounds(x, y, width, height, center, anchorY);
      AimbotComponent5.m_4862(center, anchorY);
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.Style.AMBER.drawPanel(x, y, width, height, 0.0F, false);
         int size = Math.round(8.0F * scale);
         for (int i = 0; i < f_18166.length; i++) {
            ItemStack stack = BotHud.player().getItemBySlot(f_18166[i]);
            float left = x + 4.0F * scale + i * cell;
            if (i > 0) {
               ArrowsUtils2.m_5199(left, y + 5.0F * scale, scale * 0.5F, 20.0F * scale, 0.0F, HudAppearance.AMBER_TRACK);
            }
            if (!stack.isEmpty()) {
               ArrowsUtils2.m_5197(stack, left + (cell - 16.0F * scale) / 2.0F, y + scale, scale, false, this.f_18167[i]);
            }
            float ratio = stack.isEmpty() ? 0.0F : stack.isDamageableItem()
               ? Math.clamp(1.0F - (float) stack.getDamageValue() / Math.max(1, stack.getMaxDamage()), 0.0F, 1.0F) : 1.0F;
            String value = stack.isEmpty() ? "—" : Math.round(ratio * 100.0F) + "%";
            int tone = stack.isEmpty() ? HudAppearance.AMBER_MUTED : ratio < 0.3F ? HudAppearance.AMBER_CORAL : HudAppearance.AMBER_MINT;
            float textWidth = AimbotComponent5.m_4847(font, value, size);
            ArrowsUtils2.m_5186(font, value, left + (cell - textWidth) / 2.0F, y + 16.0F * scale, size, tone);
            float trackWidth = cell - 6.0F * scale;
            ArrowsUtils2.m_5199(left + 3.0F * scale, y + 25.0F * scale, trackWidth, scale, 0.0F, HudAppearance.AMBER_TRACK);
            if (ratio > 0.0F) {
               ArrowsUtils2.m_5199(left + 3.0F * scale, y + 25.0F * scale, trackWidth * ratio, scale, 0.0F, tone);
            }
         }
      } finally {
         ArrowsUtils2.m_5193(font);
         AimbotComponent5.m_4831();
      }
   }

   @Generated
   public ItemListSetting m_6177() {
      return this.f_18170;
   }

   @Generated
   public SliderSetting m_6179() {
      return this.f_18171;
   }

   @Override
   public List<Setting<?>> m_784() {
      return List.of(this.f_18170, this.hudAppearance, this.hudShader, this.f_18171, this.f_18172, this.f_18173, this.f_18174);
   }

   @Generated
   public CheckboxSetting m_6180() {
      return this.f_18178;
   }

   @Generated
   public CheckboxSetting m_6181() {
      return this.f_18184;
   }

   @Override
   public void m_778() {
      try {
         DimasikClient.m_9057().m_9049().m_2812().m_1249();
      } catch (Throwable var2) {
      }

      DimasikClient.m_9057().m_9049().m_2808().m_5369();
   }

   @Generated
   public ItemListSetting m_6182() {
      return this.f_18177;
   }

   @Generated
   public MultiChoiceSetting m_6184() {
      return this.f_18181;
   }

   @Generated
   public CheckboxSetting m_6185() {
      return this.f_18173;
   }

   @Generated
   public SliderSetting m_6186() {
      return this.f_18182;
   }

   @Generated
   public CheckboxSetting m_6188() {
      return this.f_18175;
   }

   @Generated
   public SliderSetting m_6189() {
      return this.f_18188;
   }

   @Generated
   public SliderSetting m_6191() {
      return this.f_18186;
   }
}
