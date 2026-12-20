package dev.dimasik.client.ui.screen;

import java.util.List;

/**
 * Список изменений клиента, который показывает {@link ChangelogScreen}.
 * Новые записи добавляются сверху: дата в формате dd.MM, под ней строки изменений.
 */
public final class ChangelogData {
   public record Entry(String date, List<String> lines) {
   }

   public static final List<Entry> ENTRIES = List.of(
           new Entry("15.12", List.of(
                   "Фикс Ботов"
           )),

           new Entry("14.12", List.of(
               "Telegram API добавлен в авто бай",
               "3 вида закрития click gui"
       )),

       new Entry("13.12", List.of(
               "Auto Craft авто крафт з3 брони",
               "OpenWalls авто свап на эриду",
               "AncientFarm фарм обломков на флу",
               "Авто бай Холи ворл улучшен"
           )),

      new Entry("12.12", List.of(
                   "DoubleJoin подключения второва пк"
           )),

      new Entry("11.12", List.of(
                   "Elytra Resolver ",
                   "Улучшенная работа предметов по бинду",
                   "новый клик гуй + 3 новых шейдера"
      )),

      new Entry("07.12", List.of(
         "Новый модуль CodesFarm: промокоды из Telegram-канала сервера"
      )),

      new Entry("06.12", List.of(
         "AutoTotem: новый режим ретотема",
         "NeuroTrain: модуль тренировки нейросети на боте"
      )),
      new Entry("05.12", List.of(
         "Новые виды Target ESP: Aurora Glow, Energy Shield, Liquid Glass"
      )),
      new Entry("03.12", List.of(
         "Главное меню стиль 4: ASCII анимация и терминальная панель",
         "Загрузочный экран под ASCII стиль"
      )),
      new Entry("02.12", List.of(
         "LegitAim: новая функция прицела в ротациях",
         "SpookyTime: отдельная ротация"
      )),
      new Entry("01.12", List.of(
         "радиус дезориентации"
      )),
      new Entry("30.11", List.of(
         "Главное меню стиль 3: звёздное меню",
         "Загрузочный экран и мультиплеер под стиль 3",
         "AutoBuy Spooky: фикс багов",
         "AutoTool: новая логика свапа",
         "Новый вид HUD с ватермаркой"
      )),
      new Entry("29.11", List.of(
         "Aura: опция удара через стены",
         "CrystalAura: пачка фиксов",
         "WindHop: фикс заряда ветра",
         "NoWeb: улучшенный break и режим break2",
         "Новый дизайн HUD",
         "NeuroV2: доработка ротаций"
      ))
   );

   private ChangelogData() {
   }
}
