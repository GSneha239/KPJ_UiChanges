package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>MRD Deficiency CheckList</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MRDDeficiencyCheckList extends MasterSaveFlow {

    public MRDDeficiencyCheckList() { super("ApplicationConfig_MRD_MRDDeficiencyCheckList"); }

    public static void main(String[] args) {
        MRDDeficiencyCheckList t = new MRDDeficiencyCheckList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - MRD Deficiency CheckList", "Application Configuration > MRD > MRD Deficiency CheckList",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.MRDDeficiencyCheckList screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.MRDDeficiencyCheckList(page);
        if (!open(screen, "MRD", "MRD Deficiency CheckList")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
