package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Drug Class</b>: Add, enter Code, Remark and Is Carbapenems,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DrugClass extends MasterSaveFlow {

    public DrugClass() { super("ApplicationConfiguration_Inventory_DrugClass"); }

    public static void main(String[] args) {
        DrugClass t = new DrugClass();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Drug Class", "Application Configuration > Inventory > Drug Class",
                "Enter Code, Remark and Is Carbapenems, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.DrugClass screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.DrugClass(page);
        if (!open(screen, "Inventory", "Drug Class")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark and Is Carbapenems", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
