package tests.web;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import utils.ConfigReader;

import java.time.Duration;

/**
 * Базовый класс веб-тестов: создание и закрытие WebDriver.
 */
public abstract class BaseWebTest {

    protected WebDriver driver;
    protected WebDriverWait wait;

    @BeforeClass(alwaysRun = true)
    public void setUpBrowser() {
        driver = createDriver();
        driver.manage().timeouts()
                .pageLoadTimeout(Duration.ofSeconds(ConfigReader.getInt("page.load.seconds")));
        wait = new WebDriverWait(driver,
                Duration.ofSeconds(ConfigReader.getInt("explicit.wait.seconds")));
    }

    @AfterClass(alwaysRun = true)
    public void tearDownBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    /**
     * Создание ChromeDriver. WebDriverManager сам скачивает драйвер,
     * подходящий к установленному браузеру.
     * Флаги --no-sandbox и --disable-dev-shm-usage нужны на CI-раннерах
     * (ubuntu-latest): там Chrome работает в контейнере с ограничениями.
     * Если web.step.delay.ms > 0, драйвер оборачивается демо-декоратором:
     * перед кликами подсвечиваются элементы и добавляются паузы.
     */
    private WebDriver createDriver() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1440,900");
        options.addArguments("--lang=ru");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        if (Boolean.parseBoolean(ConfigReader.get("web.headless"))) {
            options.addArguments("--headless=new");
        }
        return utils.DemoModeListener.decorateIfEnabled(new ChromeDriver(options));
    }

    /**
     * Текущий URL с декодированием percent-кодирования
     * (кириллические адреса Википедии кодируются браузером).
     */
    protected String currentUrlDecoded() {
        return java.net.URLDecoder.decode(driver.getCurrentUrl(),
                java.nio.charset.StandardCharsets.UTF_8);
    }
}
