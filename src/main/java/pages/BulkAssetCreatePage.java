package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

public class BulkAssetCreatePage extends AbstractComponent {

    private static final String SUCCESS_MESSAGE = "Number Of Asset Requests Created Successfully";
    private static final String REQUEST_ID_DELIMITER = "Successfully:";

    // Navigation Locators
    @FindBy(xpath = "//span[@class='ps-menu-label css-12w9als']")
    private WebElement menuLabel;

    @FindBy(xpath = "//div[@class='ps-submenu-content ps-open css-18unl23']//span[@class='ps-menu-label css-12w9als'][1]")
    private WebElement submenuLabel;
    
    @FindBy(id = "bulkAssetCreationType")
    private WebElement bulkAssetCreationRadioButton;

    // Form Field Locators
    @FindBy(id = "locationSearch-input-val")
    private WebElement locationInput;

    @FindBy(id = "employeeSearch-input-val")
    private WebElement empInput;

    @FindBy(id = "input-productSelection")
    private WebElement productInput;

    @FindBy(id = "input-barcodeSelection")
    private WebElement barcodeInput;

    @FindBy(xpath = "//button[@class='w-50 btn-success btn btn-primary']")
    private WebElement addButton;

    @FindBy(id = "assert_checkbox")
    private WebElement assertCheckbox;
    
    @FindBy(id = "readyToUseDate")
    private WebElement readyToUseDateInput;
    
    @FindBy(id = "postingDate")
    private WebElement postingDateInput;

    @FindBy(id = "segment")
    private WebElement segmentInput;

    @FindBy(id = "formSubmitButton")
    private WebElement formSubmitButton;

    @FindBy(xpath = "//button[text()='Proceed']")
    private WebElement submitButton;
    
    @FindBy(xpath = "(//div[@class='text-end '])[1]")
    private WebElement grossBlockField;

    public BulkAssetCreatePage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Bulk Asset Creation section.
     */
    public BulkAssetCreatePage navigateToBulkCreation() {
        safeClick(menuLabel, "Menu Label");
        safeClick(submenuLabel, "Submenu Label");
        safeClick(bulkAssetCreationRadioButton, "Bulk Asset Creation Radio Button");
        return this;
    }

    /**
     * Step 1: Fill basic details and add multiple barcodes.
     */
    public BulkAssetCreatePage fillBasicDetailsAndBarcodes(String locationID, String empID, String iaProductID, String barcode) {
        selectFromAutocomplete(locationInput, locationID);
        selectFromAutocomplete(empInput, empID);
        selectFromAutocomplete(productInput, iaProductID);

        // Standardized loop for bulk barcodes
        for (int i = 0; i < 2; i++) {
            selectFromAutocomplete(barcodeInput, barcode);
            safeClick(addButton, "Add Button");
            logInfo("Added barcode instance: " + (i + 1));
        }

        safeClick(assertCheckbox, "Assert Checkbox");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }

    /**
     * Fills dates and segment, then submits the current step (ready for final submit).
     * @param segment Segment value.
     * @param readyDate Ready to use date.
     * @param postingDate Posting date.
     * @return this page instance for chaining.
     */
    public BulkAssetCreatePage fillDatesAndSegment(String segment, String readyDate, String postingDate) {
        setJSDate(readyToUseDateInput, readyDate);
        setJSDate(postingDateInput, postingDate);
        selectFromAutocomplete(segmentInput, segment);
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }

    /**
     * Submits the bulk asset form and captures the Request ID from the success toast.
     * @return The captured request ID.
     */
    public String submitAndCaptureID() {
        waitForElementToBeClickable(submitButton, "Submit Button");
        safeClick(submitButton, "Submit Button");
        waitForToast(SUCCESS_MESSAGE);
        String toastText = getToastMessage(SUCCESS_MESSAGE);
        return extractRequestId(toastText);
    }

    private String extractRequestId(String toastText) {
        if (toastText != null && toastText.contains(REQUEST_ID_DELIMITER)) {
            String[] parts = toastText.split(REQUEST_ID_DELIMITER);
            if (parts.length > 1) {
                String reqId = parts[1].trim();
                logInfo("Extracted Bulk Request ID: " + reqId);
                return reqId;
            }
        }
        return "NOT_FOUND";
    }

   
}