package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class FacultyStaffWorkflowTest extends BaseTest {

    private static final String SECTION = "Faculty & Staff";

    @Test(priority = 1, description = "2.1 Departments: Navigate, verify table, search, and open Create modal safely")
    public void testDepartmentsWorkflow() {
        navigateAndVerifyModule(SECTION, "Departments", "faculty-departments", "Departments");
        Assert.assertTrue(modulePage.isTableRendered(), "Departments table should be rendered.");
        modulePage.searchAndClear("Anatomy");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Department modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "2.2 Designations: Navigate, verify table, search, and open Create modal safely")
    public void testDesignationsWorkflow() {
        navigateAndVerifyModule(SECTION, "Designations", "faculty-designations", "Designations");
        Assert.assertTrue(modulePage.isTableRendered(), "Designations table should be rendered.");
        modulePage.searchAndClear("Professor");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Designation modal should open and close cleanly.");
    }

    @Test(priority = 3, description = "2.3 Employment Types: Navigate, verify table, search, and open Create modal safely")
    public void testEmploymentTypesWorkflow() {
        navigateAndVerifyModule(SECTION, "Employment Types", "faculty-employment-types", "Employment Types");
        Assert.assertTrue(modulePage.isTableRendered(), "Employment Types table should be rendered.");
        modulePage.searchAndClear("Full-Time");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Employment Type modal should open and close cleanly.");
    }

    @Test(priority = 4, description = "2.4 Faculty Directory: Navigate, verify directory table, inspect view if present, and open Create modal")
    public void testFacultyDirectoryWorkflow() {
        navigateAndVerifyModule(SECTION, "Faculty Directory", "faculty-list", "Faculty Directory");
        Assert.assertTrue(modulePage.isTableRendered(), "Faculty Directory table should be rendered.");
        modulePage.searchAndClear("Dr");
        modulePage.inspectFirstRowViewIfAvailable();
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add Faculty", "Add"),
                "Add Faculty modal should open and close cleanly.");
    }
}
