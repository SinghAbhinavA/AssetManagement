package abstractcomponent;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Thread-safe bridge so page code (main) can log to the current Extent test without depending on test sources.
 * Registered from {@code Listeners} on class setup and each test method; cleared when the test ends.
 */
public final class ExtentReportBridge {

    private static final ThreadLocal<Consumer<String>> INFO_LOG = new ThreadLocal<>();
    private static final ThreadLocal<BiConsumer<String, String>> SCREENSHOT_ATTACH = new ThreadLocal<>();

    private ExtentReportBridge() {
    }

    public static void register(Consumer<String> infoLogger, BiConsumer<String, String> screenshotAttacher) {
        INFO_LOG.set(infoLogger);
        SCREENSHOT_ATTACH.set(screenshotAttacher);
    }

    public static void clear() {
        INFO_LOG.remove();
        SCREENSHOT_ATTACH.remove();
    }

    public static void logToExtent(String message) {
        Consumer<String> consumer = INFO_LOG.get();
        if (consumer != null) {
            consumer.accept(message);
        }
    }

    public static void attachScreenshot(String absolutePath, String title) {
        BiConsumer<String, String> attacher = SCREENSHOT_ATTACH.get();
        if (attacher != null) {
            attacher.accept(absolutePath, title);
        }
    }
}
