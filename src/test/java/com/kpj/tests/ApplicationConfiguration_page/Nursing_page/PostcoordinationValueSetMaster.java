package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Postcoordination Value Set Master</b>: Add, enter ICD-11 Code, Axis Type and an Extension Code,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class PostcoordinationValueSetMaster extends MasterSaveFlow {

    public PostcoordinationValueSetMaster() { super("ApplicationConfig_Nursing_Postcoordination Value Sets Master"); }

    public static void main(String[] args) {
        PostcoordinationValueSetMaster t = new PostcoordinationValueSetMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Postcoordination Value Sets Master", "Application Configuration > Nursing > Postcoordination Value Sets Master",
                "Enter ICD-11 Code, Axis Type and an Extension Code, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PostcoordinationValueSetMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PostcoordinationValueSetMaster(page);
        if (!open(screen, "Nursing", "Postcoordination Value Set Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "ICD-11 Code, Axis Type and an Extension Code", screen::fillDetails)) return;
        verifyStored(screen, "Search the selected ICD-11 Code in the table\'s search box: " + screen.lastCode);
    }
}
