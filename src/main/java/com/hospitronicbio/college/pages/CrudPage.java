package com.hospitronicbio.college.pages;

import com.hospitronicbio.college.config.ConfigReader;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Generic Create / Edit / Toggle / Delete driver for the portal's master-data modules.
 *
 * It does not hard-code field locators. Instead it inspects whatever modal is open, works out what each
 * control is from its label / placeholder / name / type, and fills it with suitable test data:
 * text, textarea, number, email, phone, date, time, native select and the portal's CustomSelect dropdowns.
 *
 * SAFETY: every record this class creates carries {@link #PREFIX} in its name, and
 * {@link #deleteRow(WebElement)} refuses to delete any row that does not contain that prefix.
 */
public class CrudPage extends ModulePage {

    public static final String PREFIX = ConfigReader.get("crud.prefix").isEmpty() ? "AutoTest" : ConfigReader.get("crud.prefix");

    private static final By SEARCH_INPUT = By.cssSelector(
            ".page-content input[placeholder*='Search'], .page-content input[placeholder*='search'], .page-content .input-wrapper input[type='text']");
    private static final By DATA_ROWS = By.cssSelector(".page-content table tbody tr");
    private static final By MODAL_ROOT = By.xpath(
            "//div[contains(@class,'modal-overlay')]"
                    + " | //div[contains(@style,'position: fixed')][.//input or .//textarea or .//select or .//button[normalize-space()='Cancel' or normalize-space()='Close']]");
    private static final By FEEDBACK = By.cssSelector(
            "[role='alert'], [class*='toast' i], [class*='Toastify'], [class*='error' i], [class*='invalid' i], [class*='danger' i]");

    private static final Pattern PLACEHOLDER = Pattern.compile(
            "(?is)^\\s*$|^\\s*(please\\s+)?(select|choose|pick)\\b.*|^\\s*--.*|.*\\.\\.\\.\\s*$");
    private static final Pattern OPTION_PLACEHOLDER = Pattern.compile(
            "(?is)^\\s*(select|choose|pick|--|all\\b|no options|no data|no results|loading|search).*");

    private static final String JS_DESCRIBE =
            "var el=arguments[0];"
                    + "function txt(n){return n?(n.innerText||n.textContent||'').trim():'';}"
                    + "var parts=[];"
                    + "['aria-label','placeholder','name','id','title','type'].forEach(function(a){var v=el.getAttribute(a);if(v)parts.push(v);});"
                    + "if(el.id){var l=document.querySelector('label[for=\"'+el.id+'\"]');if(l)parts.push(txt(l));}"
                    + "var node=el,found='';"
                    + "for(var i=0;i<4&&node&&!found;i++){"
                    + "  var sib=node.previousElementSibling;"
                    + "  while(sib&&!found){"
                    + "    var t=txt(sib);"
                    + "    if(t&&t.length<50&&t.indexOf('\\n')<0&&!sib.querySelector('input,textarea,select')){found=t;}"
                    + "    sib=sib.previousElementSibling;break;"
                    + "  }"
                    + "  if(!found){var par=node.parentElement;"
                    + "    if(par){var lab=par.querySelector('label');"
                    + "      var ctl=par.querySelectorAll('input:not([type=hidden]),textarea,select').length;"
                    + "      if(lab&&ctl<=1){found=txt(lab);}}}"
                    + "  node=node.parentElement;"
                    + "}"
                    + "if(found)parts.push(found);"
                    + "return parts.join(' | ');";

    private static final String JS_SET_VALUE =
            "var el=arguments[0],v=arguments[1];"
                    + "var proto=el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;"
                    + "Object.getOwnPropertyDescriptor(proto,'value').set.call(el,v);"
                    + "el.dispatchEvent(new Event('input',{bubbles:true}));"
                    + "el.dispatchEvent(new Event('change',{bubbles:true}));"
                    + "el.dispatchEvent(new Event('blur',{bubbles:true}));";

    private static final String JS_SNAPSHOT =
            "window.__crudBefore=new WeakSet();"
                    + "document.querySelectorAll('body *').forEach(function(e){window.__crudBefore.add(e);});";

    /** New, visible, single-line elements that appeared after the snapshot (i.e. the dropdown options). */
    private static final String JS_NEW_OPTIONS =
            "var trig=arguments[0],res=[];"
                    + "document.querySelectorAll('body *').forEach(function(e){"
                    + " if(window.__crudBefore&&window.__crudBefore.has(e))return;"
                    + " var r=e.getBoundingClientRect();if(r.width<20||r.height<10||r.height>90)return;"
                    + " var cs=getComputedStyle(e);if(cs.visibility==='hidden'||cs.display==='none')return;"
                    + " var t=(e.innerText||'').trim();if(!t||t.indexOf('\\n')>=0)return;"
                    + " for(var i=0;i<e.children.length;i++){if((e.children[i].innerText||'').trim()===t&&e.children[i]!==trig)return;}"
                    + " res.push(e);});"
                    + "return res;";

    public CrudPage(WebDriver driver) {
        super(driver);
    }

    // ------------------------------------------------------------------ markers / test data

    /** Digits of the current time mapped to letters, so names stay letters-only (the forms reject digits/symbols). */
    private static String lettersFromTime(int count) {
        String ms = String.valueOf(System.currentTimeMillis());
        StringBuilder sb = new StringBuilder();
        for (char c : ms.substring(ms.length() - count).toCharArray()) {
            sb.append("ABCDEFGHIJ".charAt(c - '0'));
        }
        return sb.toString();
    }

    /** Unique, searchable, letters-only name for one test record, e.g. AutoTestBCDAEFGH. */
    public static String newMarker() {
        return PREFIX + lettersFromTime(8);
    }

    // --- per-module naming rules -------------------------------------------------------------
    // Most forms accept letters only (AutoTestABCDEFGH). Academic Years insists on "2026-2027", so for that
    // module the automation marker is a reserved far-future year range (2090-2091 ... 2097-2098).

    private boolean yearNames = false;
    private boolean shortTermDates = false;
    private static final Pattern YEAR_MARKER = Pattern.compile("(?<!\\d)209\\d-209\\d(?!\\d)");

    /** Academic Years: names must look like 2090-2091. */
    public CrudPage useYearNames() {
        this.yearNames = true;
        return this;
    }

    /** Academic Terms: use a short (90 day) date range so it fits inside any academic year. */
    public CrudPage useShortDates() {
        this.shortTermDates = true;
        return this;
    }

    /** New unique name for this module (letters-only, or a 209x-209y year range). */
    public String newName() {
        if (yearNames) {
            int start = 2090 + (int) ((System.currentTimeMillis() / 1000) % 8);
            return start + "-" + (start + 1);
        }
        return newMarker();
    }

    /** The name after the Edit step. */
    public String editedName(String name) {
        if (yearNames) {
            int start = Integer.parseInt(name.substring(0, 4));
            return (start + 1) + "-" + (start + 2);
        }
        return name + "Edited";
    }

    /** What to type into the search box to find leftovers. */
    public String cleanupKey() {
        return yearNames ? "209" : PREFIX;
    }

    /** True if the text belongs to a record created by this automation. */
    public boolean isAutomationText(String text) {
        if (text == null) {
            return false;
        }
        return yearNames ? YEAR_MARKER.matcher(text).find()
                : text.toLowerCase(Locale.ROOT).contains(PREFIX.toLowerCase(Locale.ROOT));
    }

    /** Letters + digits code such as AUT123 (Subjects insists on a mix). */
    private static String newAlnumCode() {
        return "AUT" + (100 + (System.currentTimeMillis() / 7) % 900);
    }

    /** Letters-only code, e.g. ATBCDE. */
    private static String newCode() {
        return "AT" + lettersFromTime(4);
    }

    /** Result of filling a form: what was typed where, plus the value of the first name-like field. */
    public static final class FillResult {
        public final List<String> log = new ArrayList<>();
        public String primaryValue = "";
        public int unfilledCustomSelects = 0;

        @Override
        public String toString() {
            return String.join("; ", log);
        }
    }

    // ------------------------------------------------------------------ modal handling

    /** The top-most visible modal / overlay, or null. */
    public WebElement activeModal() {
        List<WebElement> all = driver.findElements(MODAL_ROOT);
        for (int i = all.size() - 1; i >= 0; i--) {
            try {
                if (all.get(i).isDisplayed()) {
                    return all.get(i);
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return null;
    }

    /** Text of whatever dialog is still open (for failure messages), or "(none)". */
    public String describeOpenModal() {
        WebElement m = activeModal();
        if (m == null) {
            return "(none)";
        }
        try {
            String t = m.getText().replaceAll("\\s+", " ");
            return t.substring(0, Math.min(200, t.length()));
        } catch (StaleElementReferenceException e) {
            return "(changed while reading)";
        }
    }

    public boolean isModalOpen() {
        return activeModal() != null;
    }

    public WebElement waitForModal() {
        return wait.until(d -> activeModal());
    }

    private final Set<String> feedbackHistory = new LinkedHashSet<>();

    /** Every distinct toast / validation text seen while waiting for a modal to close (toasts vanish quickly). */
    public String recentFeedback() {
        return feedbackHistory.isEmpty() ? "" : String.join(" | ", feedbackHistory);
    }

    public boolean waitForModalClosed(int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            if (activeModal() == null) {
                return true;
            }
            try {
                String fb = getVisibleFeedback();
                if (!fb.isEmpty()) {
                    feedbackHistory.addAll(Arrays.asList(fb.split(" \\| ")));
                }
            } catch (RuntimeException ignored) {
            }
            waitMs(200);
        }
        return activeModal() == null;
    }

    public void openCreateModal(String... buttonKeywords) {
        WebElement btn = findVisibleButtonByKeywords(buttonKeywords);
        if (btn == null) {
            throw new AssertionError("Create button not found (looked for: " + String.join(", ", buttonKeywords) + ")");
        }
        safeClick(btn);
        waitForModal();
    }

    private WebElement findSubmitButton(WebElement modal) {
        WebElement match = null;
        WebElement fallback = null;
        for (WebElement b : modal.findElements(By.tagName("button"))) {
            try {
                if (!b.isDisplayed()) {
                    continue;
                }
                String t = (b.getText() + " " + b.getAttribute("title")).toLowerCase(Locale.ROOT).trim();
                if (t.matches(".*\\b(cancel|close|discard|back|no)\\b.*") || b.getAttribute("class") != null
                        && b.getAttribute("class").contains("modal-close")) {
                    continue;
                }
                fallback = b;
                if (t.matches(".*\\b(create|save|submit|add|update|confirm|apply)\\b.*")) {
                    match = b;
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return match != null ? match : fallback;
    }

    public boolean isSubmitDisabled() {
        WebElement modal = waitForModal();
        WebElement b = findSubmitButton(modal);
        return b == null || !b.isEnabled();
    }

    public void clickSubmit() {
        WebElement modal = waitForModal();
        WebElement b = findSubmitButton(modal);
        if (b == null) {
            throw new AssertionError("No Save/Create/Submit button found in the open modal.");
        }
        clickLoose(b);
    }

    /**
     * Submits the still-empty form. Returns true if the app rejected it (modal stayed open or the submit
     * button is disabled), false if the empty form was accepted.
     */
    public boolean submitEmptyFormAndCheckRejected() {
        if (isSubmitDisabled()) {
            return true;
        }
        clickSubmit();
        return !waitForModalClosed(3);
    }

    private static final String JS_RED_TEXTS =
            "var out=[];document.querySelectorAll('body *').forEach(function(e){"
                    + "var r=e.getBoundingClientRect();if(r.width<5||r.height<5)return;"
                    + "if(e.children.length>0)return;if(e.closest('.sidebar')||e.closest('td')||e.closest('th'))return;var t=(e.innerText||'').trim();if(!t||t.length>200)return;"
                    + "var m=getComputedStyle(e).color.match(/\\d+/g);if(!m)return;"
                    + "if(+m[0]>170&&+m[1]<100&&+m[2]<100&&out.indexOf(t)<0)out.push(t);});return out;";

    /** Visible toast / validation / error texts anywhere on the page (including red inline messages). */
    public String getVisibleFeedback() {
        StringBuilder sb = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();
        try {
            @SuppressWarnings("unchecked")
            List<Object> red = (List<Object>) ((JavascriptExecutor) driver).executeScript(JS_RED_TEXTS);
            for (Object o : red) {
                String t = String.valueOf(o).replaceAll("\\s+", " ").trim();
                if (t.length() > 2) { // ignore the red "*" required markers
                    seen.add(t);
                }
            }
        } catch (WebDriverException ignored) {
        }
        for (WebElement el : driver.findElements(FEEDBACK)) {
            try {
                if (el.isDisplayed()) {
                    String t = el.getText().trim().replaceAll("\\s+", " ");
                    if (!t.isEmpty() && t.length() < 300) {
                        seen.add(t);
                    }
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        for (String s : seen) {
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append(s);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ form filling

    public FillResult fillCreateForm(String marker, Map<String, String> overrides) {
        FillResult result = new FillResult();
        waitForModal();
        fillInputs(marker, overrides, result);
        fillCustomSelects(result);
        fillInputs(marker, overrides, result); // fields that were enabled by a dropdown choice
        return result;
    }

    private void fillInputs(String marker, Map<String, String> overrides, FillResult result) {
        WebElement modal = activeModal();
        if (modal == null) {
            return;
        }
        List<WebElement> controls = modal.findElements(By.cssSelector("input, textarea, select"));
        for (WebElement el : controls) {
            try {
                fillOneControl(el, marker, overrides, result);
            } catch (StaleElementReferenceException ignored) {
                // re-rendered by React while filling; the second pass will pick it up
            }
        }
    }

    private void fillOneControl(WebElement el, String marker, Map<String, String> overrides, FillResult result) {
        if (!el.isDisplayed() || !el.isEnabled() || el.getDomAttribute("readonly") != null) {
            return;
        }
        String tag = el.getTagName().toLowerCase(Locale.ROOT);
        String type = tag.equals("input") ? String.valueOf(el.getDomAttribute("type")).toLowerCase(Locale.ROOT) : tag;
        if (type.equals("null") || type.isEmpty()) {
            type = "text";
        }
        if (Arrays.asList("hidden", "checkbox", "radio", "file", "submit", "button", "image", "reset", "color", "range").contains(type)) {
            return;
        }
        String desc = describe(el);
        if (desc.contains("search")) {
            return;
        }

        if (tag.equals("select")) {
            fillNativeSelect(el, desc, result);
            return;
        }

        String current = el.getDomProperty("value");
        if (current != null && !current.isBlank()) {
            if (result.primaryValue.isEmpty() && current.contains(marker)) {
                result.primaryValue = current;
            }
            return; // keep defaults the app pre-fills
        }

        String value = valueFor(el, desc, type, marker, overrides);
        if (type.equals("date") || type.equals("time") || type.equals("datetime-local") || type.equals("month") || type.equals("week")) {
            setValueViaJs(el, value);
        } else {
            typeInto(el, value);
            String now = el.getDomProperty("value");
            if (now == null || (!type.equals("number") && !now.equals(value))) {
                setValueViaJs(el, value); // React sometimes swallows synthetic typing
            }
        }
        result.log.add(label(desc) + " = " + value);
        if (result.primaryValue.isEmpty() && value.contains(marker)) {
            result.primaryValue = value;
        }
    }

    private String valueFor(WebElement el, String desc, String type, String marker, Map<String, String> overrides) {
        if (overrides != null) {
            for (Map.Entry<String, String> e : overrides.entrySet()) {
                if (desc.contains(e.getKey().toLowerCase(Locale.ROOT))) {
                    return e.getValue().replace("{marker}", marker).replace("{alnum}", newAlnumCode());
                }
            }
        }
        LocalDate today = LocalDate.now();
        boolean isEnd = desc.matches(".*\\b(end|to|until|till|due|expiry|expires|last|close|closing)\\b.*");
        switch (type) {
            case "email":
                return marker.toLowerCase(Locale.ROOT) + "@example.com";
            case "tel":
                return "98" + String.valueOf(System.currentTimeMillis()).substring(5);
            case "password":
                return "Auto@12345";
            case "url":
                return "https://example.com";
            case "date":
                if (desc.contains("birth") || desc.contains("dob")) {
                    return "1995-01-01";
                }
                if (yearNames && marker.matches("\\d{4}-\\d{4}")) {
                    return isEnd ? marker.substring(5) + "-05-31" : marker.substring(0, 4) + "-06-01";
                }
                if (shortTermDates) {
                    return (isEnd ? today.plusDays(90) : today).toString();
                }
                return (isEnd ? today.plusYears(1) : today).toString();
            case "time":
                return isEnd ? "17:00" : "09:00";
            case "datetime-local":
                return (isEnd ? today.plusDays(2) : today.plusDays(1)) + "T10:00";
            case "month":
                return today.toString().substring(0, 7);
            case "number":
                return numberFor(el, desc);
            default:
                break;
        }
        if (desc.contains("email")) {
            return marker.toLowerCase(Locale.ROOT) + "@example.com";
        }
        if (desc.matches(".*(phone|mobile|contact no|whatsapp).*")) {
            return "98" + String.valueOf(System.currentTimeMillis()).substring(5);
        }
        if (desc.matches(".*(pincode|pin code|zip|postal).*")) {
            return "411043";
        }
        if (desc.matches(".*(website|url|link).*")) {
            return "https://example.com";
        }
        if (desc.matches(".*\\b(code|short|abbr|abbreviation|acronym|prefix)\\b.*")) {
            return clamp(newCode(), el);
        }
        if (el.getTagName().equalsIgnoreCase("textarea")
                || desc.matches(".*(description|remarks|notes|address|about|details|comment).*")) {
            return clamp("Automation test record " + marker, el);
        }
        return clamp(marker, el);
    }

    private String numberFor(WebElement el, String desc) {
        double min = parseOr(el.getDomAttribute("min"), Double.NaN);
        double max = parseOr(el.getDomAttribute("max"), Double.NaN);
        long v = desc.contains("year") ? LocalDate.now().getYear() : 5;
        if (!Double.isNaN(min) && v < min) {
            v = (long) Math.ceil(min);
        }
        if (!Double.isNaN(max) && v > max) {
            v = (long) Math.floor(max);
        }
        return String.valueOf(v);
    }

    private static double parseOr(String s, double dflt) {
        try {
            return s == null ? dflt : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    private String clamp(String v, WebElement el) {
        String ml = el.getDomAttribute("maxlength");
        try {
            if (ml != null && v.length() > Integer.parseInt(ml)) {
                return v.substring(0, Integer.parseInt(ml));
            }
        } catch (NumberFormatException ignored) {
        }
        return v;
    }

    private void fillNativeSelect(WebElement el, String desc, FillResult result) {
        Select s = new Select(el);
        WebElement selected = s.getFirstSelectedOption();
        String v = selected.getDomAttribute("value");
        if (v != null && !v.isBlank() && !PLACEHOLDER.matcher(selected.getText()).matches()) {
            return;
        }
        for (WebElement opt : s.getOptions()) {
            String ov = opt.getDomAttribute("value");
            if (ov != null && !ov.isBlank() && !PLACEHOLDER.matcher(opt.getText()).matches() && opt.isEnabled()) {
                s.selectByVisibleText(opt.getText());
                result.log.add(label(desc) + " = " + opt.getText().trim() + " (dropdown)");
                return;
            }
        }
        result.log.add(label(desc) + " = (no selectable option)");
    }

    /** The portal's CustomSelect: a clickable div with visible text and an arrow icon. */
    private List<WebElement> customSelectTriggers() {
        WebElement modal = activeModal();
        if (modal == null) {
            return Collections.emptyList();
        }
        List<WebElement> out = new ArrayList<>();
        for (WebElement el : modal.findElements(By.xpath(
                ".//div[contains(@style,'cursor: pointer')][.//*[local-name()='svg']]"
                        + "[not(.//div[contains(@style,'cursor: pointer')][.//*[local-name()='svg']])]"))) {
            try {
                if (el.isDisplayed() && !el.getText().isBlank()) {
                    out.add(el);
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return out;
    }

    private void fillCustomSelects(FillResult result) {
        // Dropdowns can be chained (Year stays disabled until Course is chosen), so keep going until every
        // enabled dropdown has a value, re-querying after each choice because the form re-renders.
        Set<String> gaveUp = new HashSet<>();
        for (int guard = 0; guard < 12; guard++) {
            WebElement target = null;
            String key = null;
            List<WebElement> triggers = customSelectTriggers();
            for (int i = 0; i < triggers.size(); i++) {
                String text = triggers.get(i).getText().trim();
                String k = i + ":" + text;
                if (PLACEHOLDER.matcher(text).matches() && !gaveUp.contains(k)) {
                    target = triggers.get(i);
                    key = k;
                    break;
                }
            }
            if (target == null) {
                return;
            }
            String desc = target.getText().trim().replace('\n', ' ');
            String chosen = pickFirstOption(target);
            if (chosen == null) {
                gaveUp.add(key);
                result.unfilledCustomSelects++;
                result.log.add(desc + " = (dropdown had no selectable options)");
            } else {
                result.log.add(desc + " = " + chosen + " (dropdown)");
                waitMs(300);
            }
        }
    }

    /** Opens a CustomSelect, picks the first real option, returns its text (or null if none appeared). */
    private String pickFirstOption(WebElement trigger) {
        ((JavascriptExecutor) driver).executeScript(JS_SNAPSHOT);
        clickLoose(trigger);
        long end = System.currentTimeMillis() + 6000;
        while (System.currentTimeMillis() < end) {
            @SuppressWarnings("unchecked")
            List<WebElement> candidates = (List<WebElement>) ((JavascriptExecutor) driver).executeScript(JS_NEW_OPTIONS, trigger);
            for (WebElement c : candidates) {
                try {
                    String t = c.getText().trim();
                    if (!OPTION_PLACEHOLDER.matcher(t).matches()) {
                        clickLoose(c);
                        waitMs(250);
                        return t;
                    }
                } catch (StaleElementReferenceException ignored) {
                }
            }
            waitMs(250);
        }
        // nothing to pick: close the dropdown again
        try {
            driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
        } catch (WebDriverException ignored) {
        }
        return null;
    }

    /**
     * Edit flow: waits for the edit modal to pre-fill, then replaces the name-like field (the one holding
     * {@code marker}, case-insensitive) with a new value.
     */
    public String renamePrimaryField(String marker, String newValue) {
        waitForModal();
        long end = System.currentTimeMillis() + 12000;
        StringBuilder seen = new StringBuilder();
        while (System.currentTimeMillis() < end) {
            WebElement modal = activeModal();
            seen.setLength(0);
            List<WebElement> fields = Collections.emptyList();
            try {
                if (modal != null) {
                    fields = modal.findElements(By.cssSelector("input, textarea"));
                }
            } catch (StaleElementReferenceException e) {
                fields = Collections.emptyList(); // modal re-rendered; look again on the next loop
            }
            if (!fields.isEmpty()) {
                for (WebElement el : fields) {
                    try {
                        String v = el.getDomProperty("value");
                        if (el.isDisplayed() && el.isEnabled() && v != null && !v.isBlank()) {
                            seen.append('[').append(v).append("] ");
                        }
                        if (el.isDisplayed() && el.isEnabled() && v != null
                                && v.toLowerCase(Locale.ROOT).contains(marker.toLowerCase(Locale.ROOT))) {
                            typeInto(el, newValue);
                            if (!newValue.equals(el.getDomProperty("value"))) {
                                setValueViaJs(el, newValue);
                            }
                            if (yearNames) {
                                shiftDateYearsForward(); // the form requires the dates to match the year name
                            }
                            return newValue;
                        }
                    } catch (StaleElementReferenceException ignored) {
                    }
                }
            }
            waitMs(300);
        }
        WebElement modal = activeModal();
        String title = "";
        if (modal != null) {
            title = modal.getText().replaceAll("\\s+", " ");
            title = title.substring(0, Math.min(120, title.length()));
        }
        throw new AssertionError("Edit modal did not contain a field holding '" + marker + "' after 12s. Field values seen: "
                + (seen.length() == 0 ? "(none)" : seen) + " Modal text: " + title);
    }

    /** Academic Years edit: moves every date field one year forward so it matches the renamed year. */
    private void shiftDateYearsForward() {
        WebElement modal = activeModal();
        if (modal == null) {
            return;
        }
        for (WebElement d : modal.findElements(By.cssSelector("input[type='date']"))) {
            try {
                String v = d.getDomProperty("value");
                if (v != null && v.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    setValueViaJs(d, (Integer.parseInt(v.substring(0, 4)) + 1) + v.substring(4));
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
    }

    private static final Pattern SUGGESTED_NUMBER = Pattern.compile(
            "(?i)\\b(?:use|try)\\s+(?:sequence|order|number|no\\.?)\\s+(\\d+)");

    /**
     * If the form said e.g. "Sequence 5 is already assigned ... Please use sequence 7", types 7 into the
     * sequence/order field. Returns true if a value was changed (so the caller can submit again).
     */
    public boolean applySuggestedSequence() {
        String text = getVisibleFeedback() + " | " + recentFeedback();
        java.util.regex.Matcher m = SUGGESTED_NUMBER.matcher(text);
        String number = null;
        while (m.find()) {
            number = m.group(1);
        }
        WebElement modal = activeModal();
        if (number == null || modal == null) {
            return false;
        }
        for (WebElement el : modal.findElements(By.cssSelector("input"))) {
            try {
                String desc = describe(el);
                if (el.isDisplayed() && (desc.contains("sequence") || desc.contains("order"))) {
                    typeInto(el, number);
                    if (!number.equals(el.getDomProperty("value"))) {
                        setValueViaJs(el, number);
                    }
                    feedbackHistory.clear();
                    return true;
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return false;
    }

    private String describe(WebElement el) {
        Object o = ((JavascriptExecutor) driver).executeScript(JS_DESCRIBE, el);
        return o == null ? "" : o.toString().toLowerCase(Locale.ROOT);
    }

    private static String label(String desc) {
        String[] parts = desc.split("\\|");
        String best = parts[parts.length - 1].trim();
        return best.isEmpty() ? "field" : best;
    }

    private void typeInto(WebElement el, String value) {
        scrollIntoView(el);
        try {
            el.click();
        } catch (WebDriverException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].focus();", el);
        }
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        el.sendKeys(Keys.DELETE);
        el.sendKeys(value);
    }

    private void setValueViaJs(WebElement el, String value) {
        ((JavascriptExecutor) driver).executeScript(JS_SET_VALUE, el, value);
    }

    private void clickLoose(WebElement el) {
        try {
            safeClick(el);
        } catch (WebDriverException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    private static void waitMs(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------ table: search / rows

    public void searchFor(String text) {
        if (!isDisplayed(SEARCH_INPUT)) {
            return;
        }
        WebElement el = waitForVisible(SEARCH_INPUT);
        typeInto(el, text);
        waitMs(600); // debounce
        waitForModuleLoaded();
    }

    public void clearSearch() {
        if (!isDisplayed(SEARCH_INPUT)) {
            return;
        }
        WebElement el = waitForVisible(SEARCH_INPUT);
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        el.sendKeys(Keys.DELETE);
        waitMs(600);
        waitForModuleLoaded();
    }

    public WebElement findRow(String text) {
        for (WebElement tr : driver.findElements(DATA_ROWS)) {
            try {
                if (tr.isDisplayed() && tr.getText().toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT))) {
                    return tr;
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return null;
    }

    /**
     * Waits for a row containing {@code text} to appear (present=true) or vanish (present=false).
     * Halfway through, presses the page's Refresh button once in case the list does not live-update.
     */
    public boolean waitForRow(String text, boolean present, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        boolean refreshed = false;
        long half = System.currentTimeMillis() + seconds * 500L;
        while (System.currentTimeMillis() < end) {
            if ((findRow(text) != null) == present) {
                return true;
            }
            if (!refreshed && System.currentTimeMillis() > half) {
                refreshed = true;
                triggerRefreshIfPresent();
            }
            waitMs(400);
        }
        return (findRow(text) != null) == present;
    }

    private WebElement rowButton(WebElement row, String kind) {
        List<WebElement> btns = row.findElements(By.xpath(".//td[last()]//button"));
        if (btns.isEmpty()) {
            btns = row.findElements(By.tagName("button"));
        }
        String pattern = kind.equals("edit") ? ".*(edit|update|modify).*" : ".*(delete|remove|trash).*";
        for (WebElement b : btns) {
            String t = (b.getText() + " " + b.getAttribute("title") + " " + b.getAttribute("aria-label")).toLowerCase(Locale.ROOT);
            if (t.matches(pattern)) {
                return b;
            }
        }
        if (btns.isEmpty()) {
            return null;
        }
        return kind.equals("edit") ? btns.get(0) : btns.get(btns.size() - 1);
    }

    public void clickEdit(WebElement row) {
        WebElement b = rowButton(row, "edit");
        if (b == null) {
            throw new AssertionError("No Edit button found in the row: " + row.getText());
        }
        clickLoose(b);
        waitForModal();
    }

    /** Deletes one row. Refuses anything that is not an automation-created record. */
    public void deleteRow(WebElement row) {
        String text = row.getText();
        if (!isAutomationText(text)) {
            throw new IllegalStateException("Refusing to delete a record that is not an automation record ('" + PREFIX + "...' or 209x-209y): " + text);
        }
        WebElement b = rowButton(row, "delete");
        if (b == null) {
            throw new AssertionError("No Delete button found in the row: " + text);
        }
        clickLoose(b);
        confirmIfDialog();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> {
                try {
                    return row.getText().equals(text) ? null : Boolean.TRUE;
                } catch (StaleElementReferenceException e) {
                    return Boolean.TRUE;
                }
            });
        } catch (TimeoutException ignored) {
            // caller verifies with waitForRow(..., false, ...)
        }
        waitForModuleLoaded();
    }

    private static final String AFFIRMATIVE = ".*\\b(yes|confirm|delete|remove|ok|proceed|continue|activate|deactivate|understand|agree|sure|accept)\\b.*";
    private static final String NEGATIVE = ".*\\b(cancel|close|discard|no)\\b.*";

    private WebElement waitForAnyModal(int seconds) {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(seconds)).until(d -> activeModal());
        } catch (TimeoutException e) {
            return null;
        }
    }

    private String modalTextSafe(WebElement modal) {
        try {
            return modal.getText();
        } catch (StaleElementReferenceException e) {
            return null;
        }
    }

    /**
     * Clicks the affirmative button of a confirmation dialog, and keeps going if another confirmation follows
     * (the portal deletes in two steps: "Step 1/2 ... Yes, Continue", then a final confirm).
     * Returns true if at least one confirm button was clicked.
     */
    public boolean confirmIfDialog() {
        boolean clicked = false;
        String previousText = null;
        for (int step = 0; step < 4; step++) {
            WebElement modal = waitForAnyModal(step == 0 ? 3 : 2);
            if (modal == null) {
                break; // no (further) dialog
            }
            String text = modalTextSafe(modal);
            if (previousText != null && text != null && text.equals(previousText)) {
                // Same dialog still on screen: either it is closing or the next step has not rendered yet.
                long end = System.currentTimeMillis() + 2000;
                while (System.currentTimeMillis() < end) {
                    waitMs(200);
                    modal = activeModal();
                    if (modal == null) {
                        break;
                    }
                    String now = modalTextSafe(modal);
                    if (now != null && !now.equals(previousText)) {
                        text = now;
                        break;
                    }
                }
                if (modal == null || (text != null && text.equals(previousText))) {
                    break;
                }
            }
            WebElement button = null;
            for (WebElement b : modal.findElements(By.tagName("button"))) {
                try {
                    if (!b.isDisplayed() || !b.isEnabled()) {
                        continue;
                    }
                    String t = b.getText().toLowerCase(Locale.ROOT).trim();
                    if (t.matches(NEGATIVE)) {
                        continue;
                    }
                    if (t.matches(AFFIRMATIVE)) {
                        button = b;
                    }
                } catch (StaleElementReferenceException ignored) {
                }
            }
            if (button == null) {
                break;
            }
            clickLoose(button);
            clicked = true;
            previousText = text;
            waitMs(400);
        }
        waitForModalClosed(5);
        return clicked;
    }

    // ------------------------------------------------------------------ status toggle

    private WebElement statusCell(WebElement row) {
        for (WebElement td : row.findElements(By.tagName("td"))) {
            String t = td.getText().trim().toLowerCase(Locale.ROOT);
            if (t.equals("active") || t.equals("inactive")) {
                return td;
            }
        }
        return null;
    }

    /** "active", "inactive", or null if the row has no status column. */
    public String statusOf(String marker) {
        WebElement row = findRow(marker);
        if (row == null) {
            return null;
        }
        WebElement cell = statusCell(row);
        return cell == null ? null : cell.getText().trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Flips the Active/Inactive toggle of the row holding {@code marker}.
     * Returns null if the row has no toggle, otherwise whether the status text changed.
     */
    public Boolean toggleStatus(String marker) {
        WebElement row = findRow(marker);
        if (row == null) {
            return null;
        }
        WebElement cell = statusCell(row);
        if (cell == null) {
            return null;
        }
        List<WebElement> switches = cell.findElements(By.xpath(
                ".//input[@type='checkbox'] | .//*[@role='switch'] | .//*[contains(@class,'toggle')] | .//*[contains(@class,'switch')] | .//button"));
        WebElement target = switches.isEmpty() ? null : switches.get(0);
        if (target == null) {
            return null;
        }
        String before = cell.getText().trim().toLowerCase(Locale.ROOT);
        clickLoose(target);
        confirmIfDialog();
        long end = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < end) {
            String now = statusOf(marker);
            if (now != null && !now.equals(before)) {
                return Boolean.TRUE;
            }
            waitMs(400);
        }
        return Boolean.FALSE;
    }

    // ------------------------------------------------------------------ cleanup

    /** First visible row that is an automation record, or null. */
    private WebElement findAutomationRow() {
        for (WebElement tr : driver.findElements(DATA_ROWS)) {
            try {
                if (tr.isDisplayed() && isAutomationText(tr.getText())) {
                    return tr;
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return null;
    }

    /** Deletes every automation-created row. Returns how many were deleted. */
    public int deleteAllAutomationRecords() {
        closeAnyOpenModal();
        searchFor(cleanupKey());
        int deleted = 0;
        Pattern keyPattern = yearNames ? YEAR_MARKER
                : Pattern.compile(Pattern.quote(PREFIX) + "[A-Za-z]*", Pattern.CASE_INSENSITIVE);
        for (int i = 0; i < 25; i++) {
            WebElement row = findAutomationRow();
            if (row == null) {
                break;
            }
            java.util.regex.Matcher m = keyPattern.matcher(row.getText());
            String key = m.find() ? m.group() : cleanupKey();
            deleteRow(row);
            if (!waitForRow(key, false, 10)) {
                throw new IllegalStateException("Record '" + key + "' is still listed after delete; stopping cleanup.");
            }
            deleted++;
        }
        clearSearch();
        return deleted;
    }
}