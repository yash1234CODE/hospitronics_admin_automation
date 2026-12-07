package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class HelpdeskWorkflowTest extends BaseTest {

    private static final String SECTION = "Helpdesk";

    @Test(priority = 1, description = "12.1 Ticket Directory: Navigate, verify Tickets Directory table, status tabs, search, and detail view")
    public void testTicketDirectoryWorkflow() {
        navigateAndVerifyModule(SECTION, "Ticket Directory", "ticket-list", "Tickets Directory");
        Assert.assertTrue(modulePage.isTableRendered(), "Tickets Directory table should be rendered.");
        modulePage.clickTabIfPresent("Pending");
        modulePage.clickTabIfPresent("All Tickets");
        modulePage.searchAndClear("TKT");
        modulePage.triggerRefreshIfPresent();
        modulePage.inspectFirstRowViewIfAvailable();
    }

    @Test(priority = 2, description = "12.2 Support Management: Navigate to Support Admin Desk, verify Tickets & FAQ Knowledgebase tabs and modals")
    public void testSupportManagementWorkflow() {
        sidebar.navigateByHash("support");
        Assert.assertTrue(modulePage.pageHasNoFatalErrorBanner(), "Support Admin Desk should not show 403 or fatal error.");
        Assert.assertTrue(modulePage.hasHeadingMatching("Tickets & FAQ Management", "Support Tickets", "Support Admin Desk"),
                "Support Admin Desk heading should be visible.");

        Assert.assertTrue(modulePage.isTableRendered(), "Support Tickets table should be rendered.");
        modulePage.verifyCreateModalOpensAndClosesIfPresent("New Ticket");

        Assert.assertTrue(modulePage.clickTabIfPresent("FAQ Knowledgebase"), "Should switch to FAQ Knowledgebase tab.");
        modulePage.verifyCreateModalOpensAndClosesIfPresent("Add FAQ");
        modulePage.clickTabIfPresent("Support Tickets");
    }
}
