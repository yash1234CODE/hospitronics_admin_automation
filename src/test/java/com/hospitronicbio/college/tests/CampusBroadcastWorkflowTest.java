package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class CampusBroadcastWorkflowTest extends BaseTest {

    private static final String SECTION = "Campus Broadcast";

    @Test(priority = 1, description = "10.1 Events & Calendar: Navigate, verify table, search, and open Create Event modal")
    public void testEventsAndCalendarWorkflow() {
        navigateAndVerifyModule(SECTION, "Events & Calendar", "campus-events", "Events & Calendar");
        Assert.assertTrue(modulePage.isTableRendered(), "Events & Calendar table should be rendered.");
        modulePage.searchAndClear("Workshop");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Schedule Event", "Create", "Add Event", "New Event"),
                "Create Event modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "10.2 Notice Board: Navigate, verify table, search, and open Create Notice modal")
    public void testNoticeBoardWorkflow() {
        navigateAndVerifyModule(SECTION, "Notice Board", "campus-notices", "Notice Board");
        Assert.assertTrue(modulePage.isTableRendered(), "Notice Board table should be rendered.");
        modulePage.searchAndClear("Exam");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "Post Notice", "Add Notice"),
                "Create Notice modal should open and close cleanly.");
    }

    @Test(priority = 3, description = "10.3 Custom Notification: Navigate, verify templates table, search, and open Create modal")
    public void testCustomNotificationWorkflow() {
        navigateAndVerifyModule(SECTION, "Custom Notification", "custom-notification", "Custom Notifications");
        Assert.assertTrue(modulePage.isTableRendered(), "Custom Notifications table should be rendered.");
        modulePage.searchAndClear("Reminder");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Create", "New Template", "Add"),
                "Create Notification Template modal should open and close cleanly.");
    }
}
