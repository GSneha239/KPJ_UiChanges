package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Forms</b>: Add, enter Form Name and Form Type,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class Forms extends MasterSaveFlow {

    public Forms() { super("ApplicationConfig_Nursing_Forms"); }

    public static void main(String[] args) {
        Forms t = new Forms();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Forms", "Application Configuration > Nursing > Forms",
                "Enter Form Name and Form Type, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.Forms screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.Forms(page);
        if (!open(screen, "Nursing", "Forms")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Form Name and Form Type", screen::fillDetails)) return;
        verifyStored(screen, "Search the Form Name in the table\'s search box: " + screen.lastCode);
    }
}
