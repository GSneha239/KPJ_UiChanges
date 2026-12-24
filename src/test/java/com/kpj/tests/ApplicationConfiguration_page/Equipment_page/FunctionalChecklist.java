package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Functional CheckList</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class FunctionalChecklist extends MasterSaveFlow {

    public FunctionalChecklist() { super("ApplicationConfiguration_Equipment_FunctionalChecklist"); }

    public static void main(String[] args) {
        FunctionalChecklist t = new FunctionalChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Functional CheckList", "Application Configuration > Equipment > Functional CheckList",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.FunctionalChecklist screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.FunctionalChecklist(page);
        if (!open(screen, "Equipment", "Functional CheckList")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
