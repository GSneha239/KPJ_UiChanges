package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Admission Type</b> in the redesigned nHIS UI. */
public class AdmissionType extends PatientScreen {

    public AdmissionType(Page page) { super(page, "Admission Type", "/config/app-masters/admission-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "Day Care");
        lastCode = lastRemark; // the screen gives the Code itself when the record is saved
        type("ls-desc", lastRemark, "Admission Type");
        selectInMultiList("ls-loc", "KPJ DAMANSARA SPECIALIST HOSPITAL", "Location");
        return "Admission Type = " + lastRemark + ", Location = KPJ DAMANSARA SPECIALIST HOSPITAL. The Code is given by the screen";
    }
}
