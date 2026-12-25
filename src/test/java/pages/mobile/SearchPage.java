package pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

/**
 * Page Object экрана поиска приложения Wikipedia.
 *
 * Результаты поиска отрисованы Jetpack Compose: у заголовков нет
 * resource-id, поэтому они находятся по тексту внутри фрагмента
 * fragment_search_results.
 */
public class SearchPage {

    /** Поле ввода запроса в фокусе (классический id приложения). */
    public static final By SEARCH_TEXT_CLASSIC =
            By.id("org.wikipedia:id/search_src_text");
    /** Поле ввода до фокуса (вкладка поиска). */
    public static final By SEARCH_TEXT_TAB =
            By.id("org.wikipedia:id/search_text_view");
    /** Фрагмент с результатами поиска. */
    public static final By RESULTS_FRAGMENT =
            By.id("org.wikipedia:id/fragment_search_results");
    /** Заголовки результатов (Compose отдаёт их как TextView). */
    public static final By RESULT_TITLE = By.xpath(
            "//android.widget.FrameLayout"
                    + "[@resource-id='org.wikipedia:id/fragment_search_results']"
                    + "//android.widget.TextView");
    /** Сообщение об отсутствии результатов. */
    public static final By NO_RESULTS = By.xpath(
            "//*[@text='No results']");

    private final AndroidDriver driver;
    private final WebDriverWait wait;

    public SearchPage(AndroidDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /** Ввести текст запроса (поле получает фокус автоматически). */
    public void typeQuery(String query) {
        WebElement input = wait.until(d -> {
            List<WebElement> els = d.findElements(SEARCH_TEXT_CLASSIC);
            if (!els.isEmpty()) {
                return els.get(0);
            }
            els = d.findElements(SEARCH_TEXT_TAB);
            return els.isEmpty() ? null : els.get(0);
        });
        input.click();
        // после фокуса id поля может смениться — берём актуальный
        WebElement focused = wait.until(d -> {
            List<WebElement> els = d.findElements(SEARCH_TEXT_CLASSIC);
            return els.isEmpty() ? null : els.get(0);
        });
        focused.clear();
        focused.sendKeys(query);
    }

    /** Заголовки видимых результатов поиска (ждут появления результатов). */
    public List<WebElement> visibleResultTitles() {
        wait.until(d -> !d.findElements(RESULTS_FRAGMENT).isEmpty());
        // результаты появляются после ответа поискового API; сразу после
        // загрузки эмулятора сеть может запаздывать — поэтому ждём элементы
        wait.until(d -> !visibleResultTitlesNow().isEmpty());
        return visibleResultTitlesNow();
    }

    /** Текущие видимые заголовки без ожидания. */
    private List<WebElement> visibleResultTitlesNow() {
        return driver.findElements(RESULT_TITLE).stream()
                .filter(WebElement::isDisplayed)
                .filter(e -> !e.getText().isBlank())
                .toList();
    }

    /** Текст текущего запроса в строке поиска. */
    public String searchInputText() {
        WebElement input = wait.until(d -> {
            List<WebElement> els = d.findElements(SEARCH_TEXT_CLASSIC);
            return els.isEmpty() ? null : els.get(0);
        });
        return input.getText() == null ? "" : input.getText();
    }

    /** Открыть первый результат, в заголовке которого есть текст. */
    public void openFirstResultContaining(String text) {
        WebElement match = wait.until(d -> d.findElements(RESULT_TITLE).stream()
                .filter(WebElement::isDisplayed)
                .filter(e -> e.getText().toLowerCase().contains(text.toLowerCase()))
                .findFirst()
                .orElse(null));
        match.click();
    }

    /** Открыть результат с точным заголовком. */
    public void openResultWithExactTitle(String title) {
        WebElement match = wait.until(d -> d.findElements(
                        resultTitleByExactText(title)).stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElse(null));
        match.click();
    }

    /** Показано ли сообщение об отсутствии результатов. */
    public boolean isNoResultsShown() {
        return wait.until(d -> {
            List<WebElement> noResults = d.findElements(NO_RESULTS);
            return noResults.stream().anyMatch(WebElement::isDisplayed);
        });
    }

    // ===== Параметризованные локаторы =====

    /** Заголовок результата с точным текстом (внутри фрагмента результатов). */
    private static By resultTitleByExactText(String title) {
        return By.xpath("//android.widget.FrameLayout"
                + "[@resource-id='org.wikipedia:id/fragment_search_results']"
                + "//android.widget.TextView[@text='" + title + "']");
    }
}
