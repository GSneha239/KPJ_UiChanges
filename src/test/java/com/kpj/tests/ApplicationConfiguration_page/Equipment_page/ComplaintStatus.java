package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Complaint Status</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ComplaintStatus extends MasterSaveFlow {

    public ComplaintStatus() { super("ApplicationConfiguration_Equipment_ComplaintStatus"); }

    public static void main(String[] args) {
        ComplaintStatus t = new ComplaintStatus();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Complaint Status", "Application Configuration > Equipment > Complaint Status",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ComplaintStatus screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ComplaintStatus(page);
        if (!open(screen, "Equipment", "Complaint Status")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
