package com.kpj.pages.AncillaryServices_page.Equipment_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Equipment Asset &gt; Preventive Maintenance Schedule on L2 (/ancillary/preventive-maintenance-schedule). */
public class PMSchedule extends MaintenanceScreen {

    public PMSchedule(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/preventive-maintenance-schedule"; }

    @Override protected String menuGroup() { return "Equipment Asset"; }

    public void pause(int ms) { page.waitForTimeout(ms); }

    /** WRITE: selects the first listed equipment and submits. @return the messages shown */
    public String submitFirstRow() {
        main().locator("table tbody tr input[type=checkbox]").first().check();
        clearMessages();
        press("Submit");
        return feedback(15000);
    }
}
