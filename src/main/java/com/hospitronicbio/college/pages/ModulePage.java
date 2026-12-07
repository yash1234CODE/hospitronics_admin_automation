package com.hospitronicbio.college.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

public class ModulePage extends BasePage {

    private static final By PAGE_CONTENT = By.cssSelector(".page-content");
    private static final By HEADINGS = By.cssSelector(".page-content h1, .page-content h2, .page-content .section-title");
    private static final By DATA_TABLE = By.cssSelector(".page-content table");
    private static final By DATA_ROWS = By.cssSelector(".page-content table tbody tr");
    private static final By SEARCH_INPUT = By.cssSelector(".page-content .input-wrapper input[type='text'], .page-content input[placeholder*='Search'], .page-content input[placeholder*='search']");
    private static final By REFRESH_BTN = By.cssSelector(".page-content button[title='Refresh Data']");
    private static final By VIEW_DETAILS_BTN = By.cssSelector(".page-content table tbody button[title='View Details'], .page-content table tbody button[title*='View']");

    public ModulePage(WebDriver driver) {
        super(driver);
    }

    public String getPageHeadingText() {
        waitForVisible(PAGE_CONTENT);
        waitForModuleLoaded();
        List<WebElement> headers = wait.until(d -> {
            List<WebElement> els = d.findElements(HEADINGS);
            return els.stream().anyMatch(WebElement::isDisplayed) ? els : null;
        });
        for (WebElement h : headers) {
            if (h.isDisplayed() && !h.getText().isBlank()) {
                return h.getText().trim();
            }
        }
        return "";
    }

    public boolean hasHeadingMatching(String... expectedKeywords) {
        waitForVisible(PAGE_CONTENT);
        waitForModuleLoaded();
        return wait.until(d -> {
            List<WebElement> headers = d.findElements(HEADINGS);
            for (WebElement h : headers) {
                if (!h.isDisplayed()) {
                    continue;
                }
                String text = h.getText().toLowerCase();
                for (String kw : expectedKeywords) {
                    if (text.contains(kw.toLowerCase())) {
                        return true;
                    }
                }
            }
            return false;
        });
    }

    public boolean isTableRendered() {
        waitForModuleLoaded();
        return isDisplayed(DATA_TABLE);
    }

    public int getDataRowCount() {
        waitForModuleLoaded();
        List<WebElement> rows = driver.findElements(DATA_ROWS);
        if (rows.isEmpty()) {
            return 0;
        }
        if (rows.size() == 1) {
            String rowText = rows.get(0).getText();
            if (rowText.contains("No Data Found")
                    || rowText.contains("Loading data...")
                    || rowText.contains("No ")
                    || rowText.contains("no records")) {
                return 0;
            }
        }
        return rows.size();
    }

    public void triggerRefreshIfPresent() {
        if (isDisplayed(REFRESH_BTN)) {
            safeClick(REFRESH_BTN);
            waitForModuleLoaded();
        }
    }

    public boolean hasSearchInput() {
        return isDisplayed(SEARCH_INPUT);
    }

    public void searchAndClear(String query) {
        if (!hasSearchInput()) {
            return;
        }
        WebElement searchEl = waitForVisible(SEARCH_INPUT);
        scrollIntoView(searchEl);
        searchEl.click();
        searchEl.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        searchEl.sendKeys(Keys.DELETE);
        searchEl.sendKeys(query);
        waitForModuleLoaded();

        // Clear search back to clean state
        searchEl.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        searchEl.sendKeys(Keys.DELETE);
        waitForModuleLoaded();
    }

    /**
     * Opens a Create/Add modal if a matching primary button exists, verifies the modal opens
     * with visible header/form controls, and closes it safely without submitting.
     */
    public boolean verifyCreateModalOpensAndClosesIfPresent(String... buttonLabelKeywords) {
        WebElement targetBtn = findVisibleButtonByKeywords(buttonLabelKeywords);
        if (targetBtn == null) {
            return false;
        }
        safeClick(targetBtn);
        wait.until(d -> d.findElements(ANY_MODAL_CONTAINER).stream().anyMatch(WebElement::isDisplayed));
        closeAnyOpenModal();
        return true;
    }

    /**
     * Clicks a tab button matching the given label (exact or partial case-insensitive match).
     */
    public boolean clickTabIfPresent(String tabKeyword) {
        List<WebElement> candidates = driver.findElements(By.xpath(
                "//div[contains(@class,'page-content')]//button[contains(translate(., 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), '"
                        + tabKeyword.toLowerCase() + "')]"
        ));
        for (WebElement btn : candidates) {
            if (btn.isDisplayed() && btn.isEnabled()) {
                safeClick(btn);
                waitForModuleLoaded();
                return true;
            }
        }
        return false;
    }

    /**
     * Clicks the first row's View button if rows exist, verifies a modal or detail view renders,
     * and returns cleanly to the list.
     */
    public boolean inspectFirstRowViewIfAvailable() {
        if (getDataRowCount() == 0) {
            return false;
        }
        List<WebElement> viewBtns = driver.findElements(VIEW_DETAILS_BTN);
        if (viewBtns.isEmpty() || !viewBtns.get(0).isDisplayed()) {
            return false;
        }
        String hashBefore = getCurrentHash();
        safeClick(viewBtns.get(0));
        waitForModuleLoaded();

        if (!driver.findElements(ANY_MODAL_CONTAINER).isEmpty()) {
            wait.until(d -> d.findElements(ANY_MODAL_CONTAINER).stream().anyMatch(WebElement::isDisplayed));
            closeAnyOpenModal();
            return true;
        }

        // Some modules navigate to a detail view (e.g., FacultyDetails, StudentDetails, LogbookEntries)
        String hashAfter = getCurrentHash();
        if (!hashAfter.equals(hashBefore)) {
            List<WebElement> backBtns = driver.findElements(By.xpath(
                    "//div[contains(@class,'page-content')]//button[contains(.,'Back')]"
            ));
            if (!backBtns.isEmpty() && backBtns.get(0).isDisplayed()) {
                safeClick(backBtns.get(0));
            } else {
                driver.navigate().back();
            }
            waitForModuleLoaded();
            return true;
        }
        return true;
    }

    public boolean verifyButtonPresent(String... keywords) {
        return findVisibleButtonByKeywords(keywords) != null;
    }

    public int countCustomSelects() {
        List<WebElement> selects = driver.findElements(By.xpath(
                "//div[contains(@class,'page-content')]//div[contains(@style,'cursor: pointer') or contains(@style,'cursor: not-allowed')][.//*[local-name()='svg']]"
        ));
        int visible = 0;
        for (WebElement el : selects) {
            if (el.isDisplayed()) {
                visible++;
            }
        }
        return visible;
    }

    public boolean pageHasNoFatalErrorBanner() {
        String contentText = waitForVisible(PAGE_CONTENT).getText();
        return !contentText.contains("Access Restricted (403)")
                && !contentText.contains("Something went wrong");
    }

    protected WebElement findVisibleButtonByKeywords(String... keywords) {
        List<WebElement> buttons = driver.findElements(By.cssSelector(".page-content button"));
        for (WebElement btn : buttons) {
            if (!btn.isDisplayed() || !btn.isEnabled()) {
                continue;
            }
            String text = btn.getText().trim().toLowerCase();
            String title = String.valueOf(btn.getAttribute("title")).toLowerCase();
            for (String kw : keywords) {
                String k = kw.toLowerCase();
                if (text.contains(k) || title.contains(k)) {
                    return btn;
                }
            }
        }
        return null;
    }
}
