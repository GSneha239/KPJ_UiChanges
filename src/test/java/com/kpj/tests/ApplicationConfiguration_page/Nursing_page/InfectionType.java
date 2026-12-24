package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Infection Type</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class InfectionType extends MasterSaveFlow {

    public InfectionType() { super("ApplicationConfig_Nursing_InfectionType"); }

    public static void main(String[] args) {
        InfectionType t = new InfectionType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Infection Type", "Application Configuration > Nursing > Infection Type",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.InfectionType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.InfectionType(page);
        if (!open(screen, "Nursing", "Infection Type")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
