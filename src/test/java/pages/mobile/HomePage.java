package pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Page Object главного экрана приложения Wikipedia.
 *
 * Особенности приложения (build 50625):
 *  - при первом запуске показывается онбординг (кнопки content-desc="Forward"
 *    и текстовая "Skip");
 *  - при первом открытии вкладки поиска — промо-шит про виджет (кнопка
 *    content-desc="Close");
 *  - поиск открывается вкладкой нижней навигации (текст "Search").
 *
 * Все ожидания здесь — явные (WebDriverWait): после нажатий ждём исчезновения
 * элемента или появления нижней навигации, фиксированных пауз нет.
 */
public class HomePage {

    /** Вкладка «Search» в нижней навигации. */
    public static final By SEARCH_TAB =
            By.xpath("//android.widget.TextView[@text='Search']");
    /** Кнопка «вперёд» на экранах онбординга. */
    public static final By ONBOARDING_FORWARD =
            By.xpath("//*[@content-desc='Forward']");
    /** Кнопка «Skip» на экранах онбординга. */
    public static final By ONBOARDING_SKIP = By.xpath("//*[@text='Skip']");
    /** Кнопка закрытия промо-шита про поисковый виджет. */
    public static final By PROMO_CLOSE = By.xpath("//*[@content-desc='Close']");

    /** Пакет приложения (нужен для перезапуска). */
    private static final String APP_PACKAGE = "org.wikipedia";

    private final AndroidDriver driver;
    private final WebDriverWait wait;

    public HomePage(AndroidDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /**
     * Гарантированно оказаться на главном экране.
     *
     * Особенность приложения: оно восстанавливает последнюю открытую статью
     * (PageActivity поверх MainActivity), а перед тестом могут оставаться
     * открытыми клавиатура и панель «Find in article». Поэтому «Назад»
     * нажимается несколько раз; если приложение закрылось — перезапускается.
     * После каждого действия ждём появления нижней навигации.
     */
    public void ensureMainScreen() {
        // Уже на главном экране (видна нижняя навигация) — действий не нужно
        if (isMainScreen()) {
            return;
        }
        for (int round = 0; round < 4; round++) {
            // До трёх «Назад» подряд: клавиатура → панель поиска в статье →
            // сама статья → главный экран; после каждого ждём навигацию
            for (int i = 0; i < 3 && !isMainScreen(); i++) {
                driver.navigate().back();
                waitForMainScreen(Duration.ofSeconds(3));
            }
            if (isMainScreen()) {
                return;
            }
            // Приложение могло закрыться «Назад» с корневого экрана —
            // запускаем снова (оно может восстановить статью, поэтому
            // цикл повторяется)
            driver.activateApp(APP_PACKAGE);
            waitForMainScreen(Duration.ofSeconds(10));
        }
        // IllegalStateException: это проблема окружения/состояния приложения,
        // а не провал проверки теста
        throw new IllegalStateException(
                "Не удалось вернуться на главный экран приложения");
    }

    /** Видна ли нижняя навигация главного экрана. */
    private boolean isMainScreen() {
        return !driver.findElements(SEARCH_TAB).isEmpty();
    }

    /**
     * Ждать появления нижней навигации в пределах timeout.
     * Ожидание «best effort»: если экран не сменился за отведённое время,
     * исключение не выбрасывается — вызывающий цикл сам решит, что делать
     * (нажать «Назад» ещё раз или перезапустить приложение).
     */
    private void waitForMainScreen(Duration timeout) {
        try {
            new WebDriverWait(driver, timeout).until(d -> isMainScreen());
        } catch (org.openqa.selenium.TimeoutException e) {
            // экран ещё переключается — продолжаем цикл
        }
    }

    /** Пропустить онбординг первого запуска, если он показан. */
    public void dismissOnboardingIfShown() {
        for (int i = 0; i < 12; i++) {
            WebElement forward = firstDisplayed(ONBOARDING_FORWARD);
            WebElement skip = firstDisplayed(ONBOARDING_SKIP);
            if (forward == null && skip == null) {
                return; // онбординга нет или он пройден
            }
            By clickedLocator = forward != null ? ONBOARDING_FORWARD : ONBOARDING_SKIP;
            (forward != null ? forward : skip).click();
            // ждём, пока нажатая кнопка исчезнет вместе с текущим экраном
            waitForDisappear(clickedLocator, Duration.ofSeconds(5));
        }
    }

    /** Закрыть промо-шит про поисковый виджет, если он показан. */
    public void dismissPromoIfShown() {
        WebElement close = firstDisplayed(PROMO_CLOSE);
        if (close == null) {
            return;
        }
        close.click();
        waitForDisappear(PROMO_CLOSE, Duration.ofSeconds(4));
    }

    /** Открыть вкладку поиска. */
    public void tapSearch() {
        wait.until(d -> {
            WebElement tab = firstDisplayed(SEARCH_TAB);
            return tab == null ? null : tab;
        }).click();
    }

    // ===== Вспомогательное =====

    /** Первый отображаемый элемент по локатору или null. */
    private WebElement firstDisplayed(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return elements.stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElse(null);
    }

    /**
     * Ждать исчезновения элемента (с экрана или из DOM).
     */
    private void waitForDisappear(By locator, Duration timeout) {
        try {
            new WebDriverWait(driver, timeout)
                    .until(ExpectedConditions.invisibilityOfElementLocated(locator));
        } catch (org.openqa.selenium.TimeoutException e) {
            // экран ещё не сменился — цикл вызывающего метода перепроверит
        }
    }
}
