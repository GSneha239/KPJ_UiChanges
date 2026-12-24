package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Intake Output Master</b>: Add, enter Code, Description, Intake Output Unit and Intake,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class IntakeOutputMaster extends MasterSaveFlow {

    public IntakeOutputMaster() { super("ApplicationConfig_Nursing_IntakeOutputMaster"); }

    public static void main(String[] args) {
        IntakeOutputMaster t = new IntakeOutputMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Intake Output Master", "Application Configuration > Nursing > Intake Output Master",
                "Enter Code, Description, Intake Output Unit and Intake, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.IntakeOutputMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.IntakeOutputMaster(page);
        if (!open(screen, "Nursing", "Intake Output Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Intake Output Unit and Intake", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
