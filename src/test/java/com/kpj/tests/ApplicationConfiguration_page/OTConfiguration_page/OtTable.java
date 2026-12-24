package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>OT Table</b>: Add, enter OT Theatre, Code, Remark and OT Slot,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class OtTable extends MasterSaveFlow {

    public OtTable() { super("ApplicationConfiguration_OTConfiguration_OtTable"); }

    public static void main(String[] args) {
        OtTable t = new OtTable();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - OT Table", "Application Configuration > OT Configuration > OT Table",
                "Enter OT Theatre, Code, Remark and OT Slot, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtTable screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtTable(page);
        if (!open(screen, "OT Configuration", "OT Table")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "OT Theatre, Code, Remark and OT Slot", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
