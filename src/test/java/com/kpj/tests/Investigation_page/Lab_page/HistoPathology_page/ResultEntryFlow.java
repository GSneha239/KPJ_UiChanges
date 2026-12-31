package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;

import com.google.gson.JsonObject;
import com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoResultEntry;

import java.util.List;

/** Enters, saves and checks a histology result; used for Histo Result Entry and for Histo Result Entry Admin Auth. */
abstract class ResultEntryFlow extends HistoFlow {

    private HistoResultEntry entry;

    protected ResultEntryFlow(String reportName) { super(reportName); }

    protected void resultEntry(HistoResultEntry screen) {
        entry = screen;
        if (!begin(screen)) return;
        entry.pickIn("hsSub", "Select", "Sub Group");
        asks("Search without a Sub Group", "Search", "Leave Sub Group empty and click Search", "A message asks for the sub group", "sub ?group");
        patientSteps("hsMrn");
        // Save is only switched on after a search with the status Pending
        String filter = entry.enterFilter("Pending");
        boolean answered = entry.searchOrders();
        JsonObject order = searchStep(filter, answered, "Select the order, enter the result, Gross, Save, verify the message, verify entered data is stored and Print Preview");
        if (order != null) flow(order);
        summary();
    }

    private void flow(JsonObject order) {
        exports("CSV", "Excel", "PDF");
        entry.fresh();
        if (!orderStep(order)) return;
        boolean open = entry.openEntry();
        if (!result("Open the result window", "Click Edit in Test Details", "The result window opens", open, "The window opened: " + entry.windowTitle(), "The window did not open. A level must be selected in Levels for it.")) return;
        step(entry, "Enter the result - Clinical History", "Fill the tab Clinical History", entry.fillClinicalHistory());
        step(entry, "Enter the result - Template", "Fill the tab Template", entry.fillTemplate());
        entry.fresh();
        String items = entry.items();
        result("Item Detail", "Open the tab Item Detail", "The items of the test are shown", entry.ok(), "Shown: " + items, "The tab did not open.");
        gross();
        if (!entry.canSave()) {
            entry.fresh();
            manual("Save", "Click Save", "A success message appears", "Not tested: Save is switched off for this result. It is only on for a pending result and a login with the right to add or edit.");
            return;
        }
        if (!saveStep("Save", "Save")) return;
        entry.closeOtherTabs();
        stored(order);
    }

    private void step(HistoResultEntry screen, String name, String how, String entered) {
        result(name, how, "All details are entered", screen.ok(), entered, "Not all details could be entered.");
    }

    private void gross() {
        if (!entry.selectSpecimen()) {
            entry.fresh();
            manual("Gross", "Select a specimen in the tab Specimen List and click Gross", "The Gross window opens", "Not tested: the tab Specimen List has no specimen for this test.");
            return;
        }
        if (!result("Gross - open the window", "Select a specimen in the tab Specimen List and click Gross", "The Gross window opens", entry.openGross(), "The window opened", "The window did not open.")) return;
        String made = entry.fillGross();
        if (result("Gross - enter the details", "Enter No of Casset/Block, click Make and enter the comment and the note", "All details are entered", entry.ok(), made, "Not all details could be entered.")) saveStep("Gross", "Save");
        if (page.locator("#hsBlocks:visible").count() > 0) entry.pressInWindow("Close");
    }

    /** Looks for the result with the final impression of this run. */
    private void stored(JsonObject order) {
        String shown = "";
        for (String status : List.of("Completed", "Pending")) {
            entry.closeWindow();
            entry.enterFilter(status);
            if (!entry.searchOrders() || entry.selectOrder(order) == 0 || !entry.openEntry()) continue;
            shown = entry.storedImpression();
            if (shown.equals(entry.finalImpression())) break;
        }
        entry.fresh();
        boolean ok = shown.equals(entry.finalImpression());
        result("Verify entered data is stored", "Search again, select the same order, click Edit and look at Final Impression", "The saved result is shown", ok, "Stored: Final Impression \"" + shown + "\"",
                shown.isEmpty() ? "The result is not shown, although the save showed a success message." : "Final Impression shows \"" + shown + "\" instead of \"" + entry.finalImpression() + "\".");
        if (ok) report("Print Preview", "Click Print Preview in the result window", "The histology report opens", () -> entry.inWindow("button:has-text('Print Preview')").first());
    }
}
