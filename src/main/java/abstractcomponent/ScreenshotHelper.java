package abstractcomponent;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Shared screenshot persistence under {@code reports/} (viewport capture — see README).
 * Same convention as {@code BaseTest#getScreenShot}.
 */
public final class ScreenshotHelper {

    private ScreenshotHelper() {
    }

    public static String captureFullPage(WebDriver driver, String baseName) throws IOException {
        TakesScreenshot ts = (TakesScreenshot) driver;
        File source = ts.getScreenshotAs(OutputType.FILE);
        return copyToReports(source, baseName);
    }

    /**
     * Captures only the given element (e.g. toast). Prefer calling this immediately after the element
     * is found, before auto-dismissing toasts disappear.
     */
    public static String captureElement(WebElement element, String baseName) throws IOException {
        File source = element.getScreenshotAs(OutputType.FILE);
        return copyToReports(source, baseName);
    }

    private static String copyToReports(File source, String baseName) throws IOException {
        String safe = sanitizeFileName(baseName);
        String dir = System.getProperty("user.dir") + "/reports/";
        Path reportsDir = Path.of(dir);
        Files.createDirectories(reportsDir);
        String destinationFile = dir + safe + ".png";
        Files.copy(source.toPath(), Path.of(destinationFile), StandardCopyOption.REPLACE_EXISTING);
        return destinationFile;
    }

    private static String sanitizeFileName(String name) {
        if (name == null || name.isBlank()) {
            return "screenshot";
        }
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
