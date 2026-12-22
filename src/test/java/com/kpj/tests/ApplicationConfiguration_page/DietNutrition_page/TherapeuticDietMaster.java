package com.kpj.tests.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Diet And Nutrition &gt; <b>Therapeutic Diet Master</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class TherapeuticDietMaster extends MasterSaveFlow {

    public TherapeuticDietMaster() { super("ApplicationConfig_Diet_TherapeuticDietMaster"); }

    public static void main(String[] args) {
        TherapeuticDietMaster t = new TherapeuticDietMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Diet And Nutrition - Therapeutic Diet Master", "Application Configuration > Diet And Nutrition > Therapeutic Diet Master",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.TherapeuticDietMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.TherapeuticDietMaster(page);
        if (!open(screen, "Diet And Nutrition", "Therapeutic Diet Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
