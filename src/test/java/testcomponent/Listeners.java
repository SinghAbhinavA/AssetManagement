package testcomponent;

import java.util.Arrays;

import abstractcomponent.ExtentReportBridge;
import abstractcomponent.ScreenshotHelper;
import org.openqa.selenium.WebDriver;
import org.testng.IClassListener;
import org.testng.ITestClass;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;

import resources.ExtentReporterNG;

public class Listeners implements ITestListener, IClassListener {

    private static final ThreadLocal<ExtentTest> extentTest = new ThreadLocal<>();
    private final ExtentReports extent = ExtentReporterNG.getInstance();

    private void registerExtentBridge(ExtentTest test) {
        ExtentReportBridge.register(
                test::info,
                (path, title) -> {
                    try {
                        test.addScreenCaptureFromPath(path, title);
                    } catch (Exception e) {
                        test.warning("Screenshot attach failed (" + title + "): " + e.getMessage());
                    }
                });
    }

    @Override
    public void onBeforeClass(ITestClass testClass) {
        String name = "Class setup: " + testClass.getRealClass().getSimpleName();
        ExtentTest test = extent.createTest(name);
        extentTest.set(test);
        registerExtentBridge(test);
    }

    @Override
    public void onAfterClass(ITestClass testClass) {
        ExtentReportBridge.clear();
        extentTest.remove();
    }

    @Override
    public void onTestStart(ITestResult result) {
        String testName = result.getMethod().getMethodName();

        ExtentTest test = extent.createTest(testName);
        extentTest.set(test);
        registerExtentBridge(test);

        System.out.println("Test started: " + testName);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest t = extentTest.get();
        if (t != null) {
            t.log(Status.PASS, "Test Passed");
        }
        ExtentReportBridge.clear();
        extentTest.remove();
        System.out.println("Test passed: " + result.getName());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = extentTest.get();
        if (test != null) {
            test.fail(result.getThrowable());

            if (result.getParameters() != null && result.getParameters().length > 0) {
                test.log(
                        Status.FAIL,
                        "Failed Data Set: " + Arrays.deepToString(result.getParameters())
                );
            }

            try {
                WebDriver failureDriver = (WebDriver) result.getTestClass()
                        .getRealClass()
                        .getField("driver")
                        .get(result.getInstance());

                String screenshotName =
                        result.getMethod().getMethodName()
                                + "_" + System.currentTimeMillis();

                String filePath = ScreenshotHelper.captureFullPage(failureDriver, screenshotName);
                test.addScreenCaptureFromPath(filePath, "Failure Screenshot");
            } catch (Exception e) {
                test.warning("Failed to capture screenshot: " + e.getMessage());
                e.printStackTrace();
            }
        }

        ExtentReportBridge.clear();
        extentTest.remove();
        System.out.println("Test failed: " + result.getName());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        System.out.println("Test skipped: " + result.getName());
        ExtentTest t = extentTest.get();
        if (t != null) {
            t.skip("Test Skipped");
        }
        ExtentReportBridge.clear();
        extentTest.remove();
    }

    @Override
    public void onFinish(ITestContext context) {
        System.out.println("All tests finished.");
        extent.flush();
    }

    /** Logs to the current Extent node (same thread as bridge). */
    public static void logToExtent(String message) {
        ExtentReportBridge.logToExtent(message);
    }
}
