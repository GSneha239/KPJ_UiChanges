package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>OT Scheduling Master</b>: Add, enter OT Theatre, OT Table, Start Time, End Time and Days,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class OtSchedulingMaster extends MasterSaveFlow {

    public OtSchedulingMaster() { super("ApplicationConfiguration_OTConfiguration_OtSchedulingMaster"); }

    public static void main(String[] args) {
        OtSchedulingMaster t = new OtSchedulingMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - OT Scheduling Master", "Application Configuration > OT Configuration > OT Scheduling Master",
                "Enter OT Theatre, OT Table, Start Time, End Time and Days, Submit, verify the success message and the saved record.");
        signIn();
        // an OT Table can have only one schedule, so every run adds its own table first
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtTable table = new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtTable(page);
        table.module("OT Configuration");
        boolean tableAdded = table.navigateViaMenu() && table.clickAdd();
        String entered = tableAdded ? table.fillDetails() : "";
        if (tableAdded && table.ok()) table.submit("Submit");
        tableAdded = table.saveSucceeded();
        step(table.toastPng != null ? table.toastPng : page.screenshot(), "Add an OT Table for the schedule", "Add a new OT Table, because each table can have only one schedule", "The OT Table is saved",
                tableAdded ? entered + ". Message shown: \"" + table.lastToast + "\"" : "The OT Table was not saved. " + String.join("; ", table.problems) + " " + table.lastToast, tableAdded ? "PASS" : "FAIL");
        if (!tableAdded) { addSummary("Result", "FAILED — no OT Table could be added for the schedule"); return; }
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtSchedulingMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtSchedulingMaster(page);
        screen.table(table.lastRemark);
        if (!open(screen, "OT Configuration", "OT Scheduling Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "OT Theatre, OT Table, Start Time, End Time and Days", screen::fillDetails)) return;
        verifyStored(screen, "Search the OT Table " + screen.lastCode + " in the table's search box");
    }
}
