package com.kpj.tests.Ip;

/** Application Configuration > Inventory > Rack on the redesigned UI. Creates a real record. */
public class RackUiTest extends GeneralMasterUiBase {

    public RackUiTest() { super("ApplicationConfiguration_Inventory_Rack", "Rack", "/inventory/config/rack", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList()) return;
        String code = type("#cm-code", "RCK" + stamp), name = type("#cm-desc", "Auto rack " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
