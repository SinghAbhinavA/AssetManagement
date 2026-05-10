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

import pages.AssetUpdateApprovalPage;
import pages.AssetUpdatePage;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Tangible asset cost update (maker) then checker approval.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class TangibleAssetCostUpdate extends BaseTest {

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private AssetUpdatePage assetUpdatePage;
    private AssetUpdateApprovalPage assetUpdateApprovalPage;
    private JNLPLauncherPage jnlpLauncherPage;
    private List<String> requestIds = new ArrayList<>();

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);
        assetUpdatePage = new AssetUpdatePage(driver);
        assetUpdateApprovalPage = new AssetUpdateApprovalPage(driver);
        loginAsMaker(jnlpLauncherPage, loginPage);
    }

    /**
     * Runs cost update for each JSON row. Use "valid": "true" for success scenarios,
     * "valid": "false" for negative tests. Valid rows add requestId for approval in approveAndVerifyCostUpdates.
     */
    @Test(dataProvider = "assetData", priority = 1)
    public void createCostUpdateTest(HashMap<String, String> input) {
        boolean expectValid = !"false".equalsIgnoreCase(input.get("valid"));
        String description = input.get("description");
        if (description == null) {
            description = "assetCode=" + input.get("assetCode");
        }

        String assetCode = input.get("assetCode");
        String postingDate = input.get("postingDate");
        String serviceId = input.get("serviceId");
        String serviceBatchId = input.get("serviceBatchId");
        String serviceQty = input.get("serviceQty");
        String iacProductID = input.get("iacProductID");
        String iacBatchName = input.get("iacBatchName") != null ? input.get("iacBatchName") : input.get("iacBatchID");
        String iacConsumeQty = input.get("iacConsumeQty");

        try {
            String requestId = assetUpdatePage
                .navigateToCostUpdate(assetCode)
                .fillCostUpdateEnhancementDetails(postingDate)
                .fillConsumableDetails(iacProductID, iacBatchName, iacConsumeQty)
                .fillServiceDetails(serviceId, serviceBatchId, serviceQty)
                .submitAndCaptureID();

            if (expectValid) {
                if (requestId != null && !requestId.isEmpty()) {
                    Assert.assertFalse(requestId.isBlank(), "[VALID] Request ID must not be blank — " + description);
                    requestIds.add(requestId);
                    Listeners.logToExtent("Maker: [VALID] Created Cost Update Request ID: " + requestId + " - " + description);
                } else {
                    Assert.fail("[VALID] Request ID generation failed for " + description);
                }
            } else {
                if (requestId == null || requestId.isEmpty()) {
                    Listeners.logToExtent("Maker: [INVALID] As expected, cost update failed - " + description);
                } else {
                    Assert.fail("[INVALID] Expected cost update to fail but got Request ID: " + requestId + " - " + description);
                }
            }
        } catch (Exception e) {
            if (expectValid) {
                Listeners.logToExtent("Maker: Failed to create cost update - " + description + ". Error: " + e.getMessage());
                throw e;
            } else {
                Listeners.logToExtent("Maker: [INVALID] As expected, cost update failed with error - " + description + ": " + e.getMessage());
            }
        }
    }

    @Test(priority = 2, dependsOnMethods = "createCostUpdateTest", alwaysRun = true)
    public void approveAndVerifyCostUpdates() throws Exception {
        if (requestIds.isEmpty()) {
            Listeners.logToExtent("Checker: No successful cost update requests found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);

        for (String reqId : requestIds) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "Checker: cost update request ID must not be blank");
            Listeners.logToExtent("Checker: Processing Approval for Cost Update Request ID: " + reqId);
            assetUpdateApprovalPage
                .navigateToDashboard()
                .approveCostUpdate(reqId);
            Listeners.logToExtent("Validation Passed for Cost Update Request: " + reqId);
        }
    }

    @DataProvider(name = "assetData")
    public Object[][] assetData() throws IOException {
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/AssetCostUpdate.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "AssetCostUpdate.json must contain at least one data row");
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
