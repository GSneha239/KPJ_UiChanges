package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Evaluation Master</b>: Add, enter Code, Evaluation Description and Intervention Description,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class EvaluationMaster extends MasterSaveFlow {

    public EvaluationMaster() { super("ApplicationConfig_Nursing_EvaluationMaster"); }

    public static void main(String[] args) {
        EvaluationMaster t = new EvaluationMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Evaluation Master", "Application Configuration > Nursing > Evaluation Master",
                "Enter Code, Evaluation Description and Intervention Description, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.EvaluationMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.EvaluationMaster(page);
        if (!open(screen, "Nursing", "Evaluation Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Evaluation Description and Intervention Description", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
