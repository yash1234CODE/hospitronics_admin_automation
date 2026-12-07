package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AcademicSetupWorkflowTest extends BaseTest {

    private static final String SECTION = "Academic Setup";

    @Test(priority = 1, description = "1.1 Courses: Navigate, verify table, search, and open Create modal safely")
    public void testCoursesWorkflow() {
        navigateAndVerifyModule(SECTION, "Degree & Courses", "academic-courses", "Degree & Courses");
        Assert.assertTrue(modulePage.isTableRendered(), "Courses table should be rendered.");
        modulePage.searchAndClear("MBBS");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add Course"),
                "Create Course modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "1.2 Academic Years: Navigate, verify table, search, and open Create modal safely")
    public void testAcademicYearsWorkflow() {
        navigateAndVerifyModule(SECTION, "Academic Years", "academic-years", "Academic Years");
        Assert.assertTrue(modulePage.isTableRendered(), "Academic Years table should be rendered.");
        modulePage.searchAndClear("2026");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Academic Year modal should open and close cleanly.");
    }

    @Test(priority = 3, description = "1.3 Terms/Phases: Navigate, verify table, search, and open Create modal safely")
    public void testTermsPhasesWorkflow() {
        navigateAndVerifyModule(SECTION, "Academic Terms (Phases)", "academic-terms", "Academic Terms");
        Assert.assertTrue(modulePage.isTableRendered(), "Academic Terms table should be rendered.");
        modulePage.searchAndClear("Phase");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Academic Term modal should open and close cleanly.");
    }

    @Test(priority = 4, description = "1.4 Subjects: Navigate, verify table, search, and open Create modal safely")
    public void testSubjectsWorkflow() {
        navigateAndVerifyModule(SECTION, "Subjects Master", "academic-subjects", "Subjects Master");
        Assert.assertTrue(modulePage.isTableRendered(), "Subjects Master table should be rendered.");
        modulePage.searchAndClear("Anatomy");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Subject modal should open and close cleanly.");
    }

    @Test(priority = 5, description = "1.5 Student Batches: Navigate, verify table, search, and open Create modal safely")
    public void testStudentBatchesWorkflow() {
        navigateAndVerifyModule(SECTION, "Student Batches", "academic-batches", "Student Batches");
        Assert.assertTrue(modulePage.isTableRendered(), "Student Batches table should be rendered.");
        modulePage.searchAndClear("Batch");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add"),
                "Create Batch modal should open and close cleanly.");
    }
}
