package utils;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.openqa.selenium.support.events.WebDriverListener;

/**
 * Слушатель «демо-режима»: замедляет прогон веб-тестов, чтобы можно было
 * наблюдать за действиями в окне браузера.
 *
 * Перед каждым кликом подсвечивает элемент рамкой и делает паузу;
 * после ввода текста, переходов и «Назад» тоже выдерживает паузу.
 * Включается параметром web.step.delay.ms (миллисекунды); 0 — режим выключен
 * (быстрый прогон без задержек).
 *
 * Подключается в BaseWebTest через EventFiringDecorator, поэтому
 * Page Object'ы и тесты остаются без изменений.
 */
public class DemoModeListener implements WebDriverListener {

    /** Пауза после каждого действия (мс). */
    private final long delayMs;

    /** Для подсветки элемента через JavaScript. */
    private final WebDriver driver;

    public DemoModeListener(long delayMs, WebDriver driver) {
        this.delayMs = delayMs;
        this.driver = driver;
    }

    /** Перед кликом: подсветить элемент рамкой и дать паузу. */
    @Override
    public void beforeClick(WebElement element) {
        highlight(element);
        pause();
    }

    /** После ввода текста */
    @Override
    public void afterSendKeys(WebElement element, CharSequence... value) {
        pause();
    }

    /** После открытия новой страницы */
    @Override
    public void afterGet(WebDriver driver, String url) {
        pause();
    }

    /** После возврата назад */
    @Override
    public void afterBack(WebDriver.Navigation navigation) {
        pause();
    }

    /** Пауза (если демо-режим включён). */
    private void pause() {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Подсветка элемента красной рамкой (остаётся — видно, что нажато). */
    private void highlight(WebElement element) {
        try {
            if (driver instanceof JavascriptExecutor js) {
                js.executeScript(
                        "arguments[0].style.outline = '3px solid #e63946';"
                                + "arguments[0].style.outlineOffset = '2px';",
                        element);
            }
        } catch (Exception e) {
            // подсветка не критична для теста — не ломаем прогон
        }
    }

    /** Фабрика декоратора: возвращает драйвер с демо-слушателем. */
    public static WebDriver decorateIfEnabled(WebDriver rawDriver) {
        long delay = ConfigReader.getInt("web.step.delay.ms");
        if (delay > 0) {
            return new EventFiringDecorator<>(
                    new DemoModeListener(delay, rawDriver)).decorate(rawDriver);
        }
        return rawDriver;
    }
}
