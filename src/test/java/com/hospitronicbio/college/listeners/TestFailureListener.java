package com.hospitronicbio.college.listeners;

import com.hospitronicbio.college.driver.DriverManager;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TestFailureListener implements ITestListener {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    @Override
    public void onTestFailure(ITestResult result) {
        try {
            WebDriver driver = DriverManager.getDriver();
            if (driver instanceof TakesScreenshot ts) {
                byte[] png = ts.getScreenshotAs(OutputType.BYTES);
                Path dir = Paths.get("target", "screenshots");
                Files.createDirectories(dir);
                String name = result.getTestClass().getRealClass().getSimpleName()
                        + "_" + result.getMethod().getMethodName()
                        + "_" + LocalDateTime.now().format(TS_FORMAT) + ".png";
                Files.write(dir.resolve(name), png);
            }
        } catch (IOException | IllegalStateException ignored) {
            // Driver may not be initialized or screenshot directory unavailable
        }
    }
}
