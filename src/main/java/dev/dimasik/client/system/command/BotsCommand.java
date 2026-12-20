package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.Bots;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.bot.modules.BotAutoRegister;
import dev.dimasik.client.system.feature.AiTesterUtils;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

/**
 * Управление ботами из чата: запуск, остановка, список, команды на ботах.
 *
 * <p>Аккаунты, пароль, сервер и прокси живут в настройках модуля {@link Bots};
 * команда только дёргает их и показывает состояние.
 */
public final class BotsCommand extends ClientCommand {
   public BotsCommand() {
      super("bots");
   }

   private static Bots module() {
      return DimasikClient.m_9057().m_9049().m_2801().getBots();
   }

   @Override
   public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
      root.executes(context -> status());
      root.then(this.m_7628("status").executes(context -> status()));
      root.then(this.m_7628("list").executes(context -> list()));
      root.then(this.m_7628("start").executes(context -> start()));
      root.then(this.m_7628("stopall").executes(context -> stopAll()));
      root.then(this.m_7628("attach")
            .then(this.m_7624("ник", StringArgumentType.word())
                  .executes(context -> attach(StringArgumentType.getString(context, "ник")))));
      root.then(this.m_7628("leave").executes(context -> leave()));
      root.then(this.m_7628("view")
            .then(this.m_7624("ник", StringArgumentType.word())
                  .executes(context -> view(StringArgumentType.getString(context, "ник")))));
      root.then(this.m_7628("stop")
            .then(this.m_7624("ник", StringArgumentType.word())
                  .executes(context -> stop(StringArgumentType.getString(context, "ник")))));
      root.then(this.m_7628("add")
            .then(this.m_7624("ники", StringArgumentType.greedyString())
                  .executes(context -> add(StringArgumentType.getString(context, "ники")))));
      root.then(this.m_7628("remove")
            .then(this.m_7624("ник", StringArgumentType.word())
                  .executes(context -> remove(StringArgumentType.getString(context, "ник")))));
      root.then(this.m_7628("say")
            .then(this.m_7624("текст", StringArgumentType.greedyString())
                  .executes(context -> say(StringArgumentType.getString(context, "текст"), Integer.MAX_VALUE))));
      root.then(this.m_7628("cmd")
            .then(this.m_7624("команда", StringArgumentType.greedyString())
                  .executes(context -> command(StringArgumentType.getString(context, "команда"), Integer.MAX_VALUE))));
      root.then(this.m_7628("first")
            .then(this.m_7624("сколько", IntegerArgumentType.integer(1, 256))
                  .then(this.m_7624("команда", StringArgumentType.greedyString())
                        .executes(context -> command(
                              StringArgumentType.getString(context, "команда"),
                              IntegerArgumentType.getInteger(context, "сколько"))))));
      root.then(this.m_7628("module")
            .then(this.m_7624("ник", StringArgumentType.word())
                  .then(this.m_7624("модуль", StringArgumentType.word())
                        .then(this.m_7624("состояние", StringArgumentType.word())
                              .executes(context -> module(
                                    StringArgumentType.getString(context, "ник"),
                                    StringArgumentType.getString(context, "модуль"),
                                    StringArgumentType.getString(context, "состояние")))))));
   }

   private static int status() {
      Bots module = module();
      AiTesterUtils.m_6731("Bots: " + (module.m_776() ? "включён" : "выключен")
            + " | аккаунтов в списке: " + module.accountNames().size()
            + " | онлайн: " + module.onlineCount());
      AiTesterUtils.m_6731("В аккаунте: " + module.authenticatedBots().size()
            + " | заходят: " + module.pendingCount()
            + " | сервер: " + (module.serverAddress().isEmpty() ? "не выбран" : module.serverAddress()));
      AiTesterUtils.m_6731("Пароль задан: " + (module.password().isEmpty() ? "нет" : "да")
            + " | список: " + HeadlessBots.savedBots().size() + " в bots.json");
      AiTesterUtils.m_6731("Состояние: " + module.statusLine());
      return 1;
   }

   private static int list() {
      List<String> names = module().accountNames();
      if (names.isEmpty()) {
         AiTesterUtils.m_6731("Список аккаунтов пуст: впиши ники в настройку «Аккаунты» модуля Bots");
         return 1;
      }

      for (String name : names) {
         BotClient client = HeadlessBots.get(name);
         String state;
         if (client == null) {
            state = "офлайн";
         } else {
            BotAutoRegister register = client.getModules().getModule(BotAutoRegister.class);
            state = client.getPhase().name().toLowerCase()
                  + (register != null && register.isEnabled() ? " | " + register.getStatus() : "");
         }

         AiTesterUtils.m_6731(name + " — " + state);
      }

      return 1;
   }

   private static int start() {
      List<String> launched = module().launch();
      AiTesterUtils.m_6731(launched.isEmpty() ? "Ботов не запустил" : "Запускаю: " + String.join(", ", launched));
      return 1;
   }

   /** Пересаживает игрока в бота: мир бота становится его миром. */
   private static int attach(String name) {
      AiTesterUtils.m_6731(module().attach(name) ? "Пересаживаюсь в " + name : "Бот " + name + " не в мире");
      return 1;
   }

   /** Возвращает игрока на свой аккаунт. */
   private static int leave() {
      module().leave();
      return 1;
   }

   /** Открывает экран бота: мир бота, его инвентарь, чат и управление. */
   private static int view(String name) {
      BotClient client = HeadlessBots.get(name);
      if (client == null) {
         AiTesterUtils.m_6731("Бот " + name + " не запущен");
         return 1;
      }

      String bot = client.getName();
      Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreenAndShow(new BotControlScreen(bot)));
      return 1;
   }

   private static int stop(String name) {
      AiTesterUtils.m_6731(module().stop(name) ? "Отключил " + name : "Бот " + name + " не найден");
      return 1;
   }

   private static int stopAll() {
      module().stopAll();
      return 1;
   }

   private static int add(String raw) {
      int added = 0;
      for (String entry : raw.split("[,;\\s]+")) {
         String name = entry.trim();
         if (!name.isEmpty() && HeadlessBots.add(name)) {
            added++;
         }
      }

      AiTesterUtils.m_6731("Добавил в bots.json: " + added);
      return 1;
   }

   private static int remove(String name) {
      HeadlessBots.remove(name);
      AiTesterUtils.m_6731("Убрал из bots.json: " + name);
      return 1;
   }

   private static int say(String text, int max) {
      int sent = 0;
      for (BotClient client : module().authenticatedBots()) {
         if (sent >= max) {
            break;
         }

         if (Bots.send(client, text)) {
            sent++;
         }
      }

      AiTesterUtils.m_6731("Отправил сообщение ботам: " + sent);
      return 1;
   }

   private static int command(String command, int max) {
      String clean = command.startsWith("/") ? command.substring(1) : command;
      List<String> sent = module().sendOnBots(clean, max);
      AiTesterUtils.m_6731(sent.isEmpty() ? "Команду отправить некому: ни один бот не в аккаунте"
            : "Отправил /" + clean + " ботам: " + String.join(", ", sent));
      return 1;
   }

   private static int module(String name, String moduleName, String state) {
      BotClient client = HeadlessBots.get(name);
      if (client == null) {
         AiTesterUtils.m_6731("Бот " + name + " не запущен");
         return 1;
      }

      boolean enabled = state.equalsIgnoreCase("on") || state.equalsIgnoreCase("true") || state.equals("1");
      client.execute(() -> client.getModules().setEnabled(moduleName, enabled));
      AiTesterUtils.m_6731("Модуль " + moduleName + " у " + name + ": " + (enabled ? "включён" : "выключен"));
      return 1;
   }
}
