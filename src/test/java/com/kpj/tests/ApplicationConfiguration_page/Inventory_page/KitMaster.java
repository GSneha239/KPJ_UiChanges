package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>KIT Master</b>: Add, enter KIT code, KIT name, drug and quantity,
 * Save, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class KitMaster extends MasterSaveFlow {

    public KitMaster() { super("ApplicationConfiguration_Inventory_KitMaster"); }

    public static void main(String[] args) {
        KitMaster t = new KitMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - KIT Master", "Application Configuration > Inventory > KIT Master",
                "Enter KIT code, KIT name, drug and quantity, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.KitMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.KitMaster(page);
        if (!open(screen, "Inventory", "KIT Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "KIT code, KIT name, drug and quantity", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
