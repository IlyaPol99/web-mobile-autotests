package pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Page Object экрана статьи приложения Wikipedia.
 *
 * Контент статьи отображается в WebView. Приложение использует два варианта
 * рендера (переключается настройками с сервера):
 *  1. WebView с resource-id page_web_view, заголовок — h1 в DOM,
 *     доступен через WEBVIEW-контекст (нужен chromedriver той же версии,
 *     что WebView на устройстве);
 *  2. вложенный WebView без resource-id (контент грузится через
 *     /api/rest_v1/page/mobile-html/...); chromedriver при этом
 *     подключается к пустой странице-обёртке, но заголовок статьи
 *     доступен нативно как текст узла WebView.
 *
 * Чтение заголовка реализовано двухрежимным: сначала WEBVIEW-контекст,
 * затем нативный текст; рабочий вариант запоминается на сессию.
 * Прокрутка выполняется жестом mobile: swipeGesture в NATIVE_APP.
 */
public class ArticlePage {

    /** Любой WebView на экране статьи (устойчиво к обоим вариантам рендера). */
    public static final By ANY_WEBVIEW = By.className("android.webkit.WebView");
    /** Заголовок статьи в DOM (вариант рендера 1). */
    public static final By WEBVIEW_HEADING = By.cssSelector("h1");
    /** Кнопка «Find in article» в нижней панели статьи. */
    public static final By FIND_IN_ARTICLE_BUTTON =
            By.xpath("//*[@text='Find in article']");
    /** Контейнер строки поиска внутри статьи. */
    public static final By FIND_BAR_INPUT =
            By.id("org.wikipedia:id/find_in_page_input");
    /** Поле ввода строки поиска внутри статьи. */
    public static final By FIND_BAR_TEXT = By.xpath(
            "//*[@resource-id='org.wikipedia:id/find_in_page_input']"
                    + "//*[@resource-id='org.wikipedia:id/search_src_text']");
    /** Кнопка перехода к следующему совпадению. */
    public static final By FIND_NEXT =
            By.id("org.wikipedia:id/find_in_page_next");
    /** Кнопка «Language» в нижней панели статьи. */
    public static final By LANGUAGE_BUTTON =
            By.xpath("//*[@text='Language']");
    /** Заголовок экрана списка языков статьи. */
    public static final By LANGUAGES_SCREEN_TITLE =
            By.xpath("//*[@text='Other languages']");
    /** Заголовок секции «All languages» в списке. */
    public static final By ALL_LANGUAGES_SECTION =
            By.xpath("//*[@text='All languages']");
    /** Узел WebView с непустым текстом (заголовок статьи в рендере 2). */
    public static final By NATIVE_WEBVIEW_WITH_TEXT =
            By.xpath("//android.webkit.WebView[string-length(@text) > 0]");

    /** Способ чтения контента, определённый для текущей сессии. */
    private enum ContentMode { UNKNOWN, WEBVIEW, NATIVE }

    private ContentMode contentMode = ContentMode.UNKNOWN;

    private final AndroidDriver driver;
    private final WebDriverWait wait;

    public ArticlePage(AndroidDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /**
     * Дождаться открытия экрана статьи и загрузки контента.
     * Загрузка статьи может занимать много времени при медленной сети,
     * поэтому используется отдельный увеличенный лимит.
     */
    public void waitLoaded() {
        WebDriverWait longWait = new WebDriverWait(driver, Duration.ofSeconds(45));
        longWait.until(d -> !d.findElements(ANY_WEBVIEW).isEmpty());
        longWait.until(d -> readHeadingOnce() != null);
    }

    /** Открыть панель «Find in article». */
    public void openFindInArticle() {
        wait.until(d -> firstDisplayed(FIND_IN_ARTICLE_BUTTON)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(FIND_BAR_INPUT));
    }

    /** Ввести запрос в строку поиска внутри статьи. */
    public void typeInFindBar(String query) {
        WebElement input = wait.until(ExpectedConditions
                .elementToBeClickable(FIND_BAR_TEXT));
        input.click();
        input.clear();
        input.sendKeys(query);
    }

    /** Текст строки поиска внутри статьи. */
    public String findBarText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(FIND_BAR_TEXT))
                .getText();
    }

    /** Доступна ли кнопка перехода к следующему совпадению. */
    public boolean isFindNextAvailable() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(FIND_NEXT))
                .isEnabled();
    }

    /** Экран статьи отображается (WebView присутствует). */
    public boolean isArticleScreenShown() {
        return !driver.findElements(ANY_WEBVIEW).isEmpty();
    }

    /** Закрыть статью системной командой «Назад» (возврат к поиску). */
    public void navigateBack() {
        driver.navigate().back();
    }

    /**
     * Открыть список языков статьи (кнопка «Language» в нижней панели).
     * Текущий язык в списке не показывается — только остальные («Other languages»).
     */
    public void openLanguagesList() {
        wait.until(d -> firstDisplayed(LANGUAGE_BUTTON)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(LANGUAGES_SCREEN_TITLE));
    }

    /**
     * Сколько видимых языковых строк показывают перевод названия статьи.
     * Каждая строка списка содержит перевод заголовка (например, «Kubernetes»).
     */
    public int languageRowsWithTitleCount(String articleTitle) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(ALL_LANGUAGES_SECTION));
        return driver.findElements(translationRowByTitle(articleTitle)).stream()
                .filter(WebElement::isDisplayed)
                .toList()
                .size();
    }

    /**
     * Вернуть текст заголовка статьи.
     * Двухрежимное чтение: WEBVIEW-контекст (рендер 1) или нативный
     * текст узла WebView (рендер 2). Ожидает появления заголовка.
     */
    public String headingText() {
        String heading = wait.until(d -> readHeadingOnce());
        return heading == null ? "" : heading;
    }

    /** Прокрутить статью вниз одним свайпом по центру экрана. */
    public void swipeUp() {
        Dimension size = driver.manage().window().getSize();
        driver.executeScript("mobile: swipeGesture", Map.of(
                "left", size.getWidth() / 10,
                "top", size.getHeight() / 3,
                "width", size.getWidth() * 8 / 10,
                "height", size.getHeight() / 2,
                "direction", "up",
                "percent", 0.65));
    }

    // ===== Вспомогательное =====

    /**
     * Одна попытка чтения заголовка обоими способами.
     * Возвращает текст или null (чтобы WebDriverWait продолжал ждать).
     */
    private String readHeadingOnce() {
        if (contentMode != ContentMode.NATIVE) {
            String heading = headingViaWebviewContext();
            if (heading != null && !heading.isEmpty()) {
                contentMode = ContentMode.WEBVIEW;
                return heading;
            }
        }
        String heading = headingViaNativeText();
        if (heading != null && !heading.isEmpty()) {
            contentMode = ContentMode.NATIVE;
            return heading;
        }
        return null;
    }

    /** Заголовок через WEBVIEW-контекст (рендер 1). */
    private String headingViaWebviewContext() {
        String webviewContext = findWebviewContext();
        if (webviewContext == null) {
            return null;
        }
        try {
            driver.context(webviewContext);
            List<WebElement> headings = driver.findElements(WEBVIEW_HEADING);
            return headings.isEmpty() ? null : headings.get(0).getText().trim();
        } catch (Exception e) {
            // chromedriver мог подключиться к пустой странице (рендер 2)
            return null;
        } finally {
            driver.context("NATIVE_APP");
        }
    }

    /** Заголовок из нативного дерева: текст узла WebView (рендер 2). */
    private String headingViaNativeText() {
        List<WebElement> nodes = driver.findElements(NATIVE_WEBVIEW_WITH_TEXT);
        for (WebElement node : nodes) {
            String text = node.getText();
            if (text != null && !text.isBlank()) {
                return text.trim();
            }
        }
        return null;
    }

    /** Найти контекст WebView текущей сессии. */
    private String findWebviewContext() {
        Set<String> contexts = driver.getContextHandles();
        Optional<String> webview = contexts.stream()
                .filter(c -> c.toUpperCase().contains("WEBVIEW"))
                .findFirst();
        return webview.orElse(null);
    }

    /** Первый отображаемый элемент по локатору или null. */
    private WebElement firstDisplayed(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return elements.stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElse(null);
    }

    // ===== Параметризованные локаторы =====

    /** Строка в списке языков с переводом названия статьи. */
    private static By translationRowByTitle(String articleTitle) {
        return By.xpath("//android.widget.TextView[@text='" + articleTitle + "']");
    }
}
