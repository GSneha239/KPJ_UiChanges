package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Cluster</b>: Add, enter Code, Description and a Doctor,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class Cluster extends MasterSaveFlow {

    public Cluster() { super("ApplicationConfig_Patient_Cluster"); }

    public static void main(String[] args) {
        Cluster t = new Cluster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Cluster", "Application Configuration > Patient > Cluster",
                "Enter Code, Description and a Doctor, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.Cluster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.Cluster(page);
        if (!open(screen, "Patient", "Cluster")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and a Doctor", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
