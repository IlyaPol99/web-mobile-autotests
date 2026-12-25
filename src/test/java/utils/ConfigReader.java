package utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Единая точка чтения конфигурации проекта.
 * Файл src/test/resources/config.properties загружается один раз.
 *
 * Любой параметр можно переопределить system property с тем же именем:
 * mvn test -Dweb.headless=true
 */
public final class ConfigReader {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = ConfigReader.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (in == null) {
                throw new IllegalStateException(
                        "config.properties не найден в classpath (src/test/resources)");
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать config.properties", e);
        }
    }

    private ConfigReader() {
        // утилитный класс — создание запрещено
    }

    public static String get(String key) {
        // system property имеет приоритет над файлом (переопределение для CI)
        String systemValue = System.getProperty(key);
        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue.trim();
        }
        String value = PROPS.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("В config.properties нет ключа: " + key);
        }
        return value.trim();
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }
}
