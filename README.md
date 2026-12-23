# SHARKO TECH // VPN

> **сложность внутри → простота снаружи**
> `SHARKO TECH // DIGITAL ARCHITECTURE BUREAU`

Android-клиент для Xray-core в эстетике швейцарской архитектурной графики:
строгая модульная сетка, прямые углы, моноширинные технические данные и
единственный сигнальный акцент `#FF3333`. Без встроенных серверов, аналитики
и трекеров: единственный источник узлов — URL-подписка или ключ `vless://`.

| | |
|---|---|
| Package ID | `tech.sharko.vpn` |
| Версия | `1.7.0` (versionCode 10) |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| Язык интерфейса | RU (по умолчанию) / EN |
| Ядро | Xray-core 26.12.11 через `libv2ray.aar` (MPL-2.0) |
| Лицензия кода | MIT (см. `LICENSE`), сторонние компоненты в `NOTICE` |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` (~90 MB, ABI: `arm64-v8a`, `x86_64`) |

## Возможности

**01 // ГЛАВНАЯ** — Шапка подключения с надписью `S//T`, центрированной в
квадратной рамке, подписью `SHARKO TECH // AUTOMATION BUREAU` и красным
слоганом, моноширинная строка статуса
`[СТАТУС: ОТКЛЮЧЕНО]` / `[СТАТУС: АКТИВНО // ЗАЩИЩЕНО]` с красным
индикатором, модуль активного узла (`VLESS / REALITY`), полноширинный триггер
`ПОДКЛЮЧИТЬ`/`ОТКЛЮЧИТЬ` и сетка телеметрии `ВРЕМЯ СЕССИИ` / `ТРАФИК`
(↓/↑) в двух колонках через линию `1dp`.

**02 // СЕРВЕРЫ** — нумерованный список `01 / VLESS`, `02 / VLESS`…,
поиск, TCP-замер задержки (реальный `Socket.connect`), добавление
URL-подписки `https://` или ключа `vless://` из буфера обмена, ручным вводом
и QR-сканером (CameraX + ZXing), редактирование полей узла, экспорт ссылки и
QR-кода, удаление с подтверждением, empty-state и отчёт об ошибках парсинга.

Поддерживаются только URL-подписки (`https://`, Base64 или открытый текст) и
ключи `vless://` с транспортами TCP / WS / gRPC / XHTTP / HTTPUpgrade / H2 и
безопасностью NONE / TLS / REALITY, а также `hysteria2://` / `hy2://`
(QUIC, `sni`, `obfs`, `alpn`). Протоколы `vmess`, `trojan`, `ss`, `tuic`,
WireGuard и AmneziaWG не поддерживаются и не импортируются.

Подписка запрашивается с заголовками `x-hwid: <ANDROID_ID>` и
`User-Agent: SharkoVPN/1.0`; из ответа читаются `profile-title`, `announce`
(Base64 или открытый текст) и `subscription-userinfo` (`upload`, `download`,
`total`, `expire`) — название, объявление и израсходованный трафик с лимитом
показываются на главном экране. Обновление выполняется автоматически при
запуске (`profile-update-interval`) и вручную кнопкой `↻`.

**Матричный фон** — под содержимым главного экрана падают колонки мелких
глифов `9 sp` с шагом `12 × 11 dp` (цифры, латиница, кириллица,
спецсимволы), поэтому поток идёт плотно по всей ширине. У каждой колонки своя
скорость (`9–26` строк/с), длина шлейфа (`10–32`) и квадратичное затухание
прозрачности от яркой «головы» к тёмно-зелёному хвосту; общая яркость
приглушена, чтобы белый текст и карточки под стеклом (`Haze`) читались.
Раз в 15–30 секунд в случайной колонке проскакивает глитч-строка другого
оттенка (приглушённо-красный или янтарный) с пасхалками: `РКН НЕГОДУЕТ`,
`ТСПУ В ШОКЕ`, `ПАКЕТЫ ПОТЕРЯНЫ`, `ДОСТУП ОГРАНИЧЕН? НЕ СЕГОДНЯ`,
`DPI НЕ ПРОЙДЕТ`. Глитч едет в 2.5 раза медленнее основного потока, поэтому
фразу успеваешь прочитать, а после 2.6 с колонка возвращается в обычный
режим. Глифы рисуются на нативном `Canvas` с переиспользуемыми `Paint` и
буфером символов — в кадре не создаётся объектов, кадры идут с шагом 33 мс.
Раз в 12–24 секунды поток собирает целое слово — `РКН НЕГОДУЕТ`,
`ТСПУ В ШОКЕ`, `ПАКЕТЫ ПОТЕРЯНЫ`, `DPI НЕ ПРОЙДЕТ`, `НЕТ ЦЕНЗУРЕ`,
`ОБХОД DPI` и другие: буквы садятся на свои места по горизонтали или
вертикали сетки, слово замирает ровно на `1 с`, читается и снова
рассыпается в общий поток. Цвет тот же зелёный, что и у кода — пасхалка не
выделяется из матрицы. Анимация замирает, когда приложение уходит в фон
(`RESUMED` → pause) или экран покинут, и отключается тумблером
«МАТРИЧНЫЙ ФОН» в `04 // НАСТРОЙКИ → 03 // ИНТЕРФЕЙС` (экономия заряда).

**03 // ЖУРНАЛ** — хронологическая таблица событий VPN и ядра в Room,
фильтры `INFO` / `WARN` / `ERROR` и «сегодня», маскирование UUID, паролей,
токенов и ключей **до записи** (`SecretRedactor`), очистка и экспорт `.txt`
только по нажатию пользователя.

**04 // НАСТРОЙКИ** — `01 // СЕТЬ` (DNS `1.1.1.1`/`8.8.8.8`, IPv6, режим
VPN/PROXY, порт SOCKS), `02 // СИСТЕМА` (автозапуск по `BOOT_COMPLETED`,
переход к системной настройке «Блокировать подключения без VPN»),
`03 // ИНТЕРФЕЙС` (RU/EN, фиксированная тема `ARCHITECTURAL DARK`),
`04 // ДОКУМЕНТАЦИЯ` (версия ядра, состояние TUN-моста, лицензии,
локальная политика конфиденциальности).

## Архитектура

Clean Architecture + MVVM, устойчивость к process death и перезапуску сервиса.

```
ui/            Compose-экраны, маршруты, ViewModel-состояния
  theme/       Color.kt  Type.kt  Theme.kt (Swiss Grid токены)
  components/  GridComponents, SharkoMonogram, BottomGridBar, SwissDialog...
  home/ servers/ log/ settings/
domain/        чистый Kotlin: модели, парсеры, построитель конфига ядра,
  config/      LinkParser, XrayConfigBuilder, Codecs (Base64/Percent/JSON)
  log/         SecretRedactor
  port/        ServerGateway, SettingsGateway, LogGateway, ConnectionCommands
data/          Room (servers, logs), DataStore (settings), репозитории
service/       SharkoVpnService (VpnService + FGS), XrayCore, Tun2SocksBridge
```

* **Room** — конфигурации узлов и локальный журнал (`sharko.db`).
* **DataStore** — настройки и активная сессия (`sharko_settings`).
* **ViewModel** зависит только от интерфейсов из `domain/port`, поэтому
  юнит-тесты работают без Android (см. `Fake*` в `app/src/test`).
* Process death: `VpnController` — единственный источник `VpnStatus`,
  сессия помечается в DataStore; при старте процесса «зависшая» сессия
  восстанавливается как `SESSION_RECOVERED` (WARN) и сбрасывается.

## Ядро Xray

`app/build.gradle.kts` содержит задачу `fetchXrayCore`, которая скачивает
официальные gomobile-биндинги и проверяет SHA-256:

```kotlin
Libv2ray.initCoreEnv(assetDir, xudpBaseKey)   // assetDir = filesDir, key = 32-байтный Base64
val controller = Libv2ray.newCoreController(callbackHandler)
controller.startLoop(configJson, socksPort)   // SOCKS-inbound добавляет само ядро
controller.stopLoop()
```

`XrayConfigBuilder` собирает JSON конфигурацию (VLESS, транспорты TCP / WS /
gRPC / XHTTP / HTTPUpgrade / H2, безопасность NONE / TLS / REALITY с
`publicKey`, `shortId`, `spiderX`, `fingerprint`),
DNS и маршрутизацию блокировки рекламных `geosite:category-ads-all`.
TLS-валидация не отключается: `allowInsecure` всегда `false`, если
пользователь явно не изменил узел.

Артефакт не хранится в репозитории, реквизиты и порядок ручной укладки —
в [`tools/README.md`](tools/README.md) и [`NOTICE`](NOTICE).

### Режимы работы и TUN

| Режим | Что происходит |
|-------|----------------|
| `VPN (TUN)` | `VpnService` поднимает tun (`10.0.0.2/32`, маршрут `0.0.0.0/0`, DNS из настроек, опционально IPv6) и передаёт его дескриптор в ядро: `startLoop(configJson, tunFd)` выставляет `xray.tun.fd`, tun-inbound ядра читает пакеты прямо из дескриптора |
| `ПРОКСИ (SOCKS5)` | ядро поднимает SOCKS5 на `127.0.0.1:10808`, системное разрешение VPN не требуется |

Отдельного tun2socks-моста нет: пакеты из дескриптора разбирает собственный
TCP/IP-стек Xray-core, поэтому трафик не удваивается и не зависит от
сторонних нативных библиотек.

Собственное приложение исключается из туннеля
(`Builder.addDisallowedApplication(packageName)`), поэтому сокеты ядра уходят
в физическую сеть напрямую и не зацикливаются в tun. Автоопределение
интерфейсов и таблиц маршрутизации ядром на Android запрещено (netlink RIB
недоступен приложению), поэтому tun-inbound собирается с явным
`name` (`tun0`) и без `autoSystemRoutingTable` / `autoOutboundsInterface` /
`autoSystemDnsToGateway`.

Отказ в VPN-разрешении, потеря сети (автопереподключение до 3 попыток с
нарастающей задержкой), `onRevoke()` и отключение пользователем
обрабатываются явно и логируются.

## Безопасность

* нет вшитых серверов, подписок, аналитики, трекеров и скрытых запросов;
* нет Accessibility Service, Device Admin и «непрозрачных» разрешений
  (`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE[_SPECIAL_USE]`,
  `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `CAMERA` — только для QR,
  `VIBRATE` — короткий тактильный отклик кнопок);
* `network_security_config` запрещает cleartext, доверяет только системным
  сертификатам;
* `allowBackup=false`, правила `data_extraction_rules` исключают БД,
  настройки и файлы из облачных бэкапов;
* журнал маскирует секреты перед записью, экспорт — только вручную;
* `.gitignore` исключает `*.jks`, `*.keystore`, `*.p12`, `local.properties`,
  `key*.properties` и сторонние AAR.

## Сборка

JDK 17, Android SDK 35 (`build-tools 35.0.0`), Gradle 8.11.1 (wrapper),
AGP 8.7.2, Kotlin 2.0.21.

```bash
./scripts/build.sh          # юнит-тесты + debug APK, печатает путь, размер и sha256
./scripts/build.sh test     # только юнит-тесты
./scripts/build.sh apk      # только APK
./scripts/build.sh clean    # clean + тесты + APK
```

Те же задачи напрямую:

```bash
./gradlew testDebugUnitTest         # юнит-тесты
./gradlew assembleDebug             # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebugAndroidTest  # компиляция Compose UI-тестов (запуск — на устройстве/эмуляторе)
```

Workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)
повторяет этот сценарий (тесты → компиляция UI-тестов → `assembleDebug`),
выкладывает APK артефактом и обновляет релиз `v1.7.0`.

Первый запуск скачивает `libv2ray.aar` (62 MB) и проверяет контрольную сумму.
`local.properties` не коммитится — создайте его сами:

```properties
sdk.dir=/path/to/Android/Sdk
```

### Тесты

* `LinkParserTest`, `Hysteria2Test` — `vless` (TCP/WS/gRPC/XHTTP/HTTPUpgrade/H2,
  TLS/REALITY) и `hysteria2`/`hy2` (порт по умолчанию 443, `sni`, `obfs`,
  `alpn`, `insecure`), IPv6-хосты, отказ для неподдерживаемых схем (`vmess`,
  `trojan`, `ss`, `tuic`, `wg`, `awg`), невалидные ссылки, стабильный id узла,
  round-trip экспорт → импорт, разбор подписки (Base64-тело, `profile-title`,
  `announce`, `subscription-userinfo`).
* `ServerSelectorTest` — выбор узла по пингу, приоритет ручного выбора,
  переключение на другой транспорт того же узла при сбое.
* `SecretRedactorTest` — UUID, JSON-пароли, userinfo ссылок, ss-пейлоад,
  `token=`/`privateKey=`.
* `XrayConfigBuilderTest` — VLESS-outbound, REALITY/TLS/WS/XHTTP, `flow`,
  `hysteria` outbound (version 2), DNS, tun-inbound с явным `name` и без
  автоопределения интерфейсов, баланс скобок, `allowInsecure=false`.
* `GeoResourcesRepositoryTest` — источники geo-файлов.
* `CodecsTest`, `FormattersTest` — Base64/Percent и форматирование.
* `HomeViewModelTest`, `ServersViewModelTest`, `LogViewModelTest`,
  `SettingsViewModelTest`, `LogRepositoryTest` — сценарии на fake-портах.
* `HomeScreenTest`, `ServersScreenTest`, `LogScreenTest`,
  `SettingsScreenTest` — Compose UI-тесты (assert по ресурсам, поэтому
  устойчивы к локали).

## Структура репозитория

```
app/src/main/java/tech/sharko/vpn/
├── Graph.kt, MainActivity.kt, SharkoApplication.kt
├── data/{db,prefs,repo}
├── domain/{config,log,model,port}
├── service/, ui/{components,home,log,matrix,nav,servers,settings,theme,util}
app/src/main/res/{values,values-en,xml,drawable,mipmap-anydpi-v26}
app/src/test, app/src/androidTest
docs/design-system.md, tools/README.md, NOTICE, LICENSE
```

## Ограничения MVP

* TUN-режим использует tun-inbound Xray-core; сторонний tun2socks-мост не
  нужен и не входит в проект.
* Запуск Compose UI-тестов и прогон ядра на реальных конфигах требуют
  устройства или эмулятора: в CI они только компилируются.
* RU/EN строки полностью переведены; сторонние локали не заявлены.
* Сборка debug подписана debug-ключом; release-подпись настраивается
  локально и не хранится в репозитории.

## Лицензии

Код приложения — MIT. Xray-core и gomobile-биндинги — MPL-2.0; AndroidX,
Compose, Room, DataStore, CameraX, ZXing — Apache-2.0. Полные сведения —
в [`NOTICE`](NOTICE).
