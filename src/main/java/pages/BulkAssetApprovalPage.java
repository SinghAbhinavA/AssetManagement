package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BulkAssetApprovalPage extends AbstractComponent {

    // Navigation Locators
    @FindBy(xpath = "//span[@class='ps-menu-label css-12w9als']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@title='Register']")
    private WebElement register;

    @FindBy(xpath = "//a[@href='./#/tangible-asset-dashboard']")
    private WebElement requestDashboard;

    // Form Field Locators
    @FindBy(xpath = "(//input[@placeholder='Search here'])[6]")
    private WebElement searchInput;
    
    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement assetSearchInput;

    @FindBy(xpath = "//div[@style='grid-column: 4 / 5;']")
    private WebElement assetCodeField;
    @FindBy(xpath = "(//button[@class='btn-sm btn btn-success'])")
    private WebElement approveButton;

    @FindBy(xpath = "(//button[@class='px-4 btn-sm btn btn-brand'])")
    private WebElement confirmButton;

    @FindBy(xpath = "//p[text()='Gross Block']/following-sibling::p[@class='mb-0 font-14']")
    private WebElement grossBlockField;

    public BulkAssetApprovalPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Loops through all pending requests for a user, approves them, 
     * and navigates to the register to capture final values.
     */
    public List<ApprovalResult> approveAllAssetsAndGetGrossBlocks(String username) {
        List<ApprovalResult> results = new ArrayList<>();
        
        // 1. Initial Navigation
        safeClick(menuLabel, "Menu Label");
        safeClick(requestDashboard, "Request Dashboard");
        safeSendKeys(searchInput, username, "Search by Maker Username");

        // Use a dynamic locator for checkboxes to handle DOM refreshes
        By checkboxLocator = By.id("flexCheckDefault");

        // 2. Start Approval Loop
        while (true) {
            // Re-fetch the list of checkboxes to avoid StaleElementReference
            List<WebElement> checkboxes = driver.findElements(checkboxLocator);
            
            if (checkboxes.isEmpty()) {
                logInfo("No more assets pending approval for user: " + username);
                break;
            }

            // Click the first available checkbox
            safeClick(checkboxes.get(0), "First Pending Checkbox");

            // Capture Asset Code before approval
            String assetCode = safeGetText(assetCodeField, "Asset Code Field").trim();

            // Approve Action
            safeClick(approveButton, "Approve Button");
            safeClick(confirmButton, "Confirm Button");
            waitForToast("Asset request(s) approved successfully.");
            // Allow DB commit before Register read (aligned with single-asset approval flow)
            waitFor(java.time.Duration.ofSeconds(2));

            // 3. Navigation to Register to capture data
            refreshPage();
            safeClick(menuLabel, "Menu Label");
            safeClick(register, "Register Tab");

            safeSendKeys(assetSearchInput, assetCode, "Register Search");
            clickRegisterSearchResultForExactAssetCode(assetCode);

            waitForElementToBeVisible(grossBlockField, "Gross Block Value");
            waitFor(java.time.Duration.ofSeconds(5));

            String grossBlockText = safeGetText(grossBlockField, "Gross Block Value");
            double uiGrossBlock = parseGrossBlockFromUI(grossBlockText);

            results.add(new ApprovalResult(assetCode, uiGrossBlock));
            logInfo("Approved and captured: " + assetCode + " | Gross Block: " + uiGrossBlock);

            // 4. Return to Dashboard for next iteration
            safeClick(menuLabel, "Menu Label");
            safeClick(requestDashboard, "Request Dashboard");
            safeSendKeys(searchInput, username, "Maker Search");
        }
        
        return results;
    }

    /**
     * Clicks the register search result whose visible text matches the approved asset code.
     * Using the first {@code btn-link} in the DOM often opened the wrong row when several assets
     * matched the search (e.g. same prefix), so UI Gross Block came from another asset while DB
     * lookup used the correct code — causing false mismatches.
     */
    private void clickRegisterSearchResultForExactAssetCode(String assetCode) {
        waitFor(java.time.Duration.ofMillis(600));
        By candidateLinks = By.xpath("//a[contains(@class,'btn-link') and contains(@class,'btn-sm')]");
        wait.until(d -> {
            for (WebElement a : driver.findElements(candidateLinks)) {
                try {
                    if (!a.isDisplayed()) {
                        continue;
                    }
                    String text = a.getText().trim();
                    if (text.equals(assetCode) || text.contains(assetCode)) {
                        return true;
                    }
                } catch (org.openqa.selenium.StaleElementReferenceException ignored) {
                    // re-scan
                }
            }
            return false;
        });
        List<WebElement> links = driver.findElements(candidateLinks);
        WebElement exact = null;
        WebElement partial = null;
        for (WebElement a : links) {
            try {
                if (!a.isDisplayed()) {
                    continue;
                }
                String text = a.getText().trim();
                if (text.equals(assetCode)) {
                    exact = a;
                    break;
                }
                if (partial == null && text.contains(assetCode)) {
                    partial = a;
                }
            } catch (org.openqa.selenium.StaleElementReferenceException ignored) {
                // re-scan on next loop iteration
            }
        }
        WebElement toClick = exact != null ? exact : partial;
        if (toClick == null) {
            throw new RuntimeException(
                    "No register search result link found matching asset code: " + assetCode);
        }
        safeClick(toClick, "Asset Detail Link for " + assetCode);
    }

    /**
     * Database logic for verification. Retries to allow DB commit after approval.
     */
    public AssetDBData fetchAssetDBData(String assetCode) throws SQLException {
        int maxAttempts = 3;
        long delayMs = 2000;
        SQLException lastEx = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                AssetDBData data = fetchAssetDBDataOnce(assetCode);
                if (data != null) return data;
            } catch (SQLException e) {
                lastEx = e;
            }
            if (attempt < maxAttempts) {
                try { Thread.sleep(delayMs); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new SQLException("Interrupted", e);
                }
            }
        }
        if (lastEx != null) throw lastEx;
        return null;
    }


    /**
     * Prefer the newest {@code tbl_asset} row for this code (same as {@link AssetApprovalPage}).
     * {@code ORDER BY GrossBlock ASC} could return an older duplicate row while the UI shows the
     * newly approved asset — producing a mismatch with the "last" / wrong financial row.
     */
    private AssetDBData fetchAssetDBDataOnce(String assetCode) throws SQLException {
        String query = "SELECT GrossBlock, Depreciation FROM asset.tbl_asset WHERE AssetCode = ? ORDER BY AssetId DESC LIMIT 1";
        try {
            return runAssetQuery(assetCode, query);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("Unknown column")) {
                logInfo("AssetId not found in tbl_asset, using ORDER BY GrossBlock DESC");
                query = "SELECT GrossBlock, Depreciation FROM asset.tbl_asset WHERE AssetCode = ? ORDER BY GrossBlock DESC LIMIT 1";
                return runAssetQuery(assetCode, query);
            }
            throw e;
        }
    }

    private AssetDBData runAssetQuery(String assetCode, String query) throws SQLException {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, assetCode);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    double grossBlock = getDoubleFromResultSet(rs, "GrossBlock", 1);
                    double depreciation = getDoubleFromResultSet(rs, "Depreciation", 2);
                    return new AssetDBData(grossBlock, depreciation);
                }
            }
        }
        return null;
    }

    private double getDoubleFromResultSet(ResultSet rs, String columnName, int columnIndex) throws SQLException {
        try {
            return rs.getDouble(columnName);
        } catch (SQLException e) {
            return rs.getDouble(columnIndex);
        }
    }
}