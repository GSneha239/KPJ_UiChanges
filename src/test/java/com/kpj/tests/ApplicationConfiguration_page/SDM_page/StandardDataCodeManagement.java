package com.kpj.tests.ApplicationConfiguration_page.SDM_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; SDM &gt; <b>Standard Data Code Management</b>: Add request, enter Master type, Code,
 * Description and Request reason, Submit, verify the success toast, then search the entered Code over one year and find
 * the request in the table. Submits a real request on every run and never approves or declines one.
 * Choose another master with {@code -Dsdm.master="Item Master"}.
 */
public class StandardDataCodeManagement extends MasterSaveFlow {

    public StandardDataCodeManagement() { super("ApplicationConfig_SDM_StandardDataCodeManagement"); }

    public static void main(String[] args) {
        StandardDataCodeManagement t = new StandardDataCodeManagement();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - SDM - Standard Data Code Management", "Application Configuration > SDM > Standard Data Code Management",
                "Add a request, Submit, verify the success message and the saved request.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.SDM_page.StandardDataCodeManagement screen =
                new com.kpj.pages.ApplicationConfiguration_page.SDM_page.StandardDataCodeManagement(page);
        if (!open(screen, "SDM", "Standard Data Code Management")) return;
        if (!add(screen, "Click Add request")) return;
        if (!fillAndSubmit(screen, "Master type, Code, Description and Request reason", screen::fillDetails)) return;
        verifyStored(screen, "Select a date range of one year and the Master, enter the Code " + screen.lastCode + " and click Search");
    }
}
