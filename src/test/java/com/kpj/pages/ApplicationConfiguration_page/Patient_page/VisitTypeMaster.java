package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Visit Type</b> in the redesigned nHIS UI. */
public class VisitTypeMaster extends PatientScreen {

    public VisitTypeMaster(Page page) { super(page, "Visit Type", "/config/app-masters/visit-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "Review Visit");
        lastCode = lastRemark; // the screen gives the Code itself when the record is saved
        type("ls-desc", lastRemark, "Visit Type");
        selectInMultiList("ls-loc", "KPJ DAMANSARA SPECIALIST HOSPITAL", "Location");
        return "Visit Type = " + lastRemark + ", Location = KPJ DAMANSARA SPECIALIST HOSPITAL. The Code is given by the screen";
    }
}
