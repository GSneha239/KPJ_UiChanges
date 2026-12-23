package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.microsoft.playwright.Page;

/** Ancillary Services &gt; House Keeping &gt; Activity Master on L2 (/ancillary/masters/activity). */
public class ActivityMaster extends HouseKeepingMaster {

    public ActivityMaster(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/masters/activity"; }

    @Override protected String[] remarks() {
        return new String[]{"Dusting", "Mopping", "Bed making", "Linen change", "Waste disposal", "Disinfection"};
    }
}
