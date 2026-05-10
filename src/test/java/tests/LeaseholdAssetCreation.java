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
import pages.JNLPLauncherPage;
import pages.LeaseHoldAssetCreatePage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Leasehold asset creation (maker) then checker approval and UI vs DB gross block checks.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class LeaseholdAssetCreation extends BaseTest {

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private LeaseHoldAssetCreatePage assetCreatePage;
    private AssetApprovalPage assetApprovalPage;
    private JNLPLauncherPage jnlpLauncherPage;
    private List<String> requestIds = new ArrayList<>();

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);
        assetCreatePage = new LeaseHoldAssetCreatePage(driver);
        assetApprovalPage = new AssetApprovalPage(driver);
        loginAsMaker(jnlpLauncherPage, loginPage);
    }

    @Test(dataProvider = "assetData", priority = 1)
    public void createLeaseholdAssetTest(HashMap<String, String> input) {
        try {
            String requestId = assetCreatePage
                .navigateToLeaseholdCreation()
                .fillBasicAssetInfo(
                    input.get("locationID"),
                    input.get("segment"),
                    input.get("l1AssetClass"),
                    input.get("l2AssetClass"),
                    input.get("l3AssetClass"),
                    input.get("assetDesc"),
                    input.get("propertySft")
                )
                .submitNonTradeProduct()
                .fillServiceInfo(
                    input.get("serviceID"),
                    input.get("orderNumber"),
                    input.get("serviceQty")
                )
                .submitAndCaptureID();

            Assert.assertNotNull(requestId, "Leasehold Asset Request ID should not be null");
            Assert.assertFalse(requestId.isBlank(), "Leasehold Asset Request ID should not be blank");
            requestIds.add(requestId);
            Listeners.logToExtent("Maker: Created Leasehold Asset Request ID: " + requestId);
        } catch (Exception e) {
            Listeners.logToExtent("Maker: Failed to create leasehold asset. Error: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 2, dependsOnMethods = "createLeaseholdAssetTest", alwaysRun = true)
    public void approveAndVerifyLeaseholdAssets() throws Exception {
        if (requestIds.isEmpty()) {
            Listeners.logToExtent("Checker: No successful leasehold requests found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);

        for (String reqId : requestIds) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "Checker: leasehold request ID must not be blank");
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
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/LeaseholdAssetCreation.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "LeaseholdAssetCreation.json must contain at least one data row");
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
