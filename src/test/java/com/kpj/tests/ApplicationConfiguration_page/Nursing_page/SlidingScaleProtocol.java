package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Sliding Scale Protocol</b>: Add, enter Code, Protocol Name, Parameter, Unit and a dose step,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class SlidingScaleProtocol extends MasterSaveFlow {

    public SlidingScaleProtocol() { super("ApplicationConfig_Nursing_SlidingScaleProtocol"); }

    public static void main(String[] args) {
        SlidingScaleProtocol t = new SlidingScaleProtocol();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Sliding Scale Protocol", "Application Configuration > Nursing > Sliding Scale Protocol",
                "Enter Code, Protocol Name, Parameter, Unit and a dose step, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.SlidingScaleProtocol screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.SlidingScaleProtocol(page);
        if (!open(screen, "Nursing", "Sliding Scale Protocol")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Protocol Name, Parameter, Unit and a dose step", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
