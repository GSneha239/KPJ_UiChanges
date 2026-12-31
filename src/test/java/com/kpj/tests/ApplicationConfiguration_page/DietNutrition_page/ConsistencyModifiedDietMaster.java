package com.kpj.tests.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Diet And Nutrition &gt; <b>Consistency Modified Diet Master</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ConsistencyModifiedDietMaster extends MasterSaveFlow {

    public ConsistencyModifiedDietMaster() { super("ApplicationConfig_Diet_Consistency & Texture Modified Diet Master"); }

    public static void main(String[] args) {
        ConsistencyModifiedDietMaster t = new ConsistencyModifiedDietMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Diet And Nutrition - Consistency & Texture Modified Diet Master", "Application Configuration > Diet And Nutrition > Consistency & Texture Modified Diet Master",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.ConsistencyModifiedDietMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.ConsistencyModifiedDietMaster(page);
        if (!open(screen, "Diet And Nutrition", "Consistency Modified Diet Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
