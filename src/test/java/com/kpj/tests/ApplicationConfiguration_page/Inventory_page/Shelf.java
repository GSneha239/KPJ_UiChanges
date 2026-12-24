package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Shelf</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Shelf extends MasterSaveFlow {

    public Shelf() { super("ApplicationConfiguration_Inventory_Shelf"); }

    public static void main(String[] args) {
        Shelf t = new Shelf();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Shelf", "Application Configuration > Inventory > Shelf",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.Shelf screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.Shelf(page);
        if (!open(screen, "Inventory", "Shelf")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
