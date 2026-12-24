package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Outcome Master</b>: Add, enter Code, Outcome Description and Diagnosis Description,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class OutcomeMaster extends MasterSaveFlow {

    public OutcomeMaster() { super("ApplicationConfig_Nursing_OutcomeMaster"); }

    public static void main(String[] args) {
        OutcomeMaster t = new OutcomeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Outcome Master", "Application Configuration > Nursing > Outcome Master",
                "Enter Code, Outcome Description and Diagnosis Description, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.OutcomeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.OutcomeMaster(page);
        if (!open(screen, "Nursing", "Outcome Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Outcome Description and Diagnosis Description", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
