# NekoClock — Gemini на Wear OS по Bluetooth (через VPN/прокси телефона без Wi-Fi и точки доступа) + Пиксельные часы

## Зачем это нужно и как работает

Когда умные часы на **Wear OS** (Samsung Galaxy Watch и др.) подключены к смартфону **только по Bluetooth** (на улице, в транспорте, на мобильном интернете телефона), возникает классическая проблема:
- транзитный трафик часов через телефонный Bluetooth-шлюз часто **не попадает в VPN-туннель** на смартфоне, либо сервисы **Gemini / Google Ассистента** на часах теряют доступ без прямого Wi-Fi;
- постоянно включать **точку доступа (Mobile Hotspot)** и держать Wi-Fi на часах — неудобно и быстро разряжает батарею обоих устройств.

**NekoClock** решает эту задачу через встроенный **Bluetooth HTTP-прокси-мост** поверх Google Play Services Wearable `ChannelClient`:
- На часах (`:wear`) поднимается лёгкий локальный TCP/HTTP-прокси **`127.0.0.1:8899`**.
- Все соединения с часов упаковываются в защищённый Bluetooth-канал `ChannelClient` (`/nekoclock/http_proxy`) и передаются на смартфон (`:app`).
- На смартфоне `:app` перенаправляет поток напрямую в локальный HTTP-прокси вашего VPN/прокси-клиента (**`127.0.0.1:10809`** по умолчанию — **v2rayNG, NekoBox, Happ** и др.).

### Ключевые преимущества
- **Без Wi-Fi и без точки доступа (Hotspot):** часы работают исключительно по Bluetooth от мобильного интернета телефона.
- **Полная совместимость с VPN на телефоне:** прокси-клиент смартфона отправляет запросы с часов в тот же VPN-туннель, что и трафик самого телефона.
- **Минимальный расход батареи в простое:** на часах `ServerSocket.accept()` спит на уровне ядра без опросов и без удержания `WakeLock`; на телефоне `WearableListenerService` пробуждается только при активных каналах и останавливает foreground-сервис через 20 секунд простоя.
- **Бонус в комплекте:** минималистичный нативный WFF-циферблат для Wear OS (`:watchface`) с пиксельным календарём и 10-сегментным HP-баром батареи, а также анимированные виджеты для Android (рабочий стол и экран блокировки One UI / LockStar).

---

## Схема маршрута трафика

```text
[Gemini / Приложения на часах] -> [127.0.0.1:8899 (:wear)] ==(Bluetooth ChannelClient)==> [NekoClock (:app)] -> [127.0.0.1:10809 (VPN-клиент на телефоне)] -> [Интернет]
```

---

## Пошаговый запуск связки «Телефон с VPN + Часы без Wi-Fi»

### Шаг 1. Настройка VPN-клиента на смартфоне
1. Установите и запустите на телефоне ваш прокси/VPN-клиент (например, **v2rayNG**, **NekoBox**, **Happ**).
2. В настройках клиента включите локальный **HTTP-прокси** на порту **`10809`** (при необходимости включите *Allow LAN* / локальное прослушивание; для моста через `127.0.0.1` достаточно локального HTTP-порта).

### Шаг 2. Установка и настройка `:app` на смартфоне
1. Установите [`NekoClock-Widget-v1.0.apk`](https://github.com/pomka256/NekoClock/releases/tag/v1.0.0) и добавьте приложение в исключения оптимизации батареи, чтобы One UI / Android не усыплял сервис при выключенном экране:
   ```powershell
   adb -s <PHONE_ID> install -r NekoClock-Widget-v1.0.apk
   adb -s <PHONE_ID> shell dumpsys deviceidle whitelist +com.nekoclock.app
   ```
2. Откройте **NekoClock** на телефоне, в карточке **«Bluetooth-прокси для Wear OS»** проверьте, что мост включён и порт совпадает с HTTP-портом вашего VPN-клиента (по умолчанию **`10809`**).

### Шаг 3. Установка `:wear` и `:watchface` на часы по ADB
Включите на часах *Для разработчиков → Отладка по Wi-Fi*, подключитесь и установите прокси-модуль (и при желании циферблат):
```powershell
adb connect <WATCH_IP>:<PORT>

adb -s <WATCH_IP>:<PORT> install -r NekoClock-WearProxy-v1.0.apk
adb -s <WATCH_IP>:<PORT> install -r NekoClock-WatchFace-v1.0.apk

# Исключение из Doze и запуск локального прокси 127.0.0.1:8899 на часах
adb -s <WATCH_IP>:<PORT> shell dumpsys deviceidle whitelist +com.nekoclock.app
adb -s <WATCH_IP>:<PORT> shell am start -n com.nekoclock.app/com.yan.android.anitime.wear.MainActivity
```

### Шаг 4. Назначение глобального прокси на часах и тест чисто по Bluetooth
1. Отключите кастомный Private DNS на часах (чтобы DNS-резолвинг шёл через прокси) и укажите локальный мост `127.0.0.1:8899`:
   ```powershell
   adb -s <WATCH_IP>:<PORT> shell settings put global private_dns_mode off
   adb -s <WATCH_IP>:<PORT> shell settings delete global private_dns_specifier
   adb -s <WATCH_IP>:<PORT> shell settings put global http_proxy 127.0.0.1:8899
   ```
2. **Отключите Wi-Fi и точку доступа** — оставьте на телефоне мобильный интернет с запущенным VPN и **Bluetooth**-связь с часами.
3. Откройте **NekoClock Proxy** на часах и нажмите **«Проверить мост»** (должен вернуться ответ `OK: HTTP/1.1 204 No Content`), после чего запустите **Gemini** на часах.

Для отключения глобального прокси на часах:
```powershell
adb -s <WATCH_IP>:<PORT> shell settings delete global http_proxy
```

---

## Архитектура из трёх модулей

| Модуль | `applicationId` | Назначение |
| :--- | :--- | :--- |
| **`:app`** | `com.nekoclock.app` | Приложение для смартфона: приёмник `ProxyWearableListenerService` + `PhoneProxyCoordinator` (`ChannelClient` → `127.0.0.1:<port>`), настройки прокси и анимированный виджет `4×2` (рабочий стол и Good Lock → LockStar). |
| **`:wear`** | `com.nekoclock.app` | Фоновый сервис `WatchProxyService` для Wear OS: поднимает локальный TCP/HTTP-прокси `127.0.0.1:8899` и передаёт потоки через `ChannelClient` (`/nekoclock/http_proxy`). Вынесен отдельно от `:watchface`, так как WFF запрещает исполняемый код, а `ChannelClient` требует совпадения `applicationId` и подписи с `:app`. |
| **`:watchface`** | `com.nekoclock.watchface` | Чистый декларативный **Watch Face Format v1** (`android:hasCode="false"`): пиксельные часы, календарь, 10-сегментный HP-бар батареи, 5 цветов фона, слоты виджетов и экономичный AOD. |

### Темы персонажей
- **Neko Original** (`px_orig`) — полный цикл покадровой анимации.
- **Touhou** (`px_touhou`) — персонажи Генсокё с 4-кадровой idle-анимацией дыхания и моргания.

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

## Credits

- **Touhou Project** — фанатский пиксель-арт по вселенной Touhou Project (переработанный набор `booru-touhoulat` с 4-кадровой idle-анимацией дыхания и моргания).
- **Moe-Counter** ([journey-ad/Moe-Counter](https://github.com/journey-ad/Moe-Counter)) — переработанные открытые пиксельные спрайты счётчиков (`gelbooru` / `moebooru` стилистики для темы *Neko Original*).

---

## Лицензия

Проект распространяется под лицензией [MIT](LICENSE).
