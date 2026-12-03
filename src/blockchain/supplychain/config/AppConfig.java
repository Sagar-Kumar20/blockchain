package blockchain.supplychain.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class AppConfig {

    private static final String DEFAULT_DB_URL =
            "jdbc:mysql://localhost:3306/supply_chain_db?useSSL=true&requireSSL=false&allowPublicKeyRetrieval=true";

    private static final Properties FILE_PROPS = loadProperties();

    private AppConfig() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }

        String externalPath = firstNonBlank(
                System.getenv("CHAINTRACK_CONFIG_FILE"),
                System.getProperty("chaintrack.config"),
                "config/db.properties"
        );
        Path p = Paths.get(externalPath);
        if (Files.isRegularFile(p)) {
            try (InputStream in = Files.newInputStream(p)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        return props;
    }

    public static String getDbUrl() {
        return resolve("CHAINTRACK_DB_URL", "db.url", DEFAULT_DB_URL);
    }

    public static String getDbUser() {
        return resolve("CHAINTRACK_DB_USER", "db.user", null);
    }

    public static String getDbPassword() {
        return resolve("CHAINTRACK_DB_PASSWORD", "db.password", null);
    }

    public static String getKeyEncryptionSecret() {
        return resolve("CHAINTRACK_KEY_SECRET", "chaintrack.key.secret", null);
    }

    public static String getEnvironment() {
        return resolve("CHAINTRACK_ENV", "chaintrack.env", "production").toLowerCase();
    }

    public static boolean isProduction() {
        return !"development".equals(getEnvironment()) && !"dev".equals(getEnvironment());
    }

    public static boolean isTamperSimulatorEnabled() {
        if (isProduction()) {
            return false;
        }
        String flag = resolve("CHAINTRACK_ENABLE_TAMPER_SIMULATOR", "chaintrack.enableTamperSimulator", "false");
        return Boolean.parseBoolean(flag);
    }

    public static String getLogLevel() {
        return resolve("CHAINTRACK_LOG_LEVEL", "chaintrack.log.level", "INFO");
    }

    private static String resolve(String envKey, String propKey, String defaultValue) {
        String env = System.getenv(envKey);
        if (isNotBlank(env)) return env.trim();
        String sys = System.getProperty(propKey);
        if (isNotBlank(sys)) return sys.trim();
        String fileVal = FILE_PROPS.getProperty(propKey);
        if (isNotBlank(fileVal)) return fileVal.trim();
        return defaultValue;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (isNotBlank(v)) return v.trim();
        }
        return "";
    }

    private static boolean isNotBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
