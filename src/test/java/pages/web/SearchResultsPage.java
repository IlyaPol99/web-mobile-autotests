package pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

/**
 * Page Object страницы полнотекстового поиска Википедии
 * (/w/index.php?search=...)
 */
public class SearchResultsPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    /** Информация о количестве результатов («Результаты 1—20 из 464»). */
    public static final By RESULTS_INFO = By.cssSelector(".results-info");
    /** Элементы списка результатов полнотекстового поиска. */
    public static final By RESULT_ITEMS = By.cssSelector("li.mw-search-result");
    /** Ссылка (заголовок) отдельного результата. */
    public static final By RESULT_TITLE =
            By.cssSelector("li.mw-search-result .mw-search-result-heading a");

    public SearchResultsPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /** Дождаться, что результаты поиска загружены, и вернуть их список. */
    public List<WebElement> waitForResults() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(RESULTS_INFO));
        return wait.until(ExpectedConditions.numberOfElementsToBeMoreThan(RESULT_ITEMS, 0));
    }

    /** Список заголовков-ссылок результатов. */
    public List<WebElement> resultTitles() {
        return wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(RESULT_TITLE));
    }

    public String firstResultTitleText() {
        return resultTitles().get(0).getText().trim();
    }
}
