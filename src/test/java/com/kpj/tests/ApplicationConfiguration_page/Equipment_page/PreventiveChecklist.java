package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Preventative CheckList</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class PreventiveChecklist extends MasterSaveFlow {

    public PreventiveChecklist() { super("ApplicationConfiguration_Equipment_Preventative Checklist"); }

    public static void main(String[] args) {
        PreventiveChecklist t = new PreventiveChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Preventative Checklist", "Application Configuration > Equipment > Preventative Checklist",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.PreventiveChecklist screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.PreventiveChecklist(page);
        if (!open(screen, "Equipment", "Preventative CheckList")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
