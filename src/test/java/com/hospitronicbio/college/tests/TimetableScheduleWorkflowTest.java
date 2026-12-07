package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class TimetableScheduleWorkflowTest extends BaseTest {

    private static final String SECTION = "Timetable & Schedule";

    @Test(priority = 1, description = "4.1 Lectures Master: Navigate, verify table, search, and open Create modal safely")
    public void testLecturesMasterWorkflow() {
        navigateAndVerifyModule(SECTION, "Lectures Master", "timetable-lectures", "Lectures Master");
        Assert.assertTrue(modulePage.isTableRendered(), "Lectures Master table should be rendered.");
        modulePage.searchAndClear("Anatomy");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Add Lecture", "New Lecture"),
                "Create Lecture modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "4.2 Lecture Schedules: Navigate, verify schedule table & search")
    public void testLectureSchedulesWorkflow() {
        navigateAndVerifyModule(SECTION, "Lecture Schedules", "timetable-schedules", "Lecture Schedules");
        Assert.assertTrue(modulePage.isTableRendered(), "Lecture Schedules table should be rendered.");
        modulePage.searchAndClear("Lecture");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.verifyButtonPresent("Schedule Lecture"),
                "Schedule Lecture button should be visible.");
    }

    @Test(priority = 3, description = "4.3 Timetable View & Export: Navigate, switch Day/Week views, open Export Timetable modal")
    public void testTimetableViewAndExportWorkflow() {
        navigateAndVerifyModule(SECTION, "Timetable View & Export", "timetable-viewer", "Timetable View & Export");
        modulePage.clickTabIfPresent("Day");
        modulePage.clickTabIfPresent("Week");
        modulePage.triggerRefreshIfPresent();
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Export Timetable", "Export"),
                "Export Timetable modal should open and close cleanly.");
    }
}
