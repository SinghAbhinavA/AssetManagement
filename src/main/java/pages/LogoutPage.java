package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.testng.Assert;

import abstractcomponent.AbstractComponent;

public class LogoutPage extends AbstractComponent {

    @FindBy(xpath = "//p[@class='mb-0 font-weight-bold font-12 text-ellipse-name']")
    private WebElement profileMenu;

    @FindBy(linkText = "Logout")
    private WebElement logoutLink;

    public LogoutPage(WebDriver driver) {
        super(driver);
    }

    public void logout() {
        try {
            waitForElementToBeVisible(profileMenu, "Profile Menu");
            safeClick(profileMenu, "Profile Menu");
            waitForElementToBeClickable(logoutLink, "Logout Link");
            safeClick(logoutLink, "Logout Link");
        } catch (Exception e) {
            Assert.fail("Logout failed: " + e.getMessage());
        }
    }
}
