package com.kpj.tests.Ip;

/** Application Configuration > General > Visa Type on the redesigned UI. Creates a real record. */
public class VisaTypeUiTest extends GeneralMasterUiBase {

    public VisaTypeUiTest() { super("ApplicationConfiguration_General_VisaType", "Visa Type", "/config/general/visa-types"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String code = type("#vt-code", "VT" + stamp), name = type("#vt-name", "Auto Visa Type " + stamp);
        check("Enter code and visa type", "Type the Code and Visa Type", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Visa Type", name);
    }
}
