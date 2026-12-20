# Skadi Recode Launcher

Лаунчер для Windows x64 запускає Skadi Recode у встановленому профілі Skadi з Minecraft 26.2, Fabric і Java 25.

## Запуск

1. Відкрий `Skadi Recode Launcher.exe` з папки готової збірки. EXE використовує файли поруч із ним, тому переносити потрібно всю папку.
2. У налаштуваннях введи свій офлайн-нік і вибери обсяг пам’яті. За замовчуванням програма шукає профіль у `%APPDATA%\.minecraft\versions\Skadi`.
3. На екрані «Огляд» натисни «Запустити гру». Папка профілю використовується як робоча папка гри, тож Minecraft бачить установлені моди, налаштування й збереження.

Готова збірка містить `Skadi-Recod-4.jar`. Поле «Клієнт Skadi Recode» дає змогу вибрати іншу збірку. Лаунчер передає Fabric один JAR Recode й інші моди профілю, залишаючи файли в папці `mods` на місці.

Лаунчер використовує локальні файли Minecraft, бібліотеки та Java. Вхід через Microsoft у цій збірці відсутній. Вивід останнього запуску доступний на вкладці «Журнал».

## Збірка з вихідного коду

Запусти в папці `launcher` із Node.js 24 для розробки та пакування.

```powershell
npm.cmd ci
npm.cmd start
npm.cmd run package
```

Пакування створює папку `build/launcher/Skadi Recode Launcher-win32-x64` у корені проєкту.

Для збірки з клієнтом поклади `Skadi-Recod-4.jar` в окрему папку `client` і передай її пакувальнику через `npm.cmd run package -- --extra-resource="C:\path\to\client"`. Під час розробки лаунчер підхоплює JAR з `build/libs`.

Дизайн спирається на [Taste](https://github.com/leonxlnx/taste-skill) та режим Operate з [Impeccable](https://github.com/pbakaus/impeccable). Ліцензії локальних шрифтів Manrope і Archivo Black містяться в `ui/assets`.

## Обкладинка

Файл `ui/assets/skadi-key-art.webp` створено вбудованим ImageGen.

> Use case: stylized-concept. Create a single cinematic 3D key-art landscape background for the Windows launcher of Skadi DLC, an icy Minecraft Fabric client. A vast midnight voxel alpine landscape with snow-draped cubic cliffs and sparse blocky spruce silhouettes on the lower edge, framing one monumental standing faceted ice crystal monolith with a subtle cold white luminous core at 74 percent from the left. Fine blue polar mist, bright frozen edges in atmospheric moonlight, crisp block geometry, dark muted navy blue sky, sophisticated physically rendered game-key-art lighting, cool blue white color grade. Wide landscape 16:9, scene runs full bleed, strong dark negative space over left 45 percent for overlaid UI, focal detail in the right half, subject all within center height so a 2:1 crop works. Art only. No writing, letters, numerals, logos, interface, border, watermark, characters or weapons.
