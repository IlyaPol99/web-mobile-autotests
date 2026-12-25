package pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Page Object главной страницы русской Википедии (ru.wikipedia.org).
 * Скин Vector 2022: поле поиска сверху, логотип слева, главное меню
 * за кнопкой-«гамбургером».
 *
 * Особенности реализации сайта, учтённые здесь:
 *  - компонент поиска (Codex typeahead) пересоздаёт input при перерисовке,
 *    поэтому любые действия с ним повторяются при StaleElementReference;
 *  - «гамбургер» главного меню — это скрытый input с opacity:0, лежащий
 *    поверх видимой подписи; Selenium считает его невидимым, но клик
 *    проходит именно по нему.
 */
public class HomePage {

    /** Локаторы главной страницы. */
    public static final By LOGO = By.cssSelector("a.mw-logo");
    /**
     * Поле поиска в шапке сайта. Локатор намеренно по name внутри формы:
     * класс mw-searchInput существует только до инициализации Vue-компонента
     * typeahead, после монтирования он меняется на cdx-text-input__input.
     */
    public static final By SEARCH_INPUT =
            By.cssSelector("#searchform input[name='search']");
    /** Видимая подпись кнопки главного меню («гамбургер»). */
    public static final By MAIN_MENU_LABEL = By.id("vector-main-menu-dropdown-label");
    /** Скрытый input-переключатель главного меню — кликабельная область кнопки. */
    public static final By MAIN_MENU_CHECKBOX = By.id("vector-main-menu-dropdown-checkbox");
    /** Пункт меню «Случайная статья». */
    public static final By RANDOM_ARTICLE_LINK = By.cssSelector("li#n-randompage a");
    /** Панель подсказок поиска (typeahead). */
    public static final By SEARCH_SUGGESTIONS = By.cssSelector("div.cdx-menu");
    /** Элемент подсказки поиска. */
    public static final By SEARCH_SUGGESTION_ITEM =
            By.cssSelector("div.cdx-menu .cdx-menu-item");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public HomePage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public void open() {
        driver.get(baseUrl() + "/wiki/Главная_страница");
    }

    // ===== Поиск =====

    /** Ввести запрос и нажать Enter (перейти к статье или результатам). */
    public void search(String query) {
        typeQuery(query);
        pressEnterInSearch();
    }

    /**
     * Ввести запрос без Enter. Клик по полю не делаем: он открывает
     * панель typeahead, и компонент начинает пересоздавать input,
     * что приводит к постоянной протуханию элемента.
     */
    public void typeQuery(String query) {
        retryOnStale(() -> {
            WebElement input = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(SEARCH_INPUT));
            input.sendKeys(query);
            return null;
        });
    }

    /** Нажать Enter в поле поиска */
    public void pressEnterInSearch() {
        retryOnStale(() -> {
            WebElement input = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(SEARCH_INPUT));
            input.sendKeys(Keys.ENTER);
            return null;
        });
    }

    /** Есть ли среди подсказок поиска вариант, содержащий фрагмент. */
    public boolean searchSuggestionTextsContain(String fragment) {
        return retryOnStale(() -> {
            wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_SUGGESTIONS));
            List<WebElement> items = wait.until(ExpectedConditions
                    .visibilityOfAllElementsLocatedBy(SEARCH_SUGGESTION_ITEM));
            boolean found = items.stream()
                    .map(e -> e.getText().toLowerCase())
                    .anyMatch(t -> t.contains(fragment));
            return found;
        });
    }

    /** Текст первой подсказки (для сообщений об ошибках). */
    public String firstSearchSuggestionText() {
        return retryOnStale(() -> {
            wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_SUGGESTIONS));
            List<WebElement> items = wait.until(ExpectedConditions
                    .visibilityOfAllElementsLocatedBy(SEARCH_SUGGESTION_ITEM));
            return items.isEmpty() ? "" : items.get(0).getText();
        });
    }

    // == Главное меню ==

    /** Открыть главное меню и выбрать пункт «Случайная статья». */
    public void openRandomArticleViaMenu() {
        // Клик по скрытому input: элемент «невидим» для Selenium,
        // поэтому ждём только присутствия в DOM
        WebElement checkbox = wait.until(ExpectedConditions
                .presenceOfElementLocated(MAIN_MENU_CHECKBOX));
        checkbox.click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(RANDOM_ARTICLE_LINK))
                .click();
    }

    // == Проверки отображения ==

    public boolean isLogoDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(LOGO)).isDisplayed();
    }

    public boolean isSearchInputDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_INPUT))
                .isDisplayed();
    }

    public boolean isMainMenuButtonDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(MAIN_MENU_LABEL))
                .isDisplayed();
    }

    // ===== Вспомогательное =====

    /**
     * Повторить действие при StaleElementReferenceException, пока не истечёт
     * общий таймаут ожидания: компоненты сайта пересоздают элементы.
     */
    private <T> T retryOnStale(java.util.function.Supplier<T> action) {
        long deadline = System.currentTimeMillis()
                + utils.ConfigReader.getInt("explicit.wait.seconds") * 1000L;
        StaleElementReferenceException last = null;
        while (System.currentTimeMillis() < deadline) {
            try {
                return action.get();
            } catch (StaleElementReferenceException e) {
                last = e;
            }
        }
        throw last != null ? last
                : new IllegalStateException("Не удалось выполнить действие без StaleElement");
    }

    public static String baseUrl() {
        return utils.ConfigReader.get("web.base.url");
    }

    public static Duration pageLoadTimeout() {
        return Duration.ofSeconds(utils.ConfigReader.getInt("page.load.seconds"));
    }
}
