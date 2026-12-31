package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Item Master</b>: Add, enter Service Code, Service Name, Group, Sub Group, Pricing Policy and HSN Code,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ItemMaster extends MasterSaveFlow {

    public ItemMaster() { super("ApplicationConfiguration_Inventory_Service Item Master"); }

    public static void main(String[] args) {
        ItemMaster t = new ItemMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Service Item Master", "Application Configuration > Inventory > Service Item Master",
                "Enter Service Code, Service Name, Group, Sub Group, Pricing Policy and HSN Code, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemMaster(page);
        if (!open(screen, "Inventory", "Item Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Service Code, Service Name, Group, Sub Group, Pricing Policy and HSN Code", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
