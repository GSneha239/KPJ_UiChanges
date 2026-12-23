package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.microsoft.playwright.Page;

import java.util.List;

/** Ancillary Services &gt; House Keeping &gt; Supervisor Tracking on L2. */
public class SupervisorTracking extends HouseKeepingScreen {

    public SupervisorTracking(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/supervisor-tracking"; }

    public boolean selectEmployee(String name) { return pick("Employee Name", name).isEmpty(); }

    public List<List<String>> assignedRows() { return cells(main().locator("table:visible").first()); }
}
