package com.kpj.pages.AncillaryServices_page.HQM_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; NABH &gt; Incident Reporting (formerly under HQM): /ancillary/incident-reporting. */
public class IncidentReporting extends AncillaryScreen {
    public IncidentReporting(Page page) { super(page); }

    @Override
    protected String routePath() { return "/ancillary/incident-reporting"; }

    @Override
    protected String menuGroup() { return "NABH"; }

    public boolean add() { return openForm("^\\s*Add Incident\\s*$", "/new"); }

    public String incidentTime(String hhmm) {
        Locator box = main().locator("input[type=time]").first();
        return time(box, hhmm);
    }
}
