package com.kpj.tests.Ip;

/** IP > Bed Management > Under Maintenance (/ipd/under-maintenance). */
public class UnderMaintenanceUiTest extends IpUiBase {

    public UnderMaintenanceUiTest() { super("Ip_UnderMaintenance", "Under Maintenance", "/ipd/under-maintenance", "Bed Management"); }

    @Override
    protected String description() { return "Search the maintenance list and open the Add form."; }

    @Override
    protected void screen() {
        dumpForm("undermaintenance");
        setDate("um-f", "01/01/2026");
        search();
        check("Search", "Set From date 01/01/2026, click Search", "The maintenance list loads", page.locator("main").innerText().replaceAll("\\s+", " ").substring(0, 220), true);
        probe("Add", btn("Add"), "The add-maintenance form opens");
        dumpForm("undermaintenance-add");
    }
}
