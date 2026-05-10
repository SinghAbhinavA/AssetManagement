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

public class AssetImprovementPage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Asset Improvement Request Created Successfully";
    private static final String REQUEST_ID_DELIMITER = "Successfully:";

    // Navigation Locators
    @FindBy(xpath = "//span[@class='ps-menu-label css-12w9als']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@title='Register']")
    private WebElement submenuLabel;

    @FindBy(xpath = "(//input[@placeholder='Search here'])[1]")
    private WebElement searchInput;

    @FindBy(xpath = "//*[name()='svg']//*[name()='g' and @id='asset-improvement-icn-16']")
    private WebElement assetImprovementIcon;

    // Form Field Locators
    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[1]")
    private WebElement nameInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[2]")
    private WebElement barcodeInput;

    @FindBy(xpath = "//button[contains(@class,'btn-success')]")
    private WebElement addButton;

    @FindBy(id = "assert_checkbox")
    private WebElement assertCheckbox;

    @FindBy(xpath = "//div[@class='d-flex flex-row-reverse gap-3']")
    private WebElement proceedButton;

    @FindBy(id = "improvementDate")
    private WebElement improvementDateInput;

    @FindBy(id = "postingDate")
    private WebElement postingDateInput;

    @FindBy(xpath = "//input[@id='input-dataListTypeAhead']")
    private WebElement improvementTypeInput;

    @FindBy(id = "assetLifeEnhancemetDays")
    private WebElement assetLifeEnhancementInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[1]")
    private WebElement iacProductInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[2]")
    private WebElement iacBatchInput;

    @FindBy(id = "consumeQuantity")
    private WebElement consumeQuantityInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[1]")
    private WebElement serviceInput;

    @FindBy(xpath = "(//input[@id='input-dataListTypeAhead'])[2]")
    private WebElement orderNumberInput;

    @FindBy(id = "formSubmitButton")
    private WebElement formSubmitButton;

    @FindBy(xpath = "(//button[contains(@class,'btn-brand')])[2]")
    private WebElement finalSubmitButton;

    public AssetImprovementPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Asset Improvement creation page for the given asset.
     * @param assetCode Asset code to search and open improvement for.
     * @return this page instance for chaining.
     */
    public AssetImprovementPage navigateToAssetImprovement(String assetCode) {
        safeClick(menuLabel, "Menu Label");
        safeClick(submenuLabel, "Submenu Label");
        safeClearAndSendKeys(searchInput, assetCode, "Search Input");
        WebElement icon = getAssetImprovementIconElement();
        scrollAndClickIcon(icon, "Asset Improvement Icon");
        return this;
    }

    /**
     * Fills the asset improvement form (product and barcode), adds row and proceeds.
     * @param productID Product ID for the improvement.
     * @param barcodeID Barcode ID.
     * @return this page instance for chaining.
     */
    public AssetImprovementPage fillAssetImprovementForm(String productID, String barcodeID) {
        waitForElementToBeVisible(nameInput, "Name Input");
        selectFromAutocomplete(nameInput, productID);
        selectFromAutocomplete(barcodeInput, barcodeID);
        safeClick(addButton, "Add Button");
        safeClick(assertCheckbox, "Assert Checkbox");
        safeClick(proceedButton, "Proceed Button");
        return this;
    }

    /**
     * Fills enhancement details: dates, improvement type, and optional enhancement days.
     * @param improvementDate Improvement date.
     * @param postingDate Posting date.
     * @param improvementFor Improvement type (e.g. "Enhance Performance" or "Enhance Asset Life").
     * @param enhancementDays Enhancement days (used when improvement type is "Enhance Asset Life").
     * @return this page instance for chaining.
     */
    public AssetImprovementPage fillEnhancementDetails(String improvementDate, String postingDate, String improvementFor, String enhancementDays) {
    	waitForElementToBeVisible(improvementDateInput, "Improvement Date Input");
        setJSDate(improvementDateInput, improvementDate);
        improvementDateInput.sendKeys(Keys.TAB);
        setJSDate(postingDateInput, postingDate);
        postingDateInput.sendKeys(Keys.TAB);
        waitForElementToBeVisible(improvementTypeInput, "Improvement Type Input");
        selectFromAutocomplete(improvementTypeInput, improvementFor);

        if (improvementFor != null && improvementFor.equalsIgnoreCase("Enhance Asset Life")) {
            waitForElementToBeClickable(assetLifeEnhancementInput, "Asset Life Enhancement Input");
            safeClearAndSendKeys(assetLifeEnhancementInput, enhancementDays, "Enhancement Days Input");
            assetLifeEnhancementInput.sendKeys(Keys.TAB);
        } else if (improvementFor != null && improvementFor.equalsIgnoreCase("Enhance Performance")) {
            if (assetLifeEnhancementInput.isEnabled()) {
                throw new RuntimeException("Enhancement Days textbox should be disabled for Enhance Performance");
            }
            logInfo("Enhancement Days textbox correctly disabled for Enhance Performance.");
        }
        improvementTypeInput.sendKeys(Keys.TAB);
        waitFor(Duration.ofMillis(800));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", formSubmitButton);
        waitFor(Duration.ofMillis(300));
        waitForElementToBeClickable(formSubmitButton, "Form Submit Button");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }

    /**
     * Fills consumable (IAC) details – product, batch, quantity – and submits step.
     * @param iacProductID IAC product ID.
     * @param iacBatchName IAC batch name.
     * @param consumeQty Consume quantity.
     * @return this page instance for chaining.
     */
    public AssetImprovementPage fillConsumableDetails(String iacProductID, String iacBatchName, String consumeQty) {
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
     * Fills service details – service, batch, quantity – and submits step.
     * @param serviceID Service ID.
     * @param serviceBatchId Service batch ID.
     * @param serviceQty Service quantity.
     * @return this page instance for chaining.
     */
    public AssetImprovementPage fillServiceDetails(String serviceID, String serviceBatchId, String serviceQty) {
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
     * Submits the improvement request and captures the Request ID from the success toast.
     * @return The captured request ID.
     */
    public String submitAndCaptureID() {
        safeClick(formSubmitButton, "Form Submit Button");
        waitForElementToBeClickable(finalSubmitButton, "Final Approval Button");
        safeClick(finalSubmitButton, "Final Approval Button");
        waitForToast(SUCCESS_MESSAGE);
        String toastText = getToastMessage(SUCCESS_MESSAGE);
        return extractRequestId(toastText);
    }

    private WebElement getAssetImprovementIconElement() {
        try {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//*[name()='svg']//*[name()='g' and @id='asset-improvement-icn-16']")));
        } catch (Exception e) {
            logInfo("SVG icon not found, trying img[@alt='Asset Improvement']");
            return wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//img[@alt='Asset Improvement']")));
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

    private String extractRequestId(String toastText) {
        if (toastText != null && toastText.contains(REQUEST_ID_DELIMITER)) {
            String id = toastText.split(REQUEST_ID_DELIMITER)[1].trim();
            logInfo("Improvement Request ID Captured: " + id);
            return id;
        }
        throw new RuntimeException("Could not extract Request ID from toast: " + toastText);
    }
}
