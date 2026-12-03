[🇷🇺 Русский](#-nekoclock--прокси-для-gemini-на-wear-os-по-bluetooth-через-vpn-телефона-без-wi-fi) | [🇬🇧 English](#-nekoclock--wear-os-bluetooth-http-proxy-for-gemini-via-phones-vpn-without-wi-fi)

---

## 🇷🇺 NekoClock — Прокси для Gemini на Wear OS по Bluetooth через VPN телефона без Wi-Fi

**NekoClock** — это лёгкий **Bluetooth HTTP-прокси для Wear OS** (Samsung Galaxy Watch 4/5/6/7/Ultra, Pixel Watch и др.), который позволяет запускать **Gemini / Google Ассистента** и другие приложения на часах **через включённый VPN или локальный прокси на смартфоне (`v2rayNG`, `NekoBox`, `Happ`, `Clash`)** при работе на мобильном интернете — **без подключения часов к Wi-Fi и без включения точки доступа (Mobile Hotspot)**.

> В качестве приятного бонуса в проект входят минималистичный пиксельный WFF-циферблат для Wear OS и анимированные виджеты часов для смартфона.

### Зачем это нужно и чем отличается от Permanent Proxy и VPN на часах

Когда часы на Wear OS подключены к телефону **только по Bluetooth** (на улице, в транспорте, на мобильной сети), транзитный сетевой трафик часов через стандартный Bluetooth-шлюз часто **идёт в обход VPN-туннеля смартфона**, из-за чего **Gemini на Galaxy Watch / Wear OS перестаёт отвечать** без отдельного Wi-Fi или раздачи интернета по Hotspot.

- **В отличие от устаревшего `Permanent Proxy`**, который опирается на старые схемы проброса и нередко теряет связь или требует костылей с локальной сетью, NekoClock использует нативный двусторонний поток **Play Services Wearable `ChannelClient`** (`/nekoclock/http_proxy`).
- **В отличие от запуска полноценных VPN-клиентов на самих часах**, часы не поддерживают тяжёлые шифрующие туннели и не разряжают аккумулятор: весь трафик с локального сокета часов `127.0.0.1:8899` уходит по Bluetooth на смартфон, где уже работает ваш основной VPN/прокси-клиент (`127.0.0.1:10809`).
- **Нулевой расход в простое:** на часах `ServerSocket.accept()` спит на уровне ядра без опросов и без удержания `WakeLock`; на телефоне `WearableListenerService` пробуждается только при реальных запросах с часов и останавливает foreground-сервис через 20 секунд простоя.

### Схема маршрута трафика

```text
[Gemini / Приложения на часах] -> [127.0.0.1:8899 (:wear)] ==(Bluetooth ChannelClient)==> [NekoClock (:app)] -> [127.0.0.1:10809 (v2rayNG / NekoBox / Happ / Clash)] -> [Интернет]
```

### Пошаговый запуск связки «Телефон с VPN + Часы по Bluetooth без Wi-Fi»

1. **Настройте VPN/прокси-клиент на смартфоне:**
   - Включите в `v2rayNG`, `NekoBox`, `Happ`, `Clash` или аналогичном клиенте локальный **HTTP-прокси** (по умолчанию порт **`10809`**).
2. **Установите [`NekoClock-Widget-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`:app`) на смартфон:**
   ```powershell
   adb -s <PHONE_ID> install -r NekoClock-Widget-v1.0.apk
   adb -s <PHONE_ID> shell dumpsys deviceidle whitelist +com.nekoclock.app
   ```
   Откройте **NekoClock** на телефоне и убедитесь, что в карточке **«Bluetooth-прокси для Wear OS»** мост включён и указан порт вашего VPN (`10809` или другой).
3. **Установите [`NekoClock-WearProxy-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`:wear`) и при желании циферблат [`NekoClock-WatchFace-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`:watchface`) на часы:**
   ```powershell
   adb connect <WATCH_IP>:<PORT>
   adb -s <WATCH_IP>:<PORT> install -r NekoClock-WearProxy-v1.0.apk
   adb -s <WATCH_IP>:<PORT> install -r NekoClock-WatchFace-v1.0.apk

   adb -s <WATCH_IP>:<PORT> shell dumpsys deviceidle whitelist +com.nekoclock.app
   adb -s <WATCH_IP>:<PORT> shell am start -n com.nekoclock.app/com.yan.android.anitime.wear.MainActivity
   ```
4. **Назначьте локальный HTTP-прокси на часах и отключите Wi-Fi:**
   ```powershell
   adb -s <WATCH_IP>:<PORT> shell settings put global private_dns_mode off
   adb -s <WATCH_IP>:<PORT> shell settings delete global private_dns_specifier
   adb -s <WATCH_IP>:<PORT> shell settings put global http_proxy 127.0.0.1:8899
   ```
   Выключите Wi-Fi и точку доступа (Mobile Hotspot), оставьте на телефоне мобильный интернет с VPN и Bluetooth-связь с часами. Нажмите **«Проверить мост»** в **NekoClock Proxy** на часах (`OK: HTTP/1.1 204 No Content`) и запускайте **Gemini**.

   Для сброса прокси на часах:
   ```powershell
   adb -s <WATCH_IP>:<PORT> shell settings delete global http_proxy
   ```

### Архитектура модулей

| Модуль | `applicationId` | Назначение |
| :--- | :--- | :--- |
| **`:app`** | `com.nekoclock.app` | Телефонная часть: `ProxyWearableListenerService` + `PhoneProxyCoordinator` (`ChannelClient` → `127.0.0.1:<port>`), настройки порта и виджет `4×2` (рабочий стол и Good Lock → LockStar). |
| **`:wear`** | `com.nekoclock.app` | Служба `WatchProxyService` для Wear OS: локальный TCP/HTTP-прокси `127.0.0.1:8899` поверх `ChannelClient` (`/nekoclock/http_proxy`). Вынесена в отдельный модуль, так как WFF запрещает код, а `ChannelClient` требует совпадения `applicationId` и подписи с `:app`. |
| **`:watchface`** | `com.nekoclock.watchface` | Декларативный **Watch Face Format v1** (`android:hasCode="false"`): темы **Neko Original** и **Touhou**, пиксельный календарь, 10-сегментный HP-бар батареи, 5 фонов, слоты виджетов и статичный AOD. |

---

## 🇬🇧 NekoClock — Wear OS Bluetooth HTTP Proxy for Gemini via Phone's VPN Without Wi-Fi

**NekoClock** is a lightweight **Wear OS HTTP proxy over Bluetooth** (for Samsung Galaxy Watch 4/5/6/7/Ultra, Pixel Watch, etc.) that lets you run **Gemini / Google Assistant** and other watch apps through your **smartphone's active VPN or local proxy (`v2rayNG`, `NekoBox`, `Happ`, `Clash`)** while on mobile data — **with no Wi-Fi and no mobile hotspot needed**.

> As a bonus, the project bundles a minimal Watch Face Format (WFF) pixel watchface for Wear OS and animated pixel clock widgets for Android.

### Why It Exists & How It Differs from Legacy Permanent Proxy / On-Watch VPNs

When a Wear OS watch is tethered to a phone **over Bluetooth only** (on mobile data outdoors or commuting), Wear OS companion networking frequently **bypasses the phone's VPN tunnel** or leaves **Gemini** unable to connect without turning on Wi-Fi or a Mobile Hotspot.

- **Unlike legacy `Permanent Proxy`**, which relies on older forwarding workarounds and often stalls across network transitions, NekoClock bridges raw TCP/HTTP `CONNECT` streams over Google Play Services Wearable **`ChannelClient`** (`/nekoclock/http_proxy`).
- **Unlike running full VPN clients on the watch**, your smartwatch doesn't burn battery on heavy encryption or struggle with small-memory VPN limits — it forwards `127.0.0.1:8899` over Bluetooth directly to your phone's existing proxy port (`127.0.0.1:10809`).
- **Zero idle battery drain:** on the watch, `ServerSocket.accept()` blocks in the kernel with no polling timers or idle `WakeLock`; on the phone, `WearableListenerService` wakes up on demand only when channels open and stops its foreground service after 20 seconds of inactivity.

### Traffic Flow

```text
[Gemini / Watch Apps] -> [127.0.0.1:8899 (:wear)] ==(Bluetooth ChannelClient)==> [NekoClock (:app)] -> [127.0.0.1:10809 (v2rayNG / NekoBox / Happ / Clash)] -> [Internet]
```

### Step-by-Step Setup (Phone VPN + Watch over Bluetooth Only)

1. **Enable a local HTTP proxy on your phone:**
   - In `v2rayNG`, `NekoBox`, `Happ`, `Clash`, or another VPN/proxy client, turn on the local **HTTP proxy** listener (default port **`10809`**).
2. **Install [`NekoClock-Widget-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`:app`) on your phone:**
   ```powershell
   adb -s <PHONE_ID> install -r NekoClock-Widget-v1.0.apk
   adb -s <PHONE_ID> shell dumpsys deviceidle whitelist +com.nekoclock.app
   ```
   Open **NekoClock** on the phone, enable **Bluetooth-прокси для Wear OS**, and confirm the target port (`10809` by default).
3. **Install [`NekoClock-WearProxy-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`:wear`) and optionally [`NekoClock-WatchFace-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`:watchface`) on your watch via ADB:**
   ```powershell
   adb connect <WATCH_IP>:<PORT>
   adb -s <WATCH_IP>:<PORT> install -r NekoClock-WearProxy-v1.0.apk
   adb -s <WATCH_IP>:<PORT> install -r NekoClock-WatchFace-v1.0.apk

   adb -s <WATCH_IP>:<PORT> shell dumpsys deviceidle whitelist +com.nekoclock.app
   adb -s <WATCH_IP>:<PORT> shell am start -n com.nekoclock.app/com.yan.android.anitime.wear.MainActivity
   ```
4. **Point the watch global HTTP proxy to `127.0.0.1:8899` and turn off Wi-Fi:**
   ```powershell
   adb -s <WATCH_IP>:<PORT> shell settings put global private_dns_mode off
   adb -s <WATCH_IP>:<PORT> shell settings delete global private_dns_specifier
   adb -s <WATCH_IP>:<PORT> shell settings put global http_proxy 127.0.0.1:8899
   ```
   Disable Wi-Fi and Mobile Hotspot, keep mobile data + VPN active on the phone and Bluetooth connected to the watch. Tap the test button in **NekoClock Proxy** on the watch (`OK: HTTP/1.1 204 No Content`), then use **Gemini** on your watch over Bluetooth.

   To clear the watch proxy later:
   ```powershell
   adb -s <WATCH_IP>:<PORT> shell settings delete global http_proxy
   ```

### 3-Module Architecture

| Module | `applicationId` | Role |
| :--- | :--- | :--- |
| **`:app`** | `com.nekoclock.app` | Phone companion: `ProxyWearableListenerService` + `PhoneProxyCoordinator` (`ChannelClient` → `127.0.0.1:<port>`), port UI settings, and `4×2` home/lockscreen pixel clock widget. |
| **`:wear`** | `com.nekoclock.app` | Wear OS background proxy `WatchProxyService` listening on `127.0.0.1:8899` and streaming via `ChannelClient` (`/nekoclock/http_proxy`). Separate from `:watchface` because WFF forbids executable code while `ChannelClient` requires matching `applicationId` and signing key with `:app`. |
| **`:watchface`** | `com.nekoclock.watchface` | Pure declarative **Watch Face Format v1** (`android:hasCode="false"`): **Neko Original** & **Touhou** themes, pixel date, 10-segment HP battery bar, 5 backgrounds, complication slots, and low-power static AOD. |

---

## Releases & Build from Source / Релизы и сборка из исходников

- **Prebuilt APKs / Готовые APK:** [`Releases v1.0.0`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) (`NekoClock-Widget-v1.0.apk`, `NekoClock-WearProxy-v1.0.apk`, `NekoClock-WatchFace-v1.0.apk`).
- **Requirements / Требования:** JDK 17, Android SDK Platform 34 (`compileSdk = 34`, `buildToolsVersion = "34.0.0"`).

1. Copy [`keystore.properties.example`](keystore.properties.example) to `keystore/keystore.properties` and fill in your `.jks` signing key details (`:app` and `:wear` must share the same signing certificate for `ChannelClient` to connect):
   ```properties
   storeFile=keystore/your-release-key.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```
2. Build all three release APKs:
   ```powershell
   .\gradlew.bat :app:assembleRelease :wear:assembleRelease :watchface:assembleRelease
   ```
   Or debug builds without a release keystore:
   ```powershell
   .\gradlew.bat :app:assembleDebug :wear:assembleDebug :watchface:assembleDebug
   ```

Asset and WFF XML generators are in [`scripts/`](scripts/).

---

## Credits

- **Touhou Project** — fan pixel art based on the Touhou Project universe (reworked `booru-touhoulat` set with 4-frame idle breathing and blinking).
- **Moe-Counter** ([journey-ad/Moe-Counter](https://github.com/journey-ad/Moe-Counter)) — reworked open-source counter pixel sprites (`gelbooru` / `moebooru` style for *Neko Original*).

---

## License / Лицензия

Licensed under the [MIT License](LICENSE).
