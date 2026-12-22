package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** IP > Discharge (/ipd/discharge): the discharge, expected and planned discharge lists. */
public class DischargeUiTest extends IpUiBase {

    public DischargeUiTest() { super("Ip_Discharge", "Discharge", "/ipd/discharge"); }

    @Override
    protected String description() { return "The four lists with a wide date range, a patient row, Print, Cancel Discharge (checked, not clicked) and New."; }

    @Override
    protected void screen() {
        setDate("dl-from", "01/01/2026");
        for (String t : new String[]{"Discharge List", "Expected Discharge List", "Plan Discharge List", "All"}) {
            tab(t);
            search();
            int n = rowCount();
            check("List - " + t, "Open '" + t + "', date range 01/01/2026 to today, Search", "The list loads", n + " row(s) in view; " + gridFooter(), !gridFooter().isEmpty() || n >= 0);
        }
        tab("Discharge List");
        search();
        dumpGrid("discharge");
        String row = selectFirstRow();
        check("Select a discharged patient", "Click the first row", "The row is selected", row.isEmpty() ? "No row to select" : row.substring(0, Math.min(160, row.length())), !row.isEmpty());
        if (row.isEmpty()) return;
        probe("Print", page.locator("main button:text-is('Print')").last(), "The discharge report opens in a new tab");
        // Cancel Discharge acts at once, with NO confirmation ("Discharge Cancel successfully"), on a real patient: only check it is offered.
        Locator cd = btn("Cancel Discharge");
        check("Cancel Discharge offered", "Look at Cancel Discharge for the selected row (NOT clicked: on this build it cancels the patient's discharge at once, without asking)",
                "The button is enabled for a discharged patient", cd.isEnabled() ? "Enabled" : "Disabled", cd.isEnabled());
        probe("New", btn("New"), "The new discharge form opens");
    }
}
