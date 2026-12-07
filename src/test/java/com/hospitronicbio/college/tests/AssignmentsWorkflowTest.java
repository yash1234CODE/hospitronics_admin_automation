package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AssignmentsWorkflowTest extends BaseTest {

    private static final String SECTION = "Assignments";

    @Test(priority = 1, description = "8.1 Assignments Directory: Navigate, verify table, refresh, and open Create modal safely")
    public void testAssignmentsDirectoryWorkflow() {
        navigateAndVerifyModule(SECTION, "Assignments Directory", "assignment-list", "Assignments Directory");
        Assert.assertTrue(modulePage.isTableRendered(), "Assignments Directory table should be rendered.");
        modulePage.triggerRefreshIfPresent();
        modulePage.searchAndClear("Assignment");
        modulePage.verifyCreateModalOpensAndClosesIfPresent("Create Assignment", "Create", "New Assignment");
    }

    @Test(priority = 2, description = "8.2 Submissions & Results: Navigate, verify Assignment Submissions & Results view")
    public void testAssignmentSubmissionsAndResultsWorkflow() {
        navigateAndVerifyModule(SECTION, "Submissions & Results", "assignment-results", "Assignment Submissions & Results");
        Assert.assertTrue(modulePage.isTableRendered(), "Assignment Submissions & Results table should be rendered.");
        modulePage.triggerRefreshIfPresent();
        modulePage.searchAndClear("Assignment");
    }
}
