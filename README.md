<div align="center">

  # ONI Android Gamepad

  <p>
    <a href="https://store.steampowered.com/app/457140/Oxygen_Not_Included/" rel="nofollow"><img src="https://img.shields.io/badge/Oxygen%20Not%20Included-Steam-orange?labelColor=darkred&logo=steam" alt="Steam"></a>
    <a href="https://github.com/udarmolota/OxyDroid" rel="nofollow"><img src="https://img.shields.io/badge/OxyDroid%200.1.1-%D0%9F%D1%80%D0%BE%D0%B2%D0%B5%D1%80%D0%B5%D0%BD%D0%BE-darkgreen?labelColor=orange" alt="Проверенная совместимость"></a>
    <a href="https://github.com/nPocToI4eJI/ONI-Android-Gamepad/releases" rel="nofollow"><img src="https://img.shields.io/github/v/release/nPocToI4eJI/ONI-Android-Gamepad?display_name=release&label=%D0%92%D0%B5%D1%80%D1%81%D0%B8%D1%8F&labelColor=darkgreen" alt="Последняя версия"></a>
    <a href="https://github.com/nPocToI4eJI/ONI-Android-Gamepad/releases/latest" rel="nofollow"><img src="https://img.shields.io/github/downloads/nPocToI4eJI/ONI-Android-Gamepad/latest/ONIAndroidGamepad.zip?displayAssetName=false&label=%D0%A1%D0%BA%D0%B0%D1%87%D0%B8%D0%B2%D0%B0%D0%BD%D0%B8%D0%B9&labelColor=blue&color=darkgreen" alt="Скачивания"></a>
    <a href="https://github.com/nPocToI4eJI/ONI-Android-Gamepad/releases" rel="nofollow"><img src="https://img.shields.io/github/downloads/nPocToI4eJI/ONI-Android-Gamepad/ONIAndroidGamepad.zip?displayAssetName=false&label=%D0%92%D1%81%D0%B5%D0%B3%D0%BE&labelColor=darkgreen&color=darkred" alt="Скачиваний всего"></a>
  </p>

  <p>
    <a href="https://discord.gg/EeCxj4nZT9" rel="nofollow"><img src="https://img.shields.io/badge/Discord-black?logo=discord&logoColor=%235865F2" alt="Discord"></a>
    <a href="https://www.youtube.com/@nPocTo_4eJI" rel="nofollow"><img src="https://img.shields.io/badge/Youtube-black?logo=youtube&logoColor=%23FF0000" alt="Youtube"></a>
    <a href="https://boosty.to/npocto_4eji" rel="nofollow"><img src="https://img.shields.io/badge/Boosty-black?logo=boosty&logoColor=%23F15F2C" alt="Boosty"></a>
  </p>

  **[🇷🇺 Русский](#-русский) | [🇬🇧 English](#-english)**

  **nPocTo_4eJI · [MIT](LICENSE)**

</div>

---

<a id="-русский"></a>

**ONI Android Gamepad** - независимый мод управления геймпадом для **Oxygen Not Included** через OxyDroid на Android. Позволяет управлять камерой и курсором, пользоваться инструментами через три радиальных меню, настраивать кнопки, комбинации и дополнительный слой управления.

> [!IMPORTANT]
> Для работы мода необходимы [OxyDroid](https://github.com/udarmolota/OxyDroid) и собственная копия [Oxygen Not Included](https://store.steampowered.com/app/457140/Oxygen_Not_Included/). Root, изменение APK и сторонние мапперы не требуются.

### 📋 Содержание
- [Установка](#ru-install)
- [Управление](#ru-controls)
- [Радиальные меню](#ru-wheels)
- [Настройки и профили](#ru-settings)
- [Совместимость и устранение ошибок](#ru-compatibility)

---
<a id="ru-install"></a>
### 📦 Установка

1. Скачайте архив **[ONIAndroidGamepad.zip](https://github.com/nPocToI4eJI/ONI-Android-Gamepad/releases/latest/download/ONIAndroidGamepad.zip)**.
2. Закройте ONI полностью. Удалите предыдущую версию мода, импортируйте ZIP через OxyDroid. Не включайте две версии одновременно.
3. Подключите геймпад к устройству Android.
4. Запустите ONI, включите мод в списке модов и полностью перезапустите игру.
5. Для настройки управления удерживайте View/Select около секунды.

---

<a id="ru-controls"></a>
### 🎮 Управление

| Кнопка | Назначение по умолчанию |
|---|---|
| Левый / правый стик | Камера WASD / курсор |
| A / RT | ЛКМ |
| B / LT | ПКМ |
| X / Y | Tab / Space |
| LB / RB | Отдаление / приближение |
| View коротко / Menu | Esc |
| View долго | Настройки |
| L3 / R3 | Q / Shift |
| Крестовина ← ↑ → ↓ | 1 / 2 / 3 / Space |
| Guide | Без действия |
| View + LB / RB / LT | Инструменты / слои / строительство |

---

<a id="ru-wheels"></a>
### 🧭 Радиальные меню

* **Инструменты:** View + LB.
* **Информационные слои:** View + RB.
* **Строительство:** View + LT.

Для круга сначала зажмите View, затем вторую кнопку в течение 900 мс. Правым стиком выберите сектор, отпустите любую кнопку комбинации. Центр — отмена. Перед повторным вызовом отпустите обе кнопки. После закрытия верните стик в центр. Обычные назначения кнопок сохраняются. Меню не открывается при зажатой кнопке мыши.

В редакторе: крестовина — фокус, A — выбор, B — отмена, X — сохранение, Y — тест, LB/RB — вкладки. Сенсор и экранная клавиатура остаются доступны. В диагностике видны сырые события Android, а не назначения ONI. Закрыть тест можно экранной кнопкой или системной кнопкой «Назад».

---

<a id="ru-settings"></a>
### ⚙️ Настройки и профили

- Общие: скорость и мёртвая зона курсора, пороги стиков/курков, точность, инверсия, интервалы, язык, размер и непрозрачность кругов.
- Кнопки / Слой: назначьте PRECISION для точного курсора и LAYER для удерживаемого дополнительного слоя; INHERIT повторяет основной слой.
- Круги: измените три комбинации View + кнопка, 24 сектора, горячие клавиши и подписи. NONE отключает отдельную комбинацию. Совпадающие комбинации запрещены.
- Профили: шаблон заменяет черновик целиком; изменения применяются только после «Сохранить». JSON позволяет сохранить и перенести профиль. Частичный JSON заполняет пропуски стандартными значениями, а не объединяет их с текущим профилем.
- Язык применяется после сохранения и повторного открытия редактора. Обмен A/B и X/Y включайте только при необходимости.

Круги отправляют одиночные клавиши, а не обращаются напрямую к игровым меню. Стандартные настройки ONI могут быть изменены: проверьте соответствие клавиш в игре. Выделение прямоугольной области предусмотрено инструментами копания, отмены и другими инструментами области; обычный выбор объекта не является таким инструментом.

---

<a id="ru-compatibility"></a>
### 🔧 Совместимость и устранение ошибок

**Совместимость:** OxyDroid 0.1.1, Oxygen Not Included U60 (сборка 766087) с Spaced Out!. Совместимость с другими версиями и устройствами не гарантируется. Мод предназначен для Android; независимое управление несколькими геймпадами не поддерживается.

Если геймпад не работает, проверьте подключение, включение мода и перезапустите игру. Используйте встроенный тест геймпада для проверки кнопок и осей. При возникновении ошибок обратитесь в [Discord](https://discord.gg/EeCxj4nZT9) или [GitHub Issues](https://github.com/nPocToI4eJI/ONI-Android-Gamepad/issues). Для диагностики приложите относящиеся к моду строки `ONI-GAMEPAD` из `native_engine.log`, исключив личные данные.

---

<a id="-english"></a>

**ONI Android Gamepad** is an independent gamepad mod for **Oxygen Not Included** running through OxyDroid on Android. It provides controller-to-mouse/keyboard input, three radial menus, customizable bindings, chords and a secondary input layer.

> [!IMPORTANT]
> Requires [OxyDroid](https://github.com/udarmolota/OxyDroid) and your own copy of [Oxygen Not Included](https://store.steampowered.com/app/457140/Oxygen_Not_Included/). No root, APK modifications or third-party mapper required.

### 📋 Contents
- [Installation & controls](#en-install)
- [Radial menus](#en-wheels)
- [Profiles and settings](#en-settings)
- [Compatibility & troubleshooting](#en-compatibility)
- [Credits and license](#en-license)

---
<a id="en-install"></a>
### 🎮 Installation & controls

1. Download **[ONIAndroidGamepad.zip](https://github.com/nPocToI4eJI/ONI-Android-Gamepad/releases/latest/download/ONIAndroidGamepad.zip)**.
2. Fully exit ONI, remove any previous version and import the ZIP in OxyDroid.
3. Connect your controller to your Android device.
4. Enable the mod in ONI and restart the game.
5. Hold View/Select for about one second to open settings.

Default inputs: left stick WASD, right stick pointer, A/RT left click, B/LT right click, X Tab, Y Space, LB/RB zoom, short View/Menu Escape, L3 Q, R3 Shift, D-pad left/up/right/down 1/2/3/Space. Guide has no default action. Long View opens settings. All ordinary bindings are configurable.

---

<a id="en-wheels"></a>
### 🧭 Radial menus

Default wheels: View + LB (tools), View + RB (overlays), View + LT (build). Press View first, then the second input within 900 ms. Aim with the right stick, release either input to confirm, or center the stick before release to cancel. Release both inputs and center the stick before opening another wheel. Wheels are blocked during a held mouse button.

The editor supports touch and controller input: D-pad focus, A select, B cancel, X save, Y raw Android controller test, LB/RB tabs. Text/JSON editing can use the touchscreen keyboard. Close diagnostics with the on-screen Close button or Android Back.

---

<a id="en-settings"></a>
### ⚙️ Profiles and settings

The General tab controls sensitivity, deadzones, camera/trigger thresholds, precision, update interval, language, wheel size and opacity. Assign PRECISION or LAYER to a held input. The Layer tab inherits ordinary bindings unless overridden. The Wheels tab edits all three View chords (NONE disables a chord) and 24 keyboard-key sectors with optional labels. Duplicate chord buttons are rejected.

Presets replace the entire draft, not just individual settings; Save applies it, Cancel discards it. Back up the full JSON before editing. Partial JSON fills missing values from defaults, not from the active profile. Examples: [precision and alternate layer](profiles/precision-layer.json), [Nintendo face-button swap](profiles/nintendo.json), [wheel chords](profiles/radial-wheels.json). The language takes effect after saving and reopening settings.

Wheels emit single keyboard keys, not direct game-menu calls or macros. Match sectors to actual game bindings; see [ONI Controls](https://oxygennotincluded.wiki.gg/wiki/Controls) and [Overlays](https://oxygennotincluded.wiki.gg/wiki/Overlays). Normal single-object selection is not an area-drag tool.

---

<a id="en-compatibility"></a>
### 🔧 Compatibility, privacy and limitations

**Compatibility:** OxyDroid 0.1.1, Oxygen Not Included U60 (build 766087) with Spaced Out!. Compatibility with other versions and devices is not guaranteed. The mod is intended for Android; independent multiple-controller input is not supported.

No executable downloads, telemetry, additional permissions or APK modifications. If your controller is not responding, check the connection, make sure the mod is enabled and restart the game. Use the built-in controller test to check buttons and axes. Report issues on [Discord](https://discord.gg/EeCxj4nZT9) or [GitHub Issues](https://github.com/nPocToI4eJI/ONI-Android-Gamepad/issues), including relevant `ONI-GAMEPAD` lines from `native_engine.log` with identifying information removed.

---

<a id="en-license"></a>
### 📄 Credits and license

Independent project, not affiliated with Klei Entertainment or OxyDroid. Oxygen Not Included belongs to Klei Entertainment. OxyDroid by [udarmolota](https://github.com/udarmolota/OxyDroid); Harmony by [pardeike and contributors](https://github.com/pardeike/Harmony). These projects retain their own licenses. Original project code: Copyright (c) 2026 nPocTo_4eJI, released under the [MIT License](LICENSE).
