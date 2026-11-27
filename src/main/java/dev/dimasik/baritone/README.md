# Baritone у складі Skadi

У клієнт включено **вихідний код Baritone v1.19.0 для Minecraft 26.2** з
[офіційного репозиторію](https://github.com/cabaletta/baritone/tree/v1.19.0)
(коміт `9fadf7cf95293d7f6678981e77a939b4a7978373`). Окремий мод Baritone
в папці `mods` більше не потрібен.

## Де змінювати код

- `src/main/java/baritone/` — API, пошук шляху, рух, команди, будівництво,
  майнінг та mixin-и. Це код, який компілюється безпосередньо у Skadi.
- `src/main/resources/mixins.baritone.json` — реєстрація mixin-ів Baritone;
  файл підключено у `fabric.mod.json` клієнта.
- `src/baritoneStubs/java/` — лише інтерфейси для компіляції інтеграції зі
  Schematica та Litematica. Вони не входять у готовий JAR.

Наприклад, логіка прокладання шляху знаходиться у
`src/main/java/baritone/pathing/`, майнінгу — у
`src/main/java/baritone/process/MineProcess.java`. Після зміни коду потрібно
перезібрати клієнт. Старий `libs/baritone-api-fabric-1.19.0.jar` більше не
використовується збіркою.

Baritone автоматично запускається своїм `MixinMinecraft`. У чаті доступні
стандартні команди `#goto`, `#mine`, `#build`, `#stop` тощо. З Java-коду
використовуйте `BaritoneAPI.getProvider().getPrimaryBaritone()`.

Застарілу обгортку, яка посилалася на відсутні методи Baritone та старі назви
класів Minecraft, збережено у `work/legacy-baritone-wrapper/` лише для довідки.
Вона не компілюється і не запускається.

Baritone розповсюджується за LGPL-3.0 з додатковим файлом ліцензії. Копії
обох файлів є у корені проєкту як `BARITONE-LICENSE` і
`BARITONE-LICENSE-Part-2.jpg`.
