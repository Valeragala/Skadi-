package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.CodesFarm;
import dev.dimasik.client.system.codes.CodeAnnouncement;
import dev.dimasik.client.system.codes.CodeHistory;
import dev.dimasik.client.system.codes.CodeParser;
import dev.dimasik.client.system.codes.CodeProfile;
import dev.dimasik.client.system.feature.AiTesterUtils;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

/** Управление модулем {@link CodesFarm}: канал, профили, подтверждение кодов, история. */
public final class CodesCommand extends ClientCommand {
   public CodesCommand() {
      super("codes");
   }

   private static CodesFarm module() {
      return DimasikClient.m_9057().m_9049().m_2801().getCodesFarm();
   }

   @Override
   public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
      root.executes(context -> status());
      root.then(this.m_7628("status").executes(context -> status()));
      root.then(this.m_7628("poll").executes(context -> poll()));
      root.then(this.m_7628("folder").executes(context -> folder()));
      root.then(this.m_7628("list").executes(context -> list()));
      root.then(this.m_7628("history").executes(context -> history()));
      root.then(this.m_7628("profiles").executes(context -> profiles()));
      root.then(this.m_7628("forget").executes(context -> forget()));
      root.then(this.m_7628("clear").executes(context -> clear()));
      root.then(this.m_7628("channel")
            .then(this.m_7624("канал", StringArgumentType.word())
                  .executes(context -> channel(StringArgumentType.getString(context, "канал")))));
      root.then(this.m_7628("confirm")
            .then(this.m_7624("код", StringArgumentType.word())
                  .executes(context -> confirm(StringArgumentType.getString(context, "код")))));
      root.then(this.m_7628("reject")
            .then(this.m_7624("код", StringArgumentType.word())
                  .executes(context -> reject(StringArgumentType.getString(context, "код")))));
      root.then(this.m_7628("add")
            .then(this.m_7624("имя", StringArgumentType.word())
                  .then(this.m_7624("канал", StringArgumentType.word())
                        .then(this.m_7624("ip", StringArgumentType.greedyString())
                              .executes(context -> add(
                                    StringArgumentType.getString(context, "имя"),
                                    StringArgumentType.getString(context, "канал"),
                                    StringArgumentType.getString(context, "ip")))))));
   }

   private static int status() {
      CodesFarm module = module();
      CodeProfile profile = module.activeProfile();
      AiTesterUtils.m_6731("CodesFarm: " + (module.m_776() ? "включён" : "выключен")
            + " | профиль " + profile.name()
            + " | канал " + (profile.hasChannel() ? "@" + profile.channel() : "не задан"));
      AiTesterUtils.m_6731("IP профиля: " + (profile.ips().isEmpty() ? "нет" : String.join(", ", profile.ips()))
            + " | команда: /" + profile.commandTemplate());
      AiTesterUtils.m_6731("Автоактивация: " + (module.autoActivateEnabled() ? "включена" : "выключена")
            + " | ждут подтверждения: " + module.pending().size()
            + " | в истории: " + module.history().size());
      Instant drop = module.dropAt();
      if (drop != null) {
         AiTesterUtils.m_6731("Анонс слива через " + CodeParser.formatCountdown(Duration.between(Instant.now(), drop)));
      }
      AiTesterUtils.m_6731("Состояние: " + module.statusLine());
      AiTesterUtils.m_6731("Профили: " + module.profiles().file().toAbsolutePath());
      AiTesterUtils.m_6731("tessdata: " + module.tessdataDirectory().toAbsolutePath());
      return 1;
   }

   private static int poll() {
      CodesFarm module = module();
      if (!module.m_776()) {
         AiTesterUtils.m_6731("CodesFarm выключен.");
         return 1;
      }
      module.pollNow();
      AiTesterUtils.m_6731("Опрос канала запрошен.");
      return 1;
   }

   private static int folder() {
      module().openConfigFolder();
      return 1;
   }

   private static int list() {
      List<CodeAnnouncement> pending = module().pending();
      if (pending.isEmpty()) {
         AiTesterUtils.m_6731("Кодов на подтверждении нет.");
         return 1;
      }
      AiTesterUtils.m_6731("Ждут подтверждения (" + pending.size() + "):");
      for (CodeAnnouncement announcement : pending) {
         AiTesterUtils.m_6731(" " + announcement.describe()
               + (announcement.note().isEmpty() ? "" : " — " + announcement.note()));
      }
      AiTesterUtils.m_6731("Активировать: .codes confirm <код>");
      return 1;
   }

   private static int history() {
      List<CodeHistory.Entry> entries = module().history().recent(10);
      if (entries.isEmpty()) {
         AiTesterUtils.m_6731("История пуста.");
         return 1;
      }
      AiTesterUtils.m_6731("Последние коды:");
      for (CodeHistory.Entry entry : entries) {
         AiTesterUtils.m_6731(" " + entry.code() + " | " + entry.profile() + " | " + entry.status());
      }
      return 1;
   }

   private static int profiles() {
      List<CodeProfile> all = module().profiles().profiles();
      AiTesterUtils.m_6731("Профили (" + all.size() + "):");
      for (CodeProfile profile : all) {
         AiTesterUtils.m_6731(" " + profile + " | " + String.join(", ", profile.ips())
               + " | /" + profile.commandTemplate());
      }
      AiTesterUtils.m_6731("Добавить: .codes add <имя> <канал> <ip1,ip2>");
      return 1;
   }

   private static int channel(String channel) {
      if (module().setProfileChannel(channel)) {
         AiTesterUtils.m_6731("Канал профиля: @" + CodeProfile.normalizeChannel(channel));
      } else {
         AiTesterUtils.m_6731("Неверный юзернейм канала: нужны латиница, цифры и _, от 3 символов.");
      }
      return 1;
   }

   private static int confirm(String code) {
      CodeAnnouncement announcement = module().confirm(code);
      AiTesterUtils.m_6731(announcement == null
            ? "Кода " + code + " нет на подтверждении. Список: .codes list"
            : "Код " + announcement.code() + " подтверждён, отправлю на сервере профиля.");
      return 1;
   }

   private static int reject(String code) {
      AiTesterUtils.m_6731(module().reject(code) ? "Код " + code + " отброшен." : "Кода " + code + " нет в списке.");
      return 1;
   }

   private static int add(String name, String channel, String ips) {
      List<String> addresses = CodeProfile.parseAddressList(ips);
      if (addresses.isEmpty()) {
         AiTesterUtils.m_6731("Нужен хотя бы один адрес сервера: .codes add <имя> <канал> <ip1,ip2>");
         return 1;
      }
      boolean added = module().addProfile(name, channel, addresses, CodeProfile.DEFAULT_COMMAND);
      AiTesterUtils.m_6731(added
            ? "Профиль " + name + " добавлен: @" + CodeProfile.normalizeChannel(channel)
                  + " | " + String.join(", ", addresses)
            : "Профиль не добавлен: проверь имя.");
      return 1;
   }

   private static int forget() {
      CodesFarm module = module();
      module.history().forgetChannel(module.activeProfile().channel());
      AiTesterUtils.m_6731("Посты канала забыты: следующий опрос снова будет первым (коды не активируются).");
      return 1;
   }

   private static int clear() {
      module().history().clear();
      AiTesterUtils.m_6731("История кодов очищена.");
      return 1;
   }
}
