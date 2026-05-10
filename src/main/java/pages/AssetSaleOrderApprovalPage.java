package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

public class AssetSaleOrderApprovalPage extends AbstractComponent {

    // Constants
    private static final String SUCCESS_TOAST = "Sale Order request(s) approved successfully.";

    // Navigation Locators
    @FindBy(xpath = "//span[contains(@class, 'ps-menu-label') and normalize-space()='Sale Order']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@href='./#/asset-sales-dashboard']")
    private WebElement dashboardMenu;

    // Form Field Locators
    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement searchInput;

    @FindBy(xpath = "//a[@id='Approve']")
    private WebElement approveButton;

    @FindBy(xpath = "(//button[@class='px-4 btn-sm btn btn-brand'])")
    private WebElement confirmButton;

    @FindBy(xpath = "//a[contains(@class,'nav-link') and contains(.,'Approved')]")
    private WebElement approvedTab;

    public AssetSaleOrderApprovalPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Sale Order Dashboard.
     */
    public AssetSaleOrderApprovalPage navigateToDashboard() {
        safeClick(menuLabel, "Sale Order Menu");
        safeClick(dashboardMenu, "Sale Order Dashboard");
        return this;
    }

    /**
     * Searches for a Sale Order and performs approval.
     */
    public AssetSaleOrderApprovalPage approveSaleOrder(String orderNumber) {
        // 1. Search for order
        safeSendKeys(searchInput, orderNumber, "Search Input");

        // 2. Click Approve and Confirm Modal
        safeClick(approveButton, "Approve Button");
        
        waitForElementToBeClickable(confirmButton, "Confirm Button");
        safeClick(confirmButton, "Confirm Button");

        // 3. Centralized toast capture (expected vs actual, screenshot, Extent) — no assert in page layer
        String actualToast = waitForToast(SUCCESS_TOAST);
        logInfo("approveSaleOrder — stored actual toast: " + actualToast);
        logInfo("Successfully approved Sale Order: " + orderNumber);
        
        return this;
    }

    /**
     * Switches to the Approved tab and verifies the order exists.
     */
    public AssetSaleOrderApprovalPage verifyOrderInApprovedTab(String orderNumber) {
        // 1. Switch Tab
        safeClick(approvedTab, "Approved Tab");

        // 2. Search again in the approved results
        safeSendKeys(searchInput, orderNumber, "Search in Approved Tab");

        // 3. Use dynamic locator to verify presence
        By orderLocator = By.xpath(String.format("//div[contains(@class,'rdg-cell') and contains(text(),'%s')]", orderNumber));
        waitForElementToBeVisible(orderLocator, "Approved Order Cell: " + orderNumber);
        
        logInfo("Verified: Order " + orderNumber + " is present in Approved Tab.");
        return this;
    }
}