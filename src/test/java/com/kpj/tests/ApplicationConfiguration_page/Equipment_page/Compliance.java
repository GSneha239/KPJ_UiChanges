package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Compliance</b>: Add, enter Code, Description and Compliance type,
 * Save, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class Compliance extends MasterSaveFlow {

    public Compliance() { super("ApplicationConfiguration_Equipment_Compliance Master"); }

    public static void main(String[] args) {
        Compliance t = new Compliance();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Compliance Master", "Application Configuration > Equipment > Compliance Master",
                "Enter Code, Description and Compliance type, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.Compliance screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.Compliance(page);
        if (!open(screen, "Equipment", "Compliance")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Compliance type", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
