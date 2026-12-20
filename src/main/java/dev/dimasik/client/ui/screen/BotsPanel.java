package dev.dimasik.client.ui.screen;

import dev.dimasik.client.module.misc.Bots;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.client.HeadlessBots_SavedBot;
import dev.dimasik.client.system.bot.modules.BotModuleManager;
import dev.dimasik.client.system.bot.via.BotProtocolVersions;
import dev.dimasik.client.system.bot.via.BotProtocolVersions_Entry;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/** Bot management embedded in the ClickGUI. */
final class BotsPanel {
   private final Bots bots;
   private final Runnable resetScroll;
   private final List<Hit> hits = new ArrayList<>();
   private int tab;
   private String name = "";
   private String prefix = "";
   private String count = "3";
   private String selected;
   private String botServer = "";
   private String botProxy = "";
   private String feedback = "";
   private Supplier<String> focused;
   private Consumer<String> edit;
   private boolean selectAll;
   private String focusedField;
   private float top, bottom;
   private final BotPreviewPane preview;

   BotsPanel(Bots bots, Runnable resetScroll) {
      this.bots = bots;
      this.resetScroll = resetScroll;
      this.preview = new BotPreviewPane(bots, message -> this.feedback = message);
      bots.ensureStateLoaded();
      bots.importPanelAccounts();
   }

   boolean isEditing() { return edit != null; }
   void clearFocus() { focused = null; edit = null; focusedField = null; selectAll = false; }

   /** Живой экран выбранного бота, который выезжает справа от меню. */
   BotPreviewPane preview() { return preview; }

   /** Сколько места справа от окна меню сейчас занимает живой экран. */
   float previewSpace() { return (BotPreviewPane.GAP + BotPreviewPane.WIDTH) * preview.reveal(); }

   float render(float x, float top, float width, float height, float scroll) {
      this.top = top; this.bottom = top + height; hits.clear();
      float y = top + scroll;
      float third = (width - 12) / 3;
      button(x, y, third, 29, "Боты (" + HeadlessBots.savedBots().size() + ")", tab == 0, () -> switchTab(0));
      button(x + third + 6, y, third, 29, "Один бот", tab == 1, () -> switchTab(1));
      button(x + (third + 6) * 2, y, third, 29, "Несколько ботов", tab == 2, () -> switchTab(2));
      y += 39;
      if (tab == 0) y = renderList(x, y, width);
      else y = renderCreate(x, y, width, tab == 2);
      return y - top - scroll + 8;
   }

   private float renderList(float x, float y, float w) {
      float small = 92;
      field(x, y, w - small * 2 - 12, serverHint(), bots::panelServer, bots::panelServer, false);
      button(x + w - small * 2 - 6, y, small, 25, "Войти всем", true, () -> { bots.launch(); feedback = bots.statusLine(); });
      button(x + w - small, y, small, 25, "Выйти всем", false, () -> { bots.stopAll(); feedback = bots.statusLine(); });
      y += 32;
      text("Онлайн: " + bots.onlineCount() + " / " + HeadlessBots.savedBots().size(), x + 4, y + 5, ThemeColorRole.SUR_TEXT);
      button(x + w - 138, y, 138, 22, "Вернуться к себе", false, bots::leave);
      y += 29;
      if (!feedback.isEmpty()) { text(feedback, x + 4, y + 4, ThemeColorRole.SUR_TEXT); y += 22; }
      List<HeadlessBots_SavedBot> saved = HeadlessBots.savedBots();
      if (saved.isEmpty()) { text("Ботов пока нет — добавь их во вкладке «Один бот»", x + 4, y + 8, ThemeColorRole.SUR_TEXT); return y + 35; }
      text("Нажми на ник — справа появится живой экран бота", x + 4, y + 2, ThemeColorRole.SUR_TEXT);
      y += 20;
      for (HeadlessBots_SavedBot entry : saved) {
         String n = entry.name();
         boolean online = HeadlessBots.isOnline(n);
         BotClient client = HeadlessBots.get(n);
         boolean shown = preview.shows(n);
         box(x, y, w, 48, ThemeColorRole.OUTLINE);
         if (shown) {
            int accent = ThemeEditor.m_3820(ThemeColorRole.MAIN);
            AimbotComponent5.m_4817(x, y, w, 48, 5, AmbienceUtils.m_2306(accent, 0.16F));
            AimbotComponent5.m_4817(x, y + 8, 2, 32, 1, accent);
         }
         float bx = x + w - 3 * 68 - 8;
         AimbotComponent5.m_4817(x + 11, y + 10, 8, 8, 4, BotPreviewPane.dot(n));
         text(n, x + 26, y + 7, ThemeColorRole.CATEGORY_TEXT);
         text(BotPreviewPane.fit(BotPreviewPane.activity(client, n), bx - x - 56, 12), x + 26, y + 26, ThemeColorRole.SUR_TEXT);
         text(shown ? "‹" : "›", bx - 18, y + 18, ThemeColorRole.SUR_TEXT);
         button(bx, y + 11, 64, 25, online ? "Выйти" : "Войти", online, () -> {
            if (HeadlessBots.isOnline(n)) bots.stop(n); else bots.launchOne(n);
            feedback = bots.statusLine();
         });
         button(bx + 68, y + 11, 64, 25, "Модули", n.equals(selected), () -> selectBot(n));
         button(bx + 136, y + 11, 64, 25, "Удалить", false, () -> {
            bots.removePanelAccount(n);
            preview.forget(n);
            if (n.equals(selected)) selected = null;
         });
         // Вся остальная строка — сам бот: кнопки выше проверяются раньше неё.
         hit(x, y, w, 48, () -> { clearFocus(); preview.toggle(n); });
         y += 54;
         if (n.equals(selected)) {
            float half = (w - 40) / 2;
            field(x + 16, y, half, "Сервер бота (пусто — общий)", () -> botServer, value -> botServer = value, false);
            field(x + 24 + half, y, half, "Прокси бота (пусто — без прокси)", () -> botProxy, value -> botProxy = value, false);
            y += 30;
            button(x + 16, y, half, 23, "Сохранить адреса", false, () -> {
               HeadlessBots.setServerAddress(n, botServer);
               HeadlessBots.setProxy(n, botProxy);
               feedback = "Адреса сохранены: " + n + " (после перезахода)";
            });
            int protocol = HeadlessBots.getProtocolVersion(n);
            button(x + 24 + half, y, half, 23, "Версия: " + BotProtocolVersions.label(protocol), false, () -> nextVersion(n));
            y += 29;
            for (String module : BotModuleManager.supportedModuleNames()) {
               boolean enabled = moduleEnabled(n, module);
               button(x + 16, y, w - 32, 23, module + (enabled ? "   ВКЛ" : "   ВЫКЛ"), enabled, () -> {
                  HeadlessBots.setModuleEnabled(n, module, !moduleEnabled(n, module));
               });
               y += 27;
            }
         }
      }
      return y;
   }

   /** Подсказка пустого поля IP: показывает, куда боты пойдут без него. */
   private String serverHint() {
      var current = Minecraft.getInstance().getCurrentServer();
      return current == null ? "Впиши IP, например mc.holyworld.me" : "Пусто — " + current.ip;
   }

   private void switchTab(int next) {
      tab = next;
      resetScroll.run();
      clearFocus();
      feedback = "";
   }

   private float renderCreate(float x, float y, float w, boolean batch) {
      float half = (w - 10) / 2;
      heading(batch ? "Массовое создание" : "Новый бот", x, y);
      y += 20;
      text(batch ? "Каждый бот получит префикс и свой номер" : "Бот будет создан с указанным ниже ником", x + 2, y, ThemeColorRole.SUR_TEXT);
      y += 21;
      if (batch) {
         label("Префикс", x, y); label("Количество", x + half + 10, y); y += 16;
         field(x, y, half, "Префикс ника", () -> prefix, value -> prefix = value, false);
         field(x + half + 10, y, half, "Количество (1–256)", () -> count, value -> count = value.replaceAll("[^0-9]", ""), false);
      } else {
         label("Ник бота", x, y); y += 16;
         field(x, y, w, "Ник бота (1–16 символов)", () -> name, value -> name = value, false);
      }
      y += 36;
      label("IP сервера", x, y); label("SOCKS5 прокси", x + half + 10, y); y += 16;
      field(x, y, half, serverHint(), bots::panelServer, bots::panelServer, false);
      field(x + half + 10, y, half, "Необязательно", bots::panelProxy, bots::panelProxy, false); y += 36;
      label("Пароль для регистрации и входа", x, y); y += 16;
      field(x, y, w, "Пароль", bots::password, bots::panelPassword, true); y += 38;
      if (batch) {
         button(x, y, w, 29, "Создать несколько ботов", true, this::addBatch);
      } else {
         button(x, y, half, 29, "Добавить в список", false, () -> add(false));
         button(x + half + 10, y, half, 29, "Добавить и войти", true, () -> add(true));
      }
      y += 39;
      if (!feedback.isEmpty()) { text(feedback, x + 2, y + 2, ThemeColorRole.CATEGORY_TEXT); y += 22; }
      heading("Настройки по умолчанию", x, y); y += 23;
      toggle(x, y, half, "Авторегистрация", bots.panelAutoRegister(), () -> bots.panelAutoRegister(!bots.panelAutoRegister()));
      toggle(x + half + 10, y, half, "AutoSprint", bots.panelAutoSprint(), () -> bots.panelAutoSprint(!bots.panelAutoSprint())); y += 32;
      toggle(x, y, w, "Дублировать чат ботов в мой чат", bots.panelMirrorChat(), () -> bots.panelMirrorChat(!bots.panelMirrorChat())); y += 36;
      text("Регистрация и вход — только по запросу сервера.", x + 2, y, ThemeColorRole.SUR_TEXT); y += 22;
      return y;
   }

   private void heading(String value, float x, float y) {
      AimbotComponent5.m_4817(x, y + 2, 3, 14, 1.5F, ThemeEditor.m_3820(ThemeColorRole.MAIN));
      text(value, x + 10, y + 3, ThemeColorRole.CATEGORY_TEXT);
   }
   private void label(String value, float x, float y) { text(value, x + 3, y, ThemeColorRole.SUR_TEXT); }
   private void toggle(float x, float y, float w, String label, boolean active, Runnable action) {
      box(x, y, w, 27, ThemeColorRole.OUTLINE);
      text(label, x + 8, y + 8, ThemeColorRole.CATEGORY_TEXT);
      int accent = ThemeEditor.m_3820(active ? ThemeColorRole.MAIN : ThemeColorRole.DEACTIVE_STATE);
      AimbotComponent5.m_4817(x + w - 38, y + 6, 29, 15, 7, AmbienceUtils.m_2306(accent, active ? 0.72F : 0.7F));
      AimbotComponent5.m_4817(x + w - (active ? 23 : 36), y + 8, 11, 11, 5.5F, 0xFFF1F1F5);
      hit(x, y, w, 27, () -> { clearFocus(); action.run(); });
   }

   private boolean moduleEnabled(String name, String module) {
      if (HeadlessBots.isOnline(name)) return HeadlessBots.isModuleEnabled(name, module);
      var profile = HeadlessBots.PROFILES.get(HeadlessBots.key(name));
      if (profile != null && profile.has(module)) return HeadlessBots.isModuleEnabledInProfile(name, module);
      if (module.equals("AutoRegister")) return bots.panelAutoRegister();
      if (module.equals("AutoSprint")) return bots.panelAutoSprint();
      return false;
   }
   private void selectBot(String name) {
      clearFocus();
      if (name.equals(selected)) { selected = null; return; }
      selected = name;
      botServer = HeadlessBots.getServerAddress(name);
      botProxy = HeadlessBots.getProxy(name);
      if (botProxy == null) botProxy = "";
   }
   private void nextVersion(String name) {
      int current = HeadlessBots.getProtocolVersion(name);
      List<BotProtocolVersions_Entry> versions = BotProtocolVersions.ENTRIES.stream().filter(e -> e.protocol() == -1 || e.protocol() >= 754).toList();
      int index = 0;
      for (int i = 0; i < versions.size(); i++) if (versions.get(i).protocol() == current) { index = i; break; }
      HeadlessBots.setProtocolVersion(name, versions.get((index + 1) % versions.size()).protocol());
      HeadlessBots.savePersistentState();
      feedback = "Версия изменится после перезахода";
   }

   private void add(boolean connect) {
      String n = name.trim();
      if (!n.matches("[A-Za-z0-9_]{1,16}")) { feedback = "Ник: 1–16 букв, цифр или _"; return; }
      boolean added = HeadlessBots.add(n);
      String proxy = bots.panelProxy();
      if (proxy != null && !proxy.isBlank()) HeadlessBots.setProxy(n, proxy.trim());
      HeadlessBots.savePersistentState();
      feedback = added ? "Добавлен: " + n : "Бот уже существует: " + n;
      if (connect) feedback = bots.launchOne(n) ? "Подключается: " + n : bots.statusLine();
   }
   private void addBatch() {
      int amount;
      try { amount = Integer.parseInt(count); } catch (NumberFormatException e) { feedback = "Укажи количество от 1 до 256"; return; }
      if (amount < 1 || amount > 256 || !prefix.matches("[A-Za-z0-9_]{1,12}")) { feedback = "Префикс: 1–12 символов; количество: 1–256"; return; }
      int added = 0;
      for (int i = 1; i <= amount; i++) {
         String n = prefix + i;
         if (HeadlessBots.add(n)) {
            if (bots.panelProxy() != null && !bots.panelProxy().isBlank()) HeadlessBots.setProxy(n, bots.panelProxy().trim());
            added++;
         }
      }
      HeadlessBots.savePersistentState(); feedback = "Добавлено ботов: " + added;
   }

   private void field(float x, float y, float w, String hint, Supplier<String> get, Consumer<String> set, boolean secret) {
      box(x, y, w, 25, ThemeColorRole.OUTLINE);
      if (hint.equals(focusedField)) {
         AimbotComponent5.m_4817(x, y + 23, w, 2, 1, ThemeEditor.m_3820(ThemeColorRole.MAIN));
      }
      String value = get.get(); if (value == null) value = "";
      String visible = value.isEmpty() ? hint : secret ? "•".repeat(Math.min(value.length(), 32)) : value;
      AimbotComponent5.m_4860(x + 5, y, w - 10, 25);
      text(visible, x + 7, y + 7, value.isEmpty() ? ThemeColorRole.SUR_TEXT : ThemeColorRole.CATEGORY_TEXT);
      AimbotComponent5.m_4828();
      hit(x, y, w, 25, () -> { focused = get; edit = set; focusedField = hint; selectAll = false; });
   }
   private void button(float x, float y, float w, float h, String label, boolean active, Runnable action) {
      box(x, y, w, h, ThemeColorRole.OUTLINE);
      if (active) AimbotComponent5.m_4817(x, y, w, h, 5, AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.MAIN), 0.24F));
      AimbotComponent5.m_4860(x + 2, y, w - 4, h);
      text(label, x + 6, y + (h - 11) / 2, ThemeColorRole.CATEGORY_TEXT);
      AimbotComponent5.m_4828();
      hit(x, y, w, h, () -> { clearFocus(); action.run(); });
   }
   private void box(float x, float y, float w, float h, ThemeColorRole color) {
      AimbotComponent5.m_4817(x, y, w, h, 5, ThemeEditor.m_3820(color));
   }
   private void text(String text, float x, float y, ThemeColorRole color) {
      AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), text, x, y, 12, ThemeEditor.m_3820(color));
   }
   private void hit(float x, float y, float w, float h, Runnable action) { hits.add(new Hit(x,y,w,h,action)); }
   boolean click(float x, float y, int button) {
      if (button != 0 || y < top || y > bottom) return false;
      for (Hit hit : hits) if (x >= hit.x && x <= hit.x + hit.w && y >= hit.y && y <= hit.y + hit.h) { hit.action.run(); return true; }
      clearFocus(); return false;
   }
   boolean key(int key, int modifiers) {
      if (edit == null) return false;
      if (key == 256 || key == 257 || key == 335 || key == 258) { clearFocus(); return true; }
      if (key == 65 && (modifiers & 2) != 0) { selectAll = true; return true; }
      String value = focused.get(); if (value == null) value = "";
      if (key == 259 || key == 261) {
         if (selectAll || key == 261) value = "";
         else if (!value.isEmpty()) value = value.substring(0, value.offsetByCodePoints(value.length(), -1));
         edit.accept(value); selectAll = false; return true;
      }
      if (key == 86 && (modifiers & 2) != 0) { append(Minecraft.getInstance().keyboardHandler.getClipboard()); return true; }
      return true;
   }
   boolean character(String value, int codepoint) { if (edit == null) return false; if (!Character.isISOControl(codepoint)) append(value); return true; }
   private void append(String value) {
      String original = selectAll ? "" : focused.get(); if (original == null) original = "";
      String clean = value.replaceAll("[\\r\\n\\t]", "");
      String result = original + clean; edit.accept(result.length() > 512 ? result.substring(0,512) : result); selectAll = false;
   }
   private record Hit(float x, float y, float w, float h, Runnable action) {}
}
