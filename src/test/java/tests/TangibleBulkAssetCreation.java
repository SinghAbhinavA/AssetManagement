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

import pages.BulkAssetApprovalPage;
import pages.BulkAssetCreatePage;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Tangible bulk asset creation (maker) then checker approval and DB gross block checks.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class TangibleBulkAssetCreation extends BaseTest {

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private BulkAssetCreatePage bulkAssetCreatePage;
    private JNLPLauncherPage jnlpLauncherPage;
    private BulkAssetApprovalPage bulkAssetApprovalPage;
    private List<String> requestIds = new ArrayList<>();

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);
        bulkAssetCreatePage = new BulkAssetCreatePage(driver);
        bulkAssetApprovalPage = new BulkAssetApprovalPage(driver);
        loginAsMaker(jnlpLauncherPage, loginPage);
    }

    @Test(dataProvider = "assetData", priority = 1)
    public void createBulkAssetTest(HashMap<String, String> input) {
        try {
            String requestId = bulkAssetCreatePage
                .navigateToBulkCreation()
                .fillBasicDetailsAndBarcodes(
                    input.get("locationID"),
                    input.get("empID"),
                    input.get("iaProductID"),
                    input.get("barcode")
                )
                .fillDatesAndSegment(
                    input.get("segment"),
                    input.get("readyToUseDate"),
                    input.get("postingDate")
                )
                .submitAndCaptureID();

            if (requestId != null && !requestId.equals("NOT_FOUND")) {
                Assert.assertFalse(requestId.isBlank(), "Bulk request ID must not be blank");
                requestIds.add(requestId);
                Listeners.logToExtent("Maker: Created Bulk Asset Request ID: " + requestId);
            } else {
                Assert.fail("Request ID generation failed for " + input.get("iaProductID"));
            }
        } catch (Exception e) {
            Listeners.logToExtent("Maker: Failed to create bulk asset for product: " + input.get("iaProductID") + ". Error: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 2, dependsOnMethods = "createBulkAssetTest", alwaysRun = true)
    public void approveAndVerifyBulkAssets() throws Exception {
        if (requestIds.isEmpty()) {
            Listeners.logToExtent("Checker: No successful bulk requests found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);

        String creatorUsername = getMakerUsername();
        List<BulkAssetApprovalPage.ApprovalResult> results =
            bulkAssetApprovalPage.approveAllAssetsAndGetGrossBlocks(creatorUsername);

        Assert.assertFalse(results.isEmpty(),
                "Checker: expected at least one bulk approval result for maker " + creatorUsername);

        for (BulkAssetApprovalPage.ApprovalResult result : results) {
            Assert.assertNotNull(result.assetCode, "Checker: bulk result asset code must not be null");
            BulkAssetApprovalPage.AssetDBData dbData = bulkAssetApprovalPage.fetchAssetDBData(result.assetCode);
            Listeners.logToExtent("Checker: Processing Approval for Asset: " + result.assetCode);
            Assert.assertNotNull(dbData, "Database record not found for Asset Code: " + result.assetCode);
            Listeners.logToExtent("Checker: Validating Gross Block for Asset: " + result.assetCode);
            Listeners.logToExtent("Gross Block of UI=" + result.uiGrossBlock + " And Gross Block of DB=" + dbData.grossBlock);
            Assert.assertEquals(result.uiGrossBlock, dbData.grossBlock, 0.01, "Gross Block Mismatch!");

            Listeners.logToExtent("Validation Passed for Asset: " + result.assetCode);
        }
    }

    @DataProvider(name = "assetData")
    public Object[][] assetData() throws IOException {
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/AssetBulkCreation.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "AssetBulkCreation.json must contain at least one data row");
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
