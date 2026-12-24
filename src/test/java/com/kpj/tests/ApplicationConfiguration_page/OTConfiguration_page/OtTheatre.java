package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>OT Theatre</b>: Add, enter Code, Remark and Store,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class OtTheatre extends MasterSaveFlow {

    public OtTheatre() { super("ApplicationConfiguration_OTConfiguration_OtTheatre"); }

    public static void main(String[] args) {
        OtTheatre t = new OtTheatre();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - OT Theatre", "Application Configuration > OT Configuration > OT Theatre",
                "Enter Code, Remark and Store, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtTheatre screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OtTheatre(page);
        if (!open(screen, "OT Configuration", "OT Theatre")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark and Store", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
