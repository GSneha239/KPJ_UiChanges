package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Inventory &gt; <b>Indent Frequency Master</b>: enter Requesting Store, Issuing Store, Recurring Cycle and day,
 * Submit, verify the success toast, then search the store in the table. Saves a real record on every run.
 */
public class IndentFrequencyMaster extends MasterSaveFlow {

    public IndentFrequencyMaster() { super("ApplicationConfiguration_Inventory_IndentFrequencyMaster"); }

    public static void main(String[] args) {
        IndentFrequencyMaster t = new IndentFrequencyMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Indent Frequency Master", "Application Configuration > Inventory > Indent Frequency Master",
                "Enter Requesting Store, Issuing Store, Recurring Cycle and day, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.IndentFrequencyMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.IndentFrequencyMaster(page);
        if (!open(screen, "Inventory", "Indent Frequency Master")) return;
        if (!fillAndSubmit(screen, "Requesting Store, Issuing Store, Recurring Cycle and day", screen::fillDetails)) return;
        verifyStored(screen, "Search the Requesting Store " + screen.lastCode + " in the table's search box");
    }
}
