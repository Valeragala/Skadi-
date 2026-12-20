package dev.dimasik.client.ui.screen;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.dimasik.client.module.autobuy.AutoBuy;
import dev.dimasik.client.module.misc.Bots;
import dev.dimasik.client.system.bot.BotLog;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotPhase;
import dev.dimasik.client.system.bot.client.ChatMessage;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.view.BotWorldView;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Живой экран бота внутри вкладки Bots: выезжает справа из-под окна меню по клику на ник.
 *
 * <p>Мир бота рисует {@link BotWorldView} в собственную текстуру, HUD и открытые контейнеры —
 * {@link BotControlScreen#renderPreviewOverlay}. Управления ботом здесь нет, он продолжает
 * заниматься своим делом. Рамка и подписи рисуются рендером меню сразу, а картинка, HUD и чат —
 * через {@link GuiGraphicsExtractor}, то есть поверх рамки, поэтому их координаты переводятся
 * из единиц меню в экранные.
 */
final class BotPreviewPane {
   static final float GAP = 14.0F;
   static final float WIDTH = 430.0F;
   private static final float PAD = 12.0F;
   private static final float HEADER_H = 46.0F;
   private static final float SCREEN_W = WIDTH - PAD * 2.0F;
   private static final float SCREEN_H = SCREEN_W * 9.0F / 16.0F;
   private static final float BUTTON_H = 26.0F;
   private static final float LINE_H = 17.0F;
   private static final float SLIDE_SECONDS = 0.28F;
   /** Мир бота перерисовывается не чаще 30 раз в секунду: второй мир в кадре стоит дорого. */
   private static final long REDRAW_NANOS = 33_000_000L;
   private static final int MAX_CHAT_LINES = 40;
   private static final int ONLINE = 0xFF4ADE80;
   private static final int PENDING = 0xFFFBBF24;
   private static final int OFFLINE = 0xFF6B7280;
   private static final int LIVE = 0xFFEF4444;

   private final Bots bots;
   private final Consumer<String> feedback;
   private final List<Hit> hits = new ArrayList<>();
   private String name;
   private boolean open;
   private float progress;
   private long lastTick;

   private BotClient bound;
   private BotWorldView view;
   private BotControlScreen overlay;
   private boolean pictureReady;
   private long lastRedraw;

   private float left;
   private float top;
   private float height;

   BotPreviewPane(Bots bots, Consumer<String> feedback) {
      this.bots = bots;
      this.feedback = feedback;
   }

   /* ---------------------------- состояние ---------------------------- */

   boolean shows(String bot) {
      return this.open && bot.equalsIgnoreCase(this.name);
   }

   /** Клик по нику: показать этого бота, а если он уже показан — убрать панель. */
   void toggle(String bot) {
      if (this.shows(bot)) {
         this.open = false;
      } else {
         this.name = bot;
         this.open = true;
      }
   }

   void forget(String bot) {
      if (bot.equalsIgnoreCase(this.name)) {
         this.open = false;
      }
   }

   /** Насколько панель выехала (0..1) — по этому значению меню освобождает место справа. */
   float reveal() {
      float rest = 1.0F - this.progress;
      return 1.0F - rest * rest * rest;
   }

   /**
    * Начало кадра меню, до его отрисовки: двигает анимацию и обновляет картинку бота.
    *
    * @param visible открыта ли вкладка Bots
    * @param instant убрать панель сразу, без анимации: её место занимает другой раздел
    */
   void beginFrame(boolean visible, boolean instant) {
      long now = System.nanoTime();
      float delta = this.lastTick == 0L ? 0.0F : Math.min(0.05F, (now - this.lastTick) / 1.0E9F);
      this.lastTick = now;
      float target = visible && this.open ? 1.0F : 0.0F;
      float step = instant ? 1.0F : delta / SLIDE_SECONDS;
      this.progress = this.progress < target ? Math.min(target, this.progress + step) : Math.max(target, this.progress - step);
      if (this.progress <= 0.0F) {
         if (target <= 0.0F) {
            this.release();
         }
         return;
      }

      BotClient client = this.name == null ? null : HeadlessBots.get(this.name);
      if (client != this.bound) {
         this.release();
         this.bound = client;
         if (client != null) {
            this.view = new BotWorldView(client);
            this.overlay = new BotControlScreen(client.getName());
         }
      }

      if (this.view == null || !client.isJoined() || client.getWorld() == null || client.getPlayer() == null) {
         this.pictureReady = false;
         return;
      }

      if (!this.pictureReady || now - this.lastRedraw >= REDRAW_NANOS) {
         this.lastRedraw = now;
         BotControlScreen.uploadMaps(client);
         // Размер зависит только от окна игры: при анимации меню текстура не пересоздаётся.
         int width = Mth.clamp(Minecraft.getInstance().getWindow().getScreenWidth() / 3, 480, 1280);
         this.pictureReady = this.view.renderToFbo(width, width * 9 / 16);
      }
   }

   /** Отдаёт видеопамять и потоки; выбранный бот остаётся выбранным до следующего открытия меню. */
   void release() {
      if (this.bound != null) {
         BotControlScreen.restoreMaps(this.bound);
      }

      if (this.view != null) {
         this.view.close();
      }

      this.view = null;
      this.overlay = null;
      this.bound = null;
      this.pictureReady = false;
   }

   /* ---------------------------- отрисовка ---------------------------- */

   /**
    * @param edge правый край окна меню, из-под которого выезжает панель
    * @param live рисовать ли картинку, HUD и чат; при закрытии меню остаётся только рамка, потому что
    *             они не умеют растворяться вместе с окном
    */
   void render(GuiGraphicsExtractor frame, float edge, float top, float height, boolean live) {
      this.hits.clear();
      if (this.progress <= 0.0F || this.name == null || frame == null) {
         return;
      }

      float shift = (1.0F - this.reveal()) * (WIDTH + GAP);
      float x = edge + GAP - shift;
      this.left = x;
      this.top = top;
      this.height = height;
      BotClient client = this.bound;
      AimbotComponent5.m_4860(edge, top - 40.0F, GAP + WIDTH + 40.0F, height + 80.0F);
      AimbotComponent5.m_4859(x, top, WIDTH, height, 24.0F, color(ThemeColorRole.SHADOW));
      AimbotComponent5.m_4817(x, top, WIDTH, height, 14.0F, color(ThemeColorRole.BACKGROUND));
      AimbotComponent5.m_4854(x, top, WIDTH, height, 1.0F, 14.0F, color(ThemeColorRole.OUTLINE));
      this.drawHeader(client, x, top);

      float screenX = x + PAD;
      float screenY = top + HEADER_H;
      AimbotComponent5.m_4817(screenX - 1.0F, screenY - 1.0F, SCREEN_W + 2.0F, SCREEN_H + 2.0F, 4.0F, 0xFF07080B);
      if (!this.pictureReady) {
         String hint = this.emptyHint(client);
         text(fit(hint, SCREEN_W - 24.0F, 12), screenX + (SCREEN_W - Math.min(SCREEN_W - 24.0F, textWidth(hint, 12))) / 2.0F,
            screenY + SCREEN_H / 2.0F - 6.0F, 12, ThemeColorRole.SUR_TEXT);
      }

      float y = this.drawFacts(client, screenX, screenY + SCREEN_H + 9.0F);
      y = this.drawButtons(client, screenX, y);
      AimbotComponent5.m_4817(screenX, y, SCREEN_W, 1.0F, 0.0F, color(ThemeColorRole.LINE));
      text("Чат бота", screenX, y + 7.0F, 11, ThemeColorRole.SUR_TEXT);
      float chatTop = y + 24.0F;
      AimbotComponent5.m_4828();

      if (live && client != null) {
         Box clip = Box.of(edge, top, GAP + WIDTH, height);
         frame.enableScissor(Mth.floor(clip.x0), Mth.floor(clip.y0), Mth.ceil(clip.x1), Mth.ceil(clip.y1));
         try {
            if (this.pictureReady) {
               this.drawPicture(frame, client, Box.of(screenX, screenY, SCREEN_W, SCREEN_H));
            }

            this.drawChat(frame, client, Box.of(screenX, chatTop, SCREEN_W, top + height - PAD - chatTop));
         } catch (RuntimeException error) {
            BotLog.swallow(error);
         } finally {
            frame.disableScissor();
         }
      }
   }

   private void drawHeader(BotClient client, float x, float y) {
      boolean joined = client != null && client.isJoined();
      AimbotComponent5.m_4817(x + PAD, y + 12.0F, 8.0F, 8.0F, 4.0F, dot(this.name));
      text(fit(this.name, 190.0F, 14), x + PAD + 15.0F, y + 8.0F, 14, ThemeColorRole.ACTIVE_TEXT);
      text(fit(activity(client, this.name), WIDTH - PAD * 2.0F - 36.0F, 11), x + PAD + 15.0F, y + 27.0F, 11, ThemeColorRole.SUR_TEXT);
      if (joined && this.pictureReady) {
         float liveX = x + WIDTH - PAD - 24.0F - 52.0F;
         boolean blink = System.currentTimeMillis() / 700L % 2L == 0L;
         AimbotComponent5.m_4817(liveX, y + 13.0F, 7.0F, 7.0F, 3.5F, blink ? LIVE : AmbienceUtils.m_2306(LIVE, 0.45F));
         AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), "LIVE", liveX + 12.0F, y + 10.0F, 11, LIVE);
      }

      float closeX = x + WIDTH - PAD - 20.0F;
      AimbotComponent5.m_4817(closeX, y + 8.0F, 20.0F, 20.0F, 5.0F, color(ThemeColorRole.OUTLINE));
      text("×", closeX + (20.0F - textWidth("×", 14)) / 2.0F, y + 10.0F, 14, ThemeColorRole.CATEGORY_TEXT);
      this.hits.add(new Hit(closeX, y + 8.0F, 20.0F, 20.0F, () -> this.open = false));
   }

   private float drawFacts(BotClient client, float x, float y) {
      BotPlayer player = client == null ? null : client.getPlayer();
      String vitals = "—";
      String place = "—";
      if (player != null) {
         vitals = Mth.ceil(player.getHealth()) + " / " + Mth.ceil(player.getMaxHealth()) + " HP, еда " + player.getFoodData().getFoodLevel();
         place = Mth.floor(player.getX()) + " " + Mth.floor(player.getY()) + " " + Mth.floor(player.getZ());
      }

      String server = client == null ? "—" : client.getAddress();
      if (client != null && client.getAnarchyString() != null) {
         server = client.getAnarchyString();
      }

      String coins = client == null ? null : client.getCoinsString();
      float half = SCREEN_W / 2.0F;
      fact("Здоровье", vitals, x, y, half - 6.0F);
      fact("Сервер", server, x + half, y, half);
      y += LINE_H;
      fact("Координаты", place, x, y, half - 6.0F);
      fact("Баланс", coins == null ? "—" : coins, x + half, y, half);
      y += LINE_H;
      fact("Модули", modules(client), x, y, SCREEN_W);
      return y + LINE_H + 5.0F;
   }

   private float drawButtons(BotClient client, float x, float y) {
      String bot = this.name;
      boolean online = HeadlessBots.isOnline(bot);
      boolean joined = client != null && client.isJoined();
      float w = (SCREEN_W - 12.0F) / 3.0F;
      button(x, y, w, online ? "Выйти" : "Войти", !online, true, () -> {
         if (HeadlessBots.isOnline(bot)) {
            this.bots.stop(bot);
         } else {
            this.bots.launchOne(bot);
         }

         this.feedback.accept(this.bots.statusLine());
      });
      button(x + w + 6.0F, y, w, "Управлять", false, joined, () -> this.bots.openControlScreen(bot));
      button(x + (w + 6.0F) * 2.0F, y, w, "Сесть в бота", false, joined, () -> this.bots.attach(bot));
      return y + BUTTON_H + 10.0F;
   }

   private void drawPicture(GuiGraphicsExtractor frame, BotClient client, Box box) {
      GpuTextureView texture = this.view.getColorTexture();
      if (texture == null) {
         return;
      }

      float opacity = Math.clamp(AimbotComponent5.m_4821() / 255.0F, 0.0F, 1.0F);
      boolean opaque = opacity > 0.99F;
      // Текстура рендера перевёрнута по вертикали, поэтому v идёт от 1 к 0.
      frame.guiRenderState.addBlitToCurrentLayer(
         new BlitRenderState(
            opaque ? RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND : RenderPipelines.GUI_TEXTURED,
            TextureSetup.singleTexture(texture, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
            new Matrix3x2f(frame.pose()).translate(box.x0, box.y0).scale(box.width() / 1000.0F, box.height() / 1000.0F),
            0, 0, 1000, 1000, 0.0F, 1.0F, 1.0F, 0.0F,
            Math.round(opacity * 255.0F) << 24 | 0xFFFFFF,
            frame.scissorStack.peek()
         )
      );
      this.overlay.renderPreviewOverlay(frame, client, box.x0, box.y0, box.width(), box.height(), opacity);
   }

   /** Чат бота его же шрифтом и цветами: в чат основного аккаунта он больше не попадает. */
   private void drawChat(GuiGraphicsExtractor frame, BotClient client, Box box) {
      float guiScale = guiScale();
      // Целое число экранных пикселей на пиксель шрифта — иначе буквы получаются рваными.
      float scale = Math.max(1, Math.round(1.2F * box.width() * guiScale / SCREEN_W)) / guiScale;
      Font font = Minecraft.getInstance().font;
      int columns = Math.max(40, (int)(box.width() / scale));
      int rows = Math.min(MAX_CHAT_LINES, (int)(box.height() / scale) / 10);
      if (rows <= 0) {
         return;
      }

      List<ChatMessage> log = client.getChatLog();
      List<FormattedCharSequence> lines = new ArrayList<>();
      for (int i = log.size() - 1; i >= 0 && lines.size() < rows; i--) {
         List<FormattedCharSequence> wrapped = font.split(log.get(i).text(), columns);
         for (int j = wrapped.size() - 1; j >= 0 && lines.size() < rows; j--) {
            lines.add(wrapped.get(j));
         }
      }

      int alpha = Math.round(Math.clamp(AimbotComponent5.m_4821() / 255.0F, 0.0F, 1.0F) * 255.0F);
      if (alpha < 8) {
         return;
      }

      frame.pose().pushMatrix();
      frame.pose().translate(Math.round(box.x0 * guiScale) / guiScale, Math.round(box.y0 * guiScale) / guiScale);
      frame.pose().scale(scale, scale);
      int color = alpha << 24 | 0xE6E8EC;
      if (lines.isEmpty()) {
         frame.text(font, "Пока пусто", 0, 0, alpha << 24 | 0x6B7280, false);
      }

      for (int i = 0; i < lines.size(); i++) {
         frame.text(font, lines.get(lines.size() - 1 - i), 0, i * 10, color, false);
      }

      frame.pose().popMatrix();
   }

   /* ---------------------------- ввод ---------------------------- */

   /** @return {@code true}, если клик пришёлся в панель и меню его обрабатывать не должно */
   boolean click(float x, float y, int button) {
      if (this.progress <= 0.0F || x < this.left || x > this.left + WIDTH || y < this.top || y > this.top + this.height) {
         return false;
      }

      if (button == 0) {
         for (Hit hit : List.copyOf(this.hits)) {
            if (x >= hit.x && x <= hit.x + hit.w && y >= hit.y && y <= hit.y + hit.h) {
               hit.action.run();
               break;
            }
         }
      }

      return true;
   }

   /* ---------------------------- подписи ---------------------------- */

   /** Чем бот занят прямо сейчас, одной строкой. */
   static String activity(BotClient client, String name) {
      if (client == null || client.getPhase() == BotPhase.DISCONNECTED) {
         String reason = HeadlessBots.LAST_DISCONNECTS.get(HeadlessBots.key(name));
         return reason == null || reason.isBlank() || reason.equals("disconnected by user") || reason.equals("bot client stopped")
            ? "Не в сети" : "Не в сети: " + reason.replaceAll("§.", "").replaceAll("\\s+", " ").trim();
      }

      switch (client.getPhase()) {
         case CONNECTING -> {
            return "Подключается к серверу";
         }
         case LOGIN -> {
            return "Входит на сервер";
         }
         case CONFIGURATION -> {
            return "Загружает мир";
         }
         default -> {
         }
      }

      BotPlayer player = client.getPlayer();
      if (player == null) {
         return "Загружает мир";
      }

      if (player.getHealth() <= 0.0F) {
         return "Погиб, ждёт возрождения";
      }

      BotPlayHandler handler = client.getPlayHandler();
      String action;
      if (handler != null && handler.hasOpenScreen()) {
         String title = handler.getCurrentScreenTitle() == null ? "" : handler.getCurrentScreenTitle().getString().replaceAll("§.", "").trim();
         action = title.isEmpty() ? "Открыто меню" : "Открыто меню «" + title + "»";
      } else {
         double dx = player.getX() - player.xo;
         double dz = player.getZ() - player.zo;
         action = dx * dx + dz * dz > 0.0009 ? "Идёт" : "Стоит на месте";
      }

      AutoBuy auction = client.auction;
      return auction != null && auction.m_776() ? "AutoBuy: " + Character.toLowerCase(action.charAt(0)) + action.substring(1) : action;
   }

   static int dot(String name) {
      BotClient client = HeadlessBots.get(name);
      if (client == null || client.getPhase() == BotPhase.DISCONNECTED) {
         return OFFLINE;
      }

      return client.isJoined() ? ONLINE : PENDING;
   }

   private static String modules(BotClient client) {
      if (client == null) {
         return "—";
      }

      List<String> enabled = new ArrayList<>();
      AutoBuy auction = client.auction;
      if (auction != null && auction.m_776()) {
         enabled.add("AutoBuy");
      }

      for (BotModule module : client.getModules().getModules()) {
         if (module.isEnabled()) {
            enabled.add(module.getName());
         }
      }

      return enabled.isEmpty() ? "выключены" : String.join(", ", enabled);
   }

   private String emptyHint(BotClient client) {
      if (client == null || client.getPhase() == BotPhase.DISCONNECTED) {
         return "Бот не в сети — нажми «Войти»";
      }

      return this.view != null && this.view.loggedRenderError ? "Не получилось показать мир бота (см. latest.log)" : "Загрузка мира бота…";
   }

   /* ---------------------------- мелочи ---------------------------- */

   private static void fact(String label, String value, float x, float y, float width) {
      text(label, x, y, 11, ThemeColorRole.SUR_TEXT);
      float offset = textWidth(label, 11) + 7.0F;
      text(fit(value, width - offset, 11), x + offset, y, 11, ThemeColorRole.CATEGORY_TEXT);
   }

   private void button(float x, float y, float w, String label, boolean accent, boolean enabled, Runnable action) {
      AimbotComponent5.m_4817(x, y, w, BUTTON_H, 6.0F, color(ThemeColorRole.OUTLINE));
      if (accent) {
         AimbotComponent5.m_4817(x, y, w, BUTTON_H, 6.0F, AmbienceUtils.m_2306(color(ThemeColorRole.MAIN), 0.32F));
      }

      text(label, x + (w - textWidth(label, 12)) / 2.0F, y + (BUTTON_H - 11.0F) / 2.0F, 12,
         enabled ? ThemeColorRole.CATEGORY_TEXT : ThemeColorRole.DEACTIVE_TEXT);
      if (enabled) {
         this.hits.add(new Hit(x, y, w, BUTTON_H, action));
      }
   }

   static String fit(String value, float width, int size) {
      if (textWidth(value, size) <= width) {
         return value;
      }

      int length = value.length();
      while (length > 0 && textWidth(value.substring(0, length) + "…", size) > width) {
         length--;
      }

      return value.substring(0, length) + "…";
   }

   private static float textWidth(String value, int size) {
      return AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), value, size);
   }

   private static void text(String value, float x, float y, int size, ThemeColorRole role) {
      AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), value, x, y, size, color(role));
   }

   private static int color(ThemeColorRole role) {
      return ThemeEditor.m_3820(role);
   }

   private static float guiScale() {
      Window window = Minecraft.getInstance().getWindow();
      return Math.max(1.0F, window.getGuiScale());
   }

   private record Hit(float x, float y, float w, float h, Runnable action) {
   }

   /** Прямоугольник в координатах ванильного GUI. */
   private record Box(float x0, float y0, float x1, float y1) {
      static Box of(float x, float y, float width, float height) {
         float scale = guiScale();
         Vector2f min = AimAssistUtils2.m_2699(x, y);
         Vector2f max = AimAssistUtils2.m_2699(x + width, y + height);
         return new Box(min.x / scale, min.y / scale, max.x / scale, max.y / scale);
      }

      float width() {
         return this.x1 - this.x0;
      }

      float height() {
         return this.y1 - this.y0;
      }
   }
}
