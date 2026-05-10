package pages;

import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import abstractcomponent.AbstractComponent;

public class AssetCreatePage extends AbstractComponent {

    // Navigation Locators
    @FindBy(xpath = "//a[@title='Tangible Asset']")
    private WebElement tangibleTab;

    @FindBy(xpath = "//a[@href='./#/tangible-asset-creation']")
    private WebElement tangibleCreationTab;

    // Form Field Locators
    @FindBy(id = "locationSearch-input-val")
    private WebElement locationInput;

    @FindBy(id = "employeeSearch-input-val")
    private WebElement empInput;

    @FindBy(id = "input-productSelection")
    private WebElement iaProductInput;

    @FindBy(id = "input-barcodeSelection")
    private WebElement barcodeInput;

    @FindBy(xpath = "//button[@class='w-50 btn-success btn btn-primary']")
    private WebElement addButton;

    @FindBy(id = "assert_checkbox")
    private WebElement assertCheckbox;

    @FindBy(xpath = "//div[@class='d-flex flex-row-reverse gap-3']")
    private WebElement flexRowReverse;
    
    @FindBy(id = "readyToUseDate")
    private WebElement readyToUseDateInput;
    
    @FindBy(id = "postingDate")
    private WebElement postingDateInput;

    @FindBy(id = "segment")
    private WebElement segmentInput;
    
    @FindBy(id="input-consumableSelection")
    private WebElement iacProductInput;
    
    @FindBy(id="input-batchBarcodeSelection")
    private WebElement iacBatchInput;
    
    @FindBy(id="consumeQuantity")
    private WebElement iacConsumeQuantityInput;
    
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

    public AssetCreatePage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigates to the Tangible Asset Creation section.
     */
    public AssetCreatePage navigateToAssetCreation() {
    	refreshPage();
        safeClick(tangibleTab, "Tangible Tab");
        safeClick(tangibleCreationTab, "Creation Tab");
        return this;
    }
    
    /**
     * Step 1: Fills basic asset details and clicks add.
     */
    public AssetCreatePage creationStepOne(String locationID, String empID, String iaProductID, String barcode) {
        selectFromAutocomplete(locationInput, locationID);
        if (empID != null && !empID.isEmpty()) {
          
            
         selectFromAutocomplete(empInput, empID);
        }
        selectFromAutocomplete(iaProductInput, iaProductID);
        selectFromAutocomplete(barcodeInput, barcode);
        
        safeClick(addButton, "Add Button");
        safeClick(assertCheckbox, "Assert Checkbox");
        safeClick(flexRowReverse, "Flex Row Reverse");
        return this;
    }
    
    /**
     * Step 2: Sets dates and segment.
     */
    public AssetCreatePage creationStepTwo(String readyToUseDate, String postingDate, String segment) {
        setJSDate(readyToUseDateInput, readyToUseDate);
        setJSDate(postingDateInput, postingDate);

        selectFromAutocomplete(segmentInput, segment);
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }
    
    /**
     * Step 3: Fills consumable details.
     */
    public AssetCreatePage creationStepThree(String iacProductID, String iacBatchName , String consumeQty) {
        selectFromAutocomplete(iacProductInput, iacProductID);
        selectFromAutocomplete(iacBatchInput, iacBatchName);

        safeSendKeys(iacConsumeQuantityInput, consumeQty, "Consume Quantity");
        safeClick(addButton, "Add Button");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }
    
    /**
     * Step 4: Fills service information.
     */
    public AssetCreatePage creationStepFour(String serviceID, String orderNumber, String serviceQty) {
        selectFromAutocomplete(serviceInput, serviceID);
        selectFromAutocomplete(orderNumberInput, orderNumber);
        
        safeSendKeys(consumeQuantityInput, serviceQty, "Consume Quantity");
        safeClick(addButton, "Add Button");
        safeClick(formSubmitButton, "Form Submit Button");
        return this;
    }
    
    /**
     * Step 5: Final review and submission.
     */
    public String assetStepFiveReviewAndCreation() {
        // Uses the newly added safeGetText method
        //String grossBlockValue = safeGetText(grossBlockField, "Gross Block Field");
        //logInfo("Captured UI Gross Block Value: " + grossBlockValue);

        safeClick(formSubmitButton, "Form Submit Button");
        
        // Handling the confirmation modal
        waitForElementToBeClickable(confirmButton, "Confirm Button");
        safeClick(confirmButton, "Confirm Button");
        
        waitForToast("Asset Request Created Successfully");
        return extractRequestId(getToastMessage("Asset Request Created Successfully"));
    }

    private String extractRequestId(String toastText) {
        String[] parts = toastText.split("RequestId:");
        return (parts.length > 1) ? parts[1].trim() : "NOT_FOUND";
    }

    /**
     * Fills the full asset creation form (used by SmokeAssetManagement and similar flows).
     * Chains creationStepOne through assetStepFiveReviewAndCreation.
     */
    public String fillAssetForm(String locationID, String empID, String iaProductID, String barcode,
                                String readyToUseDate, String postingDate, String segment,
                                String iacProductID, String iacBatchName, String iacConsumeQty,
                                String serviceID, String orderNumber, String serviceQty) {
        navigateToAssetCreation();
        creationStepOne(locationID, empID, iaProductID, barcode);
        creationStepTwo(readyToUseDate, postingDate, segment);
        creationStepThree(iacProductID, iacBatchName, iacConsumeQty);
        creationStepFour(serviceID, orderNumber, serviceQty);
        return assetStepFiveReviewAndCreation();
    }
}