package com.hospitronicbio.college.pages;

import com.hospitronicbio.college.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {

    private static final By LOGIN_TITLE = By.cssSelector("h1.login-title");
    private static final By EMAIL_INPUT = By.id("ca-login-email");
    private static final By PASSWORD_INPUT = By.id("ca-login-password");
    private static final By FILL_CREDENTIALS_BTN = By.xpath("//button[normalize-space()='Fill Credentials']");
    private static final By PASSWORD_TOGGLE_BTN = By.cssSelector("button.password-toggle-btn");
    private static final By KEEP_SIGNED_IN_CHECKBOX = By.cssSelector(".checkbox-custom-label input[type='checkbox']");
    private static final By SIGN_IN_BTN = By.cssSelector("button.login-submit-btn");
    private static final By ERROR_ALERT = By.cssSelector(".login-error-alert");

    private static final By FORGOT_PASSWORD_LINK = By.cssSelector("button.forgot-pass-link");
    private static final By FORGOT_MODAL = By.cssSelector(".modal.forgot-modal");
    private static final By FORGOT_CANCEL_BTN = By.xpath("//div[contains(@class,'forgot-modal')]//button[normalize-space()='Cancel']");

    private static final By SIDEBAR = By.cssSelector(".sidebar");
    private static final By LOGOUT_CONFIRM_BTN = By.xpath("//div[contains(@class,'modal')]//button[contains(@class,'btn-danger') and contains(.,'Log Out')]");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        driver.get(ConfigReader.get("base.url"));
        wait.until(d -> isDisplayed(LOGIN_TITLE) || isDisplayed(SIDEBAR));
        return this;
    }

    public boolean isAtLoginPage() {
        return isDisplayed(LOGIN_TITLE) && isDisplayed(EMAIL_INPUT);
    }

    public boolean isLoggedIn() {
        return isDisplayed(SIDEBAR);
    }

    public void clickFillCredentials() {
        safeClick(FILL_CREDENTIALS_BTN);
    }

    public void togglePasswordVisibility() {
        safeClick(PASSWORD_TOGGLE_BTN);
    }

    public String getPasswordInputType() {
        return waitForVisible(PASSWORD_INPUT).getAttribute("type");
    }

    public void openAndCloseForgotPasswordModal() {
        safeClick(FORGOT_PASSWORD_LINK);
        waitForVisible(FORGOT_MODAL);
        safeClick(FORGOT_CANCEL_BTN);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(FORGOT_MODAL));
    }

    public void login(String email, String password, boolean keepSignedIn) {
        if (!isDisplayed(LOGIN_TITLE) && isLoggedIn()) {
            dismissProfileStatusModalIfPresent();
            return;
        }
        typeText(EMAIL_INPUT, email);
        typeText(PASSWORD_INPUT, password);

        var checkbox = driver.findElement(KEEP_SIGNED_IN_CHECKBOX);
        if (checkbox.isSelected() != keepSignedIn) {
            safeClick(By.cssSelector(".checkbox-custom-label"));
        }

        safeClick(SIGN_IN_BTN);
        wait.until(ExpectedConditions.visibilityOfElementLocated(SIDEBAR));
        dismissProfileStatusModalIfPresent();
    }

    public void loginWithConfiguredCredentials() {
        if (isLoggedIn()) {
            dismissProfileStatusModalIfPresent();
            return;
        }
        if (ConfigReader.getBoolean("use.fill.credentials.button", false) && isDisplayed(FILL_CREDENTIALS_BTN)) {
            clickFillCredentials();
            safeClick(SIGN_IN_BTN);
            wait.until(ExpectedConditions.visibilityOfElementLocated(SIDEBAR));
            dismissProfileStatusModalIfPresent();
        } else {
            login(
                    ConfigReader.get("admin.email"),
                    ConfigReader.get("admin.password"),
                    ConfigReader.getBoolean("keep.signed.in", true)
            );
        }
    }

    public String attemptInvalidLogin(String email, String password) {
        typeText(EMAIL_INPUT, email);
        typeText(PASSWORD_INPUT, password);
        safeClick(SIGN_IN_BTN);
        return waitForVisible(ERROR_ALERT).getText();
    }

    public void logoutIfAuthenticated() {
        if (!isLoggedIn()) {
            return;
        }
        closeAnyOpenModal();
        SidebarComponent sidebar = new SidebarComponent(driver);
        sidebar.clickLogout();
        try {
            waitForVisible(LOGOUT_CONFIRM_BTN);
            safeClick(LOGOUT_CONFIRM_BTN);
            wait.until(ExpectedConditions.visibilityOfElementLocated(LOGIN_TITLE));
        } catch (TimeoutException e) {
            throw new AssertionError("Logout confirmation modal or login screen did not appear", e);
        }
    }
}
