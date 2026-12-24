package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Stock Adjustment Reason Master</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class StockAdjustmentReasonMaster extends MasterSaveFlow {

    public StockAdjustmentReasonMaster() { super("ApplicationConfiguration_Inventory_StockAdjustmentReasonMaster"); }

    public static void main(String[] args) {
        StockAdjustmentReasonMaster t = new StockAdjustmentReasonMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Stock Adjustment Reason Master", "Application Configuration > Inventory > Stock Adjustment Reason Master",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.StockAdjustmentReasonMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.StockAdjustmentReasonMaster(page);
        if (!open(screen, "Inventory", "Stock Adjustment Reason Master")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
