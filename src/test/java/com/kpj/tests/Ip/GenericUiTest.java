package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Generic on the redesigned UI. Creates a real record. */
public class GenericUiTest extends GeneralMasterUiBase {

    public GenericUiTest() { super("ApplicationConfiguration_Inventory_Generic", "Generic Master", "/inventory/config/generic", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList()) return;
        String code = type("#cm-code", "GN" + stamp), name = type("#cm-desc", "Auto generic " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
