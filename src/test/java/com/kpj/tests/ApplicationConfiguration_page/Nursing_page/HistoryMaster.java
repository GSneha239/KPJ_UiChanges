package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>History Master</b>: enter Code, Description and Parent,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class HistoryMaster extends MasterSaveFlow {

    public HistoryMaster() { super("ApplicationConfig_Nursing_HistoryMaster"); }

    public static void main(String[] args) {
        HistoryMaster t = new HistoryMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - History Master", "Application Configuration > Nursing > History Master",
                "Enter Code, Description and Parent, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.HistoryMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.HistoryMaster(page);
        if (!open(screen, "Nursing", "History Master")) return;
        if (!fillAndSubmit(screen, "Code, Description and Parent", screen::fillDetails, "Save")) return;
        verifyStored(screen, "Look for the entered Code and Description in the history tree (this screen has no table): " + screen.lastCode);
    }
}
