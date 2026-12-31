package com.kpj.tests.Ip;

/** Application Configuration > General > Marital Status on the redesigned UI. Creates a real record. */
public class MaritalStatusUiTest extends GeneralMasterUiBase {

    public MaritalStatusUiTest() { super("ApplicationConfiguration_General_MaritalStatus", "Marital Status", "/masters/common/marital-status"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String code = type("#cm-code", "MST" + stamp), name = type("#cm-desc", "Auto Marital " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
