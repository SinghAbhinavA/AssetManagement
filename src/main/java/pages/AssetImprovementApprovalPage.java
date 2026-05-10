package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import abstractcomponent.AbstractComponent;

import java.time.Duration;

public class AssetImprovementApprovalPage extends AbstractComponent {

    private static final String SUCCESS_TOAST_MESSAGE = "Asset Improvement Request Approved Successfully";

    // Navigation Locators (same pattern as AssetApprovalPage so checker lands on same dashboard)
    @FindBy(xpath = "//a[@title='Tangible Asset']")
    private WebElement tangibleTab;

    @FindBy(xpath = "//a[@href='./#/tangible-asset-dashboard']")
    private WebElement requestDashboardLink;

    @FindBy(xpath = "//a[contains(@class,'nav-link') and contains(.,'Improvement')]")
    private WebElement improvementTab;

    // Form Field Locators
    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement searchInput;

    @FindBy(xpath = "//input[@type='checkbox']")
    private WebElement approvalCheckbox;

    @FindBy(xpath = "//button[contains(@class,'btn-success')]")
    private WebElement approveButton;

    @FindBy(xpath = "//button[contains(@class,'btn-brand')]")
    private WebElement confirmButton;

    public AssetImprovementApprovalPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Asset Improvement approval dashboard (Request Dashboard, then Improvement tab).
     * @return this page instance for chaining.
     */
    public AssetImprovementApprovalPage navigateToDashboard() {
    	driver.navigate().refresh(); // Ensure we start from a clean state
   
       
        safeClick(tangibleTab, "Menu Label");
        safeClick(requestDashboardLink, "Request Dashboard");
        

        try {
            String current = driver.getCurrentUrl();
            String base = current.contains("#") ? current.substring(0, current.indexOf("#")) : current;
            driver.get(base + "#/tangible-asset-dashboard");
            waitFor(Duration.ofSeconds(2));
        } catch (Exception e) {
            logInfo("Direct dashboard navigation skipped: " + e.getMessage());
        }

        waitFor(Duration.ofSeconds(4));
        WebDriverWait dashboardWait = new WebDriverWait(driver, Duration.ofSeconds(20));
        dashboardWait.until(ExpectedConditions.or(
                ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class,'nav-link') and contains(.,'Improvement')]")),
                ExpectedConditions.elementToBeClickable(By.xpath("(//input[@placeholder='Search here'])[1]"))
        ));
        waitFor(Duration.ofSeconds(1));

        try {
            waitForElementToBeVisible(improvementTab, "Improvement Tab");
            safeClick(improvementTab, "Improvement Tab");
            waitFor(Duration.ofSeconds(1));
        } catch (Exception e) {
            logInfo("Improvement tab not found or not needed, continuing.");
        }
        return this;
    }

    /**
     * Searches for the improvement request by ID and performs approval.
     * @param requestId The request ID from the maker.
     * @return this page instance for chaining.
     */
    public AssetImprovementApprovalPage approveImprovementRequest(String requestId) {
        waitForElementToBeVisible(searchInput, "Search Input");
        safeClearAndSendKeys(searchInput, requestId, "Search Input");

        waitForElementToBeClickable(approvalCheckbox, "Approval Checkbox");
        if (!approvalCheckbox.isSelected()) {
            safeClick(approvalCheckbox, "Approval Checkbox");
        }

        safeClick(approveButton, "Approve Button");
        waitForElementToBeClickable(confirmButton, "Confirm Button");
        safeClick(confirmButton, "Confirm Button");

        waitForToast(SUCCESS_TOAST_MESSAGE);
        logInfo("Successfully approved Improvement Request ID: " + requestId);
        return this;
    }
}
