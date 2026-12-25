package pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.nio.charset.StandardCharsets;
import java.net.URLDecoder;
import java.util.List;

/**
 * Page Object страницы статьи Википедии (вьюпорт Vector 2022):
 * заголовок H1, содержание (TOC), внутренние ссылки, выбор языка.
 *
 * Все локаторы собраны в одном месте: статические — константами,
 * параметризованные (зависящие от названия статьи/якоря) — builder-методами
 * в конце класса.
 */
public class ArticlePage {

    /** Заголовок статьи. */
    public static final By HEADING = By.id("firstHeading");
    /** Основной текст статьи. */
    public static final By CONTENT = By.id("mw-content-text");
    /** Список содержания (TOC) в левой панели. */
    public static final By TOC_LIST = By.id("mw-panel-toc-list");
    /** Ссылки разделов в содержании. */
    public static final By TOC_SECTION_LINKS =
            By.cssSelector("#mw-panel-toc-list li.vector-toc-list-item a.vector-toc-link");
    /** Кнопка выбора языка статьи: скрытый input с opacity:0 поверх видимой
     *  подписи; Selenium считает его невидимым, кликаем по присутствию. */
    public static final By LANGUAGE_BUTTON = By.id("p-lang-btn-checkbox");
    /** Ссылка на английскую версию статьи. */
    public static final By ENGLISH_LANGUAGE_LINK =
            By.cssSelector("li.interlanguage-link.interwiki-en a");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public ArticlePage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /** Открыть статью по её названию (/wiki/<название>). */
    public void open(String articleTitle) {
        driver.get(HomePage.baseUrl() + "/wiki/" + articleTitle);
    }

    public String headingText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(HEADING))
                .getText().trim();
    }

    public boolean isContentLoaded() {
        WebElement content = wait.until(ExpectedConditions.visibilityOfElementLocated(CONTENT));
        return content.isDisplayed();
    }

    /**
     * Кликнуть по первому видимому разделу в содержании (TOC).
     * Wikipedia прокручивает страницу к разделу и меняет якорь в URL.
     *
     * @return якорь раздела, к которому перешли
     */
    public String openFirstTocSection() {
        // Дожидаемся самого списка, затем берём только видимые ссылки:
        // вложенные пункты подкатегорий остаются свёрнутыми и невидимыми
        wait.until(ExpectedConditions.visibilityOfElementLocated(TOC_LIST));
        WebElement firstSection = wait.until(ExpectedConditions
                .presenceOfAllElementsLocatedBy(TOC_SECTION_LINKS)).stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "В содержании статьи нет видимых разделов"));
        String href = firstSection.getAttribute("href");
        String anchor = URLDecoder.decode(
                href.substring(href.indexOf('#') + 1), StandardCharsets.UTF_8);
        firstSection.click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                sectionHeadingByAnchor(anchor)));
        return anchor;
    }

    /** Кликнуть внутреннюю ссылку статьи по атрибуту title. */
    public void clickInternalLinkByTitle(String linkTitle) {
        wait.until(ExpectedConditions.elementToBeClickable(
                internalLinkByTitle(linkTitle))).click();
    }

    /** Открыть список языков и перейти к английской версии статьи. */
    public void switchToEnglish() {
        // Скрытый input-переключатель: ждём присутствия, а не видимости
        WebElement langToggle = wait.until(ExpectedConditions
                .presenceOfElementLocated(LANGUAGE_BUTTON));
        langToggle.click();
        // В DOM несколько копий ссылки — выбираем ту, что реально отображается
        WebElement english = wait.until(driver1 -> enLinks(driver1).stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElse(null));
        english.click();
        // Переход на en.wikipedia.org происходит с полной загрузкой страницы
        wait.until(ExpectedConditions.urlContains("en.wikipedia.org"));
    }

    // ===== Параметризованные локаторы =====

    /** Заголовок раздела статьи (h2/h3 с id, равным якорю из содержания). */
    private static By sectionHeadingByAnchor(String anchor) {
        return By.xpath("//*[@id='" + anchor + "']");
    }

    /** Внутренняя ссылка в теле статьи по атрибуту title. */
    private static By internalLinkByTitle(String linkTitle) {
        return By.cssSelector("#mw-content-text a[title='" + linkTitle + "']");
    }

    // ===== Вспомогательное =====

    private static List<WebElement> enLinks(WebDriver d) {
        return d.findElements(ENGLISH_LANGUAGE_LINK);
    }
}
