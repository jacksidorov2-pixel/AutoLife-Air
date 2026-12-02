# AutoLife Air 0.1.0 — Mazda CX-5 China / Mazda Connect 2

Экспериментальная сборка на базе [Headswap](https://github.com/YegorkaPomidorka/headswap), исходная ревизия `16c78b0c91bfd7d28e4670cc00fb8b420af3195c`. Автор оригинала — Yegor (yegorkapomidorka). Не связана с Mazda, Baidu или Google. [Оригинальная документация](README_UPSTREAM.md), [лицензия GPL-3.0](LICENSE).

Цель: штатный беспроводной CarLife (Bluetooth RFCOMM + Wi-Fi Direct TCP6) для китайской Mazda CX-5 2025–2026, без кабеля и изменения прошивки. Поддержка конкретной версии KBST зависит от наличия wireless CarLife. Bluetooth HFP используется для звонков, видео и управление — по Wi-Fi.

- Независимый пакет com.autolife.air, Mazda preset, русские и английские инструкции.
- Проверка выбранного Bluetooth-устройства и адресов каждого TCP-канала P2P, без UDP-маяков на произвольной LAN в режиме Mazda.
- Android 10+; штатные разрешения по API, ручной режим без CompanionDeviceManager. Автозапуск зависит от Android и производителя.
- Android Auto требует установленного AA, вручную запущенного DHU-сервера и законно доступных HU-сертификатов (в исходниках отсутствуют). Desktop требует Android 13+ и отдельной активации. См. оригинальную документацию. Не устанавливать одновременно с Headswap до проверки конфликта TEMPLATE_RENDERER.
- Официальные обновления Headswap отключены. Не использовать исходные release-скрипты upstream.

## Сборка

Если полного исходного кода ещё нет, материализуйте его из зафиксированной ревизии командой `bash scripts/import-upstream.sh`. Скрипт не заменяет изменённые файлы AutoLife Air. CI: [Actions](https://github.com/jacksidorov2-pixel/AutoLife-Air/actions). Debug APK — артефакт успешной сборки; не production release.

```bash
cd android
bash gradlew :app:testDebugUnitTest :app:assembleDebug
```

JDK 17, Android SDK Platform 37.0 (`platforms;android-37.0`), Gradle wrapper из upstream. API 36 не подходит для зависимости Kadb 2.1.5. Минимальный API остаётся 29. Не добавляйте секретные ключи в Git. В CI создаются изолированные самоподписанные RSA-сертификаты только для JVM-тестов (TLS/loopback); они не попадают в APK и не предназначены для реального Android Auto. Для локальных тестов можно указать `AUTOLIFE_TEST_AA_CERTS` на отдельный каталог с `aa/{jvc,hur}/{cert,key}.pem`.

## Подключение

На стоянке: включите Bluetooth/Wi-Fi, спарьте телефон с Mazda, откройте AutoLife Air → подключение по воздуху → выберите Mazda, предоставьте необходимые разрешения. Выберите беспроводной CarLife на ГУ. Не включайте хотспот телефона для Mazda P2P. При отказе экспортируйте отчёт; проверьте его на персональные данные перед публикацией.

[Матрица совместимости и критерии проверки](docs/autolife-air-compatibility.md).

Статус: экспериментальные исходники, Android-сборка и тестирование на реальной CX-5 не подтверждены. Не гарантируется работа на всех телефонах или на ГУ, поддерживающей только USB CarLife. Тестировать на стоянке, не отвлекаться за рулём.
