package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ClinicalPracticalWorkflowTest extends BaseTest {

    private static final String SECTION = "Clinical & Practical";

    @Test(priority = 1, description = "5.1 Batch Groups: Navigate, verify Batch Groups & Split view")
    public void testBatchGroupsWorkflow() {
        navigateAndVerifyModule(SECTION, "Batch Groups & Split", "clinical-batch-groups", "Batch Groups");
        Assert.assertTrue(modulePage.isTableRendered(), "Batch Groups table should be rendered.");
        modulePage.searchAndClear("Group");
        modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add", "Split", "New Group");
    }

    @Test(priority = 2, description = "5.2 Clinical Rotations: Navigate, verify rotations table and modal")
    public void testClinicalRotationsWorkflow() {
        navigateAndVerifyModule(SECTION, "Clinical Rotations", "timetable-clinical-rotations", "Clinical Rotations");
        Assert.assertTrue(modulePage.isTableRendered(), "Clinical Rotations table should be rendered.");
        modulePage.searchAndClear("Ward");
        modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add", "Schedule", "Generate");
    }

    @Test(priority = 3, description = "5.3 Logbook Manager: Navigate, toggle views, search, and open Create modal safely")
    public void testLogbookManagerWorkflow() {
        navigateAndVerifyModule(SECTION, "Logbook Manager", "logbook-manager", "Logbook Management", "Logbook");
        modulePage.clickTabIfPresent("Table View");
        modulePage.clickTabIfPresent("Grid View");
        modulePage.searchAndClear("MBBS");
        modulePage.triggerRefreshIfPresent();
        modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "New Logbook", "Add");
    }
}
