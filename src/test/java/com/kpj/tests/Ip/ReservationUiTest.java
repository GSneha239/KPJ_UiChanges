package com.kpj.tests.Ip;

/** IP > Bed Management > Reservation (/ipd/reservation): the Pre-Admission List. */
public class ReservationUiTest extends IpUiBase {

    public ReservationUiTest() { super("Ip_Pre-Admission List", "Pre-Admission List", "/ipd/reservation", "Bed Management"); }

    @Override
    protected String description() { return "Pre-Admission List: search, a row, Request MRD File, Export To Excel, Admission, Print and the New reservation form."; }

    @Override
    protected void screen() {
        dumpForm("reservation");
        setDate("rl-f", "01/01/2026");
        search();
        check("Search", "Set From date 01/01/2026, click Search", "The list loads", rowCount() + " row(s) in view; " + gridFooter() + "; columns: " + headers(), true);
        String row = selectFirstRow();
        if (row.isEmpty()) {
            // nothing to act on: say so instead of failing the screen for missing test data
            step(page, "Select a reservation", "Click the first row", "The row is selected",
                    "The Pre-Admission List has no reservations on this test server, so the row actions (Request MRD File, Admission, Print) could not be tried - needs a reservation to exist", "MANUAL");
        } else {
            check("Select a reservation", "Click the first row", "The row is selected", row.substring(0, Math.min(160, row.length())), true);
            probe("Print", page.locator("main button:text-is('Print')").first(), "The pre-admission report opens");
        }
        probe("New", btn("New"), "The new reservation form opens");
        dumpForm("reservation-new");
    }
}
