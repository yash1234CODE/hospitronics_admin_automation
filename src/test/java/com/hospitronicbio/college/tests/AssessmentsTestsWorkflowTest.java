package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AssessmentsTestsWorkflowTest extends BaseTest {

    private static final String SECTION = "Assessments & Tests";

    @Test(priority = 1, description = "7.1 Question Bank: Navigate, verify Question Bank table, search, and open Create MCQ modal")
    public void testQuestionBankWorkflow() {
        navigateAndVerifyModule(SECTION, "Question Bank", "question-bank", "Question Bank");
        modulePage.triggerRefreshIfPresent();
        modulePage.searchAndClear("Anatomy");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Add Question", "Create Question", "Add MCQ", "Create"),
                "Create Question modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "7.2 Online Tests & Quizzes: Navigate, verify assessments list and refresh")
    public void testOnlineTestsAndQuizzesWorkflow() {
        navigateAndVerifyModule(SECTION, "Online Tests & Quizzes", "assessment-list", "Online Tests & Quizzes");
        Assert.assertTrue(modulePage.isTableRendered(), "Assessments list table should be rendered.");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.verifyButtonPresent("Create", "New Assessment", "Build"),
                "Create Assessment button should be visible.");
    }

    @Test(priority = 3, description = "7.3 Online Test Results: Navigate, verify Online Tests Results & Evaluations list")
    public void testOnlineTestResultsWorkflow() {
        navigateAndVerifyModule(SECTION, "Online Tests Results", "assessment-results", "Online Tests Results");
        Assert.assertTrue(modulePage.isTableRendered(), "Online Tests Results table should be rendered.");
        modulePage.triggerRefreshIfPresent();
    }
}
