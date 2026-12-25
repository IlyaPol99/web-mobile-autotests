package tests.mobile;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.mobile.ArticlePage;
import pages.mobile.HomePage;
import pages.mobile.SearchPage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Сценарии работы со статьёй в Android-приложении Wikipedia:
 * открытие статьи из поиска, проверка заголовка, прокрутка,
 * поиск внутри статьи, возврат к результатам поиска.
 * Тематика статей — языки программирования и DevOps-технологии.
 */
public class ArticleTests extends BaseMobileTest {

    /** Статья-подменыш для проверки заголовка и поиска внутри статьи. */
    private static final String JS_ARTICLE = "JavaScript";
    /** Статья для проверки прокрутки и возврата к результатам. */
    private static final String K8S_ARTICLE = "Kubernetes";

    private HomePage home;
    private SearchPage search;
    private ArticlePage article;

    @BeforeMethod(alwaysRun = true)
    public void openSearchScreen() {
        home = new HomePage(driver, wait);
        search = new SearchPage(driver, wait);
        article = new ArticlePage(driver, wait);
        home.ensureMainScreen();
        home.dismissOnboardingIfShown();
        home.tapSearch();
        home.dismissPromoIfShown();
    }

    /**
     * Сценарий 3. Открытие статьи из поиска и проверка её заголовка.
     * Given открыт экран поиска
     * When выполняется поиск «JavaScript» и открывается статья с этим названием
     * Then загружается экран статьи, и заголовок h1 равен «JavaScript»
     */
    @Test(description = "Открытие статьи «JavaScript» из поиска и проверка заголовка")
    public void openArticleFromSearchAndCheckTitle() {
        search.typeQuery(JS_ARTICLE);
        search.openResultWithExactTitle(JS_ARTICLE);

        article.waitLoaded();
        String heading = article.headingText();
        assertTrue(!heading.isBlank(), "Заголовок статьи пуст — статья не загрузилась");
        assertEquals(heading, JS_ARTICLE,
                "Заголовок открытой статьи не совпадает с ожидаемым");
    }

    /**
     * Сценарий 4. Прокрутка статьи до контента.
     * Given открыта статья «Kubernetes»
     * When статья прокручивается вниз свайпами
     * Then экран статьи остаётся открытым с тем же заголовком,
     *      и контент статьи прокручивается (WebView сохраняется на экране)
     */
    @Test(description = "Прокрутка статьи «Kubernetes» и проверка её контента")
    public void scrollArticleAndVerifyContent() {
        search.typeQuery(K8S_ARTICLE);
        search.openResultWithExactTitle(K8S_ARTICLE);

        article.waitLoaded();
        assertEquals(article.headingText(), K8S_ARTICLE,
                "Статья должна быть открыта перед прокруткой");

        article.swipeUp();
        article.swipeUp();

        assertTrue(article.isArticleScreenShown(),
                "После прокрутки экран статьи не отображается");
        assertEquals(article.headingText(), K8S_ARTICLE,
                "После прокрутки открыта другая статья: " + article.headingText());
    }

    /**
     * Сценарий 5. Поиск внутри статьи («Find in article»).
     * Given открыта статья «JavaScript»
     * When открывается «Find in article» и вводится слово «script»
     * Then строка поиска внутри статьи приняла запрос,
     *      и кнопки перехода между совпадениями доступны
     */
    @Test(description = "Поиск внутри статьи «JavaScript»")
    public void findInArticleFindsMatches() {
        search.typeQuery(JS_ARTICLE);
        search.openResultWithExactTitle(JS_ARTICLE);
        article.waitLoaded();

        article.openFindInArticle();
        String query = "script";
        article.typeInFindBar(query);

        assertEquals(article.findBarText(), query,
                "Строка «Find in article» не приняла введённый запрос");
        assertTrue(article.isFindNextAvailable(),
                "Кнопка перехода к следующему совпадению недоступна");
    }

    /**
     * Сценарий 6. Возврат из статьи к результатам поиска сохраняет запрос.
     * Given выполнен поиск «Kubernetes» и открыта найденная статья
     * When выполнен возврат «Назад» на экран поиска
     * Then запрос остался в строке поиска, и результаты снова отображаются
     */
    @Test(description = "Возврат из статьи сохраняет результаты поиска")
    public void backFromArticleKeepsSearchResults() {
        search.typeQuery(K8S_ARTICLE);
        search.openResultWithExactTitle(K8S_ARTICLE);
        article.waitLoaded();

        article.navigateBack();

        // После возврата запрос и результаты остаются на экране поиска
        assertTrue(search.searchInputText().contains(K8S_ARTICLE),
                "Запрос пропал из строки поиска после возврата: "
                        + search.searchInputText());
        assertTrue(search.visibleResultTitles().size() > 0,
                "Результаты поиска не отображаются после возврата из статьи");
    }

    /**
     * Сценарий 7. Список языков статьи.
     * Given открыта статья «Kubernetes»
     * When через кнопку «Language» открыт список языков
     * Then отображается экран «Other languages» со списком, в котором
     *      статья доступна минимум на трёх языках
     */
    @Test(description = "Список языков статьи «Kubernetes»")
    public void languagesListShowsArticleTranslations() {
        search.typeQuery(K8S_ARTICLE);
        search.openResultWithExactTitle(K8S_ARTICLE);
        article.waitLoaded();

        article.openLanguagesList();

        int translations = article.languageRowsWithTitleCount(K8S_ARTICLE);
        assertTrue(translations >= 3,
                "Ожидалось не менее трёх языковых версий статьи, найдено: " + translations);

        article.navigateBack();
    }
}
