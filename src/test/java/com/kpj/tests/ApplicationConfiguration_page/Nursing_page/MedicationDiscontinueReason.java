package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Medication Discontinue Reason</b>: Add, enter Code and Remark,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class MedicationDiscontinueReason extends MasterSaveFlow {

    public MedicationDiscontinueReason() { super("ApplicationConfig_Nursing_MedicationDiscontinueReason"); }

    public static void main(String[] args) {
        MedicationDiscontinueReason t = new MedicationDiscontinueReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Medication Discontinue Reason", "Application Configuration > Nursing > Medication Discontinue Reason",
                "Enter Code and Remark, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MedicationDiscontinueReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MedicationDiscontinueReason(page);
        if (!open(screen, "Nursing", "Medication Discontinue Reason")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
