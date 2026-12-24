package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Item Factorization Compounding Template</b>: Add, enter the template details, finished product and ingredient,
 * Submit, verify the success toast, then find the Code in the table. Saves a real record on every run.
 */
public class ItemFactorizationTemplate extends MasterSaveFlow {

    public ItemFactorizationTemplate() { super("ApplicationConfiguration_Inventory_ItemFactorizationTemplate"); }

    public static void main(String[] args) {
        ItemFactorizationTemplate t = new ItemFactorizationTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Item Factorization Compounding Template", "Application Configuration > Inventory > Item Factorization Compounding Template",
                "Enter the template details, finished product and ingredient, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemFactorizationTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemFactorizationTemplate(page);
        if (!open(screen, "Inventory", "Item Factorization Compounding Template")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the template details, finished product and ingredient", screen::fillDetails)) return;
        verifyStored(screen, "Look for the entered Template Code " + screen.lastCode + " in the templates table (this table has no search box)");
    }
}
