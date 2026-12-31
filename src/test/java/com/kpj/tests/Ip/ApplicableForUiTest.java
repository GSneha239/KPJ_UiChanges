package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Applicable For on the redesigned UI. Creates a real record. */
public class ApplicableForUiTest extends GeneralMasterUiBase {

    public ApplicableForUiTest() { super("ApplicationConfiguration_Inventory_ApplicableFor", "Applicable For", "/inventory/config/applicable-for", "Inventory Configuration"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String code = type("#cm-code", "APF" + stamp), name = type("#cm-desc", "Auto applicable for " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
