package tests.web;

import org.testng.annotations.Test;
import pages.web.ArticlePage;
import pages.web.HomePage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Сценарии навигации по сайту: внутренние ссылки, содержание статьи,
 * «Случайная статья», переключение языка.
 * Статьи для сценариев — темы языков программирования и DevOps (Docker, Linux).
 */
public class NavigationTests extends BaseWebTest {

    /**
     * Сценарий 5. Внутренняя ссылка в статье ведёт на целевую статью.
     * Given открыта статья о Docker
     * When выполнен клик по внутренней ссылке «Linux»
     * Then открывается статья «Linux» с совпадающим заголовком
     */
    @Test(description = "Внутренняя ссылка из статьи о Docker ведёт на «Linux»")
    public void internalLinkOpensTargetArticle() {
        ArticlePage article = new ArticlePage(driver, wait);
        article.open("Docker");

        article.clickInternalLinkByTitle("Linux");

        assertTrue(currentUrlDecoded().contains("/wiki/Linux"),
                "URL после перехода по ссылке неверен: " + currentUrlDecoded());
        assertEquals(article.headingText(), "Linux",
                "Заголовок статьи после перехода по внутренней ссылке не совпадает");
    }

    /**
     * Сценарий 6. Переход к разделу статьи через содержание (TOC).
     * Given открыта статья о Docker, у которой есть содержание
     * When выполнен клик по первому разделу в содержании
     * Then в URL появляется якорь раздела, а заголовок раздела отображается
     */
    @Test(description = "Содержание статьи о Docker ведёт к нужному разделу")
    public void tableOfContentsNavigatesToSection() {
        ArticlePage article = new ArticlePage(driver, wait);
        article.open("Docker");

        String anchor = article.openFirstTocSection();

        assertTrue(currentUrlDecoded().contains("#" + anchor),
                "В URL нет якоря раздела #" + anchor + ", URL: " + currentUrlDecoded());
        assertTrue(article.isContentLoaded(),
                "Страница статьи после перехода к разделу не отображается");
    }

    /**
     * Сценарий 7. Пункт меню «Случайная статья» открывает статью.
     * Given открыта главная страница
     * When в главном меню выбран пункт «Случайная статья»
     * Then открывается какая-либо статья с непустым заголовком и текстом
     */
    @Test(description = "«Случайная статья» открывает статью с непустым заголовком")
    public void randomArticleLinkOpensAnArticle() {
        HomePage home = new HomePage(driver, wait);
        home.open();
        home.openRandomArticleViaMenu();

        ArticlePage article = new ArticlePage(driver, wait);
        assertTrue(driver.getCurrentUrl().contains("/wiki/"),
                "После «Случайной статьи» должен открыться URL статьи: "
                        + driver.getCurrentUrl());
        String heading = article.headingText();
        assertFalse(heading.isBlank(), "Заголовок случайной статьи пуст");
        assertTrue(article.isContentLoaded(), "Текст случайной статьи не отображается");
    }

    /**
     * Сценарий 8. Переключение языковой версии статьи.
     * Given открыта статья «Docker»
     * When через список языков выбран английский язык
     * Then открывается англоязычная статья «Docker (software)» на en.wikipedia.org
     */
    @Test(description = "Переключение языка статьи о Docker: ru -> en")
    public void languageSwitchOpensEnglishArticle() {
        ArticlePage article = new ArticlePage(driver, wait);
        article.open("Docker");

        article.switchToEnglish();

        assertTrue(driver.getCurrentUrl().startsWith("https://en.wikipedia.org/"),
                "Должен открыться en.wikipedia.org, URL: " + driver.getCurrentUrl());
        assertEquals(article.headingText(), "Docker (software)",
                "Заголовок английской статьи не совпадает");
    }
}
