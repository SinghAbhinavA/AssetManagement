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

import abstractcomponent.AbstractComponent;
import pages.AssetApprovalPage;
import pages.AssetCreatePage;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Tangible single asset creation (maker) then checker approval and UI vs DB gross block checks.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class TangibleAssetCreation extends BaseTest {

    private LoginPage loginPage;
    private  LogoutPage logoutPage;
    private AssetCreatePage assetCreatePage;
    private AssetApprovalPage assetApprovalPage;
    private JNLPLauncherPage jnlpLauncherPage;
    private List<String> requestIds = new ArrayList<>();

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);
        assetCreatePage = new AssetCreatePage(driver);
        assetApprovalPage = new AssetApprovalPage(driver);
        loginAsMaker(jnlpLauncherPage, loginPage);
    }

    /**
     * Runs asset creation for each JSON row. Use "valid": "true" for success scenarios,
     * "valid": "false" for negative tests (invalid product/location/service etc.).
     * Valid rows add requestId to list for approval in approveAndVerifyAssets.
     */
    @Test(dataProvider = "assetData", priority = 1)
    public void createAssetTest(HashMap<String, String> input) {
        boolean expectValid = !"false".equalsIgnoreCase(input.get("valid"));
        String description = input.get("description");
        if (description == null) {
            description = "iaProductID=" + input.get("iaProductID");
        }

        try {
            String requestId = assetCreatePage
                .navigateToAssetCreation()
                .creationStepOne(input.get("locationID"), input.get("empID"), input.get("iaProductID"), input.get("barcode"))
                .creationStepTwo(input.get("readyToUseDate"), input.get("postingDate"), input.get("segment"))
                .creationStepThree(input.get("iacProductID"), input.get("iacBatchName"), input.get("iacConsumeQty"))
                .creationStepFour(input.get("serviceID"), input.get("orderNumber"), input.get("serviceQty"))
                .assetStepFiveReviewAndCreation();

            if (expectValid) {
                Assert.assertNotNull(requestId, "[VALID] Request ID must not be null — " + description);
                if (!requestId.equals("NOT_FOUND")) {
                    Assert.assertFalse(requestId.isBlank(), "[VALID] Request ID must not be blank — " + description);
                    requestIds.add(requestId);
                    Listeners.logToExtent("Maker: [VALID] Created Asset Request ID: " + requestId + " - " + description);
                } else {
                    Assert.fail("[VALID] Request ID generation failed for " + description);
                }
            } else {
                if (requestId == null || requestId.equals("NOT_FOUND") || requestId.isBlank()) {
                    Listeners.logToExtent("Maker: [INVALID] As expected, creation failed - " + description);
                } else {
                    Assert.fail("[INVALID] Expected creation to fail but got Request ID: " + requestId + " - " + description);
                }
            }
        } catch (Exception e) {
            if (expectValid) {
                Listeners.logToExtent("Maker: Failed to create asset - " + description + ". Error: " + e.getMessage());
                throw e;
            } else {
                Listeners.logToExtent("Maker: [INVALID] As expected, creation failed with error - " + description + ": " + e.getMessage());
            }
        }
    }

    @Test(priority = 2, dependsOnMethods = "createAssetTest", alwaysRun = true)
    public void approveAndVerifyAssets() throws Exception {
        if (requestIds.isEmpty()) {
            Listeners.logToExtent("Checker: No successful requests found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);

        for (String reqId : requestIds) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "Checker: request ID must not be blank");
            Listeners.logToExtent("Checker: Processing Approval for Request ID: " + reqId);

            AbstractComponent.ApprovalResult approvalResult = assetApprovalPage.approveAssetAndGetGrossBlock(reqId);
            Assert.assertNotNull(approvalResult.assetCode, "Checker: asset code after approval must not be null");

            AbstractComponent.AssetDBData dbData = assetApprovalPage.fetchAssetDBData(approvalResult.assetCode);
            Assert.assertNotNull(dbData, "Database record not found for Asset Code: " + approvalResult.assetCode);
            Listeners.logToExtent("Gross Block of UI=" + approvalResult.uiGrossBlock + "And Gross Block of DB=" + dbData.grossBlock);
            Assert.assertEquals(approvalResult.uiGrossBlock, dbData.grossBlock, 0.01, "Gross Block Mismatch!");

            Listeners.logToExtent("✅ Validation Passed for Asset: " + approvalResult.assetCode);
        }
    }

    @DataProvider(name = "assetData")
    public Object[][] assetData() throws IOException {
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/AssetCreation.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "AssetCreation.json must contain at least one data row");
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
