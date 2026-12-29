package com.kpj.tests.Ip;

/** Application Configuration > General > State on the redesigned UI. Creates a real record. */
public class StateUiTest extends GeneralMasterUiBase {

    public StateUiTest() { super("ApplicationConfiguration_General_State", "State", "/config/general/states"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-Code")) return;
        String code = type("#ge-Code", "ST" + stamp), name = type("#ge-Description", "Auto State " + stamp);
        check("Enter code and state", "Type the Code and State", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        String country = choose(0, "Malaysia");
        check("Select country", "Choose Malaysia", "The country is selected", country.isEmpty() ? "Malaysia is not offered" : country, !country.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "State", name, "Country", country);
    }
}
