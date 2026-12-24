package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Linen &gt; <b>Linen Machine</b>: the same shared master screen as Linen Category Master. */
public class LinenMachine extends LinenCategoryMaster {

    public static final String ROUTE = "/ancillary/masters/linen-machine";

    public LinenMachine(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }
}
