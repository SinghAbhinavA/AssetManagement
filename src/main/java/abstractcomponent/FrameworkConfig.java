package abstractcomponent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads {@code GlobalData.properties} plus optional {@code GlobalData.local.properties} (gitignored overrides).
 * Environment variables override file values: {@code ASSET_FW_<KEY>} where KEY is the property key in uppercase
 * with dots replaced by underscores (e.g. {@code db.pass} → {@code ASSET_FW_DB_PASS}).
 */
public final class FrameworkConfig {

    private static final String ENV_PREFIX = "ASSET_FW_";
    private static final Properties MERGED = new Properties();

    static {
        Path root = Path.of(System.getProperty("user.dir"));
        Path mainProps = root.resolve("src/main/java/resources/GlobalData.properties");
        try (InputStream in = Files.newInputStream(mainProps)) {
            MERGED.load(in);
        } catch (IOException e) {
            // Defaults in getters apply if file missing
        }
        Path local = root.resolve("src/main/java/resources/GlobalData.local.properties");
        if (Files.isRegularFile(local)) {
            try (InputStream in = Files.newInputStream(local)) {
                MERGED.load(in);
            } catch (IOException ignored) {
            }
        }
    }

    private FrameworkConfig() {
    }

    public static String get(String key, String defaultValue) {
        String envName = ENV_PREFIX + key.toUpperCase().replace('.', '_');
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return MERGED.getProperty(key, defaultValue);
    }
}
