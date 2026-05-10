package pages;

import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import abstractcomponent.AbstractComponent;

import java.io.File;
import java.time.Duration;

public class AssetSaleOrderCreationPage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Asset sale order created successfully";
    private static final String ORDER_NUMBER_DELIMITER = "Order Number:";

    // Navigation Locators
    @FindBy(xpath = "//span[contains(@class, 'ps-menu-label') and normalize-space()='Sale Order']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@href='./#/asset-sale-creation']")
    private WebElement creationMenu;

    // Form Field Locators
    @FindBy(id = "input-stateSelection") 
    private WebElement stateInput;

    @FindBy(id = "billingLocation-input-val") 
    private WebElement locationInput;

    @FindBy(id = "segment")
    private WebElement segmentInput;
    
    @FindBy(id = "postingDate")
    private WebElement postingDateInput;

    @FindBy(id = "referenceNo") 
    private WebElement referenceNoInput;

    @FindBy(id="assetType")
    private WebElement assetTypeInput;

    @FindBy(id = "accountType")
    private WebElement accountTypeInput;

    @FindBy(linkText = "Partner")
    private WebElement partnerOption;

    @FindBy(id = "partnerSearch-input-val") 
    private WebElement partnerInput;
    
    @FindBy(id = "barcode")
    private WebElement barcodeField;
    
    @FindBy(id = "tdsGroup")
    private WebElement tdsGroupInput;

    @FindBy(id = "input-profileSelection") 
    private WebElement profileInput;

    @FindBy(xpath = "//input[@type='file']")
    private WebElement fileInput;

    @FindBy(id = "async-typeahead-input-val")
    private WebElement assetSearchInput;

    @FindBy(id = "otherCharges") 
    private WebElement otherChargesInput;

    @FindBy(xpath = "//button[contains(@class, 'btn-success') and text()='Add']") 
    private WebElement addButton;

    @FindBy(id = "invoiceDiscount")
    private WebElement invoiceDiscountInput;

    @FindBy(id = "invoiceOtherCharges") 
    private WebElement invoiceOtherChargesInput;

    @FindBy(id = "formSubmitButton") 
    private WebElement formSubmitButton;

    @FindBy(xpath = "(//button[@class='px-4 btn btn-brand btn-sm'])[2]")
    private WebElement confirmButton;

    @FindBy(xpath = "(//p[contains(@class, 'mb-0') and contains(@class, 'font-14')])[21]") 
    private WebElement invoiceValueElement;

    public AssetSaleOrderCreationPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Asset Sale Order Creation page.
     */
    public AssetSaleOrderCreationPage navigateToSaleOrderCreation() {
    	refreshPage();
        safeClick(menuLabel, "Sale Order Menu");
        safeClick(creationMenu, "Creation Submenu");
        return this;
    }

    /**
     * Step 1: Fills the header/basic information.
     */
    public AssetSaleOrderCreationPage fillBasicInformation(String stateCode, String locationID, String segment, String postingDate,String refNo ,String assetType) {
        selectFromAutocomplete(stateInput, stateCode);
        selectFromAutocomplete(locationInput, locationID);
        selectFromAutocomplete(segmentInput, segment);
     // Set posting date
        //actions.sendKeys(Keys.TAB, "01").perform();
        setJSDate(postingDateInput, postingDate);
        postingDateInput.sendKeys(Keys.TAB); // Ensure date is registered
        safeClearAndSendKeys(referenceNoInput, refNo, "Reference Number");
        selectFromAutocomplete(assetTypeInput, assetType);

        return this;
    }

    /**
     * Step 2: Fills the Asset Type and Partner details.
     * @throws InterruptedException 
     */
    public AssetSaleOrderCreationPage fillPartnerDetails(String accountType ,String partnerID, String postingProfile) throws InterruptedException {
        
        // Handling the custom Account Type dropdown
        selectFromAutocomplete(accountTypeInput, accountType);
               
        selectFromAutocomplete(partnerInput, partnerID);
       
        logInfo("Partner detected: " + partnerInput.getAttribute("value"));
        
        waitForElementToBeVisible(tdsGroupInput, "TDS Group Input");
       
        logInfo("TDS Group auto-filled: " + tdsGroupInput.getAttribute("value"));
        safeClick(profileInput, "Posting Profile Input");
        
        
       selectPostingProfile(postingProfile); // Using partnerID to select profile for better reliability
     logInfo("Posting Profile selected: " + profileInput.getAttribute("value"));
        
      
      
        
        return this;
    }

   

	/**
     * Step 3: Handles file attachment.
     */
    public AssetSaleOrderCreationPage uploadAttachment(String filePath) {
        if (filePath != null && !filePath.isEmpty()) {
            File file = new File(filePath);
            makeElementVisible(fileInput, "Hidden File Input");
            fileInput.sendKeys(file.getAbsolutePath());
            logInfo("File uploaded: " + file.getName());
        }
        return this;
    }

    /**
     * Step 4: Adds the asset to the sale order.
     * @throws InterruptedException 
     */
    public AssetSaleOrderCreationPage addAsset(String assetID) throws InterruptedException {
        selectFromAutocomplete(assetSearchInput, assetID);
        logInfo("Asset selected: " + assetSearchInput.getAttribute("value"));

        // Wait until barcode is auto populated
        wait.until(ExpectedConditions.attributeToBeNotEmpty(barcodeField, "value"));

        logInfo("Barcode detected: " + barcodeField.getAttribute("value"));
        return this;
    }
    
    public AssetSaleOrderCreationPage enterOtherCharges(String otherCharges) {
        if (otherCharges != null && !otherCharges.isEmpty()) {
            safeSendKeys(otherChargesInput, otherCharges, "Line Item Other Charges");
            actions.sendKeys(Keys.TAB).perform();
        }
        
        waitForElementToBeClickable(addButton, "Add Button");
        safeClick(addButton, "Add Button");
        
        return this;
    }

    /**
     * Enters invoice-level discount and other charges (optional). Call before submitAndCaptureID().
     * @param disc Invoice discount (may be null or empty).
     * @param extraCharges Invoice other charges (may be null or empty).
     * @return this page instance for chaining.
     */
    public AssetSaleOrderCreationPage enterInvoiceAdjustments(String disc, String extraCharges) {
        if (disc != null && !disc.isEmpty()) {
            safeSendKeys(invoiceDiscountInput, disc, "Invoice Discount");
            actions.sendKeys(Keys.TAB).perform();
        }
        if (extraCharges != null && !extraCharges.isEmpty()) {
            safeSendKeys(invoiceOtherChargesInput, extraCharges, "Invoice Other Charges");
            actions.sendKeys(Keys.TAB).perform();
        }
        logInfo("Calculated Invoice Value: " + safeGetText(invoiceValueElement, "Invoice Total"));
        return this;
    }

    /**
     * Submits the sale order and captures the Order Number from the success toast.
     * @return The captured order number.
     */
    public String submitAndCaptureID() {
        safeClick(formSubmitButton, "Submit Button");
        waitForElementToBeClickable(confirmButton, "Confirm Button");
        waitFor(Duration.ofSeconds(1)); // Short wait to ensure modal is fully ready
        safeClick(confirmButton, "Confirm Button");
        waitForToast(SUCCESS_MESSAGE);
        String toastText = getToastMessage(SUCCESS_MESSAGE);
        return extractOrderNumber(toastText);
    }

    /**
     * @deprecated Prefer {@link #enterInvoiceAdjustments(String, String)} and {@link #submitAndCaptureID()} from test.
     */
    public String submitSaleOrder(String disc, String extraCharges) {
        enterInvoiceAdjustments(disc, extraCharges);
        return submitAndCaptureID();
    }
    public void selectPostingProfile(String postingProfile) {

        int attempts = 0;

        while (attempts < 3) {
            selectFromAutocomplete(profileInput, postingProfile);

            waitForElementToBeVisible(profileInput, "Profile Input");

            String selectedValue = profileInput.getAttribute("value");

            if (selectedValue != null && selectedValue.contains(postingProfile)) {
                logInfo("Posting Profile selected successfully: " + selectedValue);
                return;
            }

            logInfo("Posting Profile refresh detected. Retrying...");
            attempts++;
        }

        throw new RuntimeException("Failed to select Posting Profile after retries");
    }

    private String extractOrderNumber(String toastText) {
        String[] parts = toastText.split(ORDER_NUMBER_DELIMITER);
        if (parts.length > 1) {
            String orderNum = parts[1].trim();
            logInfo("Extracted Order Number: " + orderNum);
            return orderNum;
        }
        throw new RuntimeException("Order number missing in toast: " + toastText);
    }

    /**
     * Fills the full sale order form (used by SmokeAssetManagement).
     */
    public String fillSaleOrderForm(String stateCode, String locationID, String segment,
                                    String refNoInput, String assetType,
                                    String accountType, String partnerID, String profileID,
                                    String filePath, String assetID, String otherCharges,
                                    String invoiceDiscount, String invoiceOtherCharges) {
        try {
            refreshPage();
            navigateToSaleOrderCreation();
            fillBasicInformation(stateCode, locationID, segment, "2026-01-01", refNoInput, assetType);
            fillPartnerDetails(accountType, partnerID, profileID);
            uploadAttachment(filePath);
            addAsset(assetID);
            enterOtherCharges(otherCharges != null ? otherCharges : "");
            enterInvoiceAdjustments(invoiceDiscount != null ? invoiceDiscount : "",
                    invoiceOtherCharges != null ? invoiceOtherCharges : "");
            return submitAndCaptureID();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Sale order form fill interrupted", e);
        }
    }
}