package com.hospitronicbio.college.base;

import com.hospitronicbio.college.driver.DriverManager;
import com.hospitronicbio.college.listeners.AutomationReportListener;
import com.hospitronicbio.college.pages.BasePage;
import com.hospitronicbio.college.pages.LoginPage;
import com.hospitronicbio.college.pages.ModulePage;
import com.hospitronicbio.college.pages.SidebarComponent;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.*;

@Listeners(AutomationReportListener.class)
public abstract class BaseTest {

    protected WebDriver driver;
    protected LoginPage loginPage;
    protected SidebarComponent sidebar;
    protected ModulePage modulePage;

    @BeforeSuite(alwaysRun = true)
    public void beforeSuite() {
        DriverManager.initDriver();
    }

    @BeforeClass(alwaysRun = true)
    public void beforeClass() {
        DriverManager.initDriver();
        driver = DriverManager.getDriver();
        loginPage = new LoginPage(driver);
        sidebar = new SidebarComponent(driver);
        modulePage = new ModulePage(driver);

        if (requiresAuthenticatedSession()) {
            loginPage.open();
            loginPage.loginWithConfiguredCredentials();
            Assert.assertTrue(sidebar.isSidebarVisible(), "Admin portal sidebar should be visible after login.");
        }
    }

    protected boolean requiresAuthenticatedSession() {
        return true;
    }

    @AfterMethod(alwaysRun = true)
    public void cleanupAfterMethod() {
        if (driver != null) {
            new BasePage(driver).closeAnyOpenModal();
        }
    }

    @AfterSuite(alwaysRun = true)
    public void afterSuite() {
        DriverManager.quitDriver();
    }

    protected void navigateAndVerifyModule(String section, String itemLabel, String hash, String... headingKeywords) {
        sidebar.navigateTo(section, itemLabel, hash);
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(),
                "Page should not display 403 or fatal error on " + itemLabel);
        Assert.assertTrue(modulePage.hasHeadingMatching(headingKeywords),
                "Expected heading matching one of keywords for " + itemLabel + " but got: " + modulePage.getPageHeadingText());
    }
}
