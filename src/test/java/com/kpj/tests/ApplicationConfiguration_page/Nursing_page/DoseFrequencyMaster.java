package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Dose Frequency Master</b>: Add, enter Code, Description, Abbreviation and Time,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class DoseFrequencyMaster extends MasterSaveFlow {

    public DoseFrequencyMaster() { super("ApplicationConfig_Nursing_DoseFrequencyMaster"); }

    public static void main(String[] args) {
        DoseFrequencyMaster t = new DoseFrequencyMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Dose Frequency Master", "Application Configuration > Nursing > Dose Frequency Master",
                "Enter Code, Description, Abbreviation and Time, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DoseFrequencyMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DoseFrequencyMaster(page);
        if (!open(screen, "Nursing", "Dose Frequency Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Abbreviation and Time", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
