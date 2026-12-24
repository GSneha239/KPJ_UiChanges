package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Electrical CheckList</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ElectricalChecklist extends MasterSaveFlow {

    public ElectricalChecklist() { super("ApplicationConfiguration_Equipment_ElectricalChecklist"); }

    public static void main(String[] args) {
        ElectricalChecklist t = new ElectricalChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Electrical CheckList", "Application Configuration > Equipment > Electrical CheckList",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ElectricalChecklist screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ElectricalChecklist(page);
        if (!open(screen, "Equipment", "Electrical CheckList")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
