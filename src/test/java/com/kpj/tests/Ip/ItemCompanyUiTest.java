package com.kpj.tests.Ip;

/** Application Configuration > Inventory > Item Company on the redesigned UI. Creates a real record. */
public class ItemCompanyUiTest extends GeneralMasterUiBase {

    public ItemCompanyUiTest() { super("ApplicationConfiguration_Inventory_ItemCompany", "Item Company", "/inventory/config/item-company", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList() || !openAdd("#cm-code")) return;
        String code = type("#cm-code", "IC" + stamp), name = type("#cm-description", "Auto item company " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
