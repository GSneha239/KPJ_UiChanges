package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Linen &gt; <b>Linen Issue Return</b> (filters, Search, issue grid, items, Remarks, Save, Back). */
public class LinenIssueReturn extends LinenScreen {

    public static final String ROUTE = "/ancillary/issue-for-washing-return";

    public LinenIssueReturn(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }
}
