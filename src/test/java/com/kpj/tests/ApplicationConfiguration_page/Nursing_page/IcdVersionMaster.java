package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>ICD Version Master</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class IcdVersionMaster extends MasterSaveFlow {

    public IcdVersionMaster() { super("ApplicationConfig_Nursing_ICDVersionMaster"); }

    public static void main(String[] args) {
        IcdVersionMaster t = new IcdVersionMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - ICD Version Master", "Application Configuration > Nursing > ICD Version Master",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.IcdVersionMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.IcdVersionMaster(page);
        if (!open(screen, "Nursing", "ICD Version Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
        String off = screen.deactivate();
        step(page, "Set the saved record to Inactive", "Switch off the Active box of " + screen.lastCode + ", so that the test version is not offered on the diagnosis screens", "The record is Inactive",
                off.isEmpty() ? "The record is Inactive now" : off, off.isEmpty() ? "PASS" : "FAIL");
    }
}
