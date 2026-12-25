package tests.mobile;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import utils.ConfigReader;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Path;
import java.time.Duration;

/**
 * Базовый класс мобильных тестов: создание и закрытие AndroidDriver.
 *
 * Требуемое окружение (подробно в README.md):
 *  - запущенный Appium Server (start-appium.cmd);
 *  - запущенный Android-эмулятор с установленным приложением Wikipedia
 *    (adb install apps/wikipedia-fdroid-50625.apk).
 */
public abstract class BaseMobileTest {

    protected AndroidDriver driver;
    protected WebDriverWait wait;

    @BeforeClass(alwaysRun = true)
    public void setUpApp() throws MalformedURLException {
        // Относительный путь из config.properties отсчитывается от папки
        // проекта (mvn всегда запускается из неё); Appium требует
        // абсолютный путь — превращаем заранее
        Path chromedriver = Path.of(ConfigReader.get("android.chromedriver.path"));
        String chromedriverPath = chromedriver.isAbsolute()
                ? chromedriver.toString()
                : chromedriver.toAbsolutePath().toString();

        UiAutomator2Options options = new UiAutomator2Options()
                .setDeviceName(ConfigReader.get("android.device.name"))
                .setPlatformVersion(ConfigReader.get("android.platform.version"))
                .setAutomationName("UiAutomator2")
                .setAppPackage(ConfigReader.get("android.app.package"))
                .setAppActivity(ConfigReader.get("android.app.activity"))
                .setNewCommandTimeout(Duration.ofSeconds(
                        ConfigReader.getInt("appium.new.command.timeout")))
                // Не сбрасывать данные приложения: онбординг проходится
                // только при самой первой установке
                .setNoReset(true)
                .setChromedriverExecutable(chromedriverPath)
                .setEnsureWebviewsHavePages(true);

        driver = new AndroidDriver(new URL(ConfigReader.get("appium.server.url")), options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    @AfterClass(alwaysRun = true)
    public void tearDownApp() {
        if (driver != null) {
            driver.quit();
        }
    }
}
