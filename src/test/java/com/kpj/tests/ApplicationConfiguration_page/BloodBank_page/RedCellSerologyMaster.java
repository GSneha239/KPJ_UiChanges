package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

import java.util.List;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Red Cell Serology Master</b>: Add, select a Blood Group, add a
 * Cell Grouping and a Serum Grouping row, Submit, verify the success toast, then search the blood group and open
 * it to check the rows. Each blood group can be added once; when all are used, a saved record is edited instead.
 */
public class RedCellSerologyMaster extends MasterSaveFlow {

    public RedCellSerologyMaster() { super("ApplicationConfig_BloodBank_RedCellSerologyMaster"); }

    public static void main(String[] args) {
        RedCellSerologyMaster t = new RedCellSerologyMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Red Cell Serology Master", "Application Configuration > Blood Bank > Red Cell Serology Master",
                "Select a Blood Group, add Cell Grouping and Serum Grouping, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.RedCellSerologyMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.RedCellSerologyMaster(page);
        if (!open(screen, "Blood Bank", "Red Cell Serology Master")) return;

        List<String> saved = screen.savedRows();
        if (!add(screen)) return;
        boolean isNew = screen.selectUnusedBloodGroup(saved);
        boolean ready = isNew;
        if (!isNew && screen.ok() && !saved.isEmpty()) {
            ready = screen.navigateViaMenu() && screen.openRecord(saved.get(0).split(" \\| ")[0]);
            if (ready) screen.clearGroupings();
        }
        step(page, "Select Blood Group", "Select a Blood Group that has no record yet", "A Blood Group is selected",
                !ready ? "Problem — " + screen.problems
                       : isNew ? "Selected " + screen.bloodGroup
                       : "Every blood group already has a record, so the saved record for " + screen.bloodGroup + " was opened to change it", ready ? "PASS" : "FAIL");
        if (!ready) { addSummary("Result", "FAILED — no Blood Group could be selected"); return; }

        for (String section : new String[]{screen.CELL, screen.SERUM}) {
            String entered = screen.addGrouping(section);
            step(page, "Add " + section, "In " + section + ", select Red Cell Serology Group and Result; click Add", "The row is added",
                    screen.ok() ? entered : "Problem — " + screen.problems, screen.ok() ? "PASS" : "FAIL");
            if (!screen.ok()) { addSummary("Result", "FAILED — " + screen.problems); return; }
        }

        screen.submit("Submit");
        if (!toastStep(screen, "Submit", "")) return;

        boolean listed = screen.isListed();
        step(page, "Verify entered data is stored in the table", "Search the Blood Group in the table's search box", "The saved record is listed",
                listed ? "Found in the table: " + screen.bloodGroup : "The record was not found in the table, although the save showed a success message", listed ? "PASS" : "FAIL");
        if (!listed) { addSummary("Result", "FAILED — saved but not found in the table"); return; }

        boolean stored = screen.openRecord(screen.bloodGroup) && screen.hasGrouping(screen.CELL) && screen.hasGrouping(screen.SERUM);
        step(page, "Open the saved record and verify the groupings", "Click Edit on the saved record", "The Cell Grouping and Serum Grouping rows are shown",
                stored ? "Both groupings are shown with Result = " + screen.result : "The groupings that were added are not shown " + screen.problems, stored ? "PASS" : "FAIL");
        addSummary("Blood Group / Result", screen.bloodGroup + " / " + screen.result + (isNew ? " (new record)" : " (changed record)"));
        addSummary("Result", stored ? "Saved and found in the table" : "FAILED — the groupings were not stored");
    }
}
