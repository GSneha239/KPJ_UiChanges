package com.kpj.pages.AncillaryServices_page.DMSViewer_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; DMS Viewer (/ancillary/dms-viewer). */
public class DMSViewer extends AncillaryScreen {
    public DMSViewer(Page page) { super(page); }

    @Override
    protected String routePath() { return "/ancillary/dms-viewer"; }

    public String remark(String text) { return fill(textbox("Remarks"), text); }

    public String remarkHeld() {
        try { return textbox("Remarks").inputValue(); } catch (Exception e) { return ""; }
    }
}
