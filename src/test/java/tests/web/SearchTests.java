package tests.web;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.web.ArticlePage;
import pages.web.HomePage;
import pages.web.SearchResultsPage;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Сценарии поиска на сайте. Тематика запросов — языки программирования
 * и DevOps-технологии (Git, Kubernetes, Docker, CI/CD).
 */
public class SearchTests extends BaseWebTest {

    /**
     * Наборы данных для полнотекстового поиска:
     * запрос без точного совпадения с названием статьи
     * и фрагмент, который обязан встретиться в первых результатах.
     */
    @DataProvider(name = "searchQueries")
    public Object[][] searchQueries() {
        return new Object[][]{
                {"система контроля версий git история разработки", "git"},
                {"непрерывная интеграция сборка тестирование", "непрерывн"},
                {"kubernetes архитектура компоненты кластера", "kubernetes"}
        };
    }

    /**
     * Сценарий 2. Полнотекстовый поиск возвращает релевантные результаты.
     * Given открыта главная страница
     * When в поле поиска введена фраза о DevOps-технологии без точного
     *      совпадения по названию
     * Then открывается страница результатов, они не пусты
     *      и среди первых результатов есть релевантный запросу
     */
    @Test(dataProvider = "searchQueries",
            description = "Поиск по фразе о DevOps/языках: результаты не пусты и релевантны")
    public void fullTextSearchReturnsRelevantResults(String query, String expectedFragment) {
        HomePage home = new HomePage(driver, wait);
        home.open();
        home.search(query);

        SearchResultsPage results = new SearchResultsPage(driver, wait);
        // страница результатов может загрузиться не мгновенно — ждём URL
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions
                .urlContains("search="));
        assertTrue(driver.getCurrentUrl().contains("search="),
                "Должна открыться страница результатов поиска, URL: " + driver.getCurrentUrl());
        assertTrue(!results.waitForResults().isEmpty(),
                "Список результатов поиска пуст");

        List<String> titles = results.resultTitles().stream()
                .map(e -> e.getText().toLowerCase())
                .toList();
        assertTrue(titles.size() >= 3, "Ожидалось не менее трёх результатов");
        boolean relevant = titles.stream()
                .limit(5)
                .anyMatch(t -> t.contains(expectedFragment));
        assertTrue(relevant,
                "Среди первых результатов нет содержащих фрагмент «" + expectedFragment + "»: " + titles);
    }

    /**
     * Сценарий 3. Подсказки поиска появляются при вводе.
     * Given открыта главная страница
     * When в поле поиска начинает вводиться название DevOps-технологии
     * Then появляется панель подсказок, и в ней есть варианты с этим словом
     */
    @Test(description = "Подсказки поиска при вводе запроса «Kubernetes»")
    public void searchSuggestionsAppearWhileTyping() {
        HomePage home = new HomePage(driver, wait);
        home.open();
        home.typeQuery("Kubernetes");

        String firstSuggestion = home.firstSearchSuggestionText().toLowerCase();
        // Подсказка обязана быть связана с запросом; проверяем по фрагменту
        assertTrue(home.searchSuggestionTextsContain("kubernetes"),
                "В подсказках нет вариантов с «kubernetes», первая: " + firstSuggestion);
    }

    /**
     * Сценарий 4. Поиск с точным названием открывает статью,
     * и заголовок статьи совпадает с запросом.
     * Given открыта главная страница
     * When в поле поиска введено точное название статьи о DevOps-инструменте
     * Then открывается эта статья, URL и заголовок соответствуют запросу
     */
    @Test(description = "Поиск «Docker» открывает статью с совпадающим заголовком")
    public void exactSearchOpensArticleWithMatchingTitle() {
        HomePage home = new HomePage(driver, wait);
        home.open();
        home.search("Docker");

        ArticlePage article = new ArticlePage(driver, wait);
        assertTrue(currentUrlDecoded().contains("/wiki/"),
                "Должна открыться статья, URL: " + driver.getCurrentUrl());
        assertEquals(article.headingText(), "Docker",
                "Заголовок открытой статьи не совпадает с запросом");
        assertTrue(article.isContentLoaded(), "Основной текст статьи не отображается");
    }
}
