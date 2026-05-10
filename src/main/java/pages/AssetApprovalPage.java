package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;

public class AssetApprovalPage extends AbstractComponent {

    // Navigation Locators
    @FindBy(xpath = "//span[@class='ps-menu-label css-12w9als']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@title='Register']")
    private WebElement registerMenu;

    @FindBy(xpath = "//a[@href='./#/tangible-asset-dashboard']")
    private WebElement requestDashboard;

    @FindBy(xpath = "(//input[@placeholder='Search here'])[2]")
    private WebElement searchInput;
    
    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement assetSearchInput;

    @FindBy(id = "flexCheckDefault")
    private WebElement checkbox;

    // Form Field Locators
    @FindBy(xpath = "//div[@style='grid-column: 4 / 5;']")
    private WebElement assetCodeField;

    @FindBy(xpath = "(//button[@class='btn-sm btn btn-success'])")
    private WebElement approveButton;

    @FindBy(xpath = "(//button[@class='px-4 btn-sm btn btn-brand'])")
    private WebElement confirmButton;

    @FindBy(xpath = "//a[@class='d-block btn btn-sm btn-link']")
    private WebElement searchResultAssetCode;

    @FindBy(xpath = "//p[text()='Gross Block']/following-sibling::p[@class='mb-0 font-14']")
    private WebElement grossBlockField;

    public AssetApprovalPage(WebDriver driver) {
        super(driver);
    }

    public ApprovalResult approveAssetAndGetGrossBlock(String requestId) {
        try {
            // Navigate to request dashboard
            safeClick(menuLabel, "Menu Label");
            safeClick(requestDashboard, "Request Dashboard");
            
            // Search for the specific request ID
            safeSendKeys(searchInput, requestId, "Request ID Search");

            // 🔥 SELECTION LOGIC: Select the checkbox for the filtered row
            waitForElementToBeVisible(checkbox, "Request Checkbox");
            if (!checkbox.isSelected()) {
                safeClick(checkbox, "Request Checkbox");
            }

            // Capture the Asset Code before approval
            String assetCode = safeGetText(assetCodeField, "Asset Code Field").trim();

            // Perform Approval
            safeClick(approveButton, "Approve Button");
            safeClick(confirmButton, "Confirm Button");

            // Wait for success toast confirmation
            waitForToast("Asset request(s) approved successfully.");

            // Allow backend and DB to commit the approved asset before we read UI/DB
            waitFor(Duration.ofSeconds(2));

            // Navigate to Register to verify the final values
            driver.navigate().refresh();
            waitFor(Duration.ofSeconds(1));
            safeClick(menuLabel, "Menu Label");
            safeClick(registerMenu, "Register Menu");

            // Search and click on the approved asset
            safeSendKeys(assetSearchInput, assetCode, "Asset Code Search");
            safeClick(searchResultAssetCode, "Asset Detail Link");

            // Wait for asset detail page to load and Gross Block to be visible (post-approval value)
            waitForElementToBeVisible(grossBlockField, "Gross Block Value");
            waitFor(Duration.ofSeconds(5));

            // Capture Gross Block from UI (normalized parsing for comparison with DB)
            String grossBlockText = safeGetText(grossBlockField, "Gross Block Value");
            double uiGrossBlock = parseGrossBlockFromUI(grossBlockText);

            logInfo("Successfully approved Request " + requestId + ". Asset Code: " + assetCode + " | UI Gross Block: " + uiGrossBlock);

            return new ApprovalResult(assetCode, uiGrossBlock);

        } catch (Exception e) {
            // 🔥 Using the new method to record the failure properly
            logError("Critical failure during approval for Request: " + requestId, e);
            throw e; // Rethrow to ensure TestNG marks the test as failed
        }
    }

    /**
     * Database Utility: Fetches financial data for comparison.
     * Retries a few times to allow DB to commit after approval; uses column index for robustness.
     */
    public AssetDBData fetchAssetDBData(String assetCode) throws SQLException {
        int maxAttempts = 3;
        long delayMs = 2000;
        SQLException lastEx = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                AssetDBData data = fetchAssetDBDataOnce(assetCode);
                if (data != null) {
                    logInfo("Fetched DB Gross Block: " + data.grossBlock + " for Asset: " + assetCode);
                    return data;
                }
            } catch (SQLException e) {
                lastEx = e;
                logInfo("DB fetch attempt " + attempt + " for " + assetCode + ": " + e.getMessage());
            }
            if (attempt < maxAttempts) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new SQLException("Interrupted while waiting for DB", e);
                }
            }
        }
        if (lastEx != null) {
            throw lastEx;
        }
        return null;
    }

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