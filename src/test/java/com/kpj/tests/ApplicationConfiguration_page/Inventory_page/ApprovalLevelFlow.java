package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ApprovalLevelScreen;
import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/** Shared flow of the PR and PO Approval Level masters: raise the Max of the highest level by 1, Update, verify it is stored, then put the original back. */
abstract class ApprovalLevelFlow extends MasterSaveFlow {

    ApprovalLevelFlow(String reportName) { super(reportName); }

    protected void run(String name, String path) {
        meta("Application Configuration - Inventory - " + name, "Application Configuration > Inventory > " + name,
                "Change the Max of the highest approval level, Update, verify the stored value, and put the original value back.");
        signIn();
        ApprovalLevelScreen screen = new ApprovalLevelScreen(page, name, path);
        if (!open(screen, "Inventory", name)) return;

        double original = screen.storedMax(), changed = original + 1;
        if (original >= 0) screen.enterMax(changed);
        boolean entered = screen.ok();
        step(page, "Edit " + ApprovalLevelScreen.LEVEL + " and enter a new Max", "All levels are already set up, so click Edit on " + ApprovalLevelScreen.LEVEL + " and raise its Max by 1",
                "The new Max is entered", entered ? "Max changed from " + amount(original) + " to " + amount(changed) : "Problem — " + screen.problems, entered ? "PASS" : "FAIL");
        if (!entered) { addSummary("Result", "FAILED — " + screen.problems); return; }

        screen.submit("Update");
        boolean ok = toastStep(screen, "Update", "");

        double stored = screen.reload() ? screen.storedMax() : -1;
        if (ok) step(page, "Verify entered data is stored in the table", "Search " + ApprovalLevelScreen.LEVEL + " in the table's search box", "The new Max is shown",
                stored == changed ? "Found in the table with Max = " + amount(changed) : "The table does not show the new Max, although the save showed a success message", stored == changed ? "PASS" : "FAIL");

        boolean restored = stored >= 0 && stored != original;
        if (restored) {
            screen.enterMax(original);
            if (screen.ok()) screen.submit("Update");
            stored = screen.reload() ? screen.storedMax() : -1;
        }
        boolean asBefore = stored == original;
        step(page, "Make sure the original Max is in place", restored ? "Enter the original Max again and click Update" : "Search " + ApprovalLevelScreen.LEVEL + " in the table",
                "Max is " + amount(original) + ", as before the test",
                asBefore ? "Max is " + amount(original) + (restored ? " again (restored)" : " (it was not changed)")
                         : "Please check " + ApprovalLevelScreen.LEVEL + " and set its Max back to " + amount(original) + " manually", asBefore ? "PASS" : "FAIL");
        if (ok) addSummary("Result", stored == original ? "Saved, verified and restored" : "FAILED — the original Max was not restored");
    }

    private static String amount(double value) { return String.format("%,.2f", value); }
}
