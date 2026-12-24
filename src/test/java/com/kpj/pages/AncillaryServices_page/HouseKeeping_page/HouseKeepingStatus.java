package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.microsoft.playwright.Page;

/** Ancillary Services &gt; House Keeping &gt; House Keeping Status on L2 (/ancillary/masters/housekeeping-status). */
public class HouseKeepingStatus extends HouseKeepingMaster {

    public HouseKeepingStatus(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/masters/housekeeping-status"; }

    @Override protected String[] remarks() {
        return new String[]{"Pending", "Awaiting inspection", "Rework required", "On hold", "Cancelled", "Verified by supervisor"};
    }
}
