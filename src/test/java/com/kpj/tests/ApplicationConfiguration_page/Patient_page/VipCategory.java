package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>VIP Category</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class VipCategory extends MasterSaveFlow {

    public VipCategory() { super("ApplicationConfig_Patient_VipCategory"); }

    public static void main(String[] args) {
        VipCategory t = new VipCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - VIP Category", "Application Configuration > Patient > VIP Category",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.VipCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.VipCategory(page);
        if (!open(screen, "Patient", "VIP Category")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
