package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Therapy Class</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class TherapyClass extends MasterSaveFlow {

    public TherapyClass() { super("ApplicationConfiguration_Inventory_TherapyClass"); }

    public static void main(String[] args) {
        TherapyClass t = new TherapyClass();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Therapy Class", "Application Configuration > Inventory > Therapy Class",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.TherapyClass screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.TherapyClass(page);
        if (!open(screen, "Inventory", "Therapy Class")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
