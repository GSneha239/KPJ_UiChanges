package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Type Of Return</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class TypeOfReturn extends MasterSaveFlow {

    public TypeOfReturn() { super("ApplicationConfiguration_Inventory_TypeOfReturn"); }

    public static void main(String[] args) {
        TypeOfReturn t = new TypeOfReturn();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Type Of Return", "Application Configuration > Inventory > Type Of Return",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.TypeOfReturn screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.TypeOfReturn(page);
        if (!open(screen, "Inventory", "Type Of Return")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
