package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Procedure</b>: Service Item Master, Add, enter Service Code, Service Name, Group, Sub Group and a Pricing Policy,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class Procedure extends MasterSaveFlow {

    public Procedure() { super("ApplicationConfiguration_OTConfiguration_Procedure"); }

    public static void main(String[] args) {
        Procedure t = new Procedure();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Procedure", "Application Configuration > OT Configuration > Procedure",
                "Enter Service Code, Service Name, Group, Sub Group and a Pricing Policy, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.Procedure screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.Procedure(page);
        if (!open(screen, "OT Configuration", "Procedure")) return;
        if (!add(screen, "Click Service Item Master and Add")) return;
        if (!fillAndSubmit(screen, "Service Code, Service Name, Group, Sub Group and a Pricing Policy", screen::fillDetails)) return;
        verifyStored(screen, "Search the entered Service Code " + screen.lastCode + " in the Service Master table's search box");
        addSummary("Note", "The new procedure is listed on the Procedure screen only after someone approves it in Service Master");
    }
}
