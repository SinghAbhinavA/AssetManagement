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

import pages.AssetSaleOrderApprovalPage;
import pages.AssetSaleOrderCreationPage;
import pages.JNLPLauncherPage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Sale order creation (maker) then checker approval and approved-tab verification.
 * Naming: {@code create*Test} then {@code approveAndVerify*}.
 */
public class AssetSaleOrder extends BaseTest {

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private AssetSaleOrderCreationPage assetSaleOrderPage;
    private AssetSaleOrderApprovalPage assetSaleOrderApprovalPage;
    private JNLPLauncherPage jnlpLauncherPage;
    private List<String> orderNumbers = new ArrayList<>();

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);
        assetSaleOrderPage = new AssetSaleOrderCreationPage(driver);
        assetSaleOrderApprovalPage = new AssetSaleOrderApprovalPage(driver);
        loginAsMaker(jnlpLauncherPage, loginPage);
    }

    @Test(dataProvider = "assetSaleOrderData", priority = 1)
    public void createSaleOrderTest(HashMap<String, String> input) throws Exception {
        try {
            String orderNumber = assetSaleOrderPage
                .navigateToSaleOrderCreation()
                .fillBasicInformation(
                    input.get("stateCode"),
                    input.get("locationID"),
                    input.get("segment"),
                    input.get("postingDate"),
                    input.get("refNoInput"),
                    input.get("assetType")
                )
                .fillPartnerDetails(input.get("accountType"), input.get("partnerID"), input.get("postingProfile"))
                .uploadAttachment(input.get("filePath"))
                .addAsset(input.get("assetID"))
                .enterOtherCharges(input.get("otherCharges"))
                .enterInvoiceAdjustments(input.get("invoiceDiscount"), input.get("invoiceOtherCharges"))
                .submitAndCaptureID();

            if (orderNumber != null && !orderNumber.isEmpty()) {
                Assert.assertFalse(orderNumber.isBlank(), "Sale order number must not be blank");
                orderNumbers.add(orderNumber);
                Listeners.logToExtent("Maker: Created Sale Order: " + orderNumber);
            } else {
                Assert.fail("Order number generation failed for asset: " + input.get("assetID"));
            }
        } catch (Exception e) {
            Listeners.logToExtent("Maker: Failed to create sale order for asset: " + input.get("assetID") + ". Error: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 2, dependsOnMethods = "createSaleOrderTest", alwaysRun = true)
    public void approveAndVerifySaleOrders() throws Exception {
        if (orderNumbers.isEmpty()) {
            Listeners.logToExtent("Checker: No successful sale orders found to approve. Skipping logic.");
            return;
        }

        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);

        for (String orderNumber : orderNumbers) {
            Assert.assertFalse(orderNumber == null || orderNumber.isBlank(), "Checker: sale order number must not be blank");
            Listeners.logToExtent("Checker: Processing Approval for Sale Order: " + orderNumber);
            assetSaleOrderApprovalPage
                .navigateToDashboard()
                .approveSaleOrder(orderNumber)
                .verifyOrderInApprovedTab(orderNumber);

            Listeners.logToExtent("Validation Passed for Sale Order: " + orderNumber);
        }
    }

    @DataProvider(name = "assetSaleOrderData")
    public Object[][] assetSaleOrderData() throws IOException {
        String filePath = System.getProperty("user.dir") + "/src/test/java/data/AssetSaleOrderCreation.json";
        List<HashMap<String, String>> data = getJsonDataToHashMap(filePath);
        Assert.assertFalse(data.isEmpty(), "AssetSaleOrderCreation.json must contain at least one data row");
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
