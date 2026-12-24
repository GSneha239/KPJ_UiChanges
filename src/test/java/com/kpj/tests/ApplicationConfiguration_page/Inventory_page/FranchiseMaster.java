package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Franchise Master</b>: Add, enter Code, Description, Address, Contact and Email,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class FranchiseMaster extends MasterSaveFlow {

    public FranchiseMaster() { super("ApplicationConfiguration_Inventory_FranchiseMaster"); }

    public static void main(String[] args) {
        FranchiseMaster t = new FranchiseMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Franchise Master", "Application Configuration > Inventory > Franchise Master",
                "Enter Code, Description, Address, Contact and Email, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.FranchiseMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.FranchiseMaster(page);
        if (!open(screen, "Inventory", "Franchise Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Address, Contact and Email", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
