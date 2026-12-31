package com.kpj.tests.Ip;

/** Application Configuration > General > Team on the redesigned UI. Creates a real record. */
public class TeamUiTest extends GeneralMasterUiBase {

    public TeamUiTest() { super("ApplicationConfiguration_General_Team", "Team", "/config/general/teams"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#tm-code")) return;
        String code = type("#tm-code", "TM" + stamp), name = type("#tm-desc", "Auto team " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
