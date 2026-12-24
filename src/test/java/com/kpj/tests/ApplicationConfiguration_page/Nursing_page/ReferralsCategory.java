package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Referrals Category</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class ReferralsCategory extends MasterSaveFlow {

    public ReferralsCategory() { super("ApplicationConfig_Nursing_ReferralsCategory"); }

    public static void main(String[] args) {
        ReferralsCategory t = new ReferralsCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Referrals Category", "Application Configuration > Nursing > Referrals Category",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ReferralsCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ReferralsCategory(page);
        if (!open(screen, "Nursing", "Referrals Category")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
