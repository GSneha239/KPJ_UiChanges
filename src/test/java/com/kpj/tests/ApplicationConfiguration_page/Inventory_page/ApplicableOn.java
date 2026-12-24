package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Applicable On</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ApplicableOn extends MasterSaveFlow {

    public ApplicableOn() { super("ApplicationConfiguration_Inventory_ApplicableOn"); }

    public static void main(String[] args) {
        ApplicableOn t = new ApplicableOn();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Applicable On", "Application Configuration > Inventory > Applicable On",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ApplicableOn screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ApplicableOn(page);
        if (!open(screen, "Inventory", "Applicable On")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
