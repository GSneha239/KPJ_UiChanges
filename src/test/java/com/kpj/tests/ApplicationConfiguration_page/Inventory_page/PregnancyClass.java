package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Pregnancy Class</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class PregnancyClass extends MasterSaveFlow {

    public PregnancyClass() { super("ApplicationConfiguration_Inventory_PregnancyClass"); }

    public static void main(String[] args) {
        PregnancyClass t = new PregnancyClass();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Pregnancy Class", "Application Configuration > Inventory > Pregnancy Class",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.PregnancyClass screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.PregnancyClass(page);
        if (!open(screen, "Inventory", "Pregnancy Class")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
