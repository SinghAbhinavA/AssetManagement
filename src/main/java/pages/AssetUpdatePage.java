package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import abstractcomponent.AbstractComponent;

import java.time.Duration;

public class AssetUpdatePage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Asset Costupdate Request Created Successfully";
    private static final String REQUEST_ID_DELIMITER = "RequestId:";

    // Navigation Locators
    @FindBy(xpath = "//span[@class='ps-menu-label css-12w9als']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@title='Register']")
    private WebElement submenuLabel;

    @FindBy(xpath = "(//input[@placeholder='Search here'])[18]")
    private WebElement locationInput;

    // Form Field Locators
    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement searchInput;

    @FindBy(xpath = "//*[name()='g' and @id='cost-update-icn-16']")
    private WebElement costUpdateButton;

    @FindBy(id = "formSubmitButton")
    private WebElement formSubmitButton;

    @FindBy(id = "postingDate")
    private WebElement postingDateInput;

    // Step 3 - same IDs as AssetCreatePage (consumable selection)
    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[1]")
    private WebElement iacProductInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[2]")
    private WebElement iacBatchInput;

    @FindBy(id = "consumeQuantity")
    private WebElement consumeQuantityInput;

    // Step 4 - same IDs as AssetCreatePage (service selection)
    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[1]")
    private WebElement serviceInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[2]")
    private WebElement orderNumberInput;

    @FindBy(xpath = "//button[@class='w-50 btn-success btn btn-primary']")
    private WebElement addButton;

    @FindBy(xpath = "(//button[@class='px-4 btn btn-brand btn-sm'])[2]")
    private WebElement confirmButton;

    @FindBy(xpath = "(//div[@class='text-end '])[1]")
    private WebElement grossBlockField;

    @FindBy(xpath = "//p[@class='mb-0 font-weight-bold font-12 text-ellipse-name']")
    private WebElement profileLink;

    @FindBy(linkText = "Logout")
    private WebElement logoutLink;

    String locationValue = "INTGHYDNS010";

    public AssetUpdatePage(WebDriver driver) {
        super(driver);
    }

    public AssetUpdatePage navigateToCostUpdate(String assetCode) {
        safeClick(menuLabel, "Menu Label");
        safeClick(submenuLabel, "Submenu Label");
        waitForElementToBeVisible(locationInput, "Location Input");
        safeClearAndSendKeys(locationInput, locationValue, "Location Input");
        waitFor(Duration.ofSeconds(1));
        waitForElementToBeVisible(searchInput, "Search Input");
        safeClearAndSendKeys(searchInput, assetCode, "Search Input");
        waitFor(Duration.ofSeconds(1));
        waitForElementToBeClickable(costUpdateButton, "Cost Update Button");
        WebElement icon = getAssetImprovementIconElement();
        scrollAndClickIcon(icon, "Cost Update Icon");

        waitFor(Duration.ofMillis(1000));
        waitForElementToBeClickable(formSubmitButton, "Form Submit Button");
        safeClick(formSubmitButton, "Initiate Cost Update Button");
        return this;
    }
          /**
     * Fills cost update enhancement details (posting date) and submits step.
     * @param postingDate Posting date for the cost update.
     * @return this page instance for chaining.
     */
    public AssetUpdatePage fillCostUpdateEnhancementDetails(String postingDate) {
        setJSDate(postingDateInput, postingDate);
        postingDateInput.sendKeys(Keys.TAB);
        waitForElementToBeClickable(formSubmitButton, "Form Submit Button");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }

    /**
     * Fills consumable (IAC) details and submits step.
     * @return this page instance for chaining.
     */
    public AssetUpdatePage fillConsumableDetails(String iacProductID, String iacBatchName, String consumeQty) {
        waitForElementToBeVisible(iacProductInput, "IAC Product Input");
        selectFromAutocomplete(iacProductInput, iacProductID);
        waitForElementToBeVisible(iacBatchInput, "IAC Batch Input");
        selectFromAutocomplete(iacBatchInput, iacBatchName);
        safeSendKeys(consumeQuantityInput, consumeQty, "Consume Quantity");
        safeClick(addButton, "Add Button");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }

    /**
     * Fills service details and submits step.
     * @return this page instance for chaining.
     */
    public AssetUpdatePage fillServiceDetails(String serviceID, String serviceBatchId, String serviceQty) {
        waitFor(Duration.ofSeconds(1));
        waitForElementToBeVisible(serviceInput, "Service Input");
        selectFromAutocomplete(serviceInput, serviceID);
        waitForElementToBeVisible(orderNumberInput, "Order Number Input");
        selectFromAutocomplete(orderNumberInput, serviceBatchId);
        safeSendKeys(consumeQuantityInput, serviceQty, "Consume Quantity");
        safeClick(addButton, "Add Button");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }

    /**
     * Submits the cost update and captures the Request ID from the success toast.
     * @return The captured request ID.
     */
    public String submitAndCaptureID() {
        String grossBlockValue = safeGetText(grossBlockField, "Gross Block Field");
        logInfo("Captured UI Gross Block Value: " + grossBlockValue);
        safeClick(formSubmitButton, "Form Submit Button");
        waitForElementToBeClickable(confirmButton, "Confirm Button");
        safeClick(confirmButton, "Confirm Button");
        waitForToast(SUCCESS_MESSAGE);
        return extractRequestId(getToastMessage(SUCCESS_MESSAGE));
    }

    private String extractRequestId(String toastText) {
        if (toastText != null && toastText.contains(REQUEST_ID_DELIMITER)) {
            String[] parts = toastText.split(REQUEST_ID_DELIMITER);
            if (parts.length > 1) return parts[1].trim();
        }
        if (toastText != null && toastText.contains("Successfully:")) {
            String[] parts = toastText.split("Successfully:");
            if (parts.length > 1) return parts[1].trim();
        }
        throw new RuntimeException("Request ID not found in toast message: " + toastText);
    }

    /**
     * Full cost update flow (convenience). Prefer calling individual steps from test for flexibility.
     */
    public String assetCostUpdate(String assetCode, String postingDate, String serviceId, String serviceBatchId, String serviceQty,
                                 String iacProductID, String iacBatchName, String iacConsumeQty) {
        navigateToCostUpdate(assetCode)
            .fillCostUpdateEnhancementDetails(postingDate)
            .fillConsumableDetails(iacProductID, iacBatchName, iacConsumeQty)
            .fillServiceDetails(serviceId, serviceBatchId, serviceQty);
        return submitAndCaptureID();
    }

    private WebElement getAssetImprovementIconElement() {
        try {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//*[name()='path' and @id='Union_242']")));
        } catch (Exception e) {
            logInfo("SVG icon not found, trying img[@alt='Cost Update']");
            return wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//img[@alt='cost update']")));
        }
    }

    private void scrollAndClickIcon(WebElement icon, String elementName) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", icon);
        waitFor(Duration.ofMillis(300));
        ((JavascriptExecutor) driver).executeScript(
                "var e = document.createEvent('MouseEvents'); e.initMouseEvent('click', true, true, window, 0, 0, 0, 0, 0, false, false, false, false, 0, null); arguments[0].dispatchEvent(e);",
                icon);
        logInfo("Successfully clicked on: " + elementName);
    }
}