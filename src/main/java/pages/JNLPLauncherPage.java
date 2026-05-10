package pages;

import org.openqa.selenium.WebDriver;
import org.sikuli.script.App;
import org.sikuli.script.FindFailed;
import org.sikuli.script.Key;
import org.sikuli.script.Pattern;
import org.sikuli.script.Screen;

import abstractcomponent.AbstractComponent;
import abstractcomponent.FrameworkConfig;

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.io.File;
import java.time.Duration;

/**
 * Launches JNLP via Sikuli image matching. Image paths come from {@code sikuli.images.dir} in
 * {@code GlobalData.properties} (default {@code /home/developer/JNLP.sikuli}).
 * <p>
 * Constructor {@code (WebDriver, Screen)} is the allowed exception to the single-{@code WebDriver} page pattern.
 */
public class JNLPLauncherPage extends AbstractComponent {

    private static final String DEFAULT_SIKULI_DIR = "/home/developer/JNLP.sikuli";

    private final Screen screen;

    public JNLPLauncherPage(WebDriver driver, Screen screen) {
        super(driver);
        this.screen = screen;
    }

    /** Full path to a Sikuli asset; uses forward slashes for Pattern. */
    private Pattern sikuliPattern(String fileName) {
        String dir = FrameworkConfig.get("sikuli.images.dir", DEFAULT_SIKULI_DIR).trim();
        while (dir.endsWith("/") || dir.endsWith("\\")) {
            dir = dir.substring(0, dir.length() - 1);
        }
        String path = dir + "/" + fileName.replace("\\", "/");
        return new Pattern(path);
    }

    public void launchJNLPApp(String path) throws Exception {

        File file = new File(path);
        if (!file.exists()) throw new RuntimeException("File not found: " + path);

        new ProcessBuilder("javaws", path).start();

        waitFor(Duration.ofSeconds(3));

        try {
            clickWithRetry(sikuliPattern("Later.png").similar(0.9), 10);
        } catch (Exception e) {
            logInfo("Later button not found - continuing");
        }

        try {
            clickWithRetry(sikuliPattern("Checkbox.png").similar(0.9), 10);
        } catch (Exception e) {
            logInfo("Checkbox not found - continuing");
        }

        try {
            clickWithRetry(sikuliPattern("Run.png").similar(0.9), 15);
        } catch (Exception e) {
            logInfo("Run button not found, trying Cancel flow");

            try {
                clickWithRetry(sikuliPattern("Cancel.png").similar(0.9), 10);
            } catch (Exception ex) {
                throw new RuntimeException("JNLP launch failed - neither Run nor Cancel worked");
            }
        }
    }

    public String fetchURLFromBrowser() throws Exception {

        try {
            Pattern browserTop = sikuliPattern("BrowserTop.png").similar(0.9);
            clickWithRetry(browserTop, 5);
            logInfo("Web Browser Opened in New Tab");
        } catch (Exception e) {
            logInfo("BrowserTop.png not found - continuing without clicking");
        }

        App.focus("Chrome");

        logInfo("Copying URL from address bar");

        screen.type("l", Key.CTRL);
        waitFor(Duration.ofMillis(500));

        screen.type("c", Key.CTRL);

        String url = "";
        int retries = 3;

        while (retries-- > 0) {
            waitFor(Duration.ofSeconds(1));

            url = (String) Toolkit.getDefaultToolkit()
                    .getSystemClipboard()
                    .getData(DataFlavor.stringFlavor);

            if (url != null && url.startsWith("http")) {
                break;
            }
        }

        if (url == null || !url.startsWith("http")) {
            throw new RuntimeException("Failed to capture valid URL: " + url);
        }

        logInfo("Captured URL: " + url);
        return url;
    }

    private void clickWithRetry(Pattern pattern, int timeout) throws Exception {
        int maxAttempts = 1;
        int attempt = 0;

        while (attempt < maxAttempts) {
            try {
                screen.wait(pattern, timeout);
                screen.click(pattern);
                return;
            } catch (FindFailed e) {
                attempt++;
                logInfo("Retrying click for pattern: " + pattern + " | Attempt: " + attempt);

                if (attempt == maxAttempts) {
                    throw new RuntimeException("Failed to click after retries: " + pattern);
                }

                waitFor(Duration.ofSeconds(1));
            }
        }
    }
}
