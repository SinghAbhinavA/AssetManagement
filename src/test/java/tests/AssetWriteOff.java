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

import pages.AssetWriteOffApprovalPage;
import pages.AssetWriteOffCreationPage;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Write-off creation (maker) then checker approval.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class AssetWriteOff extends BaseTest {

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private AssetWriteOffCreationPage assetWriteOffPage;
    private AssetWriteOffApprovalPage assetWriteOffApprovalPage;
    private JNLPLauncherPage jnlpLauncherPage;
    private List<String> requestIds = new ArrayList<>();

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);
        assetWriteOffPage = new AssetWriteOffCreationPage(driver);
        assetWriteOffApprovalPage = new AssetWriteOffApprovalPage(driver);
        loginAsMaker(jnlpLauncherPage, loginPage);
    }

    @Test(dataProvider = "assetWriteOffData", priority = 1)
    public void createWriteOffTest(HashMap<String, String> input) {
        try {
            String requestId = assetWriteOffPage
                .navigateToWriteOffCreation()
                .fillHeaderInformation(
                    input.get("locationID"),
                    input.get("segment"),
                    input.get("postingDate"),
                    input.get("assetType")
                )
                .uploadAttachment(input.get("filePath"))
                .addAssetDetails(
                    input.get("assetID"),
                    input.get("scrapItem"),
                    input.get("scrapValue")
                )
                .submitAndCaptureID();

            Assert.assertNotNull(requestId, "Asset Write-Off Request ID should not be null");
            Assert.assertFalse(requestId.isBlank(), "Asset Write-Off Request ID should not be blank");
            requestIds.add(requestId);
            Listeners.logToExtent("Maker: Created Write-Off Request ID: " + requestId);
        } catch (Exception e) {
            Listeners.logToExtent("Maker: Failed to create write-off for asset: " + input.get("assetID") + ". Error: " + e.getMessage());
            throw e;
        } finally {
            assetWriteOffPage.refreshPage();
        }
    }

    @Test(priority = 2, dependsOnMethods = "createWriteOffTest", alwaysRun = true)
    public void approveAndVerifyWriteOffs() throws Exception {
        if (requestIds.isEmpty()) {
            Listeners.logToExtent("Checker: No write-off requests found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);

        for (String reqId : requestIds) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "Checker: write-off request ID must not be blank");
            Listeners.logToExtent("Checker: Processing Approval for Write-Off Request ID: " + reqId);
            assetWriteOffApprovalPage
                .navigateToDashboard()
                .approveWriteOff(reqId);
            Listeners.logToExtent("Write-Off approved successfully for Request ID: " + reqId);
        }
    }

    @DataProvider(name = "assetWriteOffData")
    public Object[][] assetWriteOffData() throws IOException {
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/AssetWriteOff.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "AssetWriteOff.json must contain at least one data row");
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
