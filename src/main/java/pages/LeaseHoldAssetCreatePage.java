package pages;

import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

public class LeaseHoldAssetCreatePage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Asset Request Created Successfully";
    private static final String REQUEST_ID_DELIMITER = "RequestId:";

    // Navigation Locators
    @FindBy(xpath = "//span[text()='Leasehold Asset']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@href='./#/leasehold-asset-creation']")
    private WebElement submenuLabel;

    // Form Field Locators
    @FindBy(id = "locationSearch-input")
    private WebElement locationInput;

    @FindBy(id = "segment")
    private WebElement segmentInput;

    @FindBy(id="l1AssetClass")
    private WebElement l1AssetClassInput;

    @FindBy(id="l2AssetClass")
    private WebElement l2AssetClassInput;

    @FindBy(id="l3AssetClass")
    private WebElement l3AssetClassInput;

    @FindBy(id="assetDescriptionSuffix")
    private WebElement assetDescription;

    @FindBy(id="propertySft")
    private WebElement propertySftInput;

    @FindBy(xpath = "(//div[@role='gridcell' and @aria-colindex='7'])[1]")
    private WebElement consumeValueCell;

    @FindBy(xpath = "//button[@class='w-50 btn-success btn btn-primary']")
    private WebElement addButton;

    @FindBy(id = "assert_checkbox")
    private WebElement assertCheckbox;

    @FindBy(xpath = "//div[@class='d-flex flex-row-reverse gap-3']")
    private WebElement flexRowReverse;

    @FindBy(id = "formSubmitButton")
    private WebElement formSubmitButton;

    @FindBy(id = "input-serviceSelection")
    private WebElement serviceInput;

    @FindBy(id = "input-batchSelection")
    private WebElement orderNumberInput;

    @FindBy(id = "consumeQuantity")
    private WebElement consumeQuantityInput;

    @FindBy(xpath = "(//button[@class='px-4 btn btn-brand btn-sm'] )[2]")
    private WebElement confirmButton;

    @FindBy(xpath="(//div[@class='text-end '])[1]")
    private WebElement grossBlockField;

    public LeaseHoldAssetCreatePage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Leasehold Asset Creation page.
     * @return this page instance for chaining.
     */
    public LeaseHoldAssetCreatePage navigateToLeaseholdCreation() {
        safeClick(menuLabel, "Menu Label");
        safeClick(submenuLabel, "Submenu Label");
        logInfo("Navigated to leasehold asset creation page");
        return this;
    }

    /**
     * Fills basic asset info (location, segment, L1/L2/L3 class, description, property Sft) and submits step.
     * @return this page instance for chaining.
     */
    public LeaseHoldAssetCreatePage fillBasicAssetInfo(String locationID, String segment,
            String l1AssetClass, String l2AssetClass, String l3AssetClass, String assetDesc, String propertySft) {
        waitForElementToBeVisible(locationInput, "Location Input");
        selectFromAutocomplete(locationInput, locationID);
        waitForElementToBeVisible(segmentInput, "Segment Input");
        selectFromAutocomplete(segmentInput, segment);
        assertFieldValue(segmentInput, segment, "Segment");
        selectFromAutocomplete(l1AssetClassInput, l1AssetClass);
        assertFieldValue(l1AssetClassInput, l1AssetClass, "L1 Asset Class");
        selectFromAutocomplete(l2AssetClassInput, l2AssetClass);
        assertFieldValue(l2AssetClassInput, l2AssetClass, "L2 Asset Class");
        selectFromAutocomplete(l3AssetClassInput, l3AssetClass);
        assertFieldValue(l3AssetClassInput, l3AssetClass, "L3 Asset Class");
        actions.sendKeys(Keys.TAB).sendKeys(Keys.TAB).sendKeys("01").sendKeys("09").sendKeys(Keys.TAB)
                .sendKeys(Keys.TAB).sendKeys("01").perform();
        safeSendKeys(assetDescription, assetDesc, "Asset Description");
        safeSendKeys(propertySftInput, propertySft, "Property Sft");
        waitForElementToBeClickable(formSubmitButton, "Form Submit Button");
        safeClick(formSubmitButton, "Form Submit Button");
        logInfo("Basic asset information filled successfully");
        return this;
    }

    /**
     * Submits non-trade product (consume value) step.
     * @return this page instance for chaining.
     */
    public LeaseHoldAssetCreatePage submitNonTradeProduct() {
        String currentValue = consumeValueCell.getText();
        logInfo("Current Consume Value: " + currentValue);
        consumeValueCell.click();
        consumeValueCell.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        consumeValueCell.sendKeys("1");
        consumeValueCell.sendKeys(Keys.ENTER);
        safeClick(formSubmitButton, "Form Submit Button");
        waitForElementToBeClickable(formSubmitButton, "Form Submit Button");
        safeClick(formSubmitButton, "Form Submit Button");
        logInfo("First form submitted successfully");
        return this;
    }

    /**
     * Fills service information and prepares for final submit.
     * @return this page instance for chaining.
     */
    public LeaseHoldAssetCreatePage fillServiceInfo(String serviceID, String orderNumber, String serviceQty) {
        waitForElementToBeVisible(serviceInput, "Service Input");
        selectFromAutocomplete(serviceInput, serviceID);
        assertFieldValue(serviceInput, serviceID, "Service");
        selectFromAutocomplete(orderNumberInput, orderNumber);
        assertFieldValue(orderNumberInput, orderNumber, "Order Number");
        safeSendKeys(consumeQuantityInput, serviceQty, "Consume Quantity");
        logInfo("Service information filled successfully");
        return this;
    }

    /**
     * Submits the leasehold asset creation and captures the Request ID from the success toast.
     * @return The captured request ID.
     */
    public String submitAndCaptureID() {
        safeClick(addButton, "Add Button");
        safeClick(formSubmitButton, "Form Submit Button");
        String grossBlockValue = safeGetText(grossBlockField, "Gross Block Field");
        logInfo("UI Gross Block Value: " + grossBlockValue);
        safeClick(formSubmitButton, "Form Submit Button");
        safeClick(confirmButton, "Confirm Button");
        waitForToast(SUCCESS_MESSAGE);
        String toastText = getToastMessage(SUCCESS_MESSAGE);
        String requestId = extractRequestId(toastText);
        logInfo("Asset created successfully with Request ID: " + requestId);
        return requestId;
    }

    private String extractRequestId(String toastText) {
        if (toastText == null || toastText.trim().isEmpty()) {
            throw new IllegalArgumentException("Toast message cannot be null or empty");
        }
        if (toastText.contains(REQUEST_ID_DELIMITER)) {
            String[] parts = toastText.split(REQUEST_ID_DELIMITER);
            if (parts.length > 1) return parts[1].trim();
        }
        throw new RuntimeException("Request ID not found in toast message: " + toastText);
    }

    /**
     * Full form fill (convenience). Prefer calling individual steps from test for flexibility.
     */
    public String fillAssetForm(String locationID, String segment, String l1AssetClass, String l2AssetClass,
            String l3AssetClass, String assetDesc, String propertySft, String serviceID, String orderNumber, String serviceQty) {
        navigateToLeaseholdCreation()
            .fillBasicAssetInfo(locationID, segment, l1AssetClass, l2AssetClass, l3AssetClass, assetDesc, propertySft)
            .submitNonTradeProduct()
            .fillServiceInfo(serviceID, orderNumber, serviceQty);
        return submitAndCaptureID();
    }
}
