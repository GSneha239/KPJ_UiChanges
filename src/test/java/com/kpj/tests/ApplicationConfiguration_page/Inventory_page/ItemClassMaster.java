package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Item Class Master</b>: enter Code, Remark and Instruction,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ItemClassMaster extends MasterSaveFlow {

    public ItemClassMaster() { super("ApplicationConfiguration_Inventory_Item Class Master (New)"); }

    public static void main(String[] args) {
        ItemClassMaster t = new ItemClassMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Item Class Master (New)", "Application Configuration > Inventory > Item Class Master (New)",
                "Enter Code, Remark and Instruction, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemClassMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.ItemClassMaster(page);
        if (!open(screen, "Inventory", "Item Class Master")) return;
        if (!fillAndSubmit(screen, "Code, Remark and Instruction", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
