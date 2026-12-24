package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>VIP Master</b>: Add, enter the VIP details and one family member,
 * Save, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class VipMaster extends MasterSaveFlow {

    public VipMaster() { super("ApplicationConfig_Patient_VIPMaster"); }

    public static void main(String[] args) {
        VipMaster t = new VipMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - VIP Master", "Application Configuration > Patient > VIP Master",
                "Enter the VIP details and one family member, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.VipMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.VipMaster(page);
        if (!open(screen, "Patient", "VIP Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the VIP details and one family member", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
