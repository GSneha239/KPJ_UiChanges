package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Mews Score</b>: Add, enter Code, Remark, Applicable For, a vital score and Interpretation,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class MewsScore extends MasterSaveFlow {

    public MewsScore() { super("ApplicationConfig_Nursing_MewsScore"); }

    public static void main(String[] args) {
        MewsScore t = new MewsScore();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Mews Score", "Application Configuration > Nursing > Mews Score",
                "Enter Code, Remark, Applicable For, a vital score and Interpretation, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MewsScore screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MewsScore(page);
        if (!open(screen, "Nursing", "Mews Score")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Applicable For, a vital score and Interpretation", screen::fillDetails)) return;
        verifyStored(screen);
        String off = screen.deactivate();
        step(page, "Set the saved record to Inactive", "Switch off the Active box of " + screen.lastCode + ", because only one MEWS record can be active for each patient group", "The record is Inactive",
                off.isEmpty() ? "The record is Inactive now" : off, off.isEmpty() ? "PASS" : "FAIL");
    }
}
