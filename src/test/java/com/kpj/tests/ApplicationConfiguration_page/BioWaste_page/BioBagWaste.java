package com.kpj.tests.ApplicationConfiguration_page.BioWaste_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Biowaste &gt; <b>Biobag Waste</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BioBagWaste extends MasterSaveFlow {

    public BioBagWaste() { super("ApplicationConfiguration_Biowaste_BioBagWaste"); }

    public static void main(String[] args) {
        BioBagWaste t = new BioBagWaste();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Biowaste - Biobag Waste", "Application Configuration > Biowaste > Biobag Waste",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BioWaste_page.BioBagWaste screen =
                new com.kpj.pages.ApplicationConfiguration_page.BioWaste_page.BioBagWaste(page);
        if (!open(screen, "Biowaste", "Biobag Waste")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
