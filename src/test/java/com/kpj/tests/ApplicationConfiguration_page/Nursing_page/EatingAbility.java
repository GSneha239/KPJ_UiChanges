package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Eating Ability</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class EatingAbility extends MasterSaveFlow {

    public EatingAbility() { super("ApplicationConfig_Nursing_EatingAbility"); }

    public static void main(String[] args) {
        EatingAbility t = new EatingAbility();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Eating Ability", "Application Configuration > Nursing > Eating Ability",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.EatingAbility screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.EatingAbility(page);
        if (!open(screen, "Nursing", "Eating Ability")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
