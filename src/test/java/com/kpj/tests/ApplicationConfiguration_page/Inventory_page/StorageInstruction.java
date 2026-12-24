package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Storage Instruction</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class StorageInstruction extends MasterSaveFlow {

    public StorageInstruction() { super("ApplicationConfiguration_Inventory_StorageInstruction"); }

    public static void main(String[] args) {
        StorageInstruction t = new StorageInstruction();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Storage Instruction", "Application Configuration > Inventory > Storage Instruction",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.StorageInstruction screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.StorageInstruction(page);
        if (!open(screen, "Inventory", "Storage Instruction")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
