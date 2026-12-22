package com.kpj.tests.Ip;

/** IP > Discharge Summary (/ipd/discharge-summary): lists, certificates, follow-up booking and the new summary form. */
public class DischargeSummaryUiTest extends IpUiBase {

    public DischargeSummaryUiTest() { super("Ip_DischargeSummary", "Discharge Summary", "/ipd/discharge-summary"); }

    @Override
    protected String description() { return "The three lists, a patient row, Follow-Up Booking, Referral Letter, Medical Certificate, Death, Print and New (forms opened, nothing saved)."; }

    @Override
    protected void screen() {
        setDate("sl-from", "01/01/2026");
        for (String t : new String[]{"Discharge Summary List", "Expected Discharge List", "Advised Discharge List"}) {
            tab(t);
            search();
            check("List - " + t, "Open '" + t + "', date range 01/01/2026 to today, Search", "The list loads", rowCount() + " row(s) in view; " + gridFooter(), true);
        }
        tab("Discharge Summary List");
        search();
        String row = selectFirstRow();
        check("Select a patient", "Click the first row", "The row is selected", row.isEmpty() ? "No row to select" : row.substring(0, Math.min(160, row.length())), !row.isEmpty());
        if (row.isEmpty()) return;
        for (String b : new String[]{"Follow-Up Appointment Booking", "Referral Letter / Medical Report", "Medical Certificate (MC)", "Death"})
            probe(b, btn(b), "The " + b + " form opens");
        probe("Print", page.locator("main button:text-is('Print')").last(), "The discharge report opens in a new tab");
        probe("New", btn("New"), "The new discharge summary form opens");
    }
}
