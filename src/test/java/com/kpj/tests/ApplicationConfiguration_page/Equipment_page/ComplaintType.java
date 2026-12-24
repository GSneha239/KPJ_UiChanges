package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Complaint Type</b>: Add, enter Code, Description, Expected resolution and Period,
 * Save, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ComplaintType extends MasterSaveFlow {

    public ComplaintType() { super("ApplicationConfiguration_Equipment_ComplaintType"); }

    public static void main(String[] args) {
        ComplaintType t = new ComplaintType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Complaint Type", "Application Configuration > Equipment > Complaint Type",
                "Enter Code, Description, Expected resolution and Period, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ComplaintType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ComplaintType(page);
        if (!open(screen, "Equipment", "Complaint Type")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Expected resolution and Period", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
