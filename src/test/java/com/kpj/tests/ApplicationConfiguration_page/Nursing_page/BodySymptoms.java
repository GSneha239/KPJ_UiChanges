package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Body Symptoms</b>: Add, enter Code, Symptom and Category,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class BodySymptoms extends MasterSaveFlow {

    public BodySymptoms() { super("ApplicationConfig_Nursing_BodySymptoms"); }

    public static void main(String[] args) {
        BodySymptoms t = new BodySymptoms();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Body Symptoms", "Application Configuration > Nursing > Body Symptoms",
                "Enter Code, Symptom and Category, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.BodySymptoms screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.BodySymptoms(page);
        if (!open(screen, "Nursing", "Body Symptoms")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Symptom and Category", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
