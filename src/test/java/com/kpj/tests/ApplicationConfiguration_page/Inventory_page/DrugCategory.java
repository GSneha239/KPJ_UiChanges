package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Drug Category</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DrugCategory extends MasterSaveFlow {

    public DrugCategory() { super("ApplicationConfiguration_Inventory_DrugCategory"); }

    public static void main(String[] args) {
        DrugCategory t = new DrugCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Drug Category", "Application Configuration > Inventory > Drug Category",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.DrugCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.DrugCategory(page);
        if (!open(screen, "Inventory", "Drug Category")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
