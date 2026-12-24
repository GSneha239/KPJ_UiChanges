package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Purchase Expense</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class PurchaseExpense extends MasterSaveFlow {

    public PurchaseExpense() { super("ApplicationConfiguration_Inventory_PurchaseExpense"); }

    public static void main(String[] args) {
        PurchaseExpense t = new PurchaseExpense();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Purchase Expense", "Application Configuration > Inventory > Purchase Expense",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.PurchaseExpense screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.PurchaseExpense(page);
        if (!open(screen, "Inventory", "Purchase Expense")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
