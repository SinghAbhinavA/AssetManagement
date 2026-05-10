package abstractcomponent;

import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public abstract class AbstractComponent {

    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractComponent.class);

    protected WebDriver driver;
    protected WebDriverWait wait;
    protected Actions actions;

    /**
     * Number of <em>retries after the first attempt</em> for flaky interactions (stale element, timeout, etc.).
     * With value {@code 1}, each operation is attempted at most twice in total before failing.
     */
    protected static final int MAX_RETRIES = 1;
    protected static final Duration POLLING_INTERVAL = Duration.ofMillis(500);

    /** Try in order; combined scan uses last matching visible toast with text (Bootstrap, Toastify, role=alert). */
    private static final List<By> TOAST_LOCATORS = List.of(
            By.xpath("//div[contains(@class,'toast')]"),
            By.xpath("//*[@role='alert' and contains(@class,'toast')]"),
            By.xpath("//div[contains(@class,'Toastify')]//*[@role='alert']"),
            By.xpath("//*[@role='alert' and contains(@class,'Toastify')]")
    );

    protected static final String DB_URL = FrameworkConfig.get("db.url", "jdbc:mysql://192.168.1.128:3306");
    protected static final String DB_USER = FrameworkConfig.get("db.user", "varma");
    protected static final String DB_PASS = FrameworkConfig.get("db.pass", "varma321");

    public AbstractComponent(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        this.actions = new Actions(driver);
        PageFactory.initElements(driver, this);
    }

    protected <T> T retryOperation(Supplier<T> operation, String errorMessage) {
        int attempts = 0;
        Throwable lastException = null;

        while (attempts < MAX_RETRIES) {
            try {
                return operation.get();
            } catch (StaleElementReferenceException | NoSuchElementException | TimeoutException
                     | ElementClickInterceptedException e) {
                lastException = e;
                attempts++;
                logInfo("Attempt " + attempts + " failed due to " + e.getClass().getSimpleName() + ". Retrying...");
                PageFactory.initElements(driver, this);
            }
        }
        throw new RuntimeException(errorMessage, lastException);
    }

    protected void logInfo(String message) {
        LOGGER.info(message);
    }

    protected WebElement waitForElementToBeClickable(WebElement element, String elementName) {
        return retryOperation(() -> {
            logInfo("Waiting for " + elementName + " to become clickable...");
            return wait.until(ExpectedConditions.elementToBeClickable(element));
        }, "Timed out waiting for " + elementName + " to be clickable.");
    }

    protected WebElement waitForElementToBeVisible(WebElement element, String elementName) {
        return retryOperation(() -> {
            logInfo("Waiting for visibility of: " + elementName);
            return wait.until(ExpectedConditions.visibilityOf(element));
        }, "Timed out waiting for visibility of: " + elementName);
    }

    protected WebElement waitForElementToBeVisible(By locator, String elementName) {
        return retryOperation(() -> {
            logInfo("Waiting for visibility of locator: " + elementName);
            return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        }, "Timed out waiting for locator visibility: " + elementName);
    }

    protected void logError(String message, Throwable t) {
        LOGGER.error(message, t);
    }

    protected String safeGetText(WebElement element, String elementName) {
        return retryOperation(() -> {
            WebElement el = wait.until(ExpectedConditions.visibilityOf(element));
            String text = el.getText().trim();
            logInfo("Retrieved text from " + elementName + ": " + text);
            return text;
        }, "Failed to get text from element: " + elementName);
    }

    protected void safeClick(WebElement element, String elementName) {
        retryOperation(() -> {
            wait.until(ExpectedConditions.elementToBeClickable(element)).click();
            logInfo("Successfully clicked on: " + elementName);
            return null;
        }, "Failed to click element: " + elementName);
    }

    protected void safeSendKeys(WebElement element, String text, String elementName) {
        retryOperation(() -> {
            WebElement el = wait.until(ExpectedConditions.visibilityOf(element));
            el.clear();
            el.sendKeys(text);
            el.sendKeys(Keys.TAB);
            logInfo("Entered text [" + text + "] into field: " + elementName);
            return null;
        }, "Failed to send keys to: " + elementName);
    }

    protected void selectFromAutocomplete(WebElement input, String value) {
        retryOperation(() -> {
            WebElement el = wait.until(ExpectedConditions.elementToBeClickable(input));
            el.click();
            el.clear();
            el.sendKeys(value);
            waitFor(Duration.ofMillis(800));

            String optionXpath = String.format("//*[contains(@role, 'option') or contains(@class, 'dropdown')]//*[normalize-space(text())='%s']", value);

            try {
                WebElement option = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(optionXpath)));
                option.click();
                logInfo("Selected '" + value + "' from autocomplete dropdown.");
            } catch (TimeoutException e) {
                try {
                    logInfo("Attempting direct text match for: " + value);
                    driver.findElement(By.xpath("//*[normalize-space(text())='" + value + "']")).click();
                } catch (Exception e2) {
                    try {
                        logInfo("Attempting contains text match for: " + value);
                        String containsXpath = String.format("//*[contains(@role,'option') or contains(@class,'option') or contains(@class,'dropdown')]//*[contains(.,'%s')]", value);
                        WebElement optionByContains = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(containsXpath)));
                        optionByContains.click();
                    } catch (Exception e3) {
                        logInfo("Attempting role=option contains for: " + value);
                        String roleOptionXpath = String.format("//*[@role='option' and contains(.,'%s')]", value);
                        WebElement optionRole = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(roleOptionXpath)));
                        optionRole.click();
                    }
                }
                logInfo("Selected '" + value + "' from autocomplete dropdown.");
            }
            return null;
        }, "Failed to select from autocomplete: " + value);
    }

    protected void selectAndVerifyAutocomplete(WebElement input, String value) {
        retryOperation(() -> {
            selectFromAutocomplete(input, value);
            logInfo("Verifying selection for '" + value + "'...");
            wait.until(d -> {
                String actualValue = input.getAttribute("value");
                return actualValue != null && actualValue.equalsIgnoreCase(value);
            });
            logInfo("Selection confirmed: " + value);
            return null;
        }, "Failed to confirm selection of '" + value + "' in autocomplete field.");
    }

    /**
     * Waits for any visible toast (up to 60s), ensures non-empty text (innerText / nested content),
     * logs expected vs actual (console + Extent), captures a full-page screenshot while the toast is visible, and returns the actual message.
     * Does not assert — callers/tests remain responsible for assertions.
     *
     * @param expectedMessage expected substring for comparison (may be null / blank to skip match logging)
     * @return trimmed actual toast text
     */
    protected String waitForToast(String expectedMessage) {
        return retryOperation(() -> {
            String expectedLabel = (expectedMessage == null || expectedMessage.isBlank()) ? "(none)" : expectedMessage.trim();

            logInfo("Expected Toast: " + expectedLabel);
            ExtentReportBridge.logToExtent("Expected Toast: " + expectedLabel);

            WebDriverWait longWait = new WebDriverWait(driver, Duration.ofSeconds(60));
            longWait.pollingEvery(POLLING_INTERVAL);

            WebElement toastElement = longWait.until(this::findLatestVisibleToastWithNonEmptyText);

            // Read text once while the toast is still present (fast DOM read).
            String actualMessage = readToastText(toastElement);
            if (actualMessage.isBlank()) {
                try {
                    WebElement again = new WebDriverWait(driver, Duration.ofSeconds(2))
                            .pollingEvery(POLLING_INTERVAL)
                            .until(this::findLatestVisibleToastWithNonEmptyText);
                    actualMessage = readToastText(again);
                    toastElement = again;
                } catch (Exception ignored) {
                    // toast may have already dismissed; screenshots below still help
                }
            }

            /*
             * Capture screenshots immediately — before Extent/console logging or other I/O.
             * Toasts often auto-dismiss in 2–5s; logging first was causing viewport shots after the toast vanished.
             */
            String shotName = "ToastPage_" + Thread.currentThread().getId() + "_" + System.currentTimeMillis();
            try {
                String viewportPath = ScreenshotHelper.captureFullPage(driver, shotName + "_viewport");
                logInfo("Viewport screenshot (toast visible): " + viewportPath);
                ExtentReportBridge.attachScreenshot(viewportPath, "Viewport when toast appeared");

                try {
                    if (toastElement.isDisplayed()) {
                        String toastCropPath = ScreenshotHelper.captureElement(toastElement, shotName + "_toast");
                        logInfo("Toast element screenshot: " + toastCropPath);
                        ExtentReportBridge.attachScreenshot(toastCropPath, "Toast notification (cropped)");
                    }
                } catch (WebDriverException e) {
                    logInfo("Toast element screenshot skipped (toast likely dismissed): " + e.getMessage());
                }
            } catch (IOException e) {
                logError("Failed to capture screenshot when toast appeared", e);
                ExtentReportBridge.logToExtent("⚠️ Toast screenshot failed: " + e.getMessage());
            }

            logInfo("Actual Toast: " + actualMessage);
            ExtentReportBridge.logToExtent("Actual Toast: " + actualMessage);

            if (expectedMessage != null && !expectedMessage.isBlank()) {
                if (!actualMessage.contains(expectedMessage.trim())) {
                    String mismatch = "❌ Toast Mismatch! Expected: " + expectedMessage.trim() + " | Actual: " + actualMessage;
                    logInfo(mismatch);
                    ExtentReportBridge.logToExtent(mismatch);
                } else {
                    logInfo("✅ Toast Matched");
                    ExtentReportBridge.logToExtent("✅ Toast Matched");
                }
            } else {
                logInfo("ℹ️ No expected toast text supplied; captured actual toast only.");
                ExtentReportBridge.logToExtent("ℹ️ No expected toast text supplied; captured actual toast only.");
            }

            return actualMessage;
        }, "Timed out (60 sec) waiting for toast with non-empty text.");
    }

    private WebElement findLatestVisibleToastWithNonEmptyText(WebDriver drv) {
        List<WebElement> combined = new ArrayList<>();
        for (By by : TOAST_LOCATORS) {
            try {
                combined.addAll(drv.findElements(by));
            } catch (Exception ignored) {
            }
        }
        for (int i = combined.size() - 1; i >= 0; i--) {
            WebElement el = combined.get(i);
            try {
                if (!el.isDisplayed()) {
                    continue;
                }
                String text = readToastText(el);
                if (!text.isEmpty()) {
                    return el;
                }
            } catch (StaleElementReferenceException e) {
                // continue scanning
            }
        }
        return null;
    }

    private String readToastText(WebElement el) {
        try {
            String inner = el.getAttribute("innerText");
            if (inner != null && !inner.isBlank()) {
                return inner.trim();
            }
            String text = el.getText();
            return text != null ? text.trim() : "";
        } catch (StaleElementReferenceException e) {
            return "";
        }
    }

    protected String getToastMessage(String partialMessage) {
        return retryOperation(() -> {
            By toastLocator = By.xpath("//*[contains(text(),'" + partialMessage + "')]");
            WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(toastLocator));
            String fullText = toast.getText().trim();
            logInfo("Captured Toast Text: " + fullText);
            return fullText;
        }, "Failed to capture text from toast: " + partialMessage);
    }

    protected void setJSDate(WebElement element, String date) {
        wait.until(ExpectedConditions.visibilityOf(element));
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript(
                "const input = arguments[0];" +
                        "const value = arguments[1];" +
                        "const nativeSetter = Object.getOwnPropertyDescriptor(" +
                        "window.HTMLInputElement.prototype, 'value').set;" +
                        "nativeSetter.call(input, value);" +
                        "input.dispatchEvent(new Event('input', { bubbles: true }));" +
                        "input.dispatchEvent(new Event('change', { bubbles: true }));",
                element, date
        );
    }

    public void refreshPage() {
        retryOperation(() -> {
            logInfo("Refreshing the page to clear state...");
            driver.navigate().refresh();
            wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
            return null;
        }, "Failed to refresh the page.");
    }

    protected void makeElementVisible(WebElement element, String elementName) {
        retryOperation(() -> {
            logInfo("Making element visible via JS: " + elementName);
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].style.display = 'block';" +
                            "arguments[0].style.visibility = 'visible';" +
                            "arguments[0].style.opacity = '1';",
                    element
            );
            return null;
        }, "Failed to make element visible: " + elementName);
    }

    protected void waitFor(Duration duration) {
        try {
            logInfo("Pausing execution for " + duration.toMillis() + "ms to allow UI sync.");
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            logError("Wait interrupted", e);
            Thread.currentThread().interrupt();
        }
    }

    protected void waitForElementToPopulate(WebElement element, String elementName) {
        retryOperation(() -> {
            logInfo("Waiting for " + elementName + " to be auto-populated...");
            return wait.until(d -> {
                String val = element.getAttribute("value");
                return val != null && !val.trim().isEmpty();
            });
        }, "Timed out waiting for " + elementName + " to auto-populate.");
    }

    protected void safeClearAndSendKeys(WebElement element, String text, String elementName) {
        retryOperation(() -> {
            WebElement el = waitForElementToBeVisible(element, elementName);
            el.clear();
            el.sendKeys(text);
            el.sendKeys(Keys.TAB);
            return null;
        }, "Failed to clear and send keys to element: " + elementName);
    }

    protected void selectFromAutocompleteOptions(WebElement input, String value) {
        retryOperation(() -> {
            WebElement el = wait.until(ExpectedConditions.elementToBeClickable(input));
            el.clear();
            el.sendKeys(value);

            String xpath = String.format("//div[contains(@class,'dropdown')]//*[normalize-space(text())='%s' or contains(text(),'%s')]", value, value);

            List<WebElement> options = wait.until(
                    ExpectedConditions.visibilityOfAllElementsLocatedBy(By.xpath(xpath))
            );

            for (WebElement opt : options) {
                if (opt.getText().trim().equalsIgnoreCase(value)) {
                    opt.click();
                    return null;
                }
            }

            throw new NoSuchElementException("Option not found in autocomplete: " + value);
        }, "Failed to select from autocomplete: " + value);
    }

    protected double parseGrossBlockFromUI(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new IllegalArgumentException("Gross Block text cannot be null or empty");
        }
        String normalized = rawText.trim().replaceAll(",", "").replaceAll("[^\\d.]", "");
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("No numeric value in Gross Block text: " + rawText);
        }
        return Double.parseDouble(normalized);
    }

    protected void assertFieldValue(WebElement element, String expectedValue, String fieldName) {
        String actualValue = element.getAttribute("value");
        Assert.assertTrue(actualValue != null && actualValue.contains(expectedValue),
                fieldName + " should contain: " + expectedValue);
        Assert.assertFalse(actualValue == null || actualValue.isEmpty(), fieldName + " should not be empty");
    }

    public static class AssetDBData {
        public final double grossBlock;
        public final double depreciation;

        public AssetDBData(double grossBlock, double depreciation) {
            this.grossBlock = grossBlock;
            this.depreciation = depreciation;
        }
    }

    public static class ApprovalResult {
        public final String assetCode;
        public final double uiGrossBlock;

        public ApprovalResult(String assetCode, double uiGrossBlock) {
            this.assetCode = assetCode;
            this.uiGrossBlock = uiGrossBlock;
        }
    }
}
