package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Item Company</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ItemCompany extends MasterSaveFlow {

    public ItemCompany() { super("ApplicationConfiguration_Inventory_ItemCompany"); }

    public static void main(String[] args) {
        ItemCompany t = new ItemCompany();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Item Company", "Application Configuration > Inventory > Item Company",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemCompany screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemCompany(page);
        if (!open(screen, "Inventory", "Item Company")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
