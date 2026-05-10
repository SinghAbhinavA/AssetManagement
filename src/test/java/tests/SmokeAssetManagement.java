package tests;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import abstractcomponent.AbstractComponent;
import pages.AssetApprovalPage;
import pages.AssetCreatePage;
import pages.AssetImprovementApprovalPage;
import pages.AssetImprovementPage;
import pages.AssetSaleOrderApprovalPage;
import pages.AssetSaleOrderCreationPage;
import pages.AssetUpdateApprovalPage;
import pages.AssetUpdatePage;
import pages.AssetWriteOffApprovalPage;
import pages.AssetWriteOffCreationPage;
import pages.BulkAssetApprovalPage;
import pages.BulkAssetCreatePage;
import pages.JNLPLauncherPage;
import pages.LeaseHoldAssetCreatePage;
import pages.LoginPage;
import pages.LogoutPage;
import testcomponent.BaseTest;
import testcomponent.Listeners;

/**
 * Smoke: positive flows only. Data from {@code src/test/java/data/smoke/*.json}.
 * <p>
 * Each {@code @Test} method appears as its own row in TestNG / Extent (creation vs approval).
 * Request IDs are held in static lists so checker tests still see maker data even if TestNG
 * uses more than one class instance. Run the suite with {@code parallel="false"}.
 */
public class SmokeAssetManagement extends BaseTest {

    private static final String SMOKE_DIR =
            System.getProperty("user.dir") + "/src/test/java/data/smoke/";

    /** Shared across methods / instances so checker tests receive maker request IDs. */
    private static final List<String> TANGIBLE_REQUEST_IDS =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<String> BULK_REQUEST_IDS =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<String> COST_REQUEST_IDS =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<String> IMPROVEMENT_REQUEST_IDS =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<String> WRITE_OFF_REQUEST_IDS =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<String> SALE_ORDER_NUMBERS =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<String> LEASEHOLD_REQUEST_IDS =
            Collections.synchronizedList(new ArrayList<>());

    private LoginPage loginPage;
    private LogoutPage logoutPage;
    private JNLPLauncherPage jnlpLauncherPage;

    private AssetCreatePage assetCreatePage;
    private AssetApprovalPage assetApprovalPage;
    private BulkAssetCreatePage bulkAssetCreatePage;
    private BulkAssetApprovalPage bulkAssetApprovalPage;
    private AssetUpdatePage assetUpdatePage;
    private AssetUpdateApprovalPage assetUpdateApprovalPage;
    private AssetImprovementPage assetImprovementPage;
    private AssetImprovementApprovalPage assetImprovementApprovalPage;
    private AssetWriteOffCreationPage assetWriteOffCreationPage;
    private AssetWriteOffApprovalPage assetWriteOffApprovalPage;
    private AssetSaleOrderCreationPage assetSaleOrderCreationPage;
    private AssetSaleOrderApprovalPage assetSaleOrderApprovalPage;
    private LeaseHoldAssetCreatePage leaseHoldAssetCreatePage;

    private static void clearSmokeIdLists() {
        synchronized (SmokeAssetManagement.class) {
            TANGIBLE_REQUEST_IDS.clear();
            BULK_REQUEST_IDS.clear();
            COST_REQUEST_IDS.clear();
            IMPROVEMENT_REQUEST_IDS.clear();
            WRITE_OFF_REQUEST_IDS.clear();
            SALE_ORDER_NUMBERS.clear();
            LEASEHOLD_REQUEST_IDS.clear();
        }
    }

    private HashMap<String, String> firstSmokeRow(String jsonFileName) throws IOException {
        List<HashMap<String, String>> rows = getJsonDataToHashMap(SMOKE_DIR + jsonFileName);
        Assert.assertFalse(rows.isEmpty(), "no rows in " + jsonFileName);
        return rows.get(0);
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Tangible + bulk checker flows leave the app on Register / nested views with stale elements.
     * Refresh and rebuild page objects. Do <strong>not</strong> force {@code #/tangible-asset-dashboard}
     * here — that can leave the SPA in a state where {@code AssetUpdateApprovalPage#navigateToDashboard}
     * cannot click the Request Dashboard link reliably.
     */
    private void stabilizeCheckerUiForCostUpdateAndImprovement() {
        try {
            driver.navigate().refresh();
        } catch (Exception e) {
            Listeners.logToExtent("Smoke: refresh before sub-dashboard approvals skipped: " + e.getMessage());
        }
        sleepQuietly(3000);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(25))
                    .until(ExpectedConditions.visibilityOfElementLocated(
                            By.xpath("//a[@title='Tangible Asset']")));
        } catch (Exception e) {
            Listeners.logToExtent("Smoke: post-refresh menu wait: " + e.getMessage());
        }
        sleepQuietly(1500);
        assetUpdateApprovalPage = new AssetUpdateApprovalPage(driver);
        assetImprovementApprovalPage = new AssetImprovementApprovalPage(driver);
    }

    @BeforeClass(alwaysRun = true)
    public void smokeSetUp() throws Exception {
        clearSmokeIdLists();
        initializeDriver();
        jnlpLauncherPage = new JNLPLauncherPage(driver, screen);
        loginPage = new LoginPage(driver);
        logoutPage = new LogoutPage(driver);

        assetCreatePage = new AssetCreatePage(driver);
        assetApprovalPage = new AssetApprovalPage(driver);
        bulkAssetCreatePage = new BulkAssetCreatePage(driver);
        bulkAssetApprovalPage = new BulkAssetApprovalPage(driver);
        assetUpdatePage = new AssetUpdatePage(driver);
        assetUpdateApprovalPage = new AssetUpdateApprovalPage(driver);
        assetImprovementPage = new AssetImprovementPage(driver);
        assetImprovementApprovalPage = new AssetImprovementApprovalPage(driver);
        assetWriteOffCreationPage = new AssetWriteOffCreationPage(driver);
        assetWriteOffApprovalPage = new AssetWriteOffApprovalPage(driver);
        assetSaleOrderCreationPage = new AssetSaleOrderCreationPage(driver);
        assetSaleOrderApprovalPage = new AssetSaleOrderApprovalPage(driver);
        leaseHoldAssetCreatePage = new LeaseHoldAssetCreatePage(driver);

        loginAsMaker(jnlpLauncherPage, loginPage);
        Listeners.logToExtent("Smoke: Maker login — creation tests use this session");
    }

    // --- Maker: one @Test per activity (each shows separately in the report) ---

    @Test(priority = 10, description = "Smoke: Tangible asset creation (maker)")
    public void smoke_Maker_TangibleAssetCreation() throws Exception {
        HashMap<String, String> t = firstSmokeRow("SmokeTangibleAssetCreation.json");
        Listeners.logToExtent("Smoke: Input Data Set: " + t);
        String tangibleReq = assetCreatePage
                .navigateToAssetCreation()
                .creationStepOne(t.get("locationID"), t.get("empID"), t.get("iaProductID"), t.get("barcode"))
                .creationStepTwo(t.get("readyToUseDate"), t.get("postingDate"), t.get("segment"))
                .creationStepThree(t.get("iacProductID"), t.get("iacBatchName"), t.get("iacConsumeQty"))
                .creationStepFour(t.get("serviceID"), t.get("orderNumber"), t.get("serviceQty"))
                .assetStepFiveReviewAndCreation();
        Assert.assertNotNull(tangibleReq, "tangible request ID");
        Assert.assertFalse("NOT_FOUND".equals(tangibleReq), "tangible request ID not found");
        TANGIBLE_REQUEST_IDS.add(tangibleReq);
        Listeners.logToExtent("Smoke: Tangible asset creation request submitted, ID: " + t);
        Listeners.logToExtent("Smoke [Maker] Tangible created: " + tangibleReq);
    }

    @Test(priority = 11, description = "Smoke: Tangible bulk asset creation (maker)")
    public void smoke_Maker_TangibleBulkAssetCreation() throws Exception {
        HashMap<String, String> b = firstSmokeRow("SmokeTangibleBulkAssetCreation.json");
        Listeners.logToExtent("Smoke: Input Data Set: " + b);

        String bulkReq = bulkAssetCreatePage
                .navigateToBulkCreation()
                .fillBasicDetailsAndBarcodes(
                        b.get("locationID"), b.get("empID"), b.get("iaProductID"), b.get("barcode"))
                .fillDatesAndSegment(b.get("segment"), b.get("readyToUseDate"), b.get("postingDate"))
                .submitAndCaptureID();
        Assert.assertNotNull(bulkReq, "bulk request ID");
        Assert.assertFalse("NOT_FOUND".equals(bulkReq), "bulk request ID not found");
        BULK_REQUEST_IDS.add(bulkReq);
        Listeners.logToExtent("Smoke [Maker] Bulk created: " + bulkReq);
    }

    @Test(priority = 12, description = "Smoke: Tangible asset cost update — creation (maker)")
    public void smoke_Maker_TangibleAssetCostUpdate_Creation() throws Exception {
        HashMap<String, String> c = firstSmokeRow("SmokeTangibleAssetCostUpdate.json");
        Listeners.logToExtent("Smoke: Input Data Set: " + c);

        String batch = c.get("iacBatchName") != null ? c.get("iacBatchName") : c.get("iacBatchID");
        String costReq = assetUpdatePage
                .navigateToCostUpdate(c.get("assetCode"))
                .fillCostUpdateEnhancementDetails(c.get("postingDate"))
                .fillConsumableDetails(c.get("iacProductID"), batch, c.get("iacConsumeQty"))
                .fillServiceDetails(c.get("serviceId"), c.get("serviceBatchId"), c.get("serviceQty"))
                .submitAndCaptureID();
        Assert.assertNotNull(costReq, "cost update request ID");
        Assert.assertFalse(costReq.isEmpty(), "empty cost update request ID");
        COST_REQUEST_IDS.add(costReq);
        Listeners.logToExtent("Smoke [Maker] Cost update created, request ID: " + costReq);
    }

    @Test(priority = 13, description = "Smoke: Tangible asset improvement — creation (maker)")
    public void smoke_Maker_TangibleAssetImprovement_Creation() throws Exception {
        HashMap<String, String> imp = firstSmokeRow("SmokeTangibleAssetImprovement.json");
        Listeners.logToExtent("Smoke: Input Data Set: " + imp);

        try {
            String impReq = assetImprovementPage
                    .navigateToAssetImprovement(imp.get("assetCode"))
                    .fillAssetImprovementForm(imp.get("productID"), imp.get("barcodeID"))
                    .fillEnhancementDetails(
                            imp.get("improvementDate"),
                            imp.get("postingDate"),
                            imp.get("improvementFor"),
                            imp.get("enhancementDays"))
                    .fillConsumableDetails(
                            imp.get("iacProductID"), imp.get("iacBatchName"), imp.get("consumeQty"))
                    .fillServiceDetails(
                            imp.get("serviceID"), imp.get("serviceBatchId"), imp.get("serviceQty"))
                    .submitAndCaptureID();
            Assert.assertNotNull(impReq, "improvement request ID");
            Assert.assertFalse(impReq.isBlank(), "improvement request ID must not be blank");
            IMPROVEMENT_REQUEST_IDS.add(impReq);
            Listeners.logToExtent("Smoke [Maker] Improvement created: " + impReq);
        } finally {
            try {
                assetImprovementPage.refreshPage();
            } catch (Throwable ignored) {
                // best-effort reset UI
            }
        }
    }

    @Test(priority = 14, description = "Smoke: Asset write-off — creation (maker)")
    public void smoke_Maker_AssetWriteOff_Creation() throws Exception {
        HashMap<String, String> wo = firstSmokeRow("SmokeAssetWriteOff.json");
        Listeners.logToExtent("Smoke: Input Data Set: " + wo);

        try {
            String woReq = assetWriteOffCreationPage
                    .navigateToWriteOffCreation()
                    .fillHeaderInformation(
                            wo.get("locationID"),
                            wo.get("segment"),
                            wo.get("postingDate"),
                            wo.get("assetType"))
                    .uploadAttachment(wo.get("filePath"))
                    .addAssetDetails(wo.get("assetID"), wo.get("scrapItem"), wo.get("scrapValue"))
                    .submitAndCaptureID();
            Assert.assertNotNull(woReq, "write-off request ID");
            Assert.assertFalse(woReq.isBlank(), "write-off request ID must not be blank");
            WRITE_OFF_REQUEST_IDS.add(woReq);
            Listeners.logToExtent("Smoke [Maker] Write-off created: " + woReq);
        } finally {
            try {
                assetWriteOffCreationPage.refreshPage();
            } catch (Throwable ignored) {
            }
        }
    }

    @Test(priority = 15, description = "Smoke: Asset sale order — creation (maker)")
    public void smoke_Maker_AssetSaleOrder_Creation() throws Exception {
        HashMap<String, String> so = firstSmokeRow("SmokeAssetSaleOrder.json");
        Listeners.logToExtent("Smoke: Input Data Set: " + so);

        String orderNumber = assetSaleOrderCreationPage
                .navigateToSaleOrderCreation()
                .fillBasicInformation(
                        so.get("stateCode"),
                        so.get("locationID"),
                        so.get("segment"),
                        so.get("postingDate"),
                        so.get("refNoInput"),
                        so.get("assetType"))
                .fillPartnerDetails(so.get("accountType"), so.get("partnerID"), so.get("postingProfile"))
                .uploadAttachment(so.get("filePath"))
                .addAsset(so.get("assetID"))
                .enterOtherCharges(so.get("otherCharges"))
                .enterInvoiceAdjustments(so.get("invoiceDiscount"), so.get("invoiceOtherCharges"))
                .submitAndCaptureID();
        Assert.assertNotNull(orderNumber, "sale order number");
        Assert.assertFalse(orderNumber.isEmpty(), "empty sale order number");
        SALE_ORDER_NUMBERS.add(orderNumber);
        Listeners.logToExtent("Smoke [Maker] Sale order created: " + orderNumber);
    }

    @Test(priority = 16, description = "Smoke: Leasehold asset — creation (maker)")
    public void smoke_Maker_LeaseholdAssetCreation() throws Exception {
        HashMap<String, String> lh = firstSmokeRow("SmokeLeaseholdAssetCreation.json");
        String lhReq = leaseHoldAssetCreatePage
                .navigateToLeaseholdCreation()
                .fillBasicAssetInfo(
                        lh.get("locationID"),
                        lh.get("segment"),
                        lh.get("l1AssetClass"),
                        lh.get("l2AssetClass"),
                        lh.get("l3AssetClass"),
                        lh.get("assetDesc"),
                        lh.get("propertySft"))
                .submitNonTradeProduct()
                .fillServiceInfo(lh.get("serviceID"), lh.get("orderNumber"), lh.get("serviceQty"))
                .submitAndCaptureID();
        Assert.assertNotNull(lhReq, "leasehold request ID");
        Assert.assertFalse(lhReq.isBlank(), "leasehold request ID must not be blank");
        LEASEHOLD_REQUEST_IDS.add(lhReq);
        Listeners.logToExtent("Smoke [Maker] Leasehold created: " + lhReq);
    }

    @Test(
            priority = 20,
            description = "Smoke: Switch session to checker (logout + checker login)",
            dependsOnMethods = {
                    "smoke_Maker_TangibleAssetCreation",
                    "smoke_Maker_TangibleBulkAssetCreation",
                    "smoke_Maker_TangibleAssetCostUpdate_Creation",
                    "smoke_Maker_TangibleAssetImprovement_Creation",
                    "smoke_Maker_AssetWriteOff_Creation",
                    "smoke_Maker_AssetSaleOrder_Creation",
                    "smoke_Maker_LeaseholdAssetCreation"
            },
            alwaysRun = true
    )
    public void smoke_Checker_Login() throws Exception {
        safeLogout(logoutPage);
        loginAsChecker(jnlpLauncherPage, loginPage);
        Listeners.logToExtent("Smoke: Checker login — approval tests use this session");
    }

    // --- Checker: one @Test per approval (each shows separately in the report) ---

    @Test(
            priority = 21,
            description = "Smoke: Tangible asset — approval (checker)",
            dependsOnMethods = "smoke_Checker_Login",
            alwaysRun = true
    )
    public void smoke_Checker_TangibleAssetApproval() throws Exception {
        Assert.assertFalse(TANGIBLE_REQUEST_IDS.isEmpty(),
                "No tangible request IDs — maker creation may have failed or IDs were not shared");
        Listeners.logToExtent("Smoke: Tangible asset approval -: " + TANGIBLE_REQUEST_IDS);
        for (String reqId : new ArrayList<>(TANGIBLE_REQUEST_IDS)) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "tangible request ID must not be blank");
            AbstractComponent.ApprovalResult ar = assetApprovalPage.approveAssetAndGetGrossBlock(reqId);
            Assert.assertNotNull(ar.assetCode, "tangible approval asset code must not be null");
            AbstractComponent.AssetDBData db = assetApprovalPage.fetchAssetDBData(ar.assetCode);
            Assert.assertNotNull(db, "no DB row for " + ar.assetCode);
            Assert.assertTrue(
                    Math.abs(ar.uiGrossBlock - db.grossBlock) <= 0.01,
                    "gross block mismatch UI=" + ar.uiGrossBlock + " DB=" + db.grossBlock);
            Listeners.logToExtent("Smoke [Checker] Tangible approved: " + ar.assetCode);
        }
    }

    @Test(
            priority = 22,
            description = "Smoke: Tangible bulk assets — approval (checker)",
            dependsOnMethods = "smoke_Checker_Login",
            alwaysRun = true
    )
    public void smoke_Checker_TangibleBulkApproval() throws Exception {
        Assert.assertFalse(BULK_REQUEST_IDS.isEmpty(),
                "No bulk request IDs — maker bulk creation may have failed or IDs were not shared");
        Listeners.logToExtent("Smoke: Tangible bulk asset approval — request IDs: " + BULK_REQUEST_IDS);
        List<BulkAssetApprovalPage.ApprovalResult> bulkResults =
                bulkAssetApprovalPage.approveAllAssetsAndGetGrossBlocks(getMakerUsername());
        Assert.assertFalse(bulkResults.isEmpty(), "bulk approval returned no results for maker");
        for (BulkAssetApprovalPage.ApprovalResult result : bulkResults) {
            Assert.assertNotNull(result.assetCode, "bulk approval asset code must not be null");
            BulkAssetApprovalPage.AssetDBData db = bulkAssetApprovalPage.fetchAssetDBData(result.assetCode);
            Assert.assertNotNull(db, "no DB for " + result.assetCode);
            Assert.assertTrue(
                    Math.abs(result.uiGrossBlock - db.grossBlock) <= 0.01,
                    "gross block mismatch for " + result.assetCode);
            Listeners.logToExtent("Smoke [Checker] Bulk approved: " + result.assetCode);
        }
    }

    @Test(
            priority = 23,
            description = "Smoke: Asset write-off — approval (checker)",
            dependsOnMethods = {
                    "smoke_Checker_Login",
                    "smoke_Checker_TangibleAssetApproval",
                    "smoke_Checker_TangibleBulkApproval"
            },
            alwaysRun = true
    )
    public void smoke_Checker_AssetWriteOff_Approval() throws Exception {
        Assert.assertFalse(WRITE_OFF_REQUEST_IDS.isEmpty(),
                "No write-off request IDs — maker write-off creation may have failed or IDs were not shared");
        Listeners.logToExtent("Smoke: Asset write-off approval — request IDs: " + WRITE_OFF_REQUEST_IDS);
        for (String reqId : new ArrayList<>(WRITE_OFF_REQUEST_IDS)) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "write-off request ID must not be blank");
            assetWriteOffApprovalPage.navigateToDashboard().approveWriteOff(reqId);
            Listeners.logToExtent("Smoke [Checker] Write-off approved: " + reqId);
        }
    }

    @Test(
            priority = 24,
            description = "Smoke: Tangible asset cost update — approval (checker)",
            dependsOnMethods = {
                    "smoke_Checker_Login",
                    "smoke_Checker_TangibleAssetApproval",
                    "smoke_Checker_TangibleBulkApproval",
                    "smoke_Checker_AssetWriteOff_Approval"
            },
            alwaysRun = true
    )
    public void smoke_Checker_TangibleAssetCostUpdate_Approval() throws Exception {
        Assert.assertFalse(COST_REQUEST_IDS.isEmpty(),
                "No cost update request IDs — maker cost update creation may have failed or IDs were not shared. "
                        + "Captured IDs: " + COST_REQUEST_IDS);
        stabilizeCheckerUiForCostUpdateAndImprovement();
        Listeners.logToExtent("Smoke: Tangible asset cost update approval — request IDs: " + COST_REQUEST_IDS);
        for (String reqId : new ArrayList<>(COST_REQUEST_IDS)) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "cost update request ID must not be blank");
            assetUpdateApprovalPage.navigateToDashboard().approveCostUpdate(reqId);
            Listeners.logToExtent("Smoke [Checker] Cost update approved: " + reqId);
        }
    }

    @Test(
            priority = 25,
            description = "Smoke: Asset sale order — approval (checker)",
            dependsOnMethods = {
                    "smoke_Checker_Login",
                    "smoke_Checker_TangibleAssetCostUpdate_Approval"
            },
            alwaysRun = true
    )
    public void smoke_Checker_AssetSaleOrder_Approval() throws Exception {
        Assert.assertFalse(SALE_ORDER_NUMBERS.isEmpty(),
                "No sale order numbers — maker sale order creation may have failed or IDs were not shared");
        Listeners.logToExtent("Smoke: Asset sale order approval — order numbers: " + SALE_ORDER_NUMBERS);
        for (String orderNumber : new ArrayList<>(SALE_ORDER_NUMBERS)) {
            Assert.assertFalse(orderNumber == null || orderNumber.isBlank(), "sale order number must not be blank");
            assetSaleOrderApprovalPage
                    .navigateToDashboard()
                    .approveSaleOrder(orderNumber)
                    .verifyOrderInApprovedTab(orderNumber);
            Listeners.logToExtent("Smoke [Checker] Sale order approved: " + orderNumber);
        }
    }

    @Test(
            priority = 26,
            description = "Smoke: Tangible asset improvement — approval (checker)",
            dependsOnMethods = {
                    "smoke_Checker_Login",
                    "smoke_Checker_AssetSaleOrder_Approval"
            },
            alwaysRun = true
    )
    public void smoke_Checker_TangibleAssetImprovement_Approval() throws Exception {
        Assert.assertFalse(IMPROVEMENT_REQUEST_IDS.isEmpty(),
                "No improvement request IDs — maker improvement creation may have failed or IDs were not shared");
        stabilizeCheckerUiForCostUpdateAndImprovement();
        Listeners.logToExtent("Smoke: Tangible asset improvement approval — request IDs: " + IMPROVEMENT_REQUEST_IDS);
        for (String reqId : new ArrayList<>(IMPROVEMENT_REQUEST_IDS)) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "improvement request ID must not be blank");
            assetImprovementApprovalPage.navigateToDashboard().approveImprovementRequest(reqId);
            Listeners.logToExtent("Smoke [Checker] Improvement approved: " + reqId);
        }
    }

    @Test(
            priority = 27,
            description = "Smoke: Leasehold asset — approval (checker)",
            dependsOnMethods = {
                    "smoke_Checker_Login",
                    "smoke_Checker_TangibleAssetImprovement_Approval"
            },
            alwaysRun = true
    )
    public void smoke_Checker_LeaseholdAssetApproval() throws Exception {
        Assert.assertFalse(LEASEHOLD_REQUEST_IDS.isEmpty(),
                "No leasehold request IDs — maker leasehold creation may have failed or IDs were not shared");
        for (String reqId : new ArrayList<>(LEASEHOLD_REQUEST_IDS)) {
            Assert.assertFalse(reqId == null || reqId.isBlank(), "leasehold request ID must not be blank");
            AbstractComponent.ApprovalResult ar = assetApprovalPage.approveAssetAndGetGrossBlock(reqId);
            Assert.assertNotNull(ar.assetCode, "leasehold approval asset code must not be null");
            AbstractComponent.AssetDBData db = assetApprovalPage.fetchAssetDBData(ar.assetCode);
            Assert.assertNotNull(db, "no DB row for " + ar.assetCode);
            Assert.assertTrue(
                    Math.abs(ar.uiGrossBlock - db.grossBlock) <= 0.01,
                    "gross block mismatch for " + ar.assetCode);
            Listeners.logToExtent("Smoke [Checker] Leasehold approved: " + ar.assetCode);
        }
    }

    @AfterClass(alwaysRun = true)
    public void smokeTearDown() {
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
