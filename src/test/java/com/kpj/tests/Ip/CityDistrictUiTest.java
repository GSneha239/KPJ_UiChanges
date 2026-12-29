package com.kpj.tests.Ip;

/** Application Configuration > General > City / District on the redesigned UI. Creates a real record. */
public class CityDistrictUiTest extends GeneralMasterUiBase {

    public CityDistrictUiTest() { super("ApplicationConfiguration_General_CityDistrict", "City", "/config/general/cities"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-Code")) return;
        java.util.List<String> where = cascade("Country", "State", "District");
        check("Select country, state and district", "Choose Country, State and District (each fills the next)", "All three are selected", where == null ? "No country / state / district combination could be selected" : String.join(" > ", where), where != null);
        String code = type("#ge-Code", "CY" + stamp), name = type("#ge-Description", "Auto City " + stamp);
        check("Enter code and city", "Type the Code and City", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "City", name, "Country", where == null ? "" : where.get(0), "State", where == null ? "" : where.get(1), "District", where == null ? "" : where.get(2));
    }
}
