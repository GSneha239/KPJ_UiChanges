package com.kpj.tests.Ip;

/** Application Configuration > Inventory > Pregnancy Class Master on the redesigned UI. Creates a real record. */
public class PregnancyClassUiTest extends GeneralMasterUiBase {

    public PregnancyClassUiTest() { super("ApplicationConfiguration_Inventory_PregnancyClass", "Pregnancy Class Master", "/inventory/config/pregnancy-class", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList()) return;
        String code = type("#cm-code", "PGC" + stamp), name = type("#cm-desc", "Auto pregnancy class " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
