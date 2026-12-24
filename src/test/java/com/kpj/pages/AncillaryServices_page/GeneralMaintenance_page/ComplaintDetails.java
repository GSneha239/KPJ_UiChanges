package com.kpj.pages.AncillaryServices_page.GeneralMaintenance_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; General Maintenance &gt; Complaint Detail on L2 (/ancillary/maintenance-complaint). */
public class ComplaintDetails extends MaintenanceScreen {

    public ComplaintDetails(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/maintenance-complaint"; }

    @Override protected String menuGroup() { return "General Maintenance"; }

    public boolean listReady() { return main().locator(GRID).first().isVisible(); }
}
