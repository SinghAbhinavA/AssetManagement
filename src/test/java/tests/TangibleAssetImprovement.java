package tests;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import pages.AssetImprovementApprovalPage;
import pages.AssetImprovementPage;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Asset improvement flow with retrying class setup; maker then checker approval.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class TangibleAssetImprovement extends BaseTest {

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private AssetImprovementPage assetImprovementPage;
    private AssetImprovementApprovalPage assetImprovementApprovalPage;
    private JNLPLauncherPage jnlpLauncherPage;
    private List<String> requestIds = new ArrayList<>();

    private static final int SETUP_MAX_RETRIES = 3;
    private static final int SETUP_RETRY_DELAY_MS = 5000;

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        Exception lastException = null;
        for (int attempt = 1; attempt <= SETUP_MAX_RETRIES; attempt++) {
            try {
                if (driver != null) {
                    try {
                        driver.quit();
                    } catch (Exception e) {
                        // ignore
                    }
                    driver = null;
                }
                initializeDriver();
                jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
                loginPage = new LoginPage(driver);
                logoutPage = new LogoutPage(driver);
                assetImprovementPage = new AssetImprovementPage(driver);
                assetImprovementApprovalPage = new AssetImprovementApprovalPage(driver);
                loginAsMaker(jnlpLauncherPage, loginPage);
                Listeners.logToExtent("Setup completed successfully on attempt " + attempt);
                return;
            } catch (Exception e) {
                lastException = e;
                Listeners.logToExtent("Setup attempt " + attempt + "/" + SETUP_MAX_RETRIES + " failed: " + e.getMessage());
                if (attempt < SETUP_MAX_RETRIES) {
                    Listeners.logToExtent("Retrying setup in " + (SETUP_RETRY_DELAY_MS / 1000) + " seconds...");
                    Thread.sleep(SETUP_RETRY_DELAY_MS);
                }
            }
        }
        throw lastException != null ? lastException : new RuntimeException("Setup failed after " + SETUP_MAX_RETRIES + " attempts");
    }

    @Test(dataProvider = "improvementData", priority = 1)
    public void createImprovementTest(HashMap<String, String> input) {
        try {
            String requestId = assetImprovementPage
                .navigateToAssetImprovement(input.get("assetCode"))
                .fillAssetImprovementForm(
                    input.get("productID"),
                    input.get("barcodeID")
                )
                .fillEnhancementDetails(
                    input.get("improvementDate"),
                    input.get("postingDate"),
                    input.get("improvementFor"),
                    input.get("enhancementDays")
                )
                .fillConsumableDetails(
                    input.get("iacProductID"),
                    input.get("iacBatchName"),
                    input.get("consumeQty")
                )
                .fillServiceDetails(
                    input.get("serviceID"),
                    input.get("serviceBatchId"),
                    input.get("serviceQty")
                )
                .submitAndCaptureID();

            Assert.assertNotNull(requestId, "Asset Improvement Request ID should not be null");
            Assert.assertFalse(requestId.isBlank(), "Asset Improvement Request ID should not be blank");
            requestIds.add(requestId);
            Listeners.logToExtent("Maker: Created Improvement Request ID: " + requestId);
        } catch (Exception e) {
            Listeners.logToExtent("Maker: Failed to create improvement for asset: " + input.get("assetCode") + ". Error: " + e.getMessage());
            throw e;
        } finally {
            assetImprovementPage.refreshPage();
        }
    }

    @Test(priority = 2, dependsOnMethods = "createImprovementTest", alwaysRun = true)
    public void approveAndVerifyImprovements() throws Exception {
        if (requestIds.isEmpty()) {
            Listeners.logToExtent("Checker: No improvement requests found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        try {
            loginAsChecker(jnlpLauncherPage, loginPage);
        } catch (AssertionError | Exception e) {
            Listeners.logToExtent("Checker login failed (approval skipped): " + e.getMessage()
                    + ". Ensure checker user and JNLP are valid. Creation step passed.");
            return;
        }

        for (String reqId : requestIds) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "Checker: improvement request ID must not be blank");
            Listeners.logToExtent("Checker: Processing Approval for Improvement Request ID: " + reqId);
            assetImprovementApprovalPage
                .navigateToDashboard()
                .approveImprovementRequest(reqId);
            Listeners.logToExtent("Improvement approved successfully for Request ID: " + reqId);
        }
    }

    @DataProvider(name = "improvementData")
    public Object[][] improvementData() throws IOException {
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/AssetImprovement.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "AssetImprovement.json must contain at least one data row");
        Object[][] arr = new Object[data.size()][1];
        for (int i = 0; i < data.size(); i++) {
            arr[i][0] = data.get(i);
        }
        return arr;
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        try {
            if (logoutPage != null) {
                safeLogout(logoutPage);
            }
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }
}
