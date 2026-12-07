package com.hospitronicbio.college.base;

import com.hospitronicbio.college.pages.CrudPage;
import org.openqa.selenium.WebElement;
import org.testng.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;



/**
 * One full Create -> Edit -> Status toggle -> Delete cycle for a master-data module, with guaranteed cleanup.
 * The caller must already be on the module's list page.
 */
public final class CrudLifecycle {

    private CrudLifecycle() {
    }

    public static void run(CrudPage crud, String module, String[] createButtonKeywords,
                           Map<String, String> fieldOverrides, boolean checkEmptySubmit) {
        String marker = crud.newName();
        StringBuilder steps = new StringBuilder();
        List<String> problems = new ArrayList<>();
        log(steps, "[" + module + "] record marker: " + marker);

        try {
            // 0. Remove leftovers from an earlier killed run so names/codes cannot clash.
            try {
                int pre = crud.deleteAllAutomationRecords();
                log(steps, "Pre-clean removed " + pre + " leftover record(s)");
            } catch (RuntimeException e) {
                log(steps, "Pre-clean skipped: " + e);
            }
            // 1. Required-field validation: an empty form must not be accepted.
            crud.openCreateModal(createButtonKeywords);
            log(steps, "Create modal opened");
            if (checkEmptySubmit) {
                boolean rejected = crud.submitEmptyFormAndCheckRejected();
                log(steps, "Empty submit " + (rejected ? "rejected (validation works)" : "ACCEPTED"));
                if (!rejected) {
                    problems.add("Empty form was accepted and the modal closed - required-field validation is missing. "
                            + "A blank record may have been created; check the list manually.");
                }
            }
            if (!crud.isModalOpen()) {
                crud.openCreateModal(createButtonKeywords);
            }

            // 2. Fill every field and save.
            CrudPage.FillResult filled = crud.fillCreateForm(marker, fieldOverrides);
            log(steps, "Filled: " + filled);
            Assert.assertFalse(filled.primaryValue.isEmpty(),
                    "No name-like text field was found/filled in the Create modal, so the record cannot be tracked.");
            if (filled.unfilledCustomSelects > 0) {
                log(steps, "WARNING: " + filled.unfilledCustomSelects + " dropdown(s) had no options to pick");
            }
            crud.clickSubmit();
            boolean closed = crud.waitForModalClosed(6);
            // e.g. Academic Terms: "Sequence 5 is already assigned ... please use sequence 7" -> retry with that number
            for (int retry = 0; !closed && retry < 3 && crud.applySuggestedSequence(); retry++) {
                log(steps, "Form suggested a different sequence number; retrying");
                crud.clickSubmit();
                closed = crud.waitForModalClosed(6);
            }
            if (!closed) {
                closed = crud.waitForModalClosed(10);
            }
            Assert.assertTrue(closed, "Create did not complete (modal still open). Page feedback: ["
                    + crud.getVisibleFeedback() + "]. Messages seen while saving: [" + crud.recentFeedback()
                    + "]. Filled: " + filled);
            log(steps, "Saved; modal closed. Feedback: [" + crud.getVisibleFeedback() + "]");

            // 3. The new record must show up in the list.
            crud.searchFor(marker);
            Assert.assertTrue(crud.waitForRow(marker, true, 15), "Created record '" + marker + "' not found in the table.");
            log(steps, "Record found in table");

            // 4. Edit: rename and save.
            String edited = crud.editedName(marker);
            crud.clickEdit(crud.findRow(marker));
            crud.renamePrimaryField(marker, edited);
            crud.clickSubmit();
            Assert.assertTrue(crud.waitForModalClosed(15), "Edit did not complete (modal still open). Page feedback: ["
                    + crud.getVisibleFeedback() + "]. Messages seen while saving: [" + crud.recentFeedback() + "]");
            crud.searchFor(edited);
            Assert.assertTrue(crud.waitForRow(edited, true, 15), "Edited record '" + edited + "' not found in the table.");
            log(steps, "Edit saved and verified");

            // 5. Status toggle (only where the module has one): flip, verify, flip back.
            Boolean toggled = crud.toggleStatus(edited);
            if (toggled == null) {
                log(steps, "No status toggle on this module - skipped");
            } else if (!toggled) {
                problems.add("Status toggle was clicked but the status text did not change.");
            } else {
                log(steps, "Status toggled; now " + crud.statusOf(edited));
                Boolean back = crud.toggleStatus(edited);
                if (back == null || !back) {
                    problems.add("Status toggle could not be flipped back.");
                }
            }

            // 6. Delete and verify it is gone.
            WebElement row = crud.findRow(edited);
            Assert.assertNotNull(row, "Record disappeared before the delete step.");
            crud.deleteRow(row);
            Assert.assertTrue(crud.waitForRow(edited, false, 15), "Deleted record '" + edited + "' is still listed. Dialog left open: ["
                    + crud.describeOpenModal() + "]. Feedback: [" + crud.getVisibleFeedback() + "]");
            log(steps, "Deleted and verified gone");
        } catch (AssertionError | RuntimeException e) {
            throw new AssertionError("[" + module + "] " + e.getMessage() + "\nSteps so far:\n" + steps, e);
        } finally {
            cleanup(crud, module, steps);
        }

        Assert.assertTrue(problems.isEmpty(), "[" + module + "] " + String.join(" / ", problems) + "\nSteps:\n" + steps);
    }

    /** Removes any leftover AutoTest records (e.g. when a step above failed halfway). Never throws. */
    private static void cleanup(CrudPage crud, String module, StringBuilder steps) {
        try {
            int removed = crud.deleteAllAutomationRecords();
            log(steps, "Cleanup removed " + removed + " leftover record(s)");
        } catch (Throwable t) {
            System.err.println("[" + module + "] CLEANUP FAILED - delete records starting with '" + CrudPage.PREFIX
                    + "' manually. Cause: " + t);
        }
    }

    private static void log(StringBuilder steps, String line) {
        steps.append(" - ").append(line).append('\n');
        System.out.println(line);
    }
}