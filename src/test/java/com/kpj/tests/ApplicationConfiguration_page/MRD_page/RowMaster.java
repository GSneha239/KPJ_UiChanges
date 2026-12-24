package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Row Master</b>: Add, enter Rack, Row Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class RowMaster extends MasterSaveFlow {

    public RowMaster() { super("ApplicationConfig_MRD_RowMaster"); }

    public static void main(String[] args) {
        RowMaster t = new RowMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Row Master", "Application Configuration > MRD > Row Master",
                "Enter Rack, Row Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.RowMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.RowMaster(page);
        if (!open(screen, "MRD", "Row Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Rack, Row Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
