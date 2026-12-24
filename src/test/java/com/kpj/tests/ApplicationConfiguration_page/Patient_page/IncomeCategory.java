package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Income Category</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class IncomeCategory extends MasterSaveFlow {

    public IncomeCategory() { super("ApplicationConfig_Patient_IncomeCategory"); }

    public static void main(String[] args) {
        IncomeCategory t = new IncomeCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Income Category", "Application Configuration > Patient > Income Category",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.IncomeCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.IncomeCategory(page);
        if (!open(screen, "Patient", "Income Category")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
