package com.kpj.pages.AncillaryServices_page.PatientFeedback_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Patient Feedback List (/ancillary/patient-feedback; Add opens /ancillary/patient-feedback/new). */
public class PatientFeedback extends AncillaryScreen {
    public PatientFeedback(Page page) { super(page); }

    @Override
    protected String routePath() { return "/ancillary/patient-feedback"; }

    public boolean add() { return openForm("^\\s*Add Patient Feedback\\s*$", "/new"); }
}
