package com.hospitronicbio.college.pages;

import com.hospitronicbio.college.config.ConfigReader;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    public BasePage(WebDriver driver) {
        this.driver = driver;
        int waitSeconds = ConfigReader.getInt("explicit.wait.seconds", 20);
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(waitSeconds));
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected List<WebElement> findElements(By locator) {
        return driver.findElements(locator);
    }

    protected boolean isDisplayed(By locator) {
        try {
            List<WebElement> elements = driver.findElements(locator);
            return !elements.isEmpty() && elements.get(0).isDisplayed();
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    protected void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});", element);
    }

    protected void safeClick(By locator) {
        WebElement el = waitForClickable(locator);
        safeClick(el);
    }

    protected void safeClick(WebElement el) {
        scrollIntoView(el);
        try {
            el.click();
        } catch (ElementClickInterceptedException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    protected void typeText(By locator, String text) {
        WebElement el = waitForVisible(locator);
        scrollIntoView(el);
        el.click();
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        el.sendKeys(Keys.DELETE);
        if (text != null && !text.isEmpty()) {
            el.sendKeys(text);
        }
    }

    public String getCurrentHash() {
        Object hash = ((JavascriptExecutor) driver).executeScript("return window.location.hash;");
        return hash == null ? "" : hash.toString();
    }

    public void waitForModuleLoaded() {
        By moduleLoadingText = By.xpath("//div[contains(@class,'page-content')]//div[normalize-space()='Loading module...']");
        By tableLoadingText = By.xpath("//tbody//span[normalize-space()='Loading data...']");
        try {
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(2));
            shortWait.until(d -> d.findElements(moduleLoadingText).isEmpty() && d.findElements(tableLoadingText).isEmpty());
        } catch (TimeoutException ignored) {
            wait.until(d -> d.findElements(moduleLoadingText).isEmpty() && d.findElements(tableLoadingText).isEmpty());
        }
    }

    /**
     * Dismisses the Profile Completion Status modal that App.jsx automatically shows
     * right after login when the institution profile is below 100%.
     */
    public void dismissProfileStatusModalIfPresent() {
        By statusModalTitle = By.xpath("//div[contains(@class,'modal')]//h3[contains(normalize-space(),'Profile Completion Status')]");
        try {
            WebDriverWait briefWait = new WebDriverWait(driver, Duration.ofSeconds(3));
            briefWait.until(ExpectedConditions.visibilityOfElementLocated(statusModalTitle));
            By closeBtn = By.xpath("//div[contains(@class,'modal')][.//h3[contains(normalize-space(),'Profile Completion Status')]]//button[normalize-space()='Close' or contains(@class,'modal-close')]");
            safeClick(closeBtn);
            wait.until(ExpectedConditions.invisibilityOfElementLocated(statusModalTitle));
        } catch (TimeoutException ignored) {
            // Modal did not appear (profile already 100% complete or sub-admin user).
        }
    }

    protected static final By ANY_MODAL_CLOSE_OR_CANCEL = By.xpath(
            "//div[contains(@class,'modal')]//button[normalize-space()='Cancel' or normalize-space()='Close' or normalize-space()='Discard' or normalize-space()='Yes, Discard' or contains(@class,'modal-close')]"
                    + " | //div[contains(@style,'position: fixed')]//button[normalize-space()='Cancel' or normalize-space()='Close' or normalize-space()='Discard' or normalize-space()='Yes, Discard']"
    );
    protected static final By ANY_MODAL_CONTAINER = By.xpath(
            "//div[contains(@class,'modal-overlay')]//div[contains(@class,'modal')]"
                    + " | //div[contains(@style,'position: fixed') and .//button[normalize-space()='Cancel' or normalize-space()='Close']]"
    );

    public void closeAnyOpenModal() {
        for (int attempt = 0; attempt < 3; attempt++) {
            List<WebElement> modals = driver.findElements(ANY_MODAL_CONTAINER);
            boolean anyVisible = modals.stream().anyMatch(m -> {
                try {
                    return m.isDisplayed();
                } catch (StaleElementReferenceException e) {
                    return false;
                }
            });
            if (!anyVisible) {
                return;
            }
            List<WebElement> cancelOrClose = driver.findElements(ANY_MODAL_CLOSE_OR_CANCEL);
            WebElement clickable = null;
            for (int i = cancelOrClose.size() - 1; i >= 0; i--) {
                try {
                    if (cancelOrClose.get(i).isDisplayed() && cancelOrClose.get(i).isEnabled()) {
                        clickable = cancelOrClose.get(i);
                        break;
                    }
                } catch (StaleElementReferenceException ignored) {
                }
            }
            if (clickable != null) {
                safeClick(clickable);
            } else {
                driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
            }
            try {
                new WebDriverWait(driver, Duration.ofSeconds(2))
                        .until(d -> d.findElements(ANY_MODAL_CONTAINER).stream().noneMatch(el -> {
                            try {
                                return el.isDisplayed();
                            } catch (StaleElementReferenceException e) {
                                return false;
                            }
                        }));
            } catch (TimeoutException ignored) {
                // Retry once more if a secondary confirmation dialog popped up
            }
        }
    }
}
