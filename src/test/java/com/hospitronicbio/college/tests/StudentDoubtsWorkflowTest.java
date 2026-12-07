package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class StudentDoubtsWorkflowTest extends BaseTest {

    private static final String SECTION = "Student Doubts";

    @Test(priority = 1, description = "11.1 Student Doubt Management: Navigate, verify table, search, and inspect doubt details if available")
    public void testStudentDoubtManagementWorkflow() {
        navigateAndVerifyModule(SECTION, "Student Doubts", "doubts-management", "Student Doubts Management");
        Assert.assertTrue(modulePage.isTableRendered(), "Student Doubts table should be rendered.");
        modulePage.searchAndClear("Anatomy");
        modulePage.triggerRefreshIfPresent();
        modulePage.inspectFirstRowViewIfAvailable();
    }
}
