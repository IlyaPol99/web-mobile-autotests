# web-mobile-autotests

Учебный проект автоматизации тестирования UI:

- **Веб-часть** — русская Википедия (https://ru.wikipedia.org, информационный
  портал без авторизации): Selenium WebDriver + TestNG, Page Object Model,
  явные ожидания, WebDriverManager. Тематика сценариев — языки программирования
  и DevOps-технологии (Git, Docker, Kubernetes, CI/CD).
- **Мобильная часть** — Android-приложение Wikipedia на эмуляторе:
  Appium (драйвер UiAutomator2) + TestNG.

Один Maven-проект. Веб- и мобильные тесты разделены по пакетам
(tests.web / tests.mobile) и запускаются отдельными командами
(см. раздел [«Запуск тестов»](#4-запуск-тестов)).

Все команды в руководстве — **bash** (Git Bash на Windows). В PowerShell/cmd синтаксис другой: обратные слэши в путях,
set вместо export, dir вместо ls.

---

## 1. Структура проекта

```
web-mobile-autotests/
├── pom.xml                          # Maven: зависимости и профили сьютов
├── start-appium.sh                  # запуск Appium Server (Git Bash)
├── start-emulator.sh                # запуск Android-эмулятора wiki_test
├── apps/
│   └── wikipedia-fdroid-50625.apk   # APK Wikipedia (F-Droid; в git не входит)
└── src/test/
    ├── java/
    │   ├── pages/                   # Page Object'ы (локаторы и действия)
    │   │   ├── web/
    │   │   │   ├── HomePage.java            # главная: логотип, поиск, меню
    │   │   │   ├── SearchResultsPage.java   # страница полнотекстового поиска
    │   │   │   └── ArticlePage.java         # статья: заголовок, TOC, языки
    │   │   └── mobile/
    │   │       ├── HomePage.java            # главный экран: онбординг, промо,
    │   │       │                            #   вкладка поиска, cold start
    │   │       ├── SearchPage.java          # ввод запроса, результаты (Compose)
    │   │       └── ArticlePage.java         # статья: заголовок (2 режима
    │   │                                    #   рендера), Find in article, свайпы
    │   ├── tests/                   # тестовые классы (сценарии)
    │   │   ├── web/
    │   │   │   ├── BaseWebTest.java         # Chrome + WebDriverWait (WebDriverManager)
    │   │   │   ├── HomePageTests.java       # сценарий 1
    │   │   │   ├── SearchTests.java         # сценарии 2–4 (DataProvider)
    │   │   │   └── NavigationTests.java     # сценарии 5–8
    │   │   └── mobile/
    │   │       ├── BaseMobileTest.java      # AndroidDriver + capabilities
    │   │       ├── SearchArticleTests.java  # сценарии 1–2
    │   │       └── ArticleTests.java        # сценарии 3–7
    │   └── utils/
    │       └── ConfigReader.java     # чтение config.properties
    │       └── DemoModeListener.java # для замедления прогона веб тестов
    └── resources/
        ├── config.properties        # все параметры (только ASCII)
        ├── testng-web.xml           # сьют веб-тестов
        └── testng-mobile.xml        # сьют мобильных тестов
```

Разделение ответственности: **Page Object** знает локаторы и действия,
**тест** — только сценарий (Given–When–Then) и проверки; драйверы создаются
в базовых классах; параметры — в config.properties.

---

## 2. Требуемое окружение

| Компонент | Версия | Зачем нужен |
|---|---|---|
| JDK | 17+ (проверено на 21 и 17) | сборка и запуск |
| Maven | 3.9+ | сборка, профили сьютов |
| Google Chrome | актуальная (проверено на 159) | браузер веб-тестов |
| Node.js | 20.19+ / 22.12+ (для Appium 4.x — 22.22+; проверено на 22.24) | Appium Server |
| Appium Server | 2.x–4.x (проверено на 4.1.0) | сервер мобильной автоматизации |
| драйвер Appium | uiautomator2 (проверено 10.11.0) | автоматизация Android |
| Android SDK | platform-tools, emulator, platforms;android-34, system-images;android-34;google_apis;x86_64 | эмулятор и adb |
| Android-эмулятор | API 34 (Android 14), x86_64, аппаратное ускорение Hyper-V/WHpx | целевое устройство |
| chromedriver | **той же версии, что WebView на эмуляторе** (проверено 113.0.5672.63) | чтение заголовка статьи через WEBVIEW-контекст |

### Примечание о chromedriver

Контент статьи в приложении отображается в WebView. Чтобы тест мог прочитать
заголовок статьи, Appium переключается в контекст WEBVIEW_org.wikipedia,
а для этого нужен chromedriver **той же мажорной версии**, что и Android
System WebView на эмуляторе.

Узнать версию WebView на эмуляторе (при запущенном эмуляторе, из рабочей
папки service-test, об этой папке смотри ниже п 3.0):

```bash
android-sdk/platform-tools/adb.exe shell dumpsys package com.google.android.webview | grep versionName
```

Скачать chromedriver:
- WebView 113.x → https://chromedriver.storage.googleapis.com/113.0.5672.63/chromedriver_win32.zip
- прочие версии → <https://chromedriver.chromium.org/downloads>

Распаковать в service-test/chromedriver113/ и указать относительный путь
в config.properties → android.chromedriver.path
(шаг 3.3–3.4 делает это автоматически).

---

## 3. Установка (один раз)

### 3.0. Рабочая папка

Всё устанавливается в одну рабочую папку — service-test (необязательно такое название) на любом диске
(в примерах ниже — /service-test, т.е. \service-test в Windows-терминах).
Создайте её, получите код проекта и перейдите в неё:

```bash
mkdir -p /service-test
cd /service-test

# код проекта — клон репозитория (или просто скопируйте папку проекта сюда)
git clone https://github.com/IlyaPol99/web-mobile-autotests.git
cd web-mobile-autotests
```

**Все пути дальше по руководству — относительно папки service-test**:
каждый шаг начинается с cd в нужную подпапку, команды набираются оттуда.
К концу установки в service-test появятся:

| Папка | Что там | Шаг |
|---|---|---|
| web-mobile-autotests/ | этот проект | 3.0 |
| android-sdk/ | Android SDK | 3.1 |
| node22/runtime/ | портативный Node.js 22 | 3.2 |
| chromedriver113/ | chromedriver для WebView | 3.3 |

### 3.1. Android SDK и виртуальное устройство

```bash
# из service-test: создаём папку SDK и переходим в неё
mkdir android-sdk
cd android-sdk

# скачиваем commandline-tools — официальный установщик без Android Studio (~150 МБ)
curl -o commandlinetools.zip https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip

# распаковываем (unzip входит в Git Bash); появится каталог cmdline-tools (bin, lib)
unzip -q commandlinetools.zip

# установщику нужна структура cmdline-tools/latest/ — переукладываем:
mv cmdline-tools tools-tmp
mkdir cmdline-tools
mv tools-tmp cmdline-tools/latest

# принимаем лицензии (несколько раз согласиться: y / Enter)
# $PWD — текущая папка, это и есть корень SDK
cmdline-tools/latest/bin/sdkmanager.bat --sdk_root="$PWD" --licenses

# ставим adb, эмулятор, платформу и образ Android 14 (~2 ГБ, несколько минут)
cmdline-tools/latest/bin/sdkmanager.bat --sdk_root="$PWD" "platform-tools" "emulator" "platforms;android-34" "system-images;android-34;google_apis;x86_64"

# проверка: в текущей папке появились platform-tools, emulator, system-images
ls
```

Создаём виртуальное устройство (AVD) — Pixel 5, Android 14:

```bash
# мы всё ещё в папке android-sdk
cmdline-tools/latest/bin/avdmanager.bat create avd --force --name wiki_test --package "system-images;android-34;google_apis;x86_64" --device pixel_5
# вопрос о кастомном hardware-профиле — просто Enter (авто-выбор)
# проверка: появился файл ~/.android/avd/wiki_test.ini
```

### 3.2. Node.js и Appium Server

Appium 4.x требует Node 22.22+/24/26. Если системный Node подходит —
достаточно npm install -g appium@4.1.0. Ниже — вариант с портативным
Node 22 в папке node22 (не трогает системный Node):

```bash
# из service-test
mkdir node22
cd node22
curl -o node22.zip https://nodejs.org/dist/v22.24.0/node-v22.24.0-win-x64.zip
unzip -q node22.zip
mv node-v22.24.0-win-x64 runtime

# подмешиваем портативный Node в PATH этой сессии ($PWD — папка node22)
export PATH="$PWD/runtime:$PATH"
node -v
# → v22.24.0

# ставим Appium глобально — в папку node22/runtime
npm install -g appium@4.1.0
appium driver install uiautomator2
appium --version
# → 4.1.0
cd ..
```

Скрипт запуска start-appium.sh сам добавляет node22/runtime в PATH —
ничего запоминать не нужно.

### 3.3. chromedriver (версия — под WebView эмулятора)

```bash
# из service-test
mkdir chromedriver113
cd chromedriver113
curl -o chromedriver.zip https://chromedriver.storage.googleapis.com/113.0.5672.63/chromedriver_win32.zip
unzip -q chromedriver.zip
cd ..

# проверка:
chromedriver113/chromedriver.exe --version
# → ChromeDriver 113.0.5672.63
```

Версия chromedriver должна совпадать с версией WebView эмулятора
(как узнать — см. раздел 2 «Примечание о chromedriver»). Если версия
WebView другая — скачайте соответствующий chromedriver и разложите
аналогично в свою папку.

### 3.4. Указать chromedriver в config.properties

Откройте web-mobile-autotests/src/test/resources/config.properties
и укажите путь относительно папки проекта:

```properties
android.chromedriver.path = ../chromedriver113/chromedriver.exe
```

Тест сам превращает этот относительный путь в абсолютный при запуске.

### 3.5. Первый запуск эмулятора и установка приложения Wikipedia

Эмулятор должен быть запущен, чтобы поставить APK:

```bash
# ===== окно 1: из service-test =====
cd android-sdk
emulator/emulator.exe -avd wiki_test
# первый запуск 1–3 минуты: дождитесь рабочего стола Android
```

В другом окне терминала — из service-test:

```bash
# если APK ещё не скачан (в git он не входит, см. .gitignore):
curl -L -o web-mobile-autotests/apps/wikipedia-fdroid-50625.apk https://f-droid.org/repo/org.wikipedia_50625.apk

# установка (adb вызывается относительно service-test)
android-sdk/platform-tools/adb.exe install web-mobile-autotests/apps/wikipedia-fdroid-50625.apk
# ожидаемый вывод: Success
```

### 3.6. Зависимости Maven

```bash
cd web-mobile-autotests
mvn test-compile
# BUILD SUCCESS — Selenium, TestNG, Appium-клиент скачаны
```

---

## 4. Запуск тестов

### 4.1. Веб-тесты (ru.wikipedia.org)

Предусловие: установлен Google Chrome. Параметры — в config.properties
(web.base.url, web.browser, web.headless).

```bash
cd service-test/web-mobile-autotests
mvn test
```

Запускается сьют src/test/resources/testng-web.xml (профиль по умолчанию).
Для работы без окна браузера: mvn test -Dweb.headless=true.

Ожидаемый результат: **Tests run: 10, Failures: 0** (~35 секунд).

### Демо-режим (медленный прогон «для глаз»)

По умолчанию тесты идут быстро. Чтобы наблюдать за действиями в браузере,
включите демо-режим — после каждого клика/ввода/перехода будет пауза,
а кликаемый элемент подсвечивается красной рамкой:

```bash
mvn test -Dweb.step.delay.ms=1500   # пауза 1.5 с после каждого действия
mvn test -Dweb.step.delay.ms=3000   # совсем медленно (~3 мин)
```

Тот же параметр в config.properties → web.step.delay.ms.
Значение 0 (по умолчанию) — обычный быстрый прогон.

### 4.2. Мобильные тесты (приложение Wikipedia)

Три окна терминала в таком порядке (все cd — относительно service-test):

```bash
# ===== окно 1: эмулятор =====
cd service-test/android-sdk
emulator/emulator.exe -avd wiki_test
# (то же самое делает скрипт start-emulator.sh из папки проекта)

# ===== окно 2: Appium Server =====
cd service-test/web-mobile-autotests
./start-appium.sh
# (то же самое: appium --address 127.0.0.1 --port 4723,
#  но с установленными ANDROID_HOME и Node 22 в PATH)

# ===== окно 3: тесты (когда эмулятор загрузился) для визуального просмотра перейдите в окно эмулятора =====
cd service-test/web-mobile-autotests
mvn test -Psuite-mobile
```

Проверка готовности эмулятора (окно 3, перед запуском тестов) —
из папки проекта. После загрузки Android подождите ещё около минуты:
сеть эмулятора (WLAN) поднимается позже самой системы, иначе первые
поиски в приложении могут не вернуть результаты:

```bash
../android-sdk/platform-tools/adb.exe devices
# в списке должно быть: emulator-5554	device

../android-sdk/platform-tools/adb.exe shell getprop sys.boot_completed
# должно вернуть: 1
```

При самом первом запуске на чистом эмуляторе тесты сами проходят онбординг
приложения (кнопки «Forward»/«Skip») и закрывают промо-экран поискового
виджета. Приложение Wikipedia при старте восстанавливает последнюю открытую
статью — базовые классы сами возвращаются на главный экран («Назад»),
поэтому порядок запуска тестов значения не имеет.

### 4.3. Отчёты

После прогона TestNG кладёт отчёты в target/surefire-reports/:

| Файл | Содержимое |
|---|---|
| emailable-report.html | краткая сводка по всем тестам |
| index.html | полный HTML-отчёт |
| TEST-TestSuite.xml | результат в JUnit-совместимом XML |
| *.txt | текстовые сводки по классам |

---

## 5. Покрытые сценарии

Тематика — языки программирования и DevOps-технологии.

### Веб (ru.wikipedia.org) — 8 сценариев / 10 тестов

| № | Сценарий (Given–When–Then) | Класс |
|---|---|---|
| 1 | **Given** открыта главная страница **When** она загрузилась **Then** логотип, поле поиска и главное меню отображаются | HomePageTests |
| 2 | **Given** главная страница **When** вводится фраза о DevOps-технологии без точного совпадения названия (Git, CI, Kubernetes — DataProvider, 3 набора) **Then** страница результатов не пуста, ≥3 результата, в топ-5 есть релевантный | SearchTests |
| 3 | **Given** главная страница **When** начать вводить «Kubernetes» **Then** панель подсказок содержит варианты с этим словом | SearchTests |
| 4 | **Given** главная страница **When** ввести точное название «Docker» **Then** открывается статья «Docker», заголовок H1 совпадает | SearchTests |
| 5 | **Given** открыта статья «Docker» **When** кликнуть внутреннюю ссылку «Linux» **Then** открывается статья «Linux» с совпадающим заголовком | NavigationTests |
| 6 | **Given** открыта статья «Docker» **When** кликнуть первый раздел в содержании (TOC) **Then** в URL появляется якорь раздела, статья отображается | NavigationTests |
| 7 | **Given** главная страница **When** выбрать «Случайная статья» в главном меню **Then** открывается статья с непустым заголовком | NavigationTests |
| 8 | **Given** открыта статья «Docker» **When** выбрать английский язык в списке языков **Then** открывается «Docker (software)» на en.wikipedia.org | NavigationTests |

### Мобильное приложение Wikipedia (Android) — 7 сценариев

| № | Сценарий (Given–When–Then) | Класс |
|---|---|---|
| 1 | **Given** экран поиска **When** ввести «Kubernetes» **Then** результаты не пусты, есть статьи со словом «kubernetes» | SearchArticleTests |
| 2 | **Given** экран поиска **When** ввести бессмысленную строку **Then** показывается «No results» | SearchArticleTests |
| 3 | **Given** экран поиска **When** найти «JavaScript» и открыть точный результат **Then** загружена статья, заголовок h1 = «JavaScript» | ArticleTests |
| 4 | **Given** открыта статья «Kubernetes» **When** выполнить два свайпа вниз **Then** экран статьи остаётся открытым, заголовок прежний | ArticleTests |
| 5 | **Given** открыта статья «JavaScript» **When** открыть «Find in article» и ввести «script» **Then** строка приняла запрос, кнопка перехода к совпадениям доступна | ArticleTests |
| 6 | **Given** выполнен поиск «Kubernetes» и открыта статья **When** вернуться «Назад» **Then** запрос сохранился в строке поиска, результаты снова отображаются | ArticleTests |
| 7 | **Given** открыта статья «Kubernetes» **When** открыть список языков (кнопка «Language») **Then** экран «Other languages» содержит статью минимум на трёх языках | ArticleTests |

---

## 6. Конфигурация (src/test/resources/config.properties)

Файл содержит **только ASCII-символы**: java.util.Properties читает файлы
в ISO-8859-1, поэтому кириллические комментарии превращаются в
нечитаемые последовательности.

| Ключ | По умолчанию | Описание |
|---|---|---|
| explicit.wait.seconds | 30 | таймаут явных ожиданий элементов |
| page.load.seconds | 30 | таймаут загрузки страницы (веб) |
| web.base.url | https://ru.wikipedia.org | адрес сайта |
| web.browser | chrome | браузер веб-тестов |
| web.headless | false | браузер без окна |
| web.step.delay.ms | 0 | пауза (мс) после каждого действия; больше 0 — демо-режим |
| appium.server.url | http://127.0.0.1:4723 | адрес Appium Server |
| android.device.name | wiki_test | имя AVD |
| android.platform.version | 14 | версия Android эмулятора |
| android.app.package | org.wikipedia | пакет приложения |
| android.app.activity | org.wikipedia.main.MainActivity | стартовая активность |
| appium.new.command.timeout | 180 | таймаут бездействия сессии |
| android.chromedriver.path | ../chromedriver113/chromedriver.exe | относительный путь от папки проекта |

**Переопределение через system property.** Любой ключ можно переопределить
при запуске — system property имеет приоритет над файлом:

```bash
mvn test -Dweb.headless=true        # Chrome без окна
mvn test -Dexplicit.wait.seconds=60 # увеличить таймауты на медленной сети
```

Это используется в CI-workflow (раздел 8).

---

## 7. Внешние библиотеки (Maven, pom.xml)

| Библиотека | Версия | Назначение |
|---|---|---|
| org.seleniumhq.selenium:selenium-java | 4.23.0 | Selenium WebDriver |
| io.appium:java-client | 9.2.2 | клиент Appium (AndroidDriver, options) |
| org.testng:testng | 7.10.2 | фреймворк тестов, ассерты, DataProvider |
| io.github.bonigarcia:webdrivermanager | 5.9.2 | автозагрузка chromedriver для Chrome |
| org.slf4j:slf4j-simple | 2.0.13 | логирование |

---

## 8. CI (GitHub Actions)

В репозитории есть готовый workflow:
**.github/workflows/web-tests.yml** — запускает веб-сьют на каждом push
в main/master, на pull request'ах и вручную (вкладка Actions →
web-tests → Run workflow).

Что делает workflow:

| Шаг | Действие                                                              |
|---|-----------------------------------------------------------------------|
| Checkout | actions/checkout@v7                                                   |
| JDK | actions/setup-java@v6: Temurin 17 + кеш Maven (~/.m2)                 |
| Тесты | mvn -B test -Dweb.headless=true (с ретраем) — Chrome без окна         |
| Отчёты | артефакт surefire-reports (всегда, даже при падении), хранится 7 дней |
| Сводка | mikepenz/action-junit-report@v6 — таблица результатов прямо в Checks  |

Chrome уже предустановлен на раннере ubuntu-latest; подходящий chromedriver
скачивает WebDriverManager при запуске. Таймаут job'а — 15 минут.

```yaml
name: web-tests

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  web:
    name: Web tests (headless Chrome)
    runs-on: ubuntu-latest
    timeout-minutes: 15
    permissions:
      checks: write
      contents: read

    steps:
      - name: Checkout repository
      - uses: actions/checkout@v7
      - name: Set up JDK 17
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '17'
          cache: maven

      - name: Run web suite
        run: |
          for i in 1 2 3; do
            if mvn -B test -Dweb.headless=true; then exit 0; fi
            echo "::warning::Attempt $i failed (possibly transient 429 from Maven Central), retrying in 30 s..."
            sleep 30
          done
          exit 1

      - name: Upload TestNG reports
        if: always()
        uses: actions/upload-artifact@v7
        with:
          name: surefire-reports
          path: target/surefire-reports/
          if-no-files-found: warn
          retention-days: 7
      - name: Publish test summary
        if: always()
        uses: mikepenz/action-junit-report@v6
        with:
          report_paths: 'target/surefire-reports/TEST-*.xml'
          require_tests: true
```

Локально тот же режим запускается командой mvn test -Dweb.headless=true.

Мобильные тесты требуют Android-эмулятора и Appium (GitHub Actions:
экшен reactivecircus/android-emulator-runner + установка Appium, или
self-hosted runner) — к базовому CI не подключены.

---

## 9. Особенности реализации (почему локаторы именно такие)

### Веб-часть

1. **Поле поиска** — Vue-компонент Codex typeahead: класс mw-searchInput
   существует только до монтирования компонента, дальше остаётся
   cdx-text-input__input. Стабильный локатор — #searchform input[name='search'];
   действия с полем обёрнуты в повтор при StaleElementReferenceException.
2. **Кнопки-дропдауны Vector 2022** (главное меню, выбор языка) — это скрытые
   input[opacity:0] поверх видимой подписи. Selenium считает их невидимыми,
   поэтому клик выполняется по presence-локатору, а проверка отображения —
   по видимой подписи (label).
3. **Результаты полнотекстового поиска** — li.mw-search-result,
   заголовок результата — .mw-search-result-heading a.
4. **URL с кириллицей** percent-кодируются — ассерты выполняются
   по декодированному значению (URLDecoder).

### Мобильная часть

1. **Результаты поиска** отрисованы Jetpack Compose — у заголовков нет
   resource-id, поэтому они находятся по тексту внутри
   fragment_search_results.
2. **Заголовок статьи** читается двухрежимно (приложение переключает рендер
   статьи настройками с сервера):
   - режим 1: WebView с id page_web_view, h1 в DOM через WEBVIEW-контекст;
   - режим 2: вложенный WebView без id (контент грузится через
     /api/rest_v1/page/mobile-html/...), chromedriver подключается к пустой
     странице-обёртке — тогда заголовок берётся нативно, из текста узла WebView.
   Рабочий режим определяется один раз на сессию и кешируется.
3. **Онбординг и промо-шиты**: кнопка «вперёд» — content-desc="Forward",
   «Skip» — текст; промо поискового виджета закрывается элементом
   с content-desc="Close". Если онбординг уже пройден — пропускается.
4. **Возврат на главный экран**: приложение при запуске восстанавливает
   последнюю открытую статью (PageActivity поверх MainActivity), поэтому
   HomePage.ensureMainScreen() закрывает поверхностные экраны «Назад»
   (клавиатура → Find-панель → статья) и в крайнем случае перезапускает
   приложение.
5. **Прокрутка** — жест mobile: swipeGesture в NATIVE_APP (работает
   в обоих режимах рендера).
6. В java-client 9.x методы capabilities называются setXxx(...),
   а контекстные методы (context, getContextHandles) объявлены
   в AndroidDriver, не в базовом AppiumDriver.

---

## 10. Проверено на

- Windows 10 Pro 10.0.19044, терминал Git Bash
- JDK Temurin 21.0.9 / Oracle JDK 17.0.12, Maven 3.9.11
- Google Chrome 159.0.8154.113 (драйвер через WebDriverManager)
- Node.js 22.24.0 (портативный), Appium Server 4.1.0, uiautomator2 10.11.0
- Android Emulator: AVD wiki_test (Pixel 5), API 34 (Android 14), x86_64, google_apis
- Приложение Wikipedia 50625 (F-Droid), WebView 113.0.5672.136, chromedriver 113.0.5672.63
