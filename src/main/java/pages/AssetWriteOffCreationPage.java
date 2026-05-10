package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

import java.io.File;

public class AssetWriteOffCreationPage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Asset Write-Off created successfully.";
    private static final String REQUEST_ID_DELIMITER = "RequestID:";

    // Navigation Locators
    @FindBy(xpath = "//span[contains(@class, 'ps-menu-label') and normalize-space()='Write-Off']")
    private WebElement menuLabel;

    @FindBy(xpath = "//a[@href='./#/asset-write-off-creation']")
    private WebElement creationMenu;

    // Form Field Locators
    @FindBy(id = "fromLocationSearch-input-val")
    private WebElement locationInput;

    @FindBy(id = "segment")
    private WebElement segmentInput;
    
    @FindBy(id = "postingDate")
    private WebElement postingDateInput;
    
    @FindBy(id="assetType")
    private WebElement assetTypeInput;
    
    @FindBy(xpath = "//input[@type='file']")
    private WebElement fileInput;
    
    @FindBy(id = "async-typeahead-input-val")
    private WebElement assetSearchInput;
    
    @FindBy(id = "barcode")
    private WebElement barcodeField;
    
    @FindBy(id = "input-dataListTypeAhead")
    private WebElement scrapInput;

    @FindBy(id = "scrapValue")
    private WebElement scrapValueInput;

    @FindBy(xpath = "//button[contains(@class, 'btn-success') and text()='Add']")
    private WebElement addButton;

    @FindBy(id = "formSubmitButton")
    private WebElement formSubmitButton;
 
    @FindBy(xpath = "(//button[@class='px-4 btn btn-brand btn-sm'])[2]")
    private WebElement confirmButton;

    public AssetWriteOffCreationPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Write-Off Creation page.
     */
    public AssetWriteOffCreationPage navigateToWriteOffCreation() {
        safeClick(menuLabel, "Write-Off Menu");
        safeClick(creationMenu, "Creation Submenu");
        return this;
    }

    /**
     * Fills the Header information including Location, Segment, and Date.
     */
    public AssetWriteOffCreationPage fillHeaderInformation(String locationID, String segment,String postingDate, String assetType) {
        selectFromAutocomplete(locationInput, locationID);
        selectFromAutocomplete(segmentInput, segment);
        
        setJSDate(postingDateInput, postingDate);

        selectFromAutocomplete(assetTypeInput, assetType);
        return this;
    }

    /**
     * Handles document upload with path validation.
     */
    public AssetWriteOffCreationPage uploadAttachment(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            throw new IllegalArgumentException("Valid file path required for Write-Off attachment");
        }

        File file = new File(filePath);
        if (!file.exists()) {
            throw new RuntimeException("Attachment file not found at: " + filePath);
        }

        // Use the visibility helper from AbstractComponent before sending keys
        retryOperation(() -> {
            makeElementVisible(fileInput, "File Input Hidden Field");
            fileInput.sendKeys(file.getAbsolutePath());
            return null;
        }, "Failed to upload file to hidden input");
        
        logInfo("Document uploaded: " + file.getName());
        return this;
    }

    /**
     * Adds the specific asset and scrap details to the write-off list.
     */
    public AssetWriteOffCreationPage addAssetDetails(String assetID, String scrapItem, String scrapValue) {
        selectFromAutocomplete(assetSearchInput, assetID);
        
        waitForElementToPopulate(barcodeField, "Barcode Field");
        logInfo("Barcode detected: " + barcodeField.getAttribute("value"));
        // Wait for the scrap item field to be ready (replaces Thread.sleep)
        waitForElementToBeVisible(scrapInput, "Scrap Item Dropdown");
        selectFromAutocomplete(scrapInput, scrapItem);
        
        safeSendKeys(scrapValueInput, scrapValue, "Scrap Value Amount");
        safeClick(addButton, "Add Asset Button");
        return this;
    }

    /**
     * Finalizes the form submission and extracts the Request ID.
     */
    public String submitAndCaptureID() {
        safeClick(formSubmitButton, "Submit Button");
        
        // Handle confirmation modal
        waitForElementToBeClickable(confirmButton, "Confirm Modal Button");
        safeClick(confirmButton, "Confirm Modal Button");

        // Wait for toast and return extracted ID
        waitForToast(SUCCESS_MESSAGE);
        String toastText = getToastMessage(SUCCESS_MESSAGE);
        
        return extractRequestId(toastText);
    }

    private String extractRequestId(String toastText) {
        String[] parts = toastText.split(REQUEST_ID_DELIMITER);
        if (parts.length > 1) {
            String id = parts[1].trim();
            logInfo("Write-Off Request ID Captured: " + id);
            return id;
        }
        throw new RuntimeException("Could not extract RequestID from toast: " + toastText);
    }

    /**
     * Full write-off flow (convenience for Smoke test). Prefer calling individual steps from test for flexibility.
     */
    public String fillWriteOffForm(String locationID, String segment, String assetType, String filePath,
            String assetID, String scrapItem, String scrapValue) {
        navigateToWriteOffCreation();
        fillHeaderInformation(locationID, segment, "2026-03-01", assetType);
        uploadAttachment(filePath);
        addAssetDetails(assetID, scrapItem, scrapValue);
        return submitAndCaptureID();
    }
}