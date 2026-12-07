package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class StudentDirectoryWorkflowTest extends BaseTest {

    private static final String SECTION = "Student Directory";

    @Test(priority = 1, description = "3.1 Students Overview: Navigate, verify stats & refresh")
    public void testStudentsOverviewWorkflow() {
        navigateAndVerifyModule(SECTION, "Students Overview", "student-stats", "Students Overview");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(), "Students Overview should render cleanly.");
    }

    @Test(priority = 2, description = "3.2 Student List: Navigate, verify table, search, view details if present, and open Create modal")
    public void testStudentListWorkflow() {
        navigateAndVerifyModule(SECTION, "Student List", "student-list", "Student List");
        Assert.assertTrue(modulePage.isTableRendered(), "Student List table should be rendered.");
        modulePage.searchAndClear("MBBS");
        modulePage.inspectFirstRowViewIfAvailable();
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add Student", "Add"),
                "Add Student modal should open and close cleanly.");
    }
}
