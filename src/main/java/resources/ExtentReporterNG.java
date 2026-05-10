package resources;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Single shared {@link ExtentReports} instance per JVM. Each run writes under {@code reports/runs/<timestamp>/index.html}.
 */
public final class ExtentReporterNG {

    private static volatile ExtentReports instance;
    private static final Object LOCK = new Object();

    private ExtentReporterNG() {
    }

    public static ExtentReports getInstance() {
        if (instance == null) {
            synchronized (LOCK) {
                if (instance == null) {
                    instance = createExtentReports();
                }
            }
        }
        return instance;
    }

    /**
     * @deprecated Prefer {@link #getInstance()}.
     */
    @Deprecated
    public static ExtentReports getReportObject() {
        return getInstance();
    }

    private static ExtentReports createExtentReports() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"));
        String userDir = System.getProperty("user.dir");
        Path runDir = Path.of(userDir, "reports", "runs", timestamp);
        try {
            Files.createDirectories(runDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create Extent report directory: " + runDir, e);
        }

        String indexPath = runDir.resolve("index.html").toString();
        ExtentSparkReporter reporter = new ExtentSparkReporter(indexPath);
        reporter.config().setReportName("Asset Management");
        reporter.config().setDocumentTitle("Test Results");

        ExtentReports extent = new ExtentReports();
        extent.attachReporter(reporter);
        extent.setSystemInfo("Tester", "Abhinav Anand");

        try {
            Path marker = Path.of(userDir, "reports", "ExtentLatestRun.txt");
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, indexPath);
        } catch (IOException ignored) {
        }

        return extent;
    }
}
