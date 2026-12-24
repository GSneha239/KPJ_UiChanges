package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Box Master</b>: Add, enter Rack, Row, Box Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BoxMaster extends MasterSaveFlow {

    public BoxMaster() { super("ApplicationConfig_MRD_BoxMaster"); }

    public static void main(String[] args) {
        BoxMaster t = new BoxMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Box Master", "Application Configuration > MRD > Box Master",
                "Enter Rack, Row, Box Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.BoxMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.BoxMaster(page);
        if (!open(screen, "MRD", "Box Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Rack, Row, Box Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
