package com.kpj.tests.Ip;

/** Application Configuration > General > Route Master on the redesigned UI. Creates a real record. */
public class RouteMasterUiTest extends GeneralMasterUiBase {

    public RouteMasterUiTest() { super("ApplicationConfiguration_General_RouteMaster", "Route Master", "/config/general/routes"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String[][] values = {{"#rm-Code", "RT" + stamp}, {"#rm-Description", "Auto remark " + stamp}, {"#rm-Instruction", "Auto instruction " + stamp}, {"#rm-StatutoryCode", "SC" + stamp},
                {"#rm-StatutoryDescription", "Auto statutory description " + stamp}, {"#rm-RouteInstruction", "Auto route instruction " + stamp}, {"#rm-mimsDescription", "Auto MIMS description " + stamp}};
        java.util.List<String> got = new java.util.ArrayList<>();
        boolean all = true;
        for (String[] v : values) { String g = type(v[0], v[1]); got.add(g); all &= !g.isEmpty(); }
        check("Enter all seven fields", "Code, description, instruction, statutory code, statutory description, route instruction, MIMS description", "All seven are entered", String.join(" | ", got), all);
        submit();
        verifyStored("Code", "RT" + stamp, "Code", got.get(0), "Description", got.get(1), "Instruction", got.get(2), "Statutory Code", got.get(3), "Statutory Description", got.get(4), "Route Instruction", got.get(5));
    }
}
