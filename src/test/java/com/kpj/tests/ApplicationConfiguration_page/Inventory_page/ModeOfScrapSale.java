package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Mode Of Scrap Sale</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ModeOfScrapSale extends MasterSaveFlow {

    public ModeOfScrapSale() { super("ApplicationConfiguration_Inventory_ModeOfScrapSale"); }

    public static void main(String[] args) {
        ModeOfScrapSale t = new ModeOfScrapSale();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Mode Of Scrap Sale", "Application Configuration > Inventory > Mode Of Scrap Sale",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ModeOfScrapSale screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ModeOfScrapSale(page);
        if (!open(screen, "Inventory", "Mode Of Scrap Sale")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
