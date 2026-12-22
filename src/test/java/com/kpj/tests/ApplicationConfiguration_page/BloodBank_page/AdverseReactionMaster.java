package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Adverse Reaction Master</b>: Add, enter Code, Remark and Comment,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class AdverseReactionMaster extends MasterSaveFlow {

    public AdverseReactionMaster() { super("ApplicationConfig_BloodBank_AdverseReactionMaster"); }

    public static void main(String[] args) {
        AdverseReactionMaster t = new AdverseReactionMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Adverse Reaction Master", "Application Configuration > Blood Bank > Adverse Reaction Master",
                "Enter Code, Remark and Comment, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.AdverseReactionMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.AdverseReactionMaster(page);
        if (!open(screen, "Blood Bank", "Adverse Reaction Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark and Comment", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
