package com.kpj.tests.Ip;

/** Application Configuration > Inventory > Mode Of Scrap Sale on the redesigned UI. Creates a real record. */
public class ModeOfScrapSaleUiTest extends GeneralMasterUiBase {

    public ModeOfScrapSaleUiTest() { super("ApplicationConfiguration_Inventory_ModeOfScrapSale", "Mode Of Scrap Sale", "/inventory/config/mode-of-scrap-sale", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList()) return;
        String code = type("#cm-code", "MSS" + stamp), name = type("#cm-desc", "Auto mode of scrap sale " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
