package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Linen &gt; <b>Issue For Washing</b> (list: From Store, To Store, Search, New; form: stores, item entry, Save, Back). */
public class IssueForWashing extends LinenScreen {

    public static final String ROUTE = "/ancillary/issue-for-washing";

    public IssueForWashing(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }
}
