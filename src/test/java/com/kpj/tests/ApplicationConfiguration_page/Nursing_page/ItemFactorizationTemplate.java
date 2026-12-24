package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Item Factorization Template</b>: New, enter the template details.
 * The form needs a login with a default store.
 */
public class ItemFactorizationTemplate extends MasterSaveFlow {

    public ItemFactorizationTemplate() { super("ApplicationConfig_Nursing_ItemFactorizationTemplate"); }

    public static void main(String[] args) {
        ItemFactorizationTemplate t = new ItemFactorizationTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Item Factorization Template", "Application Configuration > Nursing > Item Factorization Template",
                "Click New and enter the template details.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ItemFactorizationTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ItemFactorizationTemplate(page);
        if (!open(screen, "Nursing", "Item Factorization Template")) return;
        if (!add(screen)) return;
        fillAndSubmit(screen, "Code, Template name and items", screen::fillDetails);
    }
}
