package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Vaccination Schedule</b>: Add, enter Schedule Name, Age and Vaccination Name,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class VaccineScheduleMaster extends MasterSaveFlow {

    public VaccineScheduleMaster() { super("ApplicationConfig_Nursing_VaccineScheduleMaster"); }

    public static void main(String[] args) {
        VaccineScheduleMaster t = new VaccineScheduleMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Vaccination Schedule", "Application Configuration > Nursing > Vaccination Schedule",
                "Enter Schedule Name, Age and Vaccination Name, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.VaccineScheduleMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.VaccineScheduleMaster(page);
        if (!open(screen, "Nursing", "Vaccination Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Schedule Name, Age and Vaccination Name", screen::fillDetails)) return;
        verifyStored(screen, "Search the entered Schedule Name in the table\'s search box: " + screen.lastCode);
    }
}
