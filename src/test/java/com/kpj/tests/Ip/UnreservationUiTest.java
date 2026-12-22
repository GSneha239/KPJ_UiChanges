package com.kpj.tests.Ip;

/** IP > Bed Management > UnReservation (/ipd/unreservation). */
public class UnreservationUiTest extends IpUiBase {

    public UnreservationUiTest() { super("Ip_Unreservation", "UnReservation", "/ipd/unreservation", "Bed Management"); }

    @Override
    protected String description() { return "Reserved Beds list, search, and the Unreserve button."; }

    @Override
    protected void screen() {
        dumpForm("unreservation");
        setDate("ur-f", "01/01/2026");
        search();
        check("Search", "Set From date 01/01/2026, click Search", "The reserved beds are listed", page.locator("main").innerText().replaceAll("\\s+", " ").substring(0, 200), true);
    }
}
