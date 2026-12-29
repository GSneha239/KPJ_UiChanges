package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Item Class on the redesigned UI. Creates a real record. */
public class ItemClassUiTest extends GeneralMasterUiBase {

    public ItemClassUiTest() { super("ApplicationConfiguration_Inventory_ItemClass", "Item Class Master", "/inventory/config/item-class", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList()) return;
        String code = type("#cm-code", "ICL" + stamp), name = type("#cm-desc", "Auto item class " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
