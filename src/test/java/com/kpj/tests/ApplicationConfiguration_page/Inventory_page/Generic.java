package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Generic</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Generic extends MasterSaveFlow {

    public Generic() { super("ApplicationConfiguration_Inventory_Generic"); }

    public static void main(String[] args) {
        Generic t = new Generic();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Generic", "Application Configuration > Inventory > Generic",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.Generic screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.Generic(page);
        if (!open(screen, "Inventory", "Generic")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
