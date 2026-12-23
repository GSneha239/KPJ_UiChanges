package com.kpj.pages.AncillaryServices_page.GeneralMaintenance_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; General Maintenance &gt; Complaint Resolution on L2 (/ancillary/maintenance-complaint-resolution). */
public class ComplaintResolution extends MaintenanceScreen {

    public ComplaintResolution(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/maintenance-complaint-resolution"; }

    @Override protected String menuGroup() { return "General Maintenance"; }

    /** Clicks the first cell of the first complaint row (first table). */
    public boolean clickComplaint() {
        try { main().locator("table").nth(0).locator("tbody tr").first().locator("td").first().click(click()); }
        catch (Exception e) { return false; }
        page.waitForTimeout(2500);
        return true;
    }

    /** Clicks the view (eye) button of the first detail row (second table). */
    public boolean clickEye() {
        try { main().locator("table").nth(1).locator("tbody tr").first().locator("button, a, i").first().click(click()); }
        catch (Exception e) { return false; }
        page.waitForTimeout(3000);
        return true;
    }

    /** Ticks "Down" / "Is Down" when the form has it. */
    public void tickDown() {
        com.microsoft.playwright.Locator tick = main().getByLabel(java.util.regex.Pattern.compile("^\\s*(Is )?Down\\s*$")).first();
        if (tick.count() > 0 && !tick.isChecked()) tick.check();
    }
}
