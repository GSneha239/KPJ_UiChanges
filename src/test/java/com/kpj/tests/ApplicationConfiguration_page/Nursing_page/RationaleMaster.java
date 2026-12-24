package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Rationale Master</b>: Add, enter Code, Rationale Description and Intervention Description,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class RationaleMaster extends MasterSaveFlow {

    public RationaleMaster() { super("ApplicationConfig_Nursing_RationaleMaster"); }

    public static void main(String[] args) {
        RationaleMaster t = new RationaleMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Rationale Master", "Application Configuration > Nursing > Rationale Master",
                "Enter Code, Rationale Description and Intervention Description, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.RationaleMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.RationaleMaster(page);
        if (!open(screen, "Nursing", "Rationale Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Rationale Description and Intervention Description", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
