package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AdministrationWorkflowTest extends BaseTest {

    private static final String SECTION = "Administration";

    @Test(priority = 1, description = "13.1 College Profile: Navigate, verify profile page and refresh cleanly")
    public void testCollegeProfileWorkflow() {
        navigateAndVerifyModule(SECTION, "College Profile", "profile", "College Profile");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(), "College Profile should render without errors.");
    }

    @Test(priority = 2, description = "13.2 Access Control & Staff: Navigate, verify sub-admin table and Add Staff modal")
    public void testAccessControlAndStaffWorkflow() {
        navigateAndVerifyModule(SECTION, "Access Control & Staff", "access-management", "Access Control & Staff");
        Assert.assertTrue(modulePage.isTableRendered(), "Access Control & Staff table should be rendered.");
        modulePage.triggerRefreshIfPresent();
        modulePage.verifyCreateModalOpensAndClosesIfPresent("Add Staff", "Create Staff", "Add Sub-Admin", "New Staff", "Invite");
    }
}
