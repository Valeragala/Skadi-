package dev.dimasik.client.ui.screen;

import dev.dimasik.client.module.misc.BaseFinder;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.basefinder.BaseCatalog.Target;
import dev.dimasik.client.system.basefinder.BaseReports;
import dev.dimasik.client.system.basefinder.BaseReports.Finding;
import dev.dimasik.client.system.basefinder.BaseReports.Report;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.world.WaypointManager;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

/** Shared workspace inside the Classic and Neo ClickGUI viewports. Only the list below the toolbar scrolls. */
final class BaseFinderPanel {
   private enum View { BLOCKS, FILES, RECORDS, SETTINGS }
   private record Hit(float x, float y, float w, float h, Runnable action) {
      boolean contains(float mx, float my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());
   private static final String[] FILTERS = {"Все", "Ценные", "Механизмы", "Постройки", "Прочее"};
   private final Minecraft mc = Minecraft.getInstance();
   private final BaseFinder finder;
   private final BaseReports reports;
   private final ClickGuiHost host;
   private final List<Hit> hits = new ArrayList<>();
   private final Map<String, ItemStack> icons = new HashMap<>();
   private final String[] queries = {"", "", ""};
   private View view = View.BLOCKS;
   private Report selected;
   private List<Report> files = List.of();
   private List<?> entries = List.of();
   private int page, request, group;
   private int accent, text, muted, card;
   private float mx, my, top, bottom, listY;
   private float trackX, thumbHeight, thumbTop, overflow, grab = Float.NaN;
   private boolean loading, more, editing, selectAll;
   private SliderSetting number;
   private String draft = "", status = "";
   private long statusUntil, searchAt;

   BaseFinderPanel(BaseFinder finder, ClickGuiHost host) {
      this.finder = finder;
      this.reports = finder.reports();
      this.host = host;
      filter();
   }

   // Classic constructs its screen before Minecraft binds the item components.
   private void prepareIcons() {
      for (Target target : finder.catalog().targets()) icons.put(target.name(), icon(target.block()));
      icons.put("Житель", new ItemStack(Items.VILLAGER_SPAWN_EGG));
      icons.put("Зомби-житель", new ItemStack(Items.ZOMBIE_VILLAGER_SPAWN_EGG));
      icons.put("Гаст", new ItemStack(Items.GHAST_SPAWN_EGG));
      icons.put("Эндермен", new ItemStack(Items.ENDERMAN_SPAWN_EGG));
      icons.put("Игрок", new ItemStack(Items.PLAYER_HEAD));
      icons.put("Отчёт", new ItemStack(Items.WRITABLE_BOOK));
   }

   private static ItemStack icon(Block block) {
      if (block == Blocks.COCOA) return new ItemStack(Items.COCOA_BEANS);
      if (block == Blocks.REDSTONE_WIRE) return new ItemStack(Items.REDSTONE);
      if (block == Blocks.FARMLAND) return new ItemStack(Items.DIRT);
      if (block == Blocks.FROSTED_ICE) return new ItemStack(Items.ICE);
      if (block == Blocks.WALL_TORCH) return new ItemStack(Items.TORCH);
      if (block == Blocks.SOUL_WALL_TORCH) return new ItemStack(Items.SOUL_TORCH);
      if (block == Blocks.REDSTONE_WALL_TORCH) return new ItemStack(Items.REDSTONE_TORCH);
      return new ItemStack(block.asItem() == Items.AIR ? Items.STONE : block.asItem());
   }


   private void show(View next) {
      clearFocus();
      request++;
      view = next;
      page = 0;
      loading = more = false;
      statusUntil = searchAt = 0;
      host.resetGuiScroll();
      if (next == View.FILES) load(reports.files());
      else if (next == View.RECORDS) readPage();
      else if (next == View.BLOCKS) filter();
   }

   private static int group(int tier) {
      return tier >= 85 ? 1 : tier >= 60 ? 2 : tier >= 30 ? 3 : 4;
   }

   private String query() {
      return queries[view.ordinal()].trim().toLowerCase(Locale.ROOT);
   }

   private void filter() {
      String q = query();
      if (view == View.BLOCKS) {
         entries = finder.catalog().targets().stream().filter(t -> group == 0 || group(t.tier()) == group).filter(t -> q.isEmpty() || t.name().toLowerCase(Locale.ROOT).contains(q)
            || t.option().m_1181().contains(q) || t.block().getName().getString().toLowerCase(Locale.ROOT).contains(q)).toList();
      } else if (view == View.FILES) {
         entries = files.stream().filter(f -> (f.name() + " " + f.file().getFileName()).toLowerCase(Locale.ROOT).contains(q)).toList();
      }
   }

   private void readPage() {
      searchAt = 0;
      load(reports.read(selected, query(), page));
   }

   private void load(CompletableFuture<? extends List<?>> result) {
      int token = ++request;
      loading = true;
      more = false;
      entries = List.of();
      host.resetGuiScroll();
      result.whenCompleteAsync((list, error) -> {
         if (token != request) return;
         loading = false;
         if (error != null) {
            notice("Ошибка чтения отчёта");
         } else if (view == View.FILES) {
            files = list.stream().map(Report.class::cast).toList();
            filter();
         } else {
            more = list.size() > BaseReports.PAGE_SIZE;
            entries = more ? list.subList(0, BaseReports.PAGE_SIZE) : list;
         }
      }, mc);
   }


   float render(float x, float top, float w, float height, float scroll, float mx, float my) {
      if (icons.isEmpty()) prepareIcons();
      this.top = listY = top;
      bottom = top + height;
      this.mx = mx;
      this.my = my;
      hits.clear();
      accent = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      text = ThemeEditor.m_3820(ThemeColorRole.CATEGORY_TEXT);
      muted = ThemeEditor.m_3820(ThemeColorRole.SUR_TEXT);
      card = ThemeEditor.m_3820(ThemeColorRole.OUTLINE);
      if (searchAt != 0 && System.currentTimeMillis() >= searchAt) readPage();
      float tabW = (w - 156) / 3;
      float y = top + 12;
      int enabled = (int)finder.catalog().targets().stream().filter(Target::enabled).count();
      button(x, y, tabW, 32, "Блоки   " + enabled + " / " + finder.catalog().targets().size(), view == View.BLOCKS, () -> show(View.BLOCKS));
      button(x + tabW + 6, y, tabW, 32, "Базы", view == View.FILES || view == View.RECORDS, () -> show(View.FILES));
      button(x + (tabW + 6) * 2, y, tabW, 32, "Настройки", view == View.SETTINGS, () -> show(View.SETTINGS));
      toggle(x + w - 132, y, 132, 32, "Сканер", finder.m_776(), finder::m_789);
      y += 43;
      if (view == View.BLOCKS) {
         search(x, y, w - 222, "Найти блок по названию или ID");
         button(x + w - 215, y, 104, 29, "Выбрать все", false, () -> selectBlocks(true));
         button(x + w - 104, y, 104, 29, "Снять все", false, () -> selectBlocks(false));
         y += 38;
         float chip = (w - 24) / FILTERS.length;
         for (int i = 0; i < FILTERS.length; i++) {
            int id = i;
            button(x + (chip + 6) * i, y, chip, 25, FILTERS[i], i == group, () -> {
               group = id;
               filter();
               host.resetGuiScroll();
            });
         }
         y += 35;
      } else if (view == View.FILES) {
         search(x, y, w - 118, "Поиск по отчётам и анархиям");
         button(x + w - 111, y, 111, 29, "Обновить", false, () -> show(View.FILES));
         y += 41;
         label("Сохранённые отчёты", x, y, 13, text);
         right("config/dimasik/basefinder", x + w, y + 1, 11, muted);
         y += 26;
      } else if (view == View.RECORDS) {
         button(x, y, 100, 29, "К отчётам", false, () -> show(View.FILES));
         search(x + 107, y, w - 225, "Поиск по названию, координатам или дате");
         button(x + w - 111, y, 111, 29, "Обновить", false, this::readPage);
         y += 42;
         label(fit(selected.name(), w * .4f, 13), x, y, 13, text);
         if (page > 0 || more) {
            if (page > 0) button(x+w-102, y-5, 30, 23, "<", false, () -> { page--; readPage(); });
            center(Integer.toString(page+1), x+w-51, y, 12, text);
            if (more) button(x+w-30, y-5, 30, 23, ">", false, () -> { page++; readPage(); });
         }
         y += 28;
      }
      if (System.currentTimeMillis() < statusUntil) center(status, x + w * .61f, y - 27, 12, accent);
      listY = y;
      float viewport = bottom - y;
      AimbotComponent5.m_4860(x, y, w, viewport);
      float content;
      try {
         if (view == View.SETTINGS) content = settings(x, y + scroll, w);
         else if (entries.isEmpty()) {
            String empty = loading ? "Загрузка..." : view == View.FILES && files.isEmpty() ? "Нет сохранённых отчётов" : "Ничего не найдено";
            center(empty, x + w / 2, y + viewport / 2 - 20, 16, text);
            if (!loading) center(view == View.FILES && files.isEmpty() ? "Включите сканер и запись в файл" : "Измените запрос или фильтр",
               x + w / 2, y + viewport / 2 + 7, 12, muted);
            content = 0;
         } else content = list(x, y, w - 7, scroll);
      } finally {
         AimbotComponent5.m_4828();
      }
      // Classic supplies a draggable scrollbar for all categories.
      overflow = host instanceof NeoClickGuiScreen ? content - viewport : 0;
      if (overflow > 0) {
         trackX = x + w - 3;
         thumbHeight = Math.max(18, viewport * viewport / content);
         thumbTop = y + Math.clamp(-scroll / overflow, 0, 1) * (viewport - thumbHeight);
         box(trackX, y, 3, viewport, card);
         box(trackX, thumbTop, 3, thumbHeight, accent);
      }
      return y - top + content;
   }

   private void selectBlocks(boolean enabled) {
      for (Object entry : entries) ((Target)entry).enable(enabled);
      finder.refreshFilter();
   }

   private float list(float x, float top, float w, float scroll) {
      int columns = view == View.BLOCKS ? (w >= 680 ? 3 : 2) : 1;
      int step = view == View.BLOCKS ? 46 : 58;
      float width = (w + 7) / columns - 7;
      int first = Math.max(0, (int)Math.floor(-scroll / step)) * columns;
      for (int i = first; i < entries.size(); i++) {
         float y = top + scroll + i / columns * step;
         if (y > bottom) break;
         float left = x + i % columns * (width + 7);
         Object entry = entries.get(i);
         if (entry instanceof Target target) {
            boolean active = target.enabled();
            surface(left, y, width, 39, false);
            AimbotComponent5.m_4851(icons.get(target.name()), left + 10, y + 9, 1.32f, false);
            int size = width(target.name(), 12) <= width - 87 ? 12 : 11;
            label(fit(target.name(), width - 87, size), left + 40, y + 13, size, active ? text : muted);
            switchKnob(left + width - 40, y + 12, active);
            hit(left, y, width, 39, () -> {
               target.enable(!target.enabled());
               finder.refreshFilter();
            });
         } else if (entry instanceof Report file) {
            surface(x, y, width, 51, false);
            AimbotComponent5.m_4851(icons.get("Отчёт"), x + 12, y + 14, 1.45f, false);
            label(fit(file.name(), width - 330, 13), x + 48, y + 9, 13, text);
            label(fit(file.file().getFileName().toString(), width - 330, 11), x + 48, y + 29, 11, muted);
            right(DATE.format(Instant.ofEpochMilli(file.modified())), x + width - 119, y + 10, 12, text);
            right(Math.max(1, (file.bytes() + 1023) / 1024) + " KB", x + width - 119, y + 29, 11, muted);
            box(x + width - 99, y + 11, 88, 29, alpha(accent, .15f));
            center("Открыть", x + width - 55, y + 19, 12, accent);
            hit(x, y, width, 51, () -> {
               selected = file;
               queries[2] = "";
               show(View.RECORDS);
            });
         } else {
            Finding record = (Finding)entry;
            surface(x, y, width, 51, false);
            ItemStack icon = icons.getOrDefault(record.name(), icons.get(record.name().startsWith("Игрок") ? "Игрок" : "Отчёт"));
            AimbotComponent5.m_4851(icon, x + 12, y + 14, 1.45f, false);
            label(fit(record.name(), width - 430, 13), x + 48, y + 9, 13, text);
            label(record.time() + (record.anarchy() > 0 ? "   /   №" + record.anarchy() : ""), x + 48, y + 29, 11, muted);
            var pos = record.pos();
            right("X  " + pos.getX() + "     Y  " + pos.getY() + "     Z  " + pos.getZ(), x + width - 219, y + 18, 12, text);
            button(x + width - 197, y + 11, 103, 29, "Копировать", false, () -> copy(record));
            button(x + width - 87, y + 11, 77, 29, "Метка", true, () -> mark(record));
            hit(x, y, width - 204, 51, () -> { copy(record); mark(record); });
         }
      }
      return ((entries.size() + columns - 1) / columns) * step + 4;
   }

   private float settings(float x, float y, float w) {
      float start = y;
      float half = (w - 16) / 2;
      int index = 0;
      for (var option : finder.m_784()) {
         if (!option.m_8766().getAsBoolean()) continue;
         if (option instanceof MultiChoiceSetting choice) {
            if (index % 2 != 0) index++;
            float row = y + index / 2 * 48;
            label(choice.m_8764(), x + 10, row + 12, 12, muted);
            float size = (w - 135) / choice.m_8768().size();
            int i = 0;
            for (var entry : choice.m_8768()) {
               button(x + 126 + size * i++, row + 2, size - 6, 34, entry.m_1181(), entry == choice.m_7564(),
                  () -> choice.m_1767(entry));
            }
            index += 2;
         } else if (option instanceof SliderSetting || option instanceof CheckboxSetting) {
            float left = x + (half + 8) * (index % 2);
            float row = y + index / 2 * 48;
            if (option instanceof CheckboxSetting toggle) {
               toggle(left, row, half, 40, toggle.m_8764(), toggle.m_8768(), () -> {
                  toggle.m_823(!toggle.m_8768());
                  finder.refreshFilter();
               });
            } else {
               SliderSetting value = (SliderSetting)option;
               surface(left, row, half, 40, false);
               label(fit(option.m_8764(), half - 150, 12), left + 10, row + 13, 12, text);
               float bx = left + half - 135;
               float step = value.m_817();
               button(bx, row + 6, 26, 28, "−", false, () -> value.m_823(value.m_8768() - step));
               button(bx + 102, row + 6, 26, 28, "+", false, () -> value.m_823(value.m_8768() + step));
               box(bx + 30, row + 6, 68, 28, alpha(accent, number == value ? .27f : .09f));
               String displayed = number == value ? draft + cursor() : Integer.toString(value.m_8768().intValue());
               center(displayed, bx + 64, row + 13, 12, number == value ? accent : text);
               hit(bx + 30, row + 6, 68, 28, () -> {
                  number = value;
                  draft = Integer.toString(value.m_8768().intValue());
                  editing = selectAll = true;
               });
            }
            index++;
         }
      }
      y += (index + 1) / 2 * 48;
      label("Нажмите на число, чтобы ввести своё значение. Enter — сохранить.", x + 4, y + 6, 12, muted);
      return y - start + 36;
   }

   private void mark(Finding hit) {
      var way = WaypointManager.m_1271();
      String base = hit.name().replaceAll("[^\\p{L}0-9_-]+", "_");
      String name = base;
      for (int i = 2; way.m_1269(name).isPresent(); i++) {
         if (way.m_1269(name).orElseThrow().pos().equals(hit.pos())) {
            notice("Метка уже есть");
            return;
         }
         name = base + "-" + i;
      }
      way.m_1262(name, hit.pos());
      notice("Метка добавлена");
   }

   private void copy(Finding hit) {
      mc.keyboardHandler.setClipboard(hit.coords());
      notice("Скопировано  " + hit.coords());
   }

   private void notice(String value) {
      status = value;
      statusUntil = System.currentTimeMillis() + 2200;
   }

   private void search(float x, float y, float w, String hint) {
      surface(x, y, w, 29, editing);
      String value = queries[view.ordinal()];
      AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9591(), "t", x + 10, y + 9, 11, editing ? accent : muted);
      if (value.isEmpty() && !editing) label(hint, x + 30, y + 8, 12, muted);
      else {
         String visible = fit(value + cursor(), w - 88, 12);
         if (editing && selectAll) box(x + 28, y + 5, width(visible, 12) + 5, 19, alpha(accent, .28f));
         label(visible, x + 30, y + 8, 12, text);
      }
      if (value.isEmpty()) right("Ctrl + F", x + w - 10, y + 9, 10, muted);
      else {
         AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9591(), "9", x + w - 20, y + 9, 10, muted);
         hit(x + w - 28, y, 28, 29, () -> changeQuery(""));
      }
      hit(x, y, w - 28, 29, () -> editing = true);
   }

   private String cursor() {
      return editing && !selectAll && System.currentTimeMillis() / 500 % 2 == 0 ? "|" : "";
   }

   private void changeQuery(String value) {
      queries[view.ordinal()] = value;
      page = 0;
      host.resetGuiScroll();
      if (view == View.RECORDS) {
         request++;
         loading = true;
         entries = List.of();
         searchAt = System.currentTimeMillis() + 180;
      } else filter();
   }

   private void surface(float x, float y, float w, float h, boolean active) {
      boolean hover = mx >= x && mx < x + w && my >= Math.max(top, y) && my < Math.min(bottom, y + h);
      box(x, y, w, h, card);
      if (active || hover) box(x, y, w, h, alpha(accent, active ? .19f : .08f));
      if (active) AimbotComponent5.m_4854(x, y, w, h, 1f, 7f, alpha(accent, .48f));
   }

   private void button(float x, float y, float w, float h, String title, boolean active, Runnable action) {
      surface(x, y, w, h, active);
      center(title, x + w / 2, y + (h - 12) / 2, 12, active ? accent : text);
      hit(x, y, w, h, action);
   }

   private void toggle(float x, float y, float w, float h, String title, boolean active, Runnable action) {
      surface(x, y, w, h, false);
      label(title, x + 11, y + (h - 12) / 2, 12, text);
      switchKnob(x + w - 40, y + (h - 15) / 2, active);
      hit(x, y, w, h, action);
   }

   private void switchKnob(float x, float y, boolean active) {
      box(x, y, 29, 15, active ? accent : ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_STATE));
      box(x + (active ? 16 : 2), y + 2, 11, 11, active ? 0xffffffff : 0xffb0b6c4);
   }

   private static int alpha(int color, float value) { return AmbienceUtils.m_2306(color, value); }
   private static void box(float x, float y, float w, float h, int color) {
      AimbotComponent5.m_4817(x, y, w, h, Math.min(7, Math.min(w, h) / 2), color);
   }

   private static float width(String s, int size) { return AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), s, size); }
   private static void label(String s, float x, float y, int size, int color) {
      AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), s, x, y, size, color);
   }
   private static void center(String s, float x, float y, int size, int color) { label(s, x - width(s, size) / 2, y, size, color); }
   private static void right(String s, float x, float y, int size, int color) { label(s, x - width(s, size), y, size, color); }
   private static String fit(String s, float max, int size) {
      if (width(s, size) <= max) return s;
      int end = s.length();
      while (end > 0 && width(s.substring(0, end) + "…", size) > max) end--;
      return s.substring(0, end) + "…";
   }

   private void hit(float x, float y, float w, float h, Runnable action) {
      float start = Math.max(y, listY);
      if (start < bottom && y + h > start) hits.add(new Hit(x, start, w, Math.min(y + h, bottom) - start, action));
   }

   boolean click(float x, float y, int button) {
      if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || y < top || y >= bottom) return false;
      clearFocus();
      if (overflow > 0 && y >= listY && Math.abs(x - trackX) < 5) {
         grab = y >= thumbTop && y <= thumbTop + thumbHeight ? y - thumbTop : thumbHeight / 2;
         return drag(y);
      }
      for (Hit hit : hits) {
         if (hit.contains(x, y)) {
            hit.action.run();
            return true;
         }
      }
      return false;
   }

   boolean isEditing() { return editing; }

   boolean drag(float y) {
      if (Float.isNaN(grab) || overflow <= 0 || !(host instanceof NeoClickGuiScreen neo)) return false;
      float fraction = Math.clamp((y - listY - grab) / (bottom - listY - thumbHeight), 0, 1);
      neo.setBaseFinderScroll(-fraction * overflow);
      return true;
   }

   void release() { grab = Float.NaN; }

   void clearFocus() {
      release();
      if (number != null && draft.matches("-?[0-9]{1,6}")) number.m_823(Float.parseFloat(draft));
      number = null;
      editing = selectAll = false;
   }

   boolean key(int key, int modifiers) {
      boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
      if (key == GLFW.GLFW_KEY_F && ctrl && view != View.SETTINGS) {
         editing = selectAll = true;
         return true;
      }
      if (!editing) {
         if (key == GLFW.GLFW_KEY_ESCAPE && view == View.RECORDS) {
            show(View.FILES);
            return true;
         }
         return false;
      }
      String value = number != null ? draft : queries[view.ordinal()];
      if (key == GLFW.GLFW_KEY_ESCAPE) {
         number = null;
         clearFocus();
      } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
         clearFocus();
      } else if (ctrl && key == GLFW.GLFW_KEY_A) {
         selectAll = true;
      } else if (ctrl && key == GLFW.GLFW_KEY_V) {
         append(mc.keyboardHandler.getClipboard());
      } else if (ctrl && key == GLFW.GLFW_KEY_C) {
         mc.keyboardHandler.setClipboard(value);
      } else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
         if (selectAll || key == GLFW.GLFW_KEY_DELETE) value = "";
         else if (!value.isEmpty()) value = value.substring(0, value.offsetByCodePoints(value.length(), -1));
         if (number != null) draft = value;
         else changeQuery(value);
         selectAll = false;
      }
      return true;
   }

   boolean character(String value, int codepoint) {
      if (editing && !Character.isISOControl(codepoint)) append(value);
      return editing;
   }

   private void append(String value) {
      String clean = value.replaceAll("[\\r\\n\\t]", "");
      if (number != null) {
         String next = (selectAll ? "" : draft) + clean;
         if (!next.matches("-?[0-9]{0,6}")) return;
         draft = next;
      } else {
         String next = (selectAll ? "" : queries[view.ordinal()]) + clean;
         changeQuery(next.substring(0, Math.min(next.length(), 128)));
      }
      selectAll = false;
   }
}
