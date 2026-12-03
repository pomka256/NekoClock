[🇷🇺 Русский](#-nekoclock--пиксельный-wff-циферблат-и-виджеты-часов-для-android-и-wear-os) | [🇬🇧 English](#-nekoclock--pixel-art-wff-watch-face--clock-widgets-for-android--wear-os)

---

# 🇷🇺 NekoClock — Пиксельный WFF-циферблат и виджеты часов для Android и Wear OS

[![Release](https://img.shields.io/github/v/release/pomka256/NekoClock?label=Release&color=E0AAFF)](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0)
[![Platform](https://img.shields.io/badge/Platform-Android%20%2B%20Wear%20OS-green)](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0)
[![License](https://img.shields.io/github/license/pomka256/NekoClock)](LICENSE)

**NekoClock** — это пиксельные часы с персонажами для **Wear OS** (формат **Watch Face Format v1**) и **Android** (виджет `4×2` для рабочего стола и экрана блокировки).

## Основные возможности

### Циферблат для Wear OS (`NekoClock Pixel`, `:watchface`)
Построен на декларативном **Watch Face Format v1** (`android:hasCode="false"`) с плавной покадровой анимацией цифр и низким энергопотреблением:
- **2 темы персонажей:** **Neko Original** (классический набор с полным циклом анимаций) и **Touhou** (персонажи Генсокё с idle-анимациями).
- **5 фонов на выбор:** `Black` (AMOLED), `Night`, `Plum`, `Sky`, `Moss`.
- **3 режима отображения инфо-блоков:**
  - **Пиксель-арт:** стилизованная пиксельная дата и 10-сегментный HP-бар заряда батареи;
  - **Только персонажи (Clean):** минималистичный режим без лишних элементов;
  - **Свободные виджеты (Complications):** 4 настраиваемых слота (верхний, нижний, левый и правый).
- **Гибкая настройка:** выбор скорости анимации (*Медленно*, *Обычная*, *Быстро*), переключатель ведущего нуля в часах, поддержка 12/24-часового формата и статичный Always-On Display (AOD).

### Приложение и виджет для Android (`:app`)
- **Виджет `4×2`** для рабочего стола смартфона и экрана блокировки (в том числе через Samsung Good Lock → LockStar).
- **Live-превью** в приложении с переключением темы персонажей, скорости анимации и оформления виджета.

### Коннект часов с интернетом телефона по Bluetooth
В приложении также осталась встроенная функция проброса интернета и VPN с телефона на часы по Bluetooth (через `ChannelClient`), чтобы на часах работал Gemini и другие сервисы без Wi-Fi.

Отдельное приложение для коннекта с часами и полная инструкция по настройке ушли в другой репозиторий: **[https://github.com/pomka256/WearBTProxy](https://github.com/pomka256/WearBTProxy)**.

## FAQ

- **При первой установке Google Play Защита может предложить проверить APK** — это нормально для новых open-source приложений вне Google Play, нажмите **«Всё равно установить»** (в меню **«Подробнее»**) или **«Проверить»**.

## Релизы и сборка

- **Готовые APK:** [Releases v1.0.0](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`NekoClock-WatchFace-v1.0.apk`, `NekoClock-Widget-v1.0.apk`, `NekoClock-WearProxy-v1.0.apk`).
- **Сборка из исходников** (JDK 17, Android SDK 34):
  1. Скопируйте [`keystore.properties.example`](keystore.properties.example) в `keystore/keystore.properties` и укажите параметры `.jks`-ключа.
  2. Соберите релизные APK:
     ```powershell
     .\gradlew.bat :app:assembleRelease :wear:assembleRelease :watchface:assembleRelease
     ```
  Генераторы ассетов и `watchface.xml` находятся в папке [`scripts/`](scripts/).

---

# 🇬🇧 NekoClock — Pixel-Art WFF Watch Face & Clock Widgets for Android & Wear OS

**NekoClock** is a pixel-art character clock suite combining a declarative **Watch Face Format v1** watch face for **Wear OS** and a customizable **`4×2` pixel clock widget** for **Android**.

## Key Features

### Wear OS Watch Face (`NekoClock Pixel`, `:watchface`)
Built with pure declarative **Watch Face Format v1** (`android:hasCode="false"`):
- **2 Character Themes:** **Neko Original** and **Touhou** (with animated idle frames).
- **5 Background Themes:** `Black`, `Night`, `Plum`, `Sky`, and `Moss`.
- **3 Info Block Modes:**
  - **Pixel Art:** pixel date readout and a 10-segment HP battery bar;
  - **Clean:** characters only;
  - **Complications:** 4 customizable complication slots (top, bottom, left, right).
- **Customization:** 3 animation speeds (*Slow*, *Normal*, *Fast*), leading-zero hour toggle, 12/24h format support, and a power-saving static Always-On Display (AOD).

### Android App & Widget (`:app`)
- **Live Preview & Settings:** configure character theme, animation speed, and widget layout directly in the companion app.
- **`4×2` Home & Lock Screen Widget:** works on the launcher home screen and lock screen (including Samsung Good Lock → LockStar).

### Phone-to-Watch Internet Bridge (Bluetooth)
The app also still includes a built-in Bluetooth bridge (via `ChannelClient`) to share your phone's VPN/internet with the watch so Gemini and other apps work without Wi-Fi.

The standalone app for connecting your watch and the full setup guide have moved to a separate repository: **[https://github.com/pomka256/WearBTProxy](https://github.com/pomka256/WearBTProxy)**.

## FAQ

- **Google Play Protect may ask to scan the APK on first install** — this is normal for new open-source apps sideloaded outside Google Play. Tap **Install anyway** (under **More details**) or **Scan app**.

## Releases & Build

- **Prebuilt APKs:** [Releases v1.0.0](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`NekoClock-WatchFace-v1.0.apk`, `NekoClock-Widget-v1.0.apk`, `NekoClock-WearProxy-v1.0.apk`).
- **Build from Source** (JDK 17, Android SDK 34):
  1. Copy [`keystore.properties.example`](keystore.properties.example) to `keystore/keystore.properties` and set your `.jks` signing config.
  2. Run:
     ```powershell
     .\gradlew.bat :app:assembleRelease :wear:assembleRelease :watchface:assembleRelease
     ```
  Asset and WFF XML generation scripts are located in [`scripts/`](scripts/).

---

## Credits & License

- **Touhou Project** — fan pixel art inspired by the Touhou Project universe.
- **Moe-Counter** ([journey-ad/Moe-Counter](https://github.com/journey-ad/Moe-Counter)) — reworked open-source pixel counter sprites (*Neko Original*).
- Licensed under the [MIT License](LICENSE).
