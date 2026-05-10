package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import abstractcomponent.AbstractComponent;


import java.time.Duration;

public class LoginPage extends AbstractComponent {

    // Form Field Locators
    @FindBy(id = "name")
    private WebElement usernameField;
    
    @FindBy(id = "password-input")
    private WebElement passwordField;
    
    @FindBy(id = "company")
    private WebElement companyDropdown;
    
    @FindBy(id = "loginSubmit")
    private WebElement loginButton;
    
    @FindBy(xpath = "//span[@id='credential.errors']")
    private WebElement errorMessage;
    
    @FindBy(xpath = "//span[@class='ps-menu-label css-12w9als']")
    private WebElement menuLabel;

    public LoginPage(WebDriver driver) {
        super(driver);  // This initializes the parent AbstractComponent
    }

    /**
     * Submits login (credentials + click) and returns immediately.
     * Caller is responsible for URL handling and waiting for dashboard.
     * Use for checker flow when post-login URL may be a static resource (e.g. SVG).
     */
    public void submitLoginOnly(String username, String password) {
        safeSendKeys(usernameField, username, "Username Field");
        safeSendKeys(passwordField, password, "Password Field");
        safeClick(companyDropdown, "Company Dropdown");
        new Select(companyDropdown).selectByIndex(1);
        safeClick(loginButton, "Login Button");
    }

    public void login(String username, String password) {
        // Using safeSendKeys from AbstractComponent
        safeSendKeys(usernameField, username, "Username Field");
        safeSendKeys(passwordField, password, "Password Field");
        
        // Using safeClick from AbstractComponent
        safeClick(companyDropdown, "Company Dropdown");
        new Select(companyDropdown).selectByIndex(1);
        safeClick(loginButton, "Login Button");
        logInfo("Current URL after login: " + driver.getCurrentUrl());


        // Wait for either dashboard or error (fast poll every 500ms for up to 30s – no long sub-waits)
        WebDriverWait loginWait = new WebDriverWait(driver, Duration.ofSeconds(30));
        try {
            loginWait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOf(menuLabel),
                    ExpectedConditions.visibilityOf(errorMessage)
            ));
        } catch (Exception e) {
            Assert.fail("Neither dashboard nor error message appeared after login attempt: " + e.getMessage());
        }

        if (menuLabel.isDisplayed()) {
            Assert.assertTrue(menuLabel.isDisplayed(), "Login successful, dashboard is visible.");
            logInfo("Login successful!");
        } else if (errorMessage.isDisplayed()) {
            String error = getErrorMessage();
            Assert.fail("Login failed: " + error);
        } else {
            Assert.fail("No feedback received after login attempt.");
        }
    }

    public String getErrorMessage() {
        waitForElementToBeVisible(errorMessage, "Error Message");
        return safeGetText(errorMessage, "Error Message");
    }
}