package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Complaint</b>: Add, enter Group, Code and Complaint,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class ComplaintMaster extends MasterSaveFlow {

    public ComplaintMaster() { super("ApplicationConfig_Nursing_ComplaintMaster"); }

    public static void main(String[] args) {
        ComplaintMaster t = new ComplaintMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Complaint", "Application Configuration > Nursing > Complaint",
                "Enter Group, Code and Complaint, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ComplaintMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ComplaintMaster(page);
        if (!open(screen, "Nursing", "Complaint")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Group, Code and Complaint", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
