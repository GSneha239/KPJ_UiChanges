package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Depreciation Master</b>: Add, enter Code, Description and Formula,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DepreciationMaster extends MasterSaveFlow {

    public DepreciationMaster() { super("ApplicationConfiguration_Inventory_DepreciationMaster"); }

    public static void main(String[] args) {
        DepreciationMaster t = new DepreciationMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Depreciation Master", "Application Configuration > Inventory > Depreciation Master",
                "Enter Code, Description and Formula, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.DepreciationMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.DepreciationMaster(page);
        if (!open(screen, "Inventory", "Depreciation Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Formula", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
