package dev.dimasik.client.module.misc;

import dev.dimasik.client.system.inventory.ItemUseNotice;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.inventory.HoldBindTracker;
import dev.dimasik.client.system.render.ItemAreaPreview;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.inventory.ItemShortcut;
import dev.dimasik.client.system.inventory.FuntimeItemPosition;
import dev.dimasik.client.system.inventory.ItemUseCoordinator;
import dev.dimasik.client.system.inventory.ItemUseQuietPeriod;
import dev.dimasik.client.system.combat.PvEvent;
import dev.dimasik.client.system.feature.AutoBuyComponent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.graphics.TextureComponent2;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import dev.dimasik.client.module.misc.SwapSettings;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import org.joml.Vector2f;

public class FuntimeHelper extends Module {
   private final IntegerSetting f_284;
   private final IntegerSetting f_285;
   private final IntegerSetting f_286;
   private final IntegerSetting f_287;
   private final IntegerSetting f_288;
   private final IntegerSetting f_289;
   private final IntegerSetting f_290;
   private final IntegerSetting f_291;
   private final IntegerSetting f_292;
   private final IntegerSetting f_293;
   private final IntegerSetting f_294;
   private final IntegerSetting f_295;
   private final IntegerSetting f_296;
   private final IntegerSetting f_297;
   private final CheckboxSetting f_298;
   private final CheckboxSetting f_299;
   private final CheckboxSetting previewSetting;
   private final SliderSetting previewDelaySetting;
   private final ColorSetting previewColorSetting;
   private final List<FuntimeHelper.HelperBind> helperBinds = new ArrayList<>();
   private final HoldBindTracker bindTracker = new HoldBindTracker();
   private final Queue<Map<BlockPos, BlockState>> f_300;
   private final Queue<TextureComponent2.ALB47PXWjX8QyH9A> f_301;
   private final Map<BlockPos, FuntimeHelper.hx5TQ16nieqnZGWW> f_302;
   private final List<FuntimeItemPosition> f_303;
   private final List<FuntimeItemPosition> f_304;
   private final Map<String, ItemStack> f_305;
   private FuntimeHelper.Class_8A3kF0GGDuXjlLnz f_307;
   private FuntimeHelper.zM4WsibcbRaabe1r f_308;
   private int f_310;
   private int f_311;
   private boolean f_312;
   private boolean inventoryInputPaused;
   private LocalPlayer usePlayer;
   private int useHotbarSlot = -1;
   private ItemStack displacedStack = ItemStack.EMPTY;
   private ItemStack requestedStack = ItemStack.EMPTY;
   private boolean startedUsingItem;
   private boolean performingHelperUse;
   private final ItemUseQuietPeriod actionQuietPeriod = new ItemUseQuietPeriod();
   private final AhEvent2<PvEvent> acceptedActionListener = this::observeAction;
   private final AhEvent2<AuraEvent2> useInputListener = new AhEvent2<>() {
      @Override
      public void m_1781(AuraEvent2 event) {
         pauseInventoryInput(event);
      }

      @Override
      public int m_1780() {
         // Apply after movement modules so the swap sees the stopped input.
         return Integer.MIN_VALUE;
      }
   };
   private final AhEvent2<AhEvent3> f_313;
   private final AhEvent2<AhEvent> f_314;
   private final AhEvent2<AntiServerSwapEvent> f_315;
   private final AhEvent2<AimAssistEvent> f_316;
   private final AhEvent2<AimAssistEvent3> previewListener;
   private static final String f_317 = "Funtime Helper";
   private static final String f_318 = "Помощник для сервера Funtime";
   private static final String f_319 = "Кнопка явной пыли";
   private static final String f_320 = "Кнопка дезориентация";
   private static final String f_321 = "Кнопка снежка заморозки";
   private static final String f_322 = "Кнопка пласта";
   private static final String f_323 = "Кнопка трапки";
   private static final String f_324 = "Кнопка огненного смерча";
   private static final String f_325 = "Кнопка божьей ауры";
   private static final String f_326 = "Кнопка хлопушки";
   private static final String f_327 = "Кнопка святой воды";
   private static final String f_328 = "Кнопка зелья гнева";
   private static final String f_329 = "Кнопка зелья палладина";
   private static final String f_330 = "Кнопка зелья ассасина";
   private static final String f_331 = "Кнопка зелья радиации";
   private static final String f_332 = "Кнопка снотворного";
   private static final String f_333 = "Таймер структур";
   private static final String f_334 = "Таймеры пласта и трапки";
   private static final String f_335 = "[★] Хлопушка";
   private static final String f_336 = "[★] Святая вода";
   private static final String f_337 = "[★] Зелье Гнева";
   private static final String f_338 = "[★] Зелье Палладина";
   private static final String f_339 = "[★] Зелье Ассасина";
   private static final String f_340 = "[★] Зелье Радиации";
   private static final String f_341 = "[★] Снотворное";
   private static final double f_342 = 15000.0;
   private static final double f_343 = 30000.0;
   private static final double f_344 = 1000.0;
   private static final String f_345 = "%.1fs";
   private static final double f_346 = 10.0;
   private static final double f_347 = 10.0;
   private static final float f_348 = 34.0F;
   private static final float f_349 = 24.0F;
   private static final float f_350 = 0.5F;
   private static final float f_351 = 0.5F;
   private static final float f_352 = 9.0F;
   private static final double f_353 = 205.0;
   private static final float f_354 = 7.0F;
   private static final double f_355 = 140.0;
   private static final float f_356 = 7.0F;
   private static final double f_357 = 38.0;
   private static final float f_358 = 6.0F;
   private static final float f_359 = 4.0F;
   private static final float f_360 = 27.0F;
   private static final float f_361 = 4.0F;
   private static final double f_362 = 255.0;
   private static final double f_363 = 2.0;
   private static final String f_364 = "null";
   private static final String f_365 = "(?:-|#)(\\d+)";
   private static final String f_366 = "Явная Пыль";
   private static final String f_367 = "Дезориентация";
   private static final String f_368 = "Трапка";
   private static final String f_369 = "Снежок заморозки";
   private static final String f_370 = "Пласт";
   private static final String f_371 = "Огненный смерч";
   private static final String f_372 = "Божья аура";
   private static final String f_373 = "[★] Хлопушка";
   private static final String f_374 = "[★] Святая вода";
   private static final String f_375 = "[★] Зелье Гнева";
   private static final String f_376 = "[★] Зелье Палладина";
   private static final String f_377 = "[★] Зелье Ассасина";
   private static final String f_378 = "[★] Зелье Радиации";
   private static final String f_379 = "[★] Снотворное";
   private static final String f_380 = "[★] ";
   private static final long f_381 = 2500L;

   private void m_707(Item var1, Vec3 var2, double var3) {
      if (this.f_303.stream().noneMatch(var1x -> var1x.m_4232().equals(var2))) {
         this.f_303.add(new FuntimeItemPosition(var1, var2, this.m_733(), this.m_714(), var3));
      }
   }

   private void m_708(Map<BlockPos, BlockState> var1) {
      for (BlockPos var3 : var1.keySet()) {
         Vec3 var4 = Vec3.atCenterOf(var3);
         if (this.m_710(var3.above(2), var1)) {
            this.m_707(Items.NETHERITE_SCRAP, var4, System.currentTimeMillis() + f_342);
         } else if (this.m_719(var3.above(3), var1)) {
            this.m_707(Items.NETHERITE_SCRAP, var4, System.currentTimeMillis() + f_343);
         }
      }
   }

   public FuntimeHelper() {
      super(f_317, f_318, Category.MISC);
      this.f_284 = new IntegerSetting(f_319);
      this.f_285 = new IntegerSetting(f_320);
      this.f_286 = new IntegerSetting(f_321);
      this.f_287 = new IntegerSetting(f_322);
      this.f_288 = new IntegerSetting(f_323);
      this.f_289 = new IntegerSetting(f_324);
      this.f_290 = new IntegerSetting(f_325);
      this.f_291 = new IntegerSetting(f_326);
      this.f_292 = new IntegerSetting(f_327);
      this.f_293 = new IntegerSetting(f_328);
      this.f_294 = new IntegerSetting(f_329);
      this.f_295 = new IntegerSetting(f_330);
      this.f_296 = new IntegerSetting(f_331);
      this.f_297 = new IntegerSetting(f_332);
      this.f_298 = new CheckboxSetting(f_333, true);
      this.f_299 = new CheckboxSetting(f_334, true);
      this.previewSetting = new CheckboxSetting("Область при зажатии", true);
      this.previewDelaySetting = new SliderSetting("Задержка показа, мс", 120.0F, 0.0F, 500.0F)
         .m_822(this.previewSetting::m_8768);
      this.previewColorSetting = new ColorSetting("Цвет области", 0xFF822010).m_822(this.previewSetting::m_8768);
      this.f_300 = new ConcurrentLinkedQueue<>();
      this.f_301 = new ConcurrentLinkedQueue<>();
      this.f_302 = new HashMap<>();
      this.f_303 = new ArrayList<>();
      this.f_304 = new ArrayList<>();
      this.f_305 = new HashMap<>();
      this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.IDLE;
      this.f_310 = -1;
      this.f_311 = -1;
      this.f_313 = this::m_716;
      this.f_314 = this::m_729;
      this.f_315 = this::m_742;
      this.f_316 = this::m_730;
      this.previewListener = this::renderPreview;
      this.bind(this.f_284, Items.SUGAR, f_366, FuntimeHelper.PreviewShape.RADIUS, 10.0F);
      this.bind(this.f_285, Items.ENDER_EYE, f_367, FuntimeHelper.PreviewShape.RADIUS, 10.0F);
      this.bind(this.f_286, Items.SNOWBALL, f_369, FuntimeHelper.PreviewShape.RADIUS, 7.0F);
      this.bind(this.f_287, Items.DRIED_KELP, f_370, FuntimeHelper.PreviewShape.PLAST, 0.0F);
      this.bind(this.f_288, Items.NETHERITE_SCRAP, f_368, FuntimeHelper.PreviewShape.CUBE, 1.99F);
      this.bind(this.f_289, Items.FIRE_CHARGE, f_371, FuntimeHelper.PreviewShape.RADIUS, 10.0F);
      this.bind(this.f_290, Items.PHANTOM_MEMBRANE, f_372, FuntimeHelper.PreviewShape.RADIUS, 2.0F);
      this.bindPotion(this.f_291, f_373);
      this.bindPotion(this.f_292, f_374);
      this.bindPotion(this.f_293, f_375);
      this.bindPotion(this.f_294, f_376);
      this.bindPotion(this.f_295, f_377);
      this.bindPotion(this.f_296, f_378);
      this.bindPotion(this.f_297, f_379);
      this.m_795(
         this.f_284,
         this.f_285,
         this.f_286,
         this.f_287,
         this.f_288,
         this.f_289,
         this.f_290,
         this.f_291,
         this.f_292,
         this.f_293,
         this.f_294,
         this.f_295,
         this.f_296,
         this.f_297,
         this.f_298,
         this.f_299,
         this.previewSetting,
         this.previewDelaySetting,
         this.previewColorSetting
      );
   }

   private void bind(IntegerSetting key, Item item, String name, FuntimeHelper.PreviewShape shape, float radius) {
      this.helperBinds.add(new FuntimeHelper.HelperBind(key, item, name, false, shape, radius));
   }

   private void bindPotion(IntegerSetting key, String name) {
      this.helperBinds.add(new FuntimeHelper.HelperBind(key, Items.SPLASH_POTION, name, true, FuntimeHelper.PreviewShape.THROW, 4.0F));
   }

   private boolean m_710(BlockPos var1, Map<BlockPos, BlockState> var2) {
      int var3 = 0;

      for (BlockPos var5 : this.m_715(var1, 2)) {
         if (Vec3.atCenterOf(var5).distanceTo(Vec3.atCenterOf(var1)) < f_363) {
            BlockState var6 = (BlockState)var2.get(var5);
            if (var6 != null && !var6.isAir()) {
               var3++;
            }
         } else if (!var5.equals(var1.above(2).north().east())
            && !var5.equals(var1.above(2).north().west())
            && !var5.equals(var1.above(2).south().east())
            && !var5.equals(var1.above(2).south().west())) {
            BlockState var7 = (BlockState)var2.get(var5);
            if (var7 == null || var7.isAir()) {
               var3++;
            }
         }

         if (var3 > 5) {
            return false;
         }
      }

      return true;
   }

   public List<ItemShortcut> m_711() {
      return List.of(
         new ItemShortcut(Items.SUGAR, this.f_284.m_8768()),
         new ItemShortcut(Items.ENDER_EYE, this.f_285.m_8768()),
         new ItemShortcut(Items.SNOWBALL, this.f_286.m_8768()),
         new ItemShortcut(Items.DRIED_KELP, this.f_287.m_8768()),
         new ItemShortcut(Items.NETHERITE_SCRAP, this.f_288.m_8768()),
         new ItemShortcut(Items.FIRE_CHARGE, this.f_289.m_8768()),
         new ItemShortcut(Items.PHANTOM_MEMBRANE, this.f_290.m_8768()),
         new ItemShortcut(this.m_717(f_335), this.f_291.m_8768()),
         new ItemShortcut(this.m_717(f_336), this.f_292.m_8768()),
         new ItemShortcut(this.m_717(f_337), this.f_293.m_8768()),
         new ItemShortcut(this.m_717(f_338), this.f_294.m_8768()),
         new ItemShortcut(this.m_717(f_339), this.f_295.m_8768()),
         new ItemShortcut(this.m_717(f_340), this.f_296.m_8768()),
         new ItemShortcut(this.m_717(f_341), this.f_297.m_8768())
      );
   }

   private void m_713(int var1) {
      if (var1 >= 0 && var1 <= 8) {
         f_11537.player.getInventory().selected = var1;
         if (f_11537.gameMode != null) ((MultiPlayerGameModeMixin)f_11537.gameMode).syncSelectedSlot$drug();
      }
   }

   private int m_714() {
      if (f_11537.level == null) {
         return -1;
      }

      Objective var1 = f_11537.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
      if (var1 == null) {
         return -1;
      }

      Matcher var2 = Pattern.compile(f_365).matcher(var1.getDisplayName().getString());
      return var2.find() ? Integer.parseInt(var2.group(1)) : -1;
   }

   private List<BlockPos> m_715(BlockPos var1, int var2) {
      ArrayList var3 = new ArrayList();

      for (int var4 = var1.getX() - var2; var4 <= var1.getX() + var2; var4++) {
         for (int var5 = var1.getZ() - var2; var5 <= var1.getZ() + var2; var5++) {
            for (int var6 = var1.getY() - var2; var6 < var1.getY() + var2; var6++) {
               var3.add(new BlockPos(var4, var6, var5));
            }
         }
      }

      return var3;
   }

   private void m_716(AhEvent3 var1) {
      if (f_11537.player != null && f_11537.level != null) {
         HashMap var2 = new HashMap();

         Map var3;
         while ((var3 = this.f_300.poll()) != null) {
            var2.putAll(var3);
         }

         long var4 = System.currentTimeMillis();
         this.f_302.entrySet().removeIf(var2x -> var4 - var2x.getValue().time() > f_381);
         var2.forEach((var3x, var4x) -> this.f_302.put((BlockPos) var3x, new FuntimeHelper.hx5TQ16nieqnZGWW((BlockState) var4x, var4)));
         if (!var2.isEmpty() && this.f_302.size() > 35 && this.f_302.size() < 1600) {
            HashMap var6 = new HashMap();
            this.f_302.forEach((var1x, var2x) -> var6.put(var1x, var2x.state()));
            this.m_708(var6);
         }

         TextureComponent2.ALB47PXWjX8QyH9A var7;
         while ((var7 = this.f_301.poll()) != null) {
            this.m_738(var7);
         }

         this.f_304.removeIf(var0 -> var0.m_4229() <= System.currentTimeMillis());
         this.f_303.removeIf(var0 -> var0.m_4229() <= System.currentTimeMillis());
      }
      this.syncBinds();
      this.m_736();
   }

   private ItemStack m_717(String var1) {
      return this.f_305
         .computeIfAbsent(
            var1,
            var0 -> AutoBuyComponent.f_13386
               .stream()
               .filter(var1x -> var1x.name().equals(var0) && var1x.item() == Items.SPLASH_POTION)
               .findFirst()
               .map(AutoBuyComponent.Class_3w2x36ewkoAH3rZP::stack)
               .orElseGet(Items.SPLASH_POTION::getDefaultInstance)
         );
   }

   private boolean m_719(BlockPos var1, Map<BlockPos, BlockState> var2) {
      int var3 = 0;

      for (BlockPos var5 : this.m_715(var1, 3)) {
         if (Math.abs(var5.getX() - var1.getX()) <= 2 && Math.abs(var5.getY() - var1.getY()) <= 2 && Math.abs(var5.getZ() - var1.getZ()) <= 2) {
            BlockState var7 = (BlockState)var2.get(var5);
            if (var7 != null && !var7.isAir()) {
               var3++;
            }
         } else if (!var5.equals(var1.above(3))) {
            BlockState var6 = (BlockState)var2.get(var5);
            if (var6 == null || var6.isAir()) {
               var3++;
            }
         }

         if (var3 > 5) {
            return false;
         }
      }

      return true;
   }

   private void m_720(FuntimeItemPosition var1) {
      String var2 = this.m_733();
      int var3 = this.m_714();
      if (var1.m_4228().equals(var2) && (var1.m_4230() < 0 || var3 < 0 || var1.m_4230() == var3)) {
         Vector2f var4 = AimAssistUtils2.m_2690(var1.m_4232());
         if (var4 != null) {
            double var5 = Math.max(0.0, (var1.m_4229() - System.currentTimeMillis()) / f_344);
            String var7 = String.format(Locale.US, f_345, Math.round(var5 * f_346) / f_347);
            float var8 = f_348 + AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var7, 12);
            float var9 = f_349;
            float var10 = var4.x - var8 * f_350;
            float var11 = var4.y - var9 * f_351;
            AimbotComponent5.m_4859(var10, var11, var8, var9, f_352, AmbienceUtils.m_2303(0, 0, 0, f_353));
            AimbotComponent5.m_4817(var10, var11, var8, var9, f_354, AmbienceUtils.m_2303(9, 14, 22, f_355));
            AimbotComponent5.m_4854(var10, var11, var8, var9, 1.0F, f_356, AmbienceUtils.m_2303(93, 184, 255, f_357));
            AimbotComponent5.m_4851(var1.m_4231().getDefaultInstance(), var10 + f_358, var11 + f_359, 1.0F, false);
            AimbotComponent5.m_4866(
               ArmorDurabilityUtils.m_9588(), var7, var10 + f_360, var11 + f_361, 12, AmbienceUtils.m_2303(232, 246, 255, f_362)
            );
         }
      }
   }

   public boolean isUsingBoundItem() {
      return this.m_776() && this.f_308 != FuntimeHelper.zM4WsibcbRaabe1r.IDLE;
   }

   public boolean isPerformingHelperUse() { return this.performingHelperUse; }

   private void observeAction(PvEvent event) {
      if (!f_11537.isSameThread() || f_11537.player == null) return;
      var packet = event.packet();
      if (packet instanceof ServerboundInteractPacket || packet instanceof ServerboundPlayerActionPacket
          || packet instanceof ServerboundUseItemPacket || packet instanceof ServerboundUseItemOnPacket
          || packet instanceof ServerboundContainerClickPacket || packet instanceof ServerboundSetCarriedItemPacket) {
         this.actionQuietPeriod.observe(f_11537.player, f_11537.player.tickCount);
      }
   }

   private boolean actionsSettled() {
      return this.actionQuietPeriod.isReady(f_11537.player, f_11537.player == null ? 0 : f_11537.player.tickCount);
   }

   private void m_722(FuntimeHelper.Class_8A3kF0GGDuXjlLnz var1) {
      if (f_11537.player != null && f_11537.gameMode != null && f_11537.level != null
         && f_11537.gui.screen() == null && !f_11537.player.isUsingItem()
         && this.f_307 == null && this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.IDLE) {
         int var2 = this.m_740(var1);
         if (var2 == -1) {
            AiTesterUtils.m_6731(var1.name() + "");
            ItemUseNotice.missing(var1.name(), var1.item().getDefaultInstance());
         } else if (f_11537.player.getCooldowns().isOnCooldown(f_11537.player.getInventory().getItem(var2))) {
            ItemUseNotice.cooldown(var1.name(), f_11537.player.getInventory().getItem(var2).copy());
            return;
         } else {
            if (!ItemUseCoordinator.acquire(this)) return;
            this.f_307 = var1;
            this.f_311 = var2;
            this.f_310 = f_11537.player.getInventory().selected;
            this.usePlayer = f_11537.player;
            this.inventoryInputPaused = false;
            this.startedUsingItem = false;
            this.useHotbarSlot = -1;
            this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.ACQUIRE;
            if (f_11537.gameMode.isDestroying()) f_11537.gameMode.stopDestroyBlock();
         }
      }
   }

   /**
    * Tap and hold: a press only arms the bind, the item goes off on release, so a quick tap still
    * uses it at once while holding the key shows the area or the throw arc first.
    */
   private void m_729(AhEvent var1) {
      int key = var1.m_2117();
      if (key < 0) {
         return;
      }
      if (var1.m_2116() == 1) {
         if (f_11537.gui.screen() == null && this.bound(key)) {
            this.bindTracker.press(key);
         }
      } else if (var1.m_2116() == 0 && this.bindTracker.release(key)) {
         this.useBound(key);
      }
   }

   private boolean bound(int key) {
      for (FuntimeHelper.HelperBind bind : this.helperBinds) {
         if (bind.key().m_8768() == key) {
            return true;
         }
      }
      return false;
   }

   private void useBound(int key) {
      if (f_11537.player == null || f_11537.gui.screen() != null) {
         return;
      }
      for (FuntimeHelper.HelperBind bind : this.helperBinds) {
         if (bind.key().m_8768() == key) {
            this.m_722(this.describe(bind));
            return;
         }
      }
   }

   /** Releases binds whose key-up never arrived, e.g. after losing window focus. */
   private void syncBinds() {
      for (Integer key : this.bindTracker.collectLost()) {
         this.useBound(key);
      }
   }

   private FuntimeHelper.Class_8A3kF0GGDuXjlLnz describe(FuntimeHelper.HelperBind bind) {
      return bind.potion()
         ? new FuntimeHelper.Class_8A3kF0GGDuXjlLnz(Items.SPLASH_POTION, this.catalogEntry(bind.name()), bind.name().replace(f_380, ""))
         : new FuntimeHelper.Class_8A3kF0GGDuXjlLnz(bind.item(), null, bind.name());
   }

   private AutoBuyComponent.Class_3w2x36ewkoAH3rZP catalogEntry(String name) {
      return AutoBuyComponent.f_13386.stream().filter(entry -> entry.name().equals(name)).findFirst().orElse(null);
   }

   private void renderPreview(AimAssistEvent3 event) {
      if (!this.previewSetting.m_8768() || f_11537.player == null || f_11537.level == null || !this.bindTracker.armed()) {
         return;
      }
      long delay = (long)this.previewDelaySetting.m_8768().floatValue();
      int line = this.previewColorSetting.m_8768();
      int fill = AmbienceUtils.m_2306(line, 0.16F);
      ItemAreaPreview preview = null;

      for (FuntimeHelper.HelperBind bind : this.helperBinds) {
         if (!this.bindTracker.held(bind.key().m_8768(), delay) || this.m_740(this.describe(bind)) < 0) {
            continue;
         }
         if (preview == null) {
            preview = new ItemAreaPreview(event);
         }

         switch (bind.shape()) {
            case RADIUS -> preview.radius(bind.radius(), line, fill);
            case CUBE -> preview.cube(bind.radius(), line, fill);
            case PLAST -> preview.plast(line, fill);
            case THROW -> preview.arc(0.5, 0.05, -20.0F, bind.radius(), line, fill);
         }
      }
   }

   private void m_730(AimAssistEvent var1) {
      if (var1.m_6083() != null && f_11537.level != null) {
         if (this.f_298.m_8768()) {
            for (FuntimeItemPosition var3 : this.f_303) {
               this.m_720(var3);
            }
         }

         if (this.f_299.m_8768()) {
            for (FuntimeItemPosition var5 : this.f_304) {
               this.m_720(var5);
            }
         }
      }
   }

   @Override
   public void m_732() {
      this.f_303.clear();
      this.f_304.clear();
      this.f_300.clear();
      this.f_301.clear();
      this.f_302.clear();
      this.bindTracker.clear();
      this.m_734();
      this.m_741();
   }

   private String m_733() {
      return f_11537.level == null ? f_364 : f_11537.level.dimension().identifier().getPath();
   }

   private void m_734() {
      if (f_11537.player == null || f_11537.player != this.usePlayer || f_11537.gameMode == null || this.f_310 < 0) return;
      this.releaseHelperUse();
      if (this.f_312 && this.f_311 >= 9) {
         if (this.canRestoreInventory()) this.m_746(this.f_311, this.f_310);
         else this.notifyRestoreFailed();
      }
      this.restoreSelectedSlot();
   }

   private void m_736() {
      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.IDLE) return;
      if (f_11537.player == null || f_11537.gameMode == null || f_11537.level == null
         || f_11537.player != this.usePlayer || !f_11537.player.isAlive()) {
         this.m_741();
         return;
      }
      if (!this.actionsSettled()) return;
      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.SETTLE) {
         this.m_741();
         return;
      }
      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.WAIT_RETURN) {
         this.releaseHelperUse();
         if (this.f_312) {
            this.inventoryInputPaused = false;
            this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.RESTORE;
         } else {
            this.restoreSelectedSlot();
            this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.SETTLE;
         }
         return;
      }
      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.RESTORE) {
         // Wait for an empty cursor and a stopped input before the return click.
         if (f_11537.gui.screen() == null && this.hasPausedInventoryInput()) {
            if (this.canRestoreInventory()) this.m_746(this.f_311, this.f_310);
            else this.notifyRestoreFailed();
            this.restoreSelectedSlot();
            this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.SETTLE;
         }
         return;
      }
      if (f_11537.gui.screen() != null || f_11537.player.isUsingItem()) {
         this.finishItemUse();
         return;
      }

      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.ACQUIRE) {
         if (f_11537.player.containerMenu != f_11537.player.inventoryMenu
            || !f_11537.player.inventoryMenu.getCarried().isEmpty()
            || f_11537.player.getInventory().selected != this.f_310) {
            this.m_741();
            return;
         }
         this.f_311 = this.m_740(this.f_307);
         if (this.f_311 == -1) {
            AiTesterUtils.m_6731(this.f_307.name() + "");
            this.m_741();
            return;
         }
         this.requestedStack = f_11537.player.getInventory().getItem(this.f_311).copy();
         if (this.f_311 < 9) {
            this.useHotbarSlot = this.f_311;
            this.m_713(this.useHotbarSlot);
         } else {
            if (!this.hasPausedInventoryInput()) return;
            this.displacedStack = f_11537.player.getInventory().getItem(this.f_310).copy();
            if (!this.m_746(this.f_311, this.f_310)) {
               this.m_741();
               return;
            }
            this.f_312 = true;
            this.useHotbarSlot = this.f_310;
            this.m_713(this.useHotbarSlot);
         }
         this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.USE;
         return;
      }

      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.USE) {
         ItemStack held = f_11537.player.getMainHandItem();
         if (f_11537.player.getInventory().selected != this.useHotbarSlot
            || !held.is(this.f_307.item()) || this.f_307.catalogEntry() != null && !this.f_307.catalogEntry().matches(held)
            || f_11537.player.getCooldowns().isOnCooldown(held)) {
            this.finishItemUse();
            return;
         }
         try {
            this.performingHelperUse = true;
            InteractionResult result = f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
            if (result instanceof InteractionResult.Success success) {
               if (success.swingSource() == InteractionResult.SwingSource.CLIENT) f_11537.player.swing(InteractionHand.MAIN_HAND);
               f_11537.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
            }
            this.startedUsingItem = f_11537.player.isUsingItem();
         } finally {
            this.performingHelperUse = false;
            // Return no sooner than the following client tick.
            this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.WAIT_RETURN;
         }
      }
   }

   private void finishItemUse() {
      if (this.f_312) {
         this.inventoryInputPaused = false;
         this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.RESTORE;
      } else {
         this.restoreSelectedSlot();
         this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.SETTLE;
      }
   }

   private void releaseHelperUse() {
      if (this.startedUsingItem && f_11537.player == this.usePlayer && f_11537.gameMode != null
         && this.usePlayer.isUsingItem() && this.usePlayer.getInventory().selected == this.useHotbarSlot) {
         f_11537.gameMode.releaseUsingItem(this.usePlayer);
      }
      this.startedUsingItem = false;
   }

   private void restoreSelectedSlot() {
      if (f_11537.player == this.usePlayer && this.useHotbarSlot >= 0
         && this.usePlayer.getInventory().selected == this.useHotbarSlot) this.m_713(this.f_310);
   }

   private boolean canRestoreInventory() {
      if (f_11537.player == null || f_11537.player != this.usePlayer || this.f_311 < 9 || this.f_310 < 0
         || f_11537.player.containerMenu != f_11537.player.inventoryMenu
         || !f_11537.player.inventoryMenu.getCarried().isEmpty()) return false;
      ItemStack source = f_11537.player.getInventory().getItem(this.f_311);
      ItemStack used = f_11537.player.getInventory().getItem(this.f_310);
      return ItemStack.matches(source, this.displacedStack)
         && (used.isEmpty() || ItemStack.isSameItemSameComponents(used, this.requestedStack));
   }

   private void notifyRestoreFailed() {
      if (f_11537.player != null) f_11537.gui.hud.getChat().addClientSystemMessage(
         net.minecraft.network.chat.Component.literal("Funtime Helper: предметы изменились, проверьте инвентарь"));
   }

   private void pauseInventoryInput(AuraEvent2 event) {
      if (!SwapSettings.shouldStopMovement()) {
         this.inventoryInputPaused = false;
         return;
      }

      if (f_11537.player != this.usePlayer || this.usePlayer == null || f_11537.gui.screen() != null
         || this.usePlayer.containerMenu != this.usePlayer.inventoryMenu
         || !this.usePlayer.inventoryMenu.getCarried().isEmpty()) {
         this.inventoryInputPaused = false;
         return;
      }
      if (this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.ACQUIRE && this.f_311 >= 9
         || this.f_308 == FuntimeHelper.zM4WsibcbRaabe1r.RESTORE) {
         event.m_7590(0.0F);
         event.m_7596(0.0F);
         event.m_7587(false);
         event.m_7597(false);
         event.m_7599(false);
         event.m_7594(false);
         event.m_7604(false);
         event.m_7593(false);
         // Do not change KeyMapping: held movement resumes on the following tick.
         this.inventoryInputPaused = !event.m_1581();
      }
   }

   private boolean hasPausedInventoryInput() {
      if (!SwapSettings.shouldStopMovement()) {
         return true;
      }

      return this.inventoryInputPaused && f_11537.player.input.getMoveVector().lengthSquared() == 0.0F
         && !f_11537.player.input.keyPresses.jump();
   }

   private boolean m_746(int inventorySlot, int hotbarSlot) {
      if (f_11537.player == null || f_11537.gameMode == null || !f_11537.player.isAlive()
         || f_11537.player.containerMenu != f_11537.player.inventoryMenu
         || !f_11537.player.inventoryMenu.getCarried().isEmpty()) {
         return false;
      }
      f_11537.gameMode.handleContainerInput(
         f_11537.player.inventoryMenu.containerId, inventorySlot, hotbarSlot, ContainerInput.SWAP, f_11537.player
      );
      return true;
   }

   private void m_738(TextureComponent2.ALB47PXWjX8QyH9A var1) {
      this.f_304.removeIf(var1x -> var1x.m_4232().distanceToSqr(var1.position()) < 1.0);
      this.f_304.add(new FuntimeItemPosition(var1.item(), var1.position(), this.m_733(), this.m_714(), System.currentTimeMillis() + var1.durationMs()));
   }

   private int m_740(FuntimeHelper.Class_8A3kF0GGDuXjlLnz var1) {
      if (f_11537.player != null && var1 != null) {
         NonNullList var2 = f_11537.player.getInventory().getNonEquipmentItems();

         for (int var3 = 0; var3 < Math.min(9, var2.size()); var3++) {
            ItemStack var4 = (ItemStack)var2.get(var3);
            if (!var4.isEmpty() && var4.is(var1.item()) && (var1.catalogEntry() == null || var1.catalogEntry().matches(var4))) {
               return var3;
            }
         }

         for (int var3 = 9; var3 < Math.min(36, var2.size()); var3++) {
            ItemStack var4 = (ItemStack)var2.get(var3);
            if (!var4.isEmpty() && var4.is(var1.item()) && (var1.catalogEntry() == null || var1.catalogEntry().matches(var4))) {
               return var3;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private void m_741() {
      ItemUseCoordinator.release(this);
      this.f_307 = null;
      this.f_308 = FuntimeHelper.zM4WsibcbRaabe1r.IDLE;
      this.f_310 = -1;
      this.f_311 = -1;
      this.f_312 = false;
      this.inventoryInputPaused = false;
      this.useHotbarSlot = -1;
      this.displacedStack = ItemStack.EMPTY;
      this.requestedStack = ItemStack.EMPTY;
      this.startedUsingItem = false;
      this.performingHelperUse = false;
      this.usePlayer = null;
   }

   private void m_742(AntiServerSwapEvent var1) {
      if (this.f_299.m_8768() && var1.m_5619() instanceof ClientboundSoundPacket var2) {
         this.f_301.addAll(TextureComponent2.m_6480(var2));
      }

      if (this.f_298.m_8768()) {
         HashMap var6 = new HashMap();
         if (var1.m_5619() instanceof ClientboundSectionBlocksUpdatePacket var4) {
            var4.runUpdates((var1x, var2x) -> var6.put(var1x.immutable(), var2x));
         } else {
            if (!(var1.m_5619() instanceof ClientboundBlockUpdatePacket var7)) {
               return;
            }

            var6.put(var7.getPos().immutable(), var7.getBlockState());
         }

         if (!var6.isEmpty()) {
            this.f_300.add(var6);
         }
      }
   }

   public List<FuntimeItemPosition> m_744() {
      return this.f_303;
   }

   /** One helper key bind: what it throws and what its hold preview looks like. */
   private record HelperBind(IntegerSetting key, Item item, String name, boolean potion, FuntimeHelper.PreviewShape shape, float radius) {
   }

   private enum PreviewShape {
      RADIUS,
      CUBE,
      PLAST,
      THROW;
   }

   private record Class_8A3kF0GGDuXjlLnz(Item item, AutoBuyComponent.Class_3w2x36ewkoAH3rZP catalogEntry, String name) {
   }

   private record hx5TQ16nieqnZGWW(BlockState state, long time) {
   }

   private enum zM4WsibcbRaabe1r {
      IDLE,
      ACQUIRE,
      USE,
      WAIT_RETURN,
      RESTORE,
      SETTLE;
   }
}
