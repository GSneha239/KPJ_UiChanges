package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Bag Component</b>: Add, enter Code, Remark, Expiry, Quantity, Service and Cross Match Service,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BloodBagComponent extends MasterSaveFlow {

    public BloodBagComponent() { super("ApplicationConfig_BloodBank_BloodBagComponent"); }

    public static void main(String[] args) {
        BloodBagComponent t = new BloodBagComponent();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Bag Component", "Application Configuration > Blood Bank > Blood Bag Component",
                "Enter Code, Remark, Expiry, Quantity, Service and Cross Match Service, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagComponent screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagComponent(page);
        if (!open(screen, "Blood Bank", "Blood Bag Component")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Expiry, Quantity, Service and Cross Match Service", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
