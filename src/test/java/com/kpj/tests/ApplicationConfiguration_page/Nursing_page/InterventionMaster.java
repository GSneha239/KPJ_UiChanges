package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Intervention Master</b>: Add, enter Code, Intervention Description and Outcome Description,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class InterventionMaster extends MasterSaveFlow {

    public InterventionMaster() { super("ApplicationConfig_Nursing_InterventionMaster"); }

    public static void main(String[] args) {
        InterventionMaster t = new InterventionMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Intervention Master", "Application Configuration > Nursing > Intervention Master",
                "Enter Code, Intervention Description and Outcome Description, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.InterventionMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.InterventionMaster(page);
        if (!open(screen, "Nursing", "Intervention Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Intervention Description and Outcome Description", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
