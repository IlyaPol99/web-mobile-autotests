#!/usr/bin/env bash
# ============================================================
#  Запуск Appium Server для мобильных тестов проекта.
#  Пути относительные: скрипт лежит в папке проекта
#  (service-test/web-mobile-autotests); портативный Node.js 22
#  (требование Appium 4.x: Node >= 22.22) — в service-test/node22,
#  рабочая папка service-test — на уровень выше.
#  Использование: ./start-appium.sh
# ============================================================
SERVICE_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export PATH="$SERVICE_ROOT/node22/runtime:$PATH"
export ANDROID_HOME="$SERVICE_ROOT/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
echo "Starting Appium Server on port 4723 (Node: $(node -v))"
exec appium --address 127.0.0.1 --port 4723 --log-level info
