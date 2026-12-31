package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Service Agent</b>: Add, enter Agent Code, Agent Name, address details and a contact,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ServiceAgent extends MasterSaveFlow {

    public ServiceAgent() { super("ApplicationConfiguration_Equipment_Service Agent Master"); }

    public static void main(String[] args) {
        ServiceAgent t = new ServiceAgent();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Service Agent Master", "Application Configuration > Equipment > Service Agent Master",
                "Enter Agent Code, Agent Name, address details and a contact, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ServiceAgent screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ServiceAgent(page);
        if (!open(screen, "Equipment", "Service Agent")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Agent Code, Agent Name, address details and a contact", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
