package com.hospitronicbio.college.listeners;

import com.hospitronicbio.college.config.ConfigReader;
import com.hospitronicbio.college.driver.DriverManager;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AutomationReportListener implements ISuiteListener, ITestListener {

    private static final DateTimeFormatter RUN_ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<TestRecord> records = Collections.synchronizedList(new ArrayList<>());
    private String runId;
    private LocalDateTime suiteStartTime;
    private Path reportsDir;
    private Path screenshotsDir;

    @Override
    public void onStart(ISuite suite) {
        records.clear();
        suiteStartTime = LocalDateTime.now();
        runId = suiteStartTime.format(RUN_ID_FORMAT);
        reportsDir = Paths.get("reports");
        screenshotsDir = reportsDir.resolve("screenshots").resolve(runId);
        try {
            Files.createDirectories(screenshotsDir);
        } catch (IOException e) {
            System.err.println("Failed to create reports directory: " + e.getMessage());
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        recordResult(result, "PASS");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        recordResult(result, "FAIL");
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        recordResult(result, "SKIP");
    }

    @Override
    public void onFinish(ISuite suite) {
        LocalDateTime suiteEndTime = LocalDateTime.now();
        if (reportsDir == null) {
            reportsDir = Paths.get("reports");
        }
        try {
            Files.createDirectories(reportsDir);
            String html = buildHtmlReport(suite.getName(), suiteStartTime, suiteEndTime);
            Path timestampedReport = reportsDir.resolve("TestReport_" + runId + ".html");
            Path latestReport = reportsDir.resolve("latest-report.html");
            Files.writeString(timestampedReport, html, StandardCharsets.UTF_8);
            Files.writeString(latestReport, html, StandardCharsets.UTF_8);
            System.out.println("Automation HTML Report generated: " + latestReport.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to write HTML report: " + e.getMessage());
        }
    }

    private void recordResult(ITestResult result, String status) {
        if (runId == null) {
            suiteStartTime = LocalDateTime.now();
            runId = suiteStartTime.format(RUN_ID_FORMAT);
            reportsDir = Paths.get("reports");
            screenshotsDir = reportsDir.resolve("screenshots").resolve(runId);
        }

        String className = result.getTestClass().getRealClass().getSimpleName();
        String methodName = result.getMethod().getMethodName();
        String description = result.getMethod().getDescription();
        if (description == null || description.isBlank()) {
            description = methodName;
        }
        long durationMs = Math.max(0, result.getEndMillis() - result.getStartMillis());
        String relativeScreenshot = captureScreenshot(className, methodName, status);
        String errorText = extractError(result.getThrowable());

        records.add(new TestRecord(
                className,
                methodName,
                description,
                status,
                durationMs,
                relativeScreenshot,
                errorText
        ));
    }

    private String captureScreenshot(String className, String methodName, String status) {
        try {
            WebDriver driver = DriverManager.getDriver();
            if (!(driver instanceof TakesScreenshot ts)) {
                return "";
            }
            Files.createDirectories(screenshotsDir);
            String fileName = sanitize(className) + "_" + sanitize(methodName) + "_" + status + ".png";
            Path target = screenshotsDir.resolve(fileName);
            byte[] png = ts.getScreenshotAs(OutputType.BYTES);
            Files.write(target, png);
            return "screenshots/" + runId + "/" + fileName;
        } catch (IOException | IllegalStateException e) {
            return "";
        }
    }

    private String sanitize(String raw) {
        return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extractError(Throwable t) {
        if (t == null) {
            return "";
        }
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    private String buildHtmlReport(String suiteName, LocalDateTime start, LocalDateTime end) {
        List<TestRecord> snapshot;
        synchronized (records) {
            snapshot = new ArrayList<>(records);
        }

        int total = snapshot.size();
        long passed = snapshot.stream().filter(r -> "PASS".equals(r.status)).count();
        long failed = snapshot.stream().filter(r -> "FAIL".equals(r.status)).count();
        long skipped = snapshot.stream().filter(r -> "SKIP".equals(r.status)).count();
        double passRate = total == 0 ? 0.0 : (passed * 100.0) / total;
        long totalDurationMs = snapshot.stream().mapToLong(r -> r.durationMs).sum();

        StringBuilder rowsHtml = new StringBuilder();
        for (int i = 0; i < snapshot.size(); i++) {
            TestRecord r = snapshot.get(i);
            String badgeClass = "PASS".equals(r.status) ? "badge-pass"
                    : ("FAIL".equals(r.status) ? "badge-fail" : "badge-skip");

            String screenshotCell;
            if (!r.screenshotRelPath.isEmpty()) {
                String safePath = escapeHtml(r.screenshotRelPath);
                screenshotCell = "<a href=\"" + safePath + "\" target=\"_blank\" onclick=\"openLightbox('" + safePath + "', '"
                        + escapeJs(r.className + " - " + r.methodName) + "'); return false;\">"
                        + "<img class=\"thumb\" src=\"" + safePath + "\" alt=\"Screenshot\" loading=\"lazy\"/>"
                        + "</a>";
            } else {
                screenshotCell = "<span class=\"muted\">No screenshot</span>";
            }

            String errorBlock = "";
            if (!r.errorText.isEmpty()) {
                errorBlock = "<details class=\"err-details\"><summary>View error details</summary><pre>"
                        + escapeHtml(r.errorText) + "</pre></details>";
            }

            rowsHtml.append("<tr data-status=\"").append(r.status).append("\">")
                    .append("<td>").append(i + 1).append("</td>")
                    .append("<td><span class=\"cls-pill\">").append(escapeHtml(r.className)).append("</span></td>")
                    .append("<td><div class=\"method-name\">").append(escapeHtml(r.methodName)).append("</div>")
                    .append("<div class=\"method-desc\">").append(escapeHtml(r.description)).append("</div>")
                    .append(errorBlock).append("</td>")
                    .append("<td><span class=\"badge ").append(badgeClass).append("\">").append(r.status).append("</span></td>")
                    .append("<td>").append(formatDuration(r.durationMs)).append("</td>")
                    .append("<td>").append(screenshotCell).append("</td>")
                    .append("</tr>\n");
        }

        String browser = ConfigReader.get("browser");
        boolean headless = ConfigReader.getBoolean("headless", false);
        String baseUrl = ConfigReader.get("base.url");

        String template = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>College Admin Selenium Test Report</title>
                  <style>
                    :root {
                      --bg: #f8fafc;
                      --card: #ffffff;
                      --text: #0f172a;
                      --muted: #64748b;
                      --border: #e2e8f0;
                      --accent: #ea580c;
                      --pass: #16a34a;
                      --fail: #dc2626;
                      --skip: #d97706;
                    }
                    * { box-sizing: border-box; }
                    body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: var(--bg); color: var(--text); }
                    .container { max-width: 1360px; margin: 0 auto; padding: 28px 24px 48px; }
                    .header { display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: 16px; margin-bottom: 24px; }
                    .header h1 { margin: 0 0 6px; font-size: 24px; }
                    .meta { font-size: 13px; color: var(--muted); display: flex; flex-wrap: wrap; gap: 16px; }
                    .cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 14px; margin-bottom: 22px; }
                    .card { background: var(--card); border: 1px solid var(--border); border-radius: 12px; padding: 16px 18px; box-shadow: 0 1px 2px rgba(0,0,0,0.03); }
                    .card-label { font-size: 12px; color: var(--muted); font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em; }
                    .card-val { font-size: 26px; font-weight: 700; margin-top: 6px; }
                    .val-pass { color: var(--pass); }
                    .val-fail { color: var(--fail); }
                    .val-skip { color: var(--skip); }
                    .toolbar { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; }
                    .filters { display: flex; gap: 8px; flex-wrap: wrap; }
                    .filter-btn { padding: 8px 14px; border-radius: 8px; border: 1px solid var(--border); background: var(--card); cursor: pointer; font-weight: 600; font-size: 13px; color: var(--text); }
                    .filter-btn.active { background: var(--accent); color: #fff; border-color: var(--accent); }
                    .search-input { padding: 8px 12px; border-radius: 8px; border: 1px solid var(--border); min-width: 260px; font-size: 13px; }
                    .table-wrap { background: var(--card); border: 1px solid var(--border); border-radius: 12px; overflow: hidden; box-shadow: 0 1px 3px rgba(0,0,0,0.04); }
                    table { width: 100%; border-collapse: collapse; text-align: left; }
                    thead th { background: #fff7ed; color: #9a3412; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; padding: 12px 14px; border-bottom: 1px solid #fed7aa; }
                    tbody td { padding: 12px 14px; border-bottom: 1px solid var(--border); vertical-align: top; font-size: 13px; }
                    tbody tr:hover { background: #f8fafc; }
                    .cls-pill { display: inline-block; padding: 3px 8px; border-radius: 6px; background: #f1f5f9; font-weight: 600; font-size: 12px; color: #334155; }
                    .method-name { font-weight: 600; color: var(--text); }
                    .method-desc { font-size: 12px; color: var(--muted); margin-top: 3px; }
                    .badge { display: inline-block; padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; }
                    .badge-pass { background: #dcfce7; color: #166534; }
                    .badge-fail { background: #fee2e2; color: #991b1b; }
                    .badge-skip { background: #fef3c7; color: #92400e; }
                    .thumb { width: 128px; height: 72px; object-fit: cover; border-radius: 6px; border: 1px solid var(--border); cursor: zoom-in; transition: transform 0.15s; }
                    .thumb:hover { transform: scale(1.04); }
                    .muted { color: var(--muted); font-size: 12px; }
                    .err-details { margin-top: 8px; }
                    .err-details summary { cursor: pointer; color: var(--fail); font-size: 12px; font-weight: 600; }
                    .err-details pre { background: #fef2f2; color: #7f1d1d; padding: 10px; border-radius: 8px; overflow-x: auto; font-size: 11px; max-height: 220px; }
                    .lightbox { display: none; position: fixed; inset: 0; background: rgba(15,23,42,0.85); z-index: 9999; align-items: center; justify-content: center; padding: 24px; }
                    .lightbox.open { display: flex; }
                    .lightbox-card { background: #fff; border-radius: 12px; max-width: 92vw; max-height: 92vh; padding: 14px; display: flex; flex-direction: column; gap: 10px; }
                    .lightbox-head { display: flex; justify-content: space-between; align-items: center; font-weight: 600; font-size: 14px; }
                    .lightbox-close { border: none; background: #f1f5f9; border-radius: 6px; padding: 6px 10px; cursor: pointer; font-weight: 600; }
                    .lightbox img { max-width: 88vw; max-height: 80vh; border-radius: 8px; border: 1px solid var(--border); }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div>
                        <h1>{{SUITE_NAME}}</h1>
                        <div class="meta">
                          <span><strong>URL:</strong> {{BASE_URL}}</span>
                          <span><strong>Browser:</strong> {{BROWSER}}</span>
                          <span><strong>Started:</strong> {{START_TIME}}</span>
                          <span><strong>Finished:</strong> {{END_TIME}}</span>
                          <span><strong>Run ID:</strong> {{RUN_ID}}</span>
                        </div>
                      </div>
                    </div>

                    <div class="cards">
                      <div class="card"><div class="card-label">Total Tests</div><div class="card-val">{{TOTAL}}</div></div>
                      <div class="card"><div class="card-label">Passed</div><div class="card-val val-pass">{{PASSED}}</div></div>
                      <div class="card"><div class="card-label">Failed</div><div class="card-val val-fail">{{FAILED}}</div></div>
                      <div class="card"><div class="card-label">Skipped</div><div class="card-val val-skip">{{SKIPPED}}</div></div>
                      <div class="card"><div class="card-label">Pass Rate</div><div class="card-val">{{PASS_RATE}}</div></div>
                      <div class="card"><div class="card-label">Test Duration</div><div class="card-val">{{DURATION}}</div></div>
                    </div>

                    <div class="toolbar">
                      <div class="filters">
                        <button class="filter-btn active" onclick="setFilter('ALL', this)">All ({{TOTAL}})</button>
                        <button class="filter-btn" onclick="setFilter('PASS', this)">Passed ({{PASSED}})</button>
                        <button class="filter-btn" onclick="setFilter('FAIL', this)">Failed ({{FAILED}})</button>
                        <button class="filter-btn" onclick="setFilter('SKIP', this)">Skipped ({{SKIPPED}})</button>
                      </div>
                      <input type="text" class="search-input" placeholder="Search workflow or test case..." oninput="setSearch(this.value)" />
                    </div>

                    <div class="table-wrap">
                      <table>
                        <thead>
                          <tr>
                            <th>#</th>
                            <th>Workflow</th>
                            <th>Test Case &amp; Details</th>
                            <th>Status</th>
                            <th>Duration</th>
                            <th>Screenshot</th>
                          </tr>
                        </thead>
                        <tbody id="report-rows">
                          {{ROWS}}
                        </tbody>
                      </table>
                    </div>
                  </div>

                  <div id="lightbox" class="lightbox" onclick="closeLightbox()">
                    <div class="lightbox-card" onclick="event.stopPropagation()">
                      <div class="lightbox-head">
                        <span id="lightbox-title">Screenshot</span>
                        <button class="lightbox-close" onclick="closeLightbox()">Close</button>
                      </div>
                      <img id="lightbox-img" src="" alt="Full Screenshot" />
                    </div>
                  </div>

                  <script>
                    let activeStatus = 'ALL';
                    let searchTerm = '';
                    function applyFilters() {
                      const rows = document.querySelectorAll('#report-rows tr');
                      rows.forEach(row => {
                        const statusMatch = activeStatus === 'ALL' || row.getAttribute('data-status') === activeStatus;
                        const textMatch = !searchTerm || row.innerText.toLowerCase().includes(searchTerm);
                        row.style.display = (statusMatch && textMatch) ? '' : 'none';
                      });
                    }
                    function setFilter(status, btn) {
                      activeStatus = status;
                      document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
                      btn.classList.add('active');
                      applyFilters();
                    }
                    function setSearch(val) {
                      searchTerm = (val || '').toLowerCase().trim();
                      applyFilters();
                    }
                    function openLightbox(src, title) {
                      document.getElementById('lightbox-img').src = src;
                      document.getElementById('lightbox-title').innerText = title;
                      document.getElementById('lightbox').classList.add('open');
                    }
                    function closeLightbox() {
                      document.getElementById('lightbox').classList.remove('open');
                    }
                    document.addEventListener('keydown', e => { if (e.key === 'Escape') closeLightbox(); });
                  </script>
                </body>
                </html>
                """;

        return template
                .replace("{{SUITE_NAME}}", escapeHtml(suiteName))
                .replace("{{BASE_URL}}", escapeHtml(baseUrl))
                .replace("{{BROWSER}}", escapeHtml(browser + (headless ? " (headless)" : "")))
                .replace("{{START_TIME}}", start.format(DISPLAY_TIME_FORMAT))
                .replace("{{END_TIME}}", end.format(DISPLAY_TIME_FORMAT))
                .replace("{{RUN_ID}}", escapeHtml(runId))
                .replace("{{TOTAL}}", String.valueOf(total))
                .replace("{{PASSED}}", String.valueOf(passed))
                .replace("{{FAILED}}", String.valueOf(failed))
                .replace("{{SKIPPED}}", String.valueOf(skipped))
                .replace("{{PASS_RATE}}", String.format(Locale.US, "%.1f%%", passRate))
                .replace("{{DURATION}}", formatDuration(totalDurationMs))
                .replace("{{ROWS}}", rowsHtml.toString());
    }

    private String formatDuration(long ms) {
        if (ms < 1000) {
            return ms + " ms";
        }
        double secs = ms / 1000.0;
        if (secs < 60) {
            return String.format(Locale.US, "%.1f s", secs);
        }
        long mins = (long) (secs / 60);
        double remSecs = secs % 60;
        return String.format(Locale.US, "%dm %.0fs", mins, remSecs);
    }

    private String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String escapeJs(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", " ")
                .replace("\r", "");
    }

    private record TestRecord(
            String className,
            String methodName,
            String description,
            String status,
            long durationMs,
            String screenshotRelPath,
            String errorText
    ) {
    }
}
