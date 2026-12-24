package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Drug Instruction</b>: Add, enter Code and Drug Instruction,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class DrugInstruction extends MasterSaveFlow {

    public DrugInstruction() { super("ApplicationConfig_Nursing_DrugInstruction"); }

    public static void main(String[] args) {
        DrugInstruction t = new DrugInstruction();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Drug Instruction", "Application Configuration > Nursing > Drug Instruction",
                "Enter Code and Drug Instruction, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DrugInstruction screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DrugInstruction(page);
        if (!open(screen, "Nursing", "Drug Instruction")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Drug Instruction", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
