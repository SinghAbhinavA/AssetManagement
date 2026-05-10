package testcomponent;

import abstractcomponent.ScreenshotHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bonigarcia.wdm.WebDriverManager;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import org.apache.commons.io.FileUtils;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.sikuli.script.Screen;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URL;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Properties;

public class BaseTest {
    public WebDriver driver;
    public Screen screen = new Screen();
    protected Properties props;

    public void initializeDriver() throws IOException {
        props = new Properties();
        String propPath = System.getProperty("user.dir") + "/src/main/java/resources/GlobalData.properties";
        FileInputStream fis = new FileInputStream(propPath);
        props.load(fis);
        fis.close();

        String browserName = props.getProperty("browser");
        if (browserName.equalsIgnoreCase("chrome")) {
            configureChromeDriver();

            ChromeOptions options = new ChromeOptions();
            driver = new ChromeDriver(options);
        } else if (browserName.equalsIgnoreCase("firefox")) {
            // Firefox implementation
        } else {
            throw new RuntimeException("Browser not supported: " + browserName);
        }
    }

    /**
     * Resolves chromedriver: explicit path from properties if the file exists, else legacy fallback path,
     * else WebDriverManager (when neither exists).
     */
    private void configureChromeDriver() {
        String chromedriverPath = props.getProperty("chromedriver.path",
                System.getProperty("user.dir") + "/drivers/chromedriver");
        if (!new File(chromedriverPath).exists()) {
            chromedriverPath = props.getProperty("chromedriver.fallback.path",
                    "/home/developer/Documents/chromedriver");
        }
        if (new File(chromedriverPath).exists()) {
            System.setProperty("webdriver.chrome.driver", chromedriverPath);
        } else {
            WebDriverManager.chromedriver().setup();
        }
    }

    public List<HashMap<String, String>> getJsonDataToHashMap(String filePath) throws IOException {
        String jsonContent = FileUtils.readFileToString(new File(filePath), "UTF-8");
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(jsonContent,
                mapper.getTypeFactory().constructCollectionType(List.class, HashMap.class));
    }

    public String getScreenShot(String testCaseName, WebDriver driver) throws IOException {
        return ScreenshotHelper.captureFullPage(driver, testCaseName);
    }

    protected String getJnlpPath() {
        String path = props != null ? props.getProperty("jnlp.path") : null;
        if (path == null || path.isEmpty()) {
            path = System.getProperty("user.home") + "/Downloads/medplusLoginJnlp(1319).jnlp";
        }
        return path;
    }

    protected String getMakerUsername() {
        return props != null
                ? props.getProperty("login.maker.username", "Abhichecker")
                : "Abhichecker";
    }

    protected String getMakerPassword() {
        return props != null
                ? props.getProperty("login.maker.password", "Abhi@123")
                : "Abhi@123";
    }

    protected String getCheckerUsername() {
        return props != null
                ? props.getProperty("login.checker.username", "O27634")
                : "O27634";
    }

    protected String getCheckerPassword() {
        return props != null
                ? props.getProperty("login.checker.password", "Abhi@123")
                : "Abhi@123";
    }

    protected void loginAsMaker(JNLPLauncherPage jnlpLauncherPage, LoginPage loginPage) throws Exception {

        int attempts = 0;
        Exception lastException = null;

        while (attempts < 3) {

            try {
                Listeners.logToExtent("🔄 Maker Login Attempt: " + (attempts + 1));

                String jnlpPath = getJnlpPath();
                jnlpLauncherPage.launchJNLPApp(jnlpPath);

                String url = jnlpLauncherPage.fetchURLFromBrowser();

                if (url == null || !url.startsWith("http")) {
                    throw new AssertionError("Invalid URL from browser: " + url);
                }

                url = normalizeCheckerLoginUrl(url);
                driver.get(url);
                driver.manage().window().maximize();

                WebDriverWait loginWait = new WebDriverWait(driver, Duration.ofSeconds(15));
                loginWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("name")));

                Listeners.logToExtent("Logging in as Maker");
                loginPage.login(getMakerUsername(), getMakerPassword());

                waitForRedirectToStabilize();

                String currentUrl = driver.getCurrentUrl();

                if (isStaticResourceUrl(currentUrl)) {
                    String appBase = getAppBaseFromUrl(currentUrl);
                    if (appBase != null) {
                        driver.get(appBase);

                        WebDriverWait dashboardWait = new WebDriverWait(driver, Duration.ofSeconds(25));
                        dashboardWait.until(ExpectedConditions.visibilityOfElementLocated(DASHBOARD_READY));
                    }
                }

                Listeners.logToExtent("✅ Maker Login Successful");
                return;

            } catch (Exception e) {

                attempts++;
                lastException = e;

                Listeners.logToExtent("❌ Maker Login Failed (Attempt " + attempts + "): " + e.getMessage());

                if (attempts == 3) {
                    throw new RuntimeException("Maker login failed after retries", lastException);
                }

                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private String normalizeCheckerLoginUrl(String url) {
        if (url == null) return url;
        String u = url.trim();
        if (u.contains("static/media") || u.contains(".svg") || u.contains(".png") || u.contains(".jpg") || u.contains(".ico")) {
            try {
                URL parsed = new URL(u);
                String protocol = parsed.getProtocol();
                String host = parsed.getHost();
                int port = parsed.getPort();
                String origin = protocol + "://" + host + (port > 0 ? ":" + port : "");
                String appBase = origin + "/asset-management/#/";
                Listeners.logToExtent("URL was static resource; using app base: " + appBase);
                return appBase;
            } catch (Exception e) {
                Listeners.logToExtent("Could not parse URL for normalization: " + e.getMessage());
            }
        }
        return url;
    }

    private String getAppBaseFromUrl(String url) {
        if (url == null || !url.startsWith("http")) return null;
        try {
            URL parsed = new URL(url.trim());
            String protocol = parsed.getProtocol();
            String host = parsed.getHost();
            int port = parsed.getPort();
            return protocol + "://" + host + (port > 0 ? ":" + port : "") + "/asset-management/#/";
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isStaticResourceUrl(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase();
        return u.contains("/static/media/medpluslogo") || u.contains("/static/media/") || u.contains("medpluslogo")
                || u.endsWith(".svg") || u.contains(".svg") || u.contains(".png") || u.contains(".jpg") || u.contains(".ico");
    }

    private void waitForRedirectToStabilize() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static final By DASHBOARD_READY = By.xpath("//span[contains(@class,'ps-menu-label')]");

    protected void loginAsChecker(JNLPLauncherPage jnlpLauncherPage, LoginPage loginPage) throws Exception {

        int attempts = 0;
        Exception lastException = null;

        while (attempts < 3) {

            try {
                Listeners.logToExtent("🔄 Checker Login Attempt: " + (attempts + 1));

                String jnlpPath = getJnlpPath();
                jnlpLauncherPage.launchJNLPApp(jnlpPath);

                String url = jnlpLauncherPage.fetchURLFromBrowser();

                if (url == null || !url.startsWith("http")) {
                    throw new AssertionError("Invalid URL from browser: " + url);
                }

                url = normalizeCheckerLoginUrl(url);
                driver.get(url);
                driver.manage().window().maximize();

                WebDriverWait loginWait = new WebDriverWait(driver, Duration.ofSeconds(15));
                loginWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("name")));

                Listeners.logToExtent("Logging in as Checker");
                loginPage.submitLoginOnly(getCheckerUsername(), getCheckerPassword());

                waitForRedirectToStabilize();

                String currentUrl = driver.getCurrentUrl();

                if (isStaticResourceUrl(currentUrl)) {
                    String appBase = getAppBaseFromUrl(currentUrl);
                    if (appBase != null) {
                        driver.get(appBase);
                    }
                }

                WebDriverWait dashboardWait = new WebDriverWait(driver, Duration.ofSeconds(25));
                dashboardWait.until(ExpectedConditions.or(
                        ExpectedConditions.visibilityOfElementLocated(DASHBOARD_READY),
                        ExpectedConditions.visibilityOfElementLocated(By.xpath("//span[@id='credential.errors']"))
                ));

                if (!driver.findElements(DASHBOARD_READY).isEmpty()
                        && driver.findElement(DASHBOARD_READY).isDisplayed()) {

                    Listeners.logToExtent("✅ Checker login successful.");
                    return;
                } else {
                    throw new RuntimeException("Login failed - credential error visible");
                }

            } catch (Exception e) {

                attempts++;
                lastException = e;

                Listeners.logToExtent("❌ Checker Login Failed (Attempt " + attempts + "): " + e.getMessage());

                if (attempts == 3) {
                    throw new RuntimeException("Checker login failed after retries", lastException);
                }

                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    protected void safeLogout(LogoutPage logoutPage) {
        try {
            logoutPage.logout();
            Listeners.logToExtent("Logout successful");
        } catch (Throwable t) {
            Listeners.logToExtent("Logout skipped: " + t.getMessage());
        }
    }
}
