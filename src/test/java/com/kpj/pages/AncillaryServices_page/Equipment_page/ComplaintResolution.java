package com.kpj.pages.AncillaryServices_page.Equipment_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Equipment Asset &gt; Complaint Resolution on L2 (/ancillary/equipment-complaint-resolution). */
public class ComplaintResolution extends MaintenanceScreen {

    public ComplaintResolution(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/equipment-complaint-resolution"; }

    @Override protected String menuGroup() { return "Equipment Asset"; }
}
