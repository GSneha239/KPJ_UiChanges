package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Order Set</b>: Add, enter Code, Remark, ICD-11 Diagnosis and a service,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class OrderSet extends MasterSaveFlow {

    public OrderSet() { super("ApplicationConfig_Nursing_OrderSet"); }

    public static void main(String[] args) {
        OrderSet t = new OrderSet();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Order Set", "Application Configuration > Nursing > Order Set",
                "Enter Code, Remark, ICD-11 Diagnosis and a service, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.OrderSet screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.OrderSet(page);
        if (!open(screen, "Nursing", "Order Set")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, ICD-11 Diagnosis and a service", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
