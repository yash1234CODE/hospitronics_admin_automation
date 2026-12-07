package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class CentralLibraryWorkflowTest extends BaseTest {

    private static final String SECTION = "Central Library";

    @Test(priority = 1, description = "9.1 Book Catalogue: Navigate, verify catalogue table, search, and open Create Book modal")
    public void testBookCatalogueWorkflow() {
        navigateAndVerifyModule(SECTION, "Book Catalogue", "library-catalogue", "Book Catalogue");
        Assert.assertTrue(modulePage.isTableRendered(), "Book Catalogue table should be rendered.");
        modulePage.searchAndClear("Gray");
        Assert.assertTrue(modulePage.verifyCreateModalOpensAndClosesIfPresent("Add Book", "Create", "New Book"),
                "Add Book modal should open and close cleanly.");
    }

    @Test(priority = 2, description = "9.2 Borrow Requests: Navigate, verify Borrow Requests table, tabs, and search")
    public void testBorrowRequestsWorkflow() {
        navigateAndVerifyModule(SECTION, "Borrow Requests", "library-requests", "Borrow Requests");
        Assert.assertTrue(modulePage.isTableRendered(), "Borrow Requests table should be rendered.");
        modulePage.clickTabIfPresent("Pending");
        modulePage.clickTabIfPresent("All");
        modulePage.searchAndClear("MBBS");
        modulePage.triggerRefreshIfPresent();
    }

    @Test(priority = 3, description = "9.3 Issued Books Tracking: Navigate, verify Issued Books Tracking table, tabs, and search")
    public void testIssuedBooksTrackingWorkflow() {
        navigateAndVerifyModule(SECTION, "Issued Books Tracking", "library-issues", "Issued Books Tracking");
        Assert.assertTrue(modulePage.isTableRendered(), "Issued Books Tracking table should be rendered.");
        modulePage.clickTabIfPresent("Overdue");
        modulePage.clickTabIfPresent("All");
        modulePage.searchAndClear("ISBN");
        modulePage.triggerRefreshIfPresent();
    }
}
