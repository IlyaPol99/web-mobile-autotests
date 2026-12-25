package tests.web;

import org.testng.annotations.Test;
import pages.web.HomePage;

import static org.testng.Assert.assertTrue;

/**
 * Сценарии отображения элементов главной страницы.
 *
 * Сценарий = один самостоятельный автотест по принципу Given–When–Then
 */
public class HomePageTests extends BaseWebTest {

    /**
     * Сценарий 1. Отображение ключевых элементов главной страницы.
     * Given открыта главная страница ru.wikipedia.org
     * When страница полностью загрузилась
     * Then отображаются логотип, поле поиска и кнопка главного меню
     */
    @Test(description = "Главная страница: логотип, поле поиска и меню отображаются")
    public void mainPageElementsAreDisplayed() {
        HomePage home = new HomePage(driver, wait);
        home.open();

        assertTrue(home.isLogoDisplayed(), "Логотип сайта не отображается");
        assertTrue(home.isSearchInputDisplayed(), "Поле поиска не отображается");
        assertTrue(home.isMainMenuButtonDisplayed(), "Кнопка главного меню не отображается");
    }
}
