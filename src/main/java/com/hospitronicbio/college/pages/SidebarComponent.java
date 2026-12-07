package com.hospitronicbio.college.pages;

import com.hospitronicbio.college.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

public class SidebarComponent extends BasePage {

    private static final By SIDEBAR_ROOT = By.cssSelector(".sidebar");
    private static final By LOGOUT_BTN = By.cssSelector(".sidebar-footer button[title='Log out']");

    public SidebarComponent(WebDriver driver) {
        super(driver);
    }

    private By sectionLocator(String sectionName) {
        return By.xpath("//div[contains(@class,'sidebar-nav')]//div[contains(@class,'nav-section-label')][.//span[normalize-space()='"
                + sectionName + "']]");
    }

    private By itemLocator(String itemLabel) {
        return By.xpath("//div[contains(@class,'sidebar-nav')]//div[contains(@class,'nav-item')][.//span[contains(@class,'nav-label') and normalize-space()='"
                + itemLabel + "']]");
    }

    public boolean isSidebarVisible() {
        return isDisplayed(SIDEBAR_ROOT);
    }

    /**
     * Expands the given accordion section (only if its target item is not already visible),
     * clicks the menu item, waits for URL hash update and module load completion.
     */
    public void navigateTo(String sectionName, String itemLabel, String expectedHash) {
        closeAnyOpenModal();
        dismissProfileStatusModalIfPresent();

        By targetItem = itemLocator(itemLabel);
        List<WebElement> existing = driver.findElements(targetItem);
        if (existing.isEmpty() || !existing.get(0).isDisplayed()) {
            By section = sectionLocator(sectionName);
            safeClick(section);
        }

        WebElement item = waitForClickable(targetItem);
        safeClick(item);

        if (expectedHash != null && !expectedHash.isBlank()) {
            String normalized = expectedHash.startsWith("#") ? expectedHash : "#" + expectedHash;
            wait.until(d -> getCurrentHash().equalsIgnoreCase(normalized)
                    || getCurrentHash().toLowerCase().startsWith(normalized.toLowerCase() + "?"));
        }

        
        waitForModuleLoaded();
    }

    public void navigateByHash(String hash) {
        closeAnyOpenModal();
        String normalized = hash.startsWith("#") ? hash : "#" + hash;
        String baseUrl = ConfigReader.get("base.url");
        if (!baseUrl.endsWith("/")) {
            baseUrl += "/";
        }
        driver.get(baseUrl + normalized);
        wait.until(d -> getCurrentHash().toLowerCase().startsWith(normalized.toLowerCase()));
        waitForModuleLoaded();
    }

    public void clickLogout() {
        safeClick(LOGOUT_BTN);
    }
}
