# NekoClock — Pixel Clock Widget, Wear OS Watch Face & Bluetooth Proxy

Мультимодульный Android-проект анимированных пиксельных часов для **смартфонов Android** (виджет рабочего стола и экрана блокировки One UI / LockStar), **часов Wear OS 4+ / Galaxy Watch** на базе декларативного **Watch Face Format (WFF)** и встроенного **Bluetooth HTTP-прокси-моста** через Play Services Wearable `ChannelClient`.

---

## Архитектура из трёх модулей

### 1. `:app` — NekoClock Widget & Phone Proxy Bridge (`com.nekoclock.app`)
- **Стек:** Kotlin, Jetpack Compose, Material 3 (нейтральная графитовая тема с акцентом под активного персонажа), `AppWidgetProvider` + `RemoteViews` + `ViewFlipper`, `AlarmManager`, Play Services Wearable (`WearableListenerService`).
- **Виджет и настройки:**
  - Базовый размер `4×2` с гибким масштабированием (`horizontal|vertical`) и поддержкой экрана блокировки (`home_screen|keyguard`, совместим с **Good Lock → LockStar**).
  - Живое превью виджета с точным масштабированием пиксель-арта (`FilterQuality.None`).
  - Настройки: выбор темы персонажей, `24ч / 12ч` формат, ведущий ноль (`09:45` / `9:45`), прозрачность подложки (`0%–100%`), скорость анимации (`Плавно`, `Обычная`, `Быстро`).
- **Приёмник Bluetooth-прокси-моста:**
  - `ProxyWearableListenerService` (`WearableListenerService`) пробуждается Play Services только при открытии канала с часов по пути `/nekoclock/http_proxy` (нулевой расход батареи в простое).
  - `PhoneProxyCoordinator` + `PhoneProxyKeepAliveService` (`foregroundServiceType="connectedDevice"`) открывают TCP-сокет на локальный HTTP-прокси телефона `127.0.0.1:<port>` (по умолчанию `10809`, настраивается в интерфейсе `:app`) и двунаправленно передают потоки байтов. После закрытия всех каналов сервис останавливается через 20 секунд простоя. Это позволяет приложениям на часах (например, Gemini / Ассистенту) выходить в сеть через прокси телефона на мобильном интернете без зависимости от Wi-Fi.

### 2. `:watchface` — NekoClock Pixel Watch Face (`com.nekoclock.watchface`)
- **Стек:** Чистый декларативный **Watch Face Format v1** (`res/raw/watchface.xml`, `android:hasCode="false"`), без Java/Kotlin-кода — минимальный расход батареи и полная совместимость с Wear OS 4–6+.
- **Возможности:**
  - Адаптивное центрирование 3 или 4 цифр (`HH:MM` / `H:MM`) на круглом холсте `450×450`.
  - Настройка с часов: темы персонажей, 5 цветов фона (`Black`, `Night`, `Plum`, `Sky`, `Moss`), 3 стиля инфо-блоков (пиксельный календарь + 10-сегментный HP-бар батареи, Clean, Complications), ведущий ноль, скорость анимации, 2 боковых слота виджетов и экономичный AOD.

### 3. `:wear` — Wear OS Bluetooth Proxy (`com.nekoclock.app`)
- **Почему отдельный модуль:** Watch Face Format требует `android:hasCode="false"`, тогда как Play Services `ChannelClient` требует одинаковый `applicationId` (`com.nekoclock.app`) и общую подпись на телефоне и часах.
- **Возможности:**
  - `WatchProxyService` (`foregroundServiceType="connectedDevice"`) поднимает локальный TCP/HTTP-прокси на `127.0.0.1:8899`.
  - Для каждого входящего соединения открывает канал до узла телефона через `Wearable.getChannelClient().openChannel(nodeId, "/nekoclock/http_proxy")` и перекачивает потоки байтов в обе стороны.
  - В простое `ServerSocket.accept()` ожидает соединений на уровне ядра без опросов и без удержания `WakeLock`; `PARTIAL_WAKE_LOCK` удерживается только при активных соединениях.
  - Экран диагностики на часах со статусом узла телефона, счётчиками трафика и проверкой моста.

---

## Темы персонажей

| ID | Название | Описание |
| :--- | :--- | :--- |
| `px_orig` | **Neko Original** | Полный цикл анимаций |
| `px_touhou` | **Touhou** | Персонажи Генсокё + 4-кадровая idle-анимация |

---

## Сборка из исходников

Требования: **JDK 17**, **Android SDK Platform 34** (`compileSdk = 34`, `buildToolsVersion = "34.0.0"`).

1. Скопируйте [`keystore.properties.example`](keystore.properties.example) в `keystore/keystore.properties` и укажите ваш `.jks`-ключ:
   ```properties
   storeFile=keystore/your-release-key.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```
   *(Папка `keystore/` и файлы `*.jks` / `keystore.properties` исключены из Git. Модули `:app` и `:wear` должны быть подписаны одним и тем же ключом для работы `ChannelClient`.)*

2. Соберите подписанные release APK всех трёх модулей:
   ```powershell
   .\gradlew.bat :app:assembleRelease :wear:assembleRelease :watchface:assembleRelease
   ```
   Готовые APK появятся в:
   - `app/build/outputs/apk/release/NekoClock-Widget-v1.0.apk`
   - `wear/build/outputs/apk/release/NekoClock-WearProxy-v1.0.apk`
   - `watchface/build/outputs/apk/release/NekoClock-WatchFace-v1.0.apk`

Для локальной отладки без release-ключа используйте `assembleDebug`:
```powershell
.\gradlew.bat :app:assembleDebug :wear:assembleDebug :watchface:assembleDebug
```

Генераторы ресурсов и `watchface.xml` находятся в папке [`scripts/`](scripts/).

---

## Первичная настройка по ADB

### Телефон
```powershell
adb -s <PHONE_ID> install -r app/build/outputs/apk/release/NekoClock-Widget-v1.0.apk
adb -s <PHONE_ID> shell dumpsys deviceidle whitelist +com.nekoclock.app
```

### Часы Wear OS / Galaxy Watch
```powershell
adb connect <WATCH_IP>:<PORT>

adb -s <WATCH_IP>:<PORT> install -r watchface/build/outputs/apk/release/NekoClock-WatchFace-v1.0.apk
adb -s <WATCH_IP>:<PORT> install -r wear/build/outputs/apk/release/NekoClock-WearProxy-v1.0.apk

adb -s <WATCH_IP>:<PORT> shell dumpsys deviceidle whitelist +com.nekoclock.app
adb -s <WATCH_IP>:<PORT> shell settings put global private_dns_mode off
adb -s <WATCH_IP>:<PORT> shell settings delete global private_dns_specifier
adb -s <WATCH_IP>:<PORT> shell settings put global http_proxy 127.0.0.1:8899
adb -s <WATCH_IP>:<PORT> shell am start -n com.nekoclock.app/com.yan.android.anitime.wear.MainActivity
```

Сброс прокси на часах:
```powershell
adb -s <WATCH_IP>:<PORT> shell settings delete global http_proxy
```

---

## Credits

- **Touhou Project** — фанатский пиксель-арт по вселенной Touhou Project (переработанный набор `booru-touhoulat` с 4-кадровой idle-анимацией дыхания и моргания).
- **Moe-Counter** ([journey-ad/Moe-Counter](https://github.com/journey-ad/Moe-Counter)) — переработанные открытые пиксельные спрайты счётчиков (`gelbooru` / `moebooru` стилистики для темы *Neko Original*).

---

## Лицензия

Проект распространяется под лицензией [MIT](LICENSE).
