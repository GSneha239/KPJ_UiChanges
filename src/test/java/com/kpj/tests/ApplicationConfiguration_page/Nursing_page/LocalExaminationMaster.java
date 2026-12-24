package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Local Examination Master</b>: enter Group and Patient Complaints,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class LocalExaminationMaster extends MasterSaveFlow {

    public LocalExaminationMaster() { super("ApplicationConfig_Nursing_LocalExaminationMaster"); }

    public static void main(String[] args) {
        LocalExaminationMaster t = new LocalExaminationMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Local Examination Master", "Application Configuration > Nursing > Local Examination Master",
                "Enter Group and Patient Complaints, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.LocalExaminationMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.LocalExaminationMaster(page);
        if (!open(screen, "Nursing", "Local Examination Master")) return;
        if (!fillAndSubmit(screen, "Group and Patient Complaints", screen::fillDetails, "Save")) return;
        verifyStored(screen, "Select the same Group and look for the entered complaint in the tree (this screen has no table): " + screen.lastCode);
    }
}
