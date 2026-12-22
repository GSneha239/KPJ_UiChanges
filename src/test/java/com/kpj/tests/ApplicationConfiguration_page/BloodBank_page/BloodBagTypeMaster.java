package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Bag Type Master</b>: Add, enter Code, Remark, Item and Blood Bag Component,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BloodBagTypeMaster extends MasterSaveFlow {

    public BloodBagTypeMaster() { super("ApplicationConfig_BloodBank_BloodBagTypeMaster"); }

    public static void main(String[] args) {
        BloodBagTypeMaster t = new BloodBagTypeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Bag Type Master", "Application Configuration > Blood Bank > Blood Bag Type Master",
                "Enter Code, Remark, Item and Blood Bag Component, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagTypeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodBagTypeMaster(page);
        if (!open(screen, "Blood Bank", "Blood Bag Type Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Item and Blood Bag Component", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
