package tests.mobile;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.mobile.HomePage;
import pages.mobile.SearchPage;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Сценарии поиска в Android-приложении Wikipedia.
 * Тематика запросов — языки программирования и DevOps-технологии.
 */
public class SearchArticleTests extends BaseMobileTest {

    private HomePage home;
    private SearchPage search;

    @BeforeMethod(alwaysRun = true)
    public void openSearchScreen() {
        home = new HomePage(driver, wait);
        search = new SearchPage(driver, wait);
        home.ensureMainScreen();
        home.dismissOnboardingIfShown();
        home.tapSearch();
        home.dismissPromoIfShown();
    }

    /**
     * Сценарий 1. Поиск статьи по ключевому слову возвращает результаты.
     * Given открыт экран поиска приложения Wikipedia
     * When вводится ключевое слово «Kubernetes»
     * Then список результатов не пуст и содержит статьи с этим словом
     */
    @Test(description = "Поиск статьи по ключевому слову «Kubernetes»")
    public void searchArticleFindsRelevantResults() {
        search.typeQuery("Kubernetes");

        int resultsCount = search.visibleResultTitles().size();
        assertTrue(resultsCount > 0, "Список результатов поиска пуст");
        boolean relevant = search.visibleResultTitles().stream()
                .map(e -> e.getText().toLowerCase())
                .anyMatch(t -> t.contains("kubernetes"));
        assertTrue(relevant, "В результатах нет статей со словом «kubernetes»");
    }

    /**
     * Сценарий 2. Поиск несуществующей темы сообщает об отсутствии результатов.
     * Given открыт экран поиска приложения Wikipedia
     * When вводится бессмысленная строка
     * Then появляется сообщение об отсутствии результатов
     */
    @Test(description = "Поиск без результатов показывает сообщение")
    public void searchWithoutResultsShowsMessage() {
        search.typeQuery("xzqvvaagjjkkwprrtt");

        assertTrue(search.isNoResultsShown(),
                "Сообщение об отсутствии результатов не показано");
        assertFalse(search.visibleResultTitles().stream()
                        .anyMatch(e -> e.getText().toLowerCase().contains("xzqvvaagjjkkwprrtt")),
                "Для бессмысленного запроса не должно быть статей-результатов");
    }
}
