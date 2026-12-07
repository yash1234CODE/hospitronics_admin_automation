package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ExaminationsResultsWorkflowTest extends BaseTest {

    private static final String SECTION = "Examinations & Results";

    @Test(priority = 1, description = "6.1 Examination Schedule: Navigate, verify table, search, and open Create modal safely")
    public void testExaminationScheduleWorkflow() {
        navigateAndVerifyModule(SECTION, "Examinations Schedule", "exams-management", "Examinations Schedule");
        Assert.assertTrue(modulePage.isTableRendered(), "Examinations Schedule table should be rendered.");
        modulePage.searchAndClear("Final");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("New Examination", "Create", "Add Examination", "Schedule"),
                "Create Examination modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "6.2 Results Entry: Navigate, verify Examination Results & Evaluation view")
    public void testExamResultsEntryWorkflow() {
        navigateAndVerifyModule(SECTION, "Exam Results Entry", "results-exam", "Examination Results");
        modulePage.triggerRefreshIfPresent();
        modulePage.searchAndClear("Exam");
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(), "Exam Results Entry should load cleanly.");
    }

    @Test(priority = 3, description = "6.3 Promotions: Navigate, verify Student Promotions & Academic Progression view")
    public void testStudentPromotionsWorkflow() {
        navigateAndVerifyModule(SECTION, "Student Promotions", "student-promotions", "Student Promotions");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(), "Student Promotions should load cleanly.");
    }

    @Test(priority = 4, description = "6.4 Backlogs: Navigate, verify Student Backlogs & Supplementary Tracking view")
    public void testStudentBacklogsWorkflow() {
        navigateAndVerifyModule(SECTION, "Student Backlogs", "results-backlogs", "Student Backlogs");
        modulePage.triggerRefreshIfPresent();
        modulePage.searchAndClear("MBBS");
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(), "Student Backlogs should load cleanly.");
    }
}
