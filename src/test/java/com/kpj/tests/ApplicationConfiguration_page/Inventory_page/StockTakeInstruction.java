package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Stock Take Instruction</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class StockTakeInstruction extends MasterSaveFlow {

    public StockTakeInstruction() { super("ApplicationConfiguration_Inventory_StockTakeInstruction"); }

    public static void main(String[] args) {
        StockTakeInstruction t = new StockTakeInstruction();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Stock Take Instruction", "Application Configuration > Inventory > Stock Take Instruction",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.StockTakeInstruction screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.StockTakeInstruction(page);
        if (!open(screen, "Inventory", "Stock Take Instruction")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
