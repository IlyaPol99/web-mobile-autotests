#!/usr/bin/env bash
# ============================================================
#  Запуск Android-эмулятора wiki_test для мобильных тестов.
#  Пути относительные: скрипт лежит в папке проекта
#  (service-test/web-mobile-autotests), рабочая папка
#  service-test — на уровень выше.
#  Первый запуск занимает 1-3 минуты (ждите загрузки Android).
#  Использование: ./start-emulator.sh
# ============================================================
set -e
SERVICE_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export ANDROID_HOME="$SERVICE_ROOT/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
echo "Starting emulator wiki_test (API 34)..."
"$SERVICE_ROOT/android-sdk/emulator/emulator.exe" -avd wiki_test -no-snapshot-save -no-boot-anim -gpu auto
