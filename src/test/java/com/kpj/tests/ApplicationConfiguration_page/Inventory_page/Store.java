package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Store</b>: Add, enter the store details, Item Sale transaction and discount band,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Store extends MasterSaveFlow {

    public Store() { super("ApplicationConfiguration_Inventory_Store details"); }

    public static void main(String[] args) {
        Store t = new Store();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Store details", "Application Configuration > Inventory > Store Details",
                "Enter the store details, Item Sale transaction and discount band, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.Store screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.Store(page);
        if (!open(screen, "Inventory", "Store")) return;
        if (!add(screen)) return;
        String cos = screen.selectLedger("sd-cos"), grn = screen.selectLedger("sd-grn");
        boolean ledgers = !cos.isEmpty() && !grn.isEmpty();
        step(page, "Select COS ledger and GRN ledger", "Search and select the COS ledger and the GRN ledger (both are mandatory)", "Both ledgers are selected",
                ledgers ? "COS ledger = " + cos + ", GRN ledger = " + grn
                        : "The ledger list is empty: every search shows \"No results found\", so the mandatory ledgers cannot be selected. Please report this to the development team",
                ledgers ? "PASS" : "FAIL");
        if (!fillAndSubmit(screen, "the store details, Item Sale transaction and discount band", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
