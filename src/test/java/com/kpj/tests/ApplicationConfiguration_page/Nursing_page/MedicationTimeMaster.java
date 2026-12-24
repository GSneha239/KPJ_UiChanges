package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Medication Time Master</b>: Add, enter Code, Description, Short Description and Baxter,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class MedicationTimeMaster extends MasterSaveFlow {

    public MedicationTimeMaster() { super("ApplicationConfig_Nursing_MedicationTimeMaster"); }

    public static void main(String[] args) {
        MedicationTimeMaster t = new MedicationTimeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Medication Time Master", "Application Configuration > Nursing > Medication Time Master",
                "Enter Code, Description, Short Description and Baxter, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MedicationTimeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MedicationTimeMaster(page);
        if (!open(screen, "Nursing", "Medication Time Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Short Description and Baxter", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
