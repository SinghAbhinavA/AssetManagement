package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

import java.time.Duration;

public class AssetUpdateApprovalPage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Asset request(s) approved successfully";

    // Navigation Locators (same pattern as AssetApprovalPage so checker lands on same dashboard)
    @FindBy(xpath = "//a[@title='Tangible Asset']")
    private WebElement tangibleTab;

    @FindBy(xpath = "//a[@href='./#/tangible-asset-dashboard']")
    private WebElement requestDashboardLink;

    // Cost Update tab (after dashboard has loaded)
    @FindBy(xpath = "//a[contains(@class,'nav-link') and contains(.,'Cost Update')]")
    private WebElement costUpdateTab;

    // Form Field Locators
    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement searchInput;

    @FindBy(id = "flexCheckDefault")
    private WebElement checkbox;

    @FindBy(xpath = "//div[@style='grid-column: 4 / 5;']")
    private WebElement assetCodeDiv;

    @FindBy(xpath = "(//button[@class='btn-sm btn btn-success'])[1]")
    private WebElement approveButton;

    @FindBy(xpath = "(//button[@class='px-4 btn-sm btn btn-brand'])[1]")
    private WebElement confirmButton;

    public AssetUpdateApprovalPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Cost Update approval dashboard (Request Dashboard, then Cost Update tab).
     * @return this page instance for chaining.
     */
    public AssetUpdateApprovalPage navigateToDashboard() {
        safeClick(tangibleTab, "Menu Label");
        safeClick(requestDashboardLink, "Request Dashboard");
        waitFor(Duration.ofSeconds(1));
        waitForElementToBeVisible(costUpdateTab, "Cost Update Tab");
        safeClick(costUpdateTab, "Cost Update Tab");
        waitFor(Duration.ofSeconds(1));
        return this;
    }

    /**
     * Searches for the cost update request by ID and performs approval.
     * @param requestId The request ID from the maker.
     * @return this page instance for chaining.
     */
    public AssetUpdateApprovalPage approveCostUpdate(String requestId) {
        waitForElementToBeVisible(searchInput, "Search Input");
        safeClearAndSendKeys(searchInput, requestId, "Search Input");
        waitFor(Duration.ofSeconds(1));
        waitForElementToBeVisible(checkbox, "Request Checkbox");
        if (!checkbox.isSelected()) {
            safeClick(checkbox, "Request Checkbox");
        }
        safeClick(approveButton, "Approve Button");
        safeClick(confirmButton, "Confirm Button");
        waitForToast(SUCCESS_MESSAGE);
        logInfo("Successfully approved Cost Update Request ID: " + requestId);
        return this;
    }
}