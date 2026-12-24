package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>ConsentTXT</b> in the redesigned nHIS UI. */
public class ConsentTXT extends PatientScreen {

    public ConsentTXT(Page page) { super(page, "ConsentTXT", "/config/app-masters/consent-new"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CN", "General Consent");
        type("cs-code", lastCode, "Code");
        type("cs-desc", lastRemark, "Template Name");
        choose("cs-type", "Admission", "Consent Type");
        try { page.locator("main [aria-label='Consent template']").fill("I agree to the treatment explained to me.", new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the consent text could not be entered"); }
        return "Code = " + lastCode + ", Template Name = " + lastRemark + ", Consent Type = Admission, with the consent text";
    }
}
