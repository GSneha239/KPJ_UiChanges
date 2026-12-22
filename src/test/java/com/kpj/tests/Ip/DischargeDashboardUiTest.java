package com.kpj.tests.Ip;

/** IP > Discharge Dashboard (/ipd/discharge-dashboard). The old UI had no script for this screen: this is a new read-only check. */
public class DischargeDashboardUiTest extends IpUiBase {

    public DischargeDashboardUiTest() { super("Ip_DischargeDashboard", "Discharge Dashboard", "/ipd/discharge-dashboard"); }

    @Override
    protected String description() { return "Read-only: the pending / confirmed discharge counts, the patient grid and Refresh."; }

    private String counts() {
        String t = page.locator("main").innerText().replaceAll("\\s+", " ");
        int a = t.indexOf("Pending confirmation");
        return a < 0 ? "" : t.substring(a, Math.min(t.length(), a + 60));
    }

    @Override
    protected void screen() {
        String c = counts();
        check("Discharge counts", "Read the Pending confirmation / Confirmed counts", "Both counts are shown", c.isEmpty() ? "No counts" : c, !c.isEmpty());
        int rows = page.locator("main tbody tr").count();
        check("Patient grid", "Read the grid under the counts", "Rows are listed", rows + " row(s); columns: " + headers(), rows > 0);
        page.locator("main button:text-is('Refresh')").first().click();
        page.waitForTimeout(3500);
        String after = counts();
        check("Refresh", "Click Refresh", "The counts are shown again", after, !after.isEmpty());
        // Confirm / Cancellation act on real patients' discharge: only check that they are offered
        int confirm = page.locator("main input[type=checkbox][aria-label='Confirm']").count();
        check("Confirm / Cancellation buttons", "Look for the row actions (not clicked: they change real patients' discharge)", "The row actions are offered",
                confirm + " Confirm tick box(es) and " + page.locator("main input[type=checkbox][aria-label='Cancellation']").count() + " Cancellation tick box(es) in the grid", confirm > 0);
    }
}
