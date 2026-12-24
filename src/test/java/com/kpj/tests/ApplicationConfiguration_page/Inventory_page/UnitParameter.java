package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Unit Parameter</b>: Add, enter Code and Description and MIMS Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class UnitParameter extends MasterSaveFlow {

    public UnitParameter() { super("ApplicationConfiguration_Inventory_UnitParameter"); }

    public static void main(String[] args) {
        UnitParameter t = new UnitParameter();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Unit Parameter", "Application Configuration > Inventory > Unit Parameter",
                "Enter Code and Description and MIMS Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.UnitParameter screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.UnitParameter(page);
        if (!open(screen, "Inventory", "Unit Parameter")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description and MIMS Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
