package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Applicable On on the redesigned UI. Creates a real record. */
public class ApplicableOnUiTest extends GeneralMasterUiBase {

    public ApplicableOnUiTest() { super("ApplicationConfiguration_Inventory_ApplicableOn", "Applicable On", "/inventory/config/applicable-on", "Inventory Configuration"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String code = type("#cm-code", "APO" + stamp), name = type("#cm-desc", "Auto applicable on " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
