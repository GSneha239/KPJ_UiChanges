package com.kpj.tests.Ip;

/** Throwaway: prints the controls of the IP "New" forms (-Dip.debug=1). Not part of the suite. */
public class IpFormProbeUiTest extends IpUiBase {
    public IpFormProbeUiTest() { super("Ip_FormProbe", "Reservation", "/ipd/reservation", "Bed Management"); }

    private void form(String tag, String route, String button, String... groups) {
        goTo(route, groups);
        quiet();
        btn(button).click();
        page.waitForTimeout(4000);
        dumpForm(tag);
    }

    @Override
    protected void screen() {
        form("reservation-new", "/ipd/reservation", "New", "Bed Management");
        form("undermaintenance-add", "/ipd/under-maintenance", "Add", "Bed Management");
        form("transfer-new", "/ipd/transfer-bed-list", "New", "Bed Management");
        form("discharge-new", "/ipd/discharge", "New");
        form("dsummary-new", "/ipd/discharge-summary", "New");
        goTo("/ipd/bedboard-occupancy");
        dumpForm("bedboard");
    }
}
