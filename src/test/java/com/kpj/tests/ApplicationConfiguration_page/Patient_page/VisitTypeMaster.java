package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Visit Type</b>: Add, enter Visit Type and Location,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class VisitTypeMaster extends MasterSaveFlow {

    public VisitTypeMaster() { super("ApplicationConfig_Patient_VisitTypeMaster"); }

    public static void main(String[] args) {
        VisitTypeMaster t = new VisitTypeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Visit Type", "Application Configuration > Patient > Visit Type",
                "Enter Visit Type and Location, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.VisitTypeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.VisitTypeMaster(page);
        if (!open(screen, "Patient", "Visit Type")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Visit Type and Location", screen::fillDetails)) return;
        verifyStored(screen, "Search the entered Visit Type in the table's search box");
    }
}
