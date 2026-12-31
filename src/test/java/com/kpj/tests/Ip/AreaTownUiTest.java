package com.kpj.tests.Ip;

/** Application Configuration > General > Area / Town on the redesigned UI. Creates a real record. */
public class AreaTownUiTest extends GeneralMasterUiBase {

    public AreaTownUiTest() { super("ApplicationConfiguration_General_Area Master", "Area Master", "/config/general/areas"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-Code")) return;
        java.util.List<String> city = cascade("City / District");
        check("Select city/district", "Choose the City / District", "A city is selected", city == null ? "No city to choose" : city.get(0), city != null);
        String code = type("#ge-Code", "AT" + stamp), name = type("#ge-Description", "Auto Area " + stamp);
        check("Enter code and area/town", "Type the Code and Area / Town", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Area / Town", name, "City / District", city == null ? "" : city.get(0));
    }
}
