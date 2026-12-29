package com.kpj.tests.Ip;

/** Application Configuration > General > District on the redesigned UI. Creates a real record. */
public class DistrictUiTest extends GeneralMasterUiBase {

    public DistrictUiTest() { super("ApplicationConfiguration_General_District", "District", "/config/general/districts"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-Code")) return;
        java.util.List<String> where = cascade("Country", "State");
        check("Select country and state", "Choose the Country, then the State it fills", "Both are selected", where == null ? "No country / state combination could be selected" : String.join(" > ", where), where != null);
        String code = type("#ge-Code", "DS" + stamp), name = type("#ge-Description", "Auto District " + stamp);
        check("Enter code and district", "Type the Code and District", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "District", name, "Country", where == null ? "" : where.get(0), "State", where == null ? "" : where.get(1));
    }
}
