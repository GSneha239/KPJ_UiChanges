package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Applicable For</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ApplicableFor extends MasterSaveFlow {

    public ApplicableFor() { super("ApplicationConfiguration_Inventory_ApplicableFor"); }

    public static void main(String[] args) {
        ApplicableFor t = new ApplicableFor();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Applicable For", "Application Configuration > Inventory > Applicable For",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ApplicableFor screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ApplicableFor(page);
        if (!open(screen, "Inventory", "Applicable For")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
