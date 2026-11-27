package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.world.WaypointManager;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.mixin.ChatComponentMixin_2;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

/** Command layout correction and auction calculator adapted from Brokke. */
public class ChatHelper extends Module {
   private final CheckboxSetting hideChat = new CheckboxSetting("Скрывать чат игроков", false);
   private final CheckboxSetting eventGps = new CheckboxSetting("Авто-метка ивента", true);
   private final CheckboxSetting collapseDuplicates = new CheckboxSetting("Схлопывать одинаковые сообщения", true);
   private final AhEvent2<AntiServerSwapEvent> packets = this::onPacket;
   private String lastEvent = "";
   private long lastEventTime;
   private final CheckboxSetting calculator = new CheckboxSetting("Калькулятор /ah sell", true);
   private final CheckboxSetting layout = new CheckboxSetting("Исправлять раскладку", true);
   private static final Set<String> CHAT_MSG_COMMANDS = Set.of("msg", "tell", "w", "m", "pm", "r", "reply", "mail", "bc", "broadcast");
   private static final long DUPLICATE_WINDOW_MS = 30_000L;
   private static ChatHelper instance;
   private static ChatComponent duplicateChat;
   private static String duplicateBase;
   private static Component duplicateBaseComponent;
   private static int duplicateCount;
   private static long duplicateTime;

   public ChatHelper() {
      super("ChatHelper", "Помощник для чата", Category.MISC);
      instance = this;
      this.m_795(eventGps, calculator, layout, hideChat, collapseDuplicates);
      ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, type, timestamp) -> !shouldHide(message, true));
      ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !shouldHide(message, false));
      ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
         if (!(screen instanceof ChatScreen)) return;
         EditBox field = screen.children().stream().filter(EditBox.class::isInstance)
            .map(EditBox.class::cast).findFirst().orElse(null);
         if (field == null) return;
         ScreenEvents.afterExtract(screen).register((current, graphics, x, y, delta) -> renderPreview(graphics, field));
         ScreenKeyboardEvents.beforeKeyPress(screen).register((current, key) -> {
            if (m_776() && layout.m_8768() && (key.key() == 257 || key.key() == 335)) {
               field.setValue(modifyLocalCommand(field.getValue()));
            }
         });
      });
      ClientSendMessageEvents.MODIFY_COMMAND.register(command -> {
         if (!this.m_776()) return command;
         String result = this.layout.m_8768() ? processRussianCommand(command) : command;
         return this.calculator.m_8768() ? processCalculator(result) : result;
      });
   }

   /**
    * Collapses consecutive identical chat messages into the previous line, e.g.
    * {@code ▶ Аукцион обновлен[2x]} instead of many separate lines.
    *
    * @return true when the incoming message was merged and must not be added again.
    */
   public static boolean tryCollapseDuplicate(ChatComponent chat, Component content) {
      ChatHelper helper = instance();
      if (helper == null || !helper.m_776() || !helper.collapseDuplicates.m_8768() || chat == null || content == null) return false;
      String raw = content.getString();
      if (raw == null || raw.isBlank()) return false;

      List<GuiMessage> messages = ((ChatComponentMixin_2)chat).getMessages();
      if (messages == null || messages.isEmpty()) {
         resetDuplicateState();
         return false;
      }

      long now = System.currentTimeMillis();
      boolean consecutive = duplicateChat == chat && duplicateBase != null && duplicateBase.equals(raw)
         && now - duplicateTime <= DUPLICATE_WINDOW_MS;
      if (!consecutive) {
         duplicateChat = chat;
         duplicateBase = raw;
         duplicateBaseComponent = null;
         duplicateCount = 1;
         duplicateTime = now;
         return false;
      }

      int index = 0;
      GuiMessage last = messages.get(index);
      if (last == null || last.content() == null) return false;
      if (duplicateBaseComponent == null) duplicateBaseComponent = last.content().copy();

      duplicateCount++;
      duplicateTime = now;
      Component merged = duplicateBaseComponent.copy()
         .append(Component.literal("§7[§e" + duplicateCount + "x§7]"));
      messages.set(index, new GuiMessage(last.addedTime(), merged, last.signature(), last.source(), last.tag()));
      ((ChatComponentMixin_2)chat).invokeRefreshTrimmedMessages();
      return true;
   }

   private static ChatHelper instance() {
      if (instance == null && DimasikClient.m_9057() != null) {
         instance = DimasikClient.m_9057().m_9049().m_2801().stream()
            .filter(ChatHelper.class::isInstance)
            .map(ChatHelper.class::cast)
            .findFirst()
            .orElse(null);
      }
      return instance;
   }

   private static void resetDuplicateState() {
      duplicateChat = null;
      duplicateBase = null;
      duplicateBaseComponent = null;
      duplicateCount = 0;
      duplicateTime = 0L;
   }

   private static String modifyLocalCommand(String content) {
      if (content == null || !content.startsWith(".")) return content;
      int end = content.indexOf(' ');
      if (end < 0) end = content.length();
      String token = content.substring(1, end);
      return hasCyrillic(token) ? "." + fixRussianLayout(token) + content.substring(end) : content;
   }

   private void renderPreview(GuiGraphicsExtractor graphics, EditBox field) {
      if (!m_776() || !calculator.m_8768()) return;
      String value = field.getValue().trim();
      if (!value.startsWith("/")) return;
      String command = value.substring(1);
      if (layout.m_8768()) command = processRussianCommand(command);
      String converted = processCalculator(command);
      if (converted.equals(command)) {
         String lower = command.toLowerCase(Locale.ROOT);
         if (!(lower.startsWith("ah sell ") || lower.startsWith("ah dsell ") || lower.startsWith("ah bsell "))) return;
         int first = command.indexOf(' '), second = command.indexOf(' ', first + 1);
         if (second < 0 || evaluateMath(command.substring(second + 1)) == null) return;
      }
      int space = converted.lastIndexOf(' ');
      try {
         String formatted = String.format(Locale.GERMANY, "%,d", Long.parseLong(converted.substring(space + 1)));
         int x = field.getX() + 1, y = field.getY() - 16;
         graphics.fill(x, y, x + f_11537.font.width(formatted) + 8, y + 13, -602992360);
         graphics.text(f_11537.font, formatted, x + 4, y + 3, -657926, false);
      } catch (NumberFormatException ignored) { }
   }

   private static final Pattern ANGLE_CHAT_PATTERN = Pattern.compile("^(?:\\[[^\\]\\n\\r]+\\]\\s*)*<([^>\\n\\r]+)>\\s*.*$");
   private static final Pattern GLOBAL_LOCAL_PATTERN = Pattern.compile(
      "(?i)^(?:§[0-9a-fk-orx])*(?:\\[(G|L|GLOBAL|LOCAL|Г|Л|ГЛОБАЛ|ЛОКАЛ|ГЛОБАЛЬНЫЙ|ЛОКАЛЬНЫЙ|ЧАТ|WORLD|ВОРЛД|W)\\]|\\((G|L|Г|Л)\\))\\s*(?:\\[[^\\]\\n\\r]+\\]\\s*)*([~.*+!#@%^&?A-Za-z0-9_-]+)\\s*(?::|»|>|->|—)\\s*.*$"
   );
   private static final Pattern SERVER_PREFIX_PATTERN = Pattern.compile(
      "(?i)^(?:\\[|\\(|\\{)?(?:Server|Сервер|HolyWorld|FunTime|ReallyWorld|MST|Wellmore|Spigot|Bungee|Velocity|Proxy|Система|Инфо|Информация|Аукцион|Банк|Клан|Кланы|Анархия|Гриф|Внимание|Объявление|Донат|Помощь|Мини-игры|Лобби|Hub|Дуэли|PvP|Античит|Бот|АвтоБазар|Оповещение|Смерти|Смерть|Рестарт|Вайп|Предупреждение|Награда|Квест|Квесты|Рейтинг|Топ|Казино|Почта|Работы|Работа|Мир|Спавн)(?:\\]|\\)|\\})?[:\\s].*"
   );
   private static final String[] SERVER_SYMBOLS = new String[]{
      "▶", "»", "●", "★", "◆", "■", "✔", "✖", "⚔", "⚡", "⚙", "ℹ", "[!]", "(!)", "[?]", "(?)", "[+]", "[-]"
   };
   private static final Pattern PLAYER_MSG_PATTERN = Pattern.compile("^(?:\\[[^\\]\\n\\r]+\\]\\s*)*([A-Za-z0-9_.~+*!#@%^&?-]{3,24})\\s*(?::|»|>|->)\\s+.+$");

   private boolean shouldHide(Component text, boolean signed) {
      if (!m_776() || !hideChat.m_8768() || f_11537.player == null) return false;
      String localName = f_11537.player.getGameProfile().name();
      return isPlayerChatMessage(text, signed, localName, name -> isOnlinePlayer(name, f_11537));
   }
public static boolean isPlayerChatMessage(Component text, boolean signed, String localName, Predicate<String> online) {
      String raw = text.getString();
      if (raw != null && !raw.isBlank()) {
         String clean = raw.replaceAll("(?i)§[0-9a-fk-orx]", "").trim();
         if (clean.isEmpty()) {
            return false;
         } else if (isServerMessage(clean)) {
            return false;
         } else if (signed) {
            return !isLocalPlayer(clean, localName);
         } else {
            Matcher angleMatcher = ANGLE_CHAT_PATTERN.matcher(clean);
            if (angleMatcher.matches()) {
               return !isLocalName(cleanPlayerName(angleMatcher.group(1)), localName);
            } else {
               Matcher glMatcher = GLOBAL_LOCAL_PATTERN.matcher(clean);
               if (glMatcher.matches()) {
                  return !isLocalName(cleanPlayerName(glMatcher.group(3)), localName);
               } else {
                  Matcher pmMatcher = PLAYER_MSG_PATTERN.matcher(clean);
                  if (pmMatcher.matches()) {
                     String cleanSender = cleanPlayerName(pmMatcher.group(1));
                     return isLocalName(cleanSender, localName) ? false : online.test(cleanSender);
                  } else {
                     return false;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }
private static boolean isServerMessage(String clean) {
      if (clean == null || clean.isEmpty()) {
         return false;
      } else if (isEventContext(clean)) {
         return true;
      } else if (!clean.contains("находится на координатах") && !clean.contains("приземлился на координат") && !clean.contains("упал на координат")) {
         if (SERVER_PREFIX_PATTERN.matcher(clean).matches()) {
            return true;
         } else {
            for (String sym : SERVER_SYMBOLS) {
               if (clean.startsWith(sym)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return true;
      }
   }
private static String cleanPlayerName(String raw) {
      return raw == null ? "" : raw.replaceAll("^[~.*+!#@%^&?–— -]+", "").trim();
   }
private static boolean isLocalName(String sender, String localName) {
      return sender != null && localName != null ? sender.equalsIgnoreCase(localName) : false;
   }
private static boolean isLocalPlayer(String clean, String localName) {
      return clean != null && localName != null ? clean.toLowerCase(Locale.ROOT).contains(localName.toLowerCase(Locale.ROOT)) : false;
   }
private static boolean isOnlinePlayer(String name, Minecraft client) {
      if (name != null && !name.isEmpty() && client.getConnection() != null) {
         for (PlayerInfo entry : client.getConnection().getOnlinePlayers()) {
            if (entry != null && entry.getProfile() != null) {
               String pName = entry.getProfile().name();
               if (pName != null && pName.equalsIgnoreCase(name)) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }
   private static final Pattern EVENT_PATTERN_1 = Pattern.compile(
      "(?i)(?:▶\\s*)?([^\\n\\r—:\\d]+?)\\s+находится\\s+на\\s+координатах\\s+(-?\\d+)[,\\s]+(-?\\d+)[,\\s]+(-?\\d+)"
   );
   private static final Pattern EVENT_PATTERN_2 = Pattern.compile(
      "(?i)(?:▶\\s*)?([^\\n\\r—:\\d]+?)\\s+(?:упал|приземлился|появился|спавн)\\s+(?:на\\s+)?координат[ыах:]*\\s+(-?\\d+)[,\\s]+(-?\\d+)[,\\s]+(-?\\d+)"
   );
   private static final Pattern EVENT_PATTERN_3 = Pattern.compile("(?i)находится\\s+на\\s+координатах\\s+(-?\\d+)[,\\s]+(-?\\d+)[,\\s]+(-?\\d+)");
   private static final Pattern EVENT_PATTERN_4 = Pattern.compile("(?i)(?:координаты|координатах|корды)[:\\s]+(-?\\d+)[,\\s]+(-?\\d+)[,\\s]+(-?\\d+)");
   private static final Pattern EVENT_PATTERN_5 = Pattern.compile("(?i)X:\\s*(-?\\d+)[,\\s]+Y:\\s*(-?\\d+)[,\\s]+Z:\\s*(-?\\d+)");

   private void onPacket(AntiServerSwapEvent event) {
      if (!eventGps.m_8768() || f_11537.player == null || f_11537.level == null || !(event.m_5619() instanceof ClientboundSystemChatPacket packet)) return;
      parseEventMessage(packet.content().getString(), location -> {
         try {
            int x = Integer.parseInt(location.x()), y = Integer.parseInt(location.y()), z = Integer.parseInt(location.z());
            String key = location.name() + ":" + x + ":" + y + ":" + z;
            long now = System.currentTimeMillis();
            if (key.equals(lastEvent) && now - lastEventTime < 2500L) return;
            WaypointManager.m_1271().m_1266(location.name());
            WaypointManager.m_1271().m_1262(location.name(), new BlockPos(x, y, z));
            lastEvent = key;
            lastEventTime = now;
            f_11537.gui.hud.getChat().addPlayerMessage(Component.literal("§a[ChatHelper] §fМетка «§b" + location.name() + "§f»: §a" + x + " " + y + " " + z), null, null);
         } catch (NumberFormatException ignored) { }
      });
   }
   public record EventLocation(String name, String x, String y, String z) { }
public static void parseEventMessage(String rawMessage, Consumer<EventLocation> consumer) {
      if (rawMessage != null && !rawMessage.isEmpty()) {
         String clean = rawMessage.replaceAll("(?i)§[0-9a-fk-orx]", "").trim();
         if (!clean.isEmpty() && !clean.startsWith("[ChatHelper]")) {
            Matcher m = EVENT_PATTERN_1.matcher(clean);
            if (m.find()) {
               consumer.accept(new EventLocation(sanitizeName(m.group(1)), m.group(2), m.group(3), m.group(4)));
            } else {
               m = EVENT_PATTERN_2.matcher(clean);
               if (m.find()) {
                  consumer.accept(new EventLocation(sanitizeName(m.group(1)), m.group(2), m.group(3), m.group(4)));
               } else {
                  m = EVENT_PATTERN_3.matcher(clean);
                  if (m.find()) {
                     consumer.accept(new EventLocation("Ивент", m.group(1), m.group(2), m.group(3)));
                  } else {
                     m = EVENT_PATTERN_4.matcher(clean);
                     if (m.find() && isEventContext(clean)) {
                        consumer.accept(new EventLocation("Ивент", m.group(1), m.group(2), m.group(3)));
                     } else {
                        m = EVENT_PATTERN_5.matcher(clean);
                        if (m.find() && isEventContext(clean)) {
                           consumer.accept(new EventLocation("Ивент", m.group(1), m.group(2), m.group(3)));
                        }
                     }
                  }
               }
            }
         }
      }
   }
private static boolean isEventContext(String message) {
      String lower = message.toLowerCase(Locale.ROOT);
      return lower.contains("ивент")
         || lower.contains("event")
         || lower.contains("кубик")
         || lower.contains("тайник")
         || lower.contains("аирдроп")
         || lower.contains("метеорит")
         || lower.contains("сундук")
         || lower.contains("вулкан")
         || lower.contains("босс")
         || lower.contains("сокровище")
         || lower.contains("припасов")
         || lower.contains("замок");
   }
private static String sanitizeName(String raw) {
      if (raw == null) {
         return "Ивент";
      } else {
         String s = raw.replace("▶", "").replace("[", "").replace("]", "").trim();
         return s.isEmpty() ? "Ивент" : s;
      }
   }
public static String processRussianCommand(String command) {
      if (command != null && !command.isEmpty()) {
         String trimmed = command.trim();
         int firstSpace = trimmed.indexOf(32);
         String firstWord = firstSpace == -1 ? trimmed : trimmed.substring(0, firstSpace);
         String remainder = firstSpace == -1 ? "" : trimmed.substring(firstSpace + 1);
         if (!hasCyrillic(firstWord)) {
            return command;
         } else {
            firstWord = fixRussianLayout(firstWord);
            String lowerFirst = firstWord.toLowerCase(Locale.ROOT);
            if (CHAT_MSG_COMMANDS.contains(lowerFirst)) {
               return remainder.isEmpty() ? firstWord : firstWord + " " + remainder;
            } else if (!remainder.isEmpty()) {
               String[] parts = remainder.split(" ", -1);
               StringBuilder sb = new StringBuilder(firstWord);

               for (String part : parts) {
                  sb.append(' ');
                  if (hasCyrillic(part)) {
                     sb.append(fixRussianLayout(part));
                  } else {
                     sb.append(part);
                  }
               }

               return sb.toString();
            } else {
               return firstWord;
            }
         }
      } else {
         return command;
      }
   }

public static String processCalculator(String command) {
      if (command != null && !command.isEmpty()) {
         String trimmed = command.trim();
         String lower = trimmed.toLowerCase(Locale.ROOT);
         String prefix = null;
         if (lower.startsWith("ah sell ")) {
            prefix = trimmed.substring(0, "ah sell ".length());
         } else if (lower.startsWith("ah dsell ")) {
            prefix = trimmed.substring(0, "ah dsell ".length());
         } else if (lower.startsWith("ah bsell ")) {
            prefix = trimmed.substring(0, "ah bsell ".length());
         }

         if (prefix == null) {
            return command;
         } else {
            String expr = trimmed.substring(prefix.length()).trim();
            if (!expr.isEmpty() && !expr.equalsIgnoreCase("auto") && !expr.toLowerCase(Locale.ROOT).startsWith("auto ")) {
               Long result = evaluateMath(expr);
               return result != null && result > 0L ? prefix + result : command;
            } else {
               return command;
            }
         }
      } else {
         return command;
      }
   }

public static String fixRussianLayout(String text) {
      if (text != null && !text.isEmpty()) {
         StringBuilder sb = new StringBuilder(text.length());

         for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int idx = "йцукенгшщзхъфывапролджэячсмитьбюёЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮЁ".indexOf(c);
            if (idx != -1) {
               sb.append("qwertyuiop[]asdfghjkl;'zxcvbnm,.`QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>~".charAt(idx));
            } else {
               sb.append(c);
            }
         }

         return sb.toString();
      } else {
         return text;
      }
   }

public static boolean hasCyrillic(String text) {
      if (text == null) {
         return false;
      } else {
         for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 1072 && c <= 1103 || c >= 1040 && c <= 1071 || c == 1105 || c == 1025) {
               return true;
            }
         }

         return false;
      }
   }

public static Long evaluateMath(String expression) {
      if (expression != null && !expression.isBlank()) {
         try {
            String expr = expression.trim().toLowerCase(Locale.ROOT);
            expr = expr.replace("кк", "*1000000")
               .replace("kk", "*1000000")
               .replace("к", "*1000")
               .replace("k", "*1000")
               .replace("м", "*1000000")
               .replace("m", "*1000000")
               .replace("х", "*")
               .replace("x", "*")
               .replaceAll("\\s+", "");
            if (expr.isEmpty()) {
               return null;
            } else {
               double val = new ChatHelper.ExprParser(expr).parse();
               if (!Double.isNaN(val) && !Double.isInfinite(val)) {
                  long res = Math.round(val);
                  return res <= 0L ? null : res;
               } else {
                  return null;
               }
            }
         } catch (Exception var6) {
            return null;
         }
      } else {
         return null;
      }
   }

private static class ExprParser {
      private final String str;
      private int pos = -1;
      private int ch;

      public ExprParser(String str) {
         this.str = str;
      }

      private void nextChar() {
         this.ch = ++this.pos < this.str.length() ? this.str.charAt(this.pos) : -1;
      }

      private boolean eat(int charToEat) {
         while (this.ch == 32) {
            this.nextChar();
         }

         if (this.ch == charToEat) {
            this.nextChar();
            return true;
         } else {
            return false;
         }
      }

      public double parse() {
         this.nextChar();
         double x = this.parseExpression();
         return this.pos < this.str.length() ? Double.NaN : x;
      }

      private double parseExpression() {
         double x = this.parseTerm();

         while (true) {
            while (!this.eat(43)) {
               if (!this.eat(45)) {
                  return x;
               }

               x -= this.parseTerm();
            }

            x += this.parseTerm();
         }
      }

      private double parseTerm() {
         double x = this.parseFactor();

         while (true) {
            while (!this.eat(42)) {
               if (!this.eat(47)) {
                  return x;
               }

               double div = this.parseFactor();
               if (div == 0.0) {
                  return Double.NaN;
               }

               x /= div;
            }

            x *= this.parseFactor();
         }
      }

      private double parseFactor() {
         if (this.eat(43)) {
            return this.parseFactor();
         } else if (this.eat(45)) {
            return -this.parseFactor();
         } else {
            int startPos = this.pos;
            double x;
            if (this.eat(40)) {
               x = this.parseExpression();
               if (!this.eat(41)) {
                  return Double.NaN;
               }
            } else {
               if ((this.ch < 48 || this.ch > 57) && this.ch != 46) {
                  return Double.NaN;
               }

               while (this.ch >= 48 && this.ch <= 57 || this.ch == 46) {
                  this.nextChar();
               }

               try {
                  x = Double.parseDouble(this.str.substring(startPos, this.pos));
               } catch (Exception var5) {
                  return Double.NaN;
               }
            }

            return x;
         }
      }
   }
}
