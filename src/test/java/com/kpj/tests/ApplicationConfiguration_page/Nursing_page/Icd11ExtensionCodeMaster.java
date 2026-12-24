package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>ICD11 Extension Code Master</b>: Add, enter Extension Code, Axis Type, WHO Release Version and Description,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class Icd11ExtensionCodeMaster extends MasterSaveFlow {

    public Icd11ExtensionCodeMaster() { super("ApplicationConfig_Nursing_ICD11ExtensionCodeMaster"); }

    public static void main(String[] args) {
        Icd11ExtensionCodeMaster t = new Icd11ExtensionCodeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - ICD11 Extension Code Master", "Application Configuration > Nursing > ICD11 Extension Code Master",
                "Enter Extension Code, Axis Type, WHO Release Version and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.Icd11ExtensionCodeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.Icd11ExtensionCodeMaster(page);
        if (!open(screen, "Nursing", "ICD11 Extension Code Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Extension Code, Axis Type, WHO Release Version and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
