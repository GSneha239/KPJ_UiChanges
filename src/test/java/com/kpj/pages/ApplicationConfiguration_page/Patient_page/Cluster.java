package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Cluster</b> in the redesigned nHIS UI. */
public class Cluster extends PatientScreen {

    public Cluster(Page page) { super(page, "Cluster", "/config/app-masters/cluster"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CR", "Heart Team");
        type("cl-code", lastCode, "Code");
        type("cl-desc", lastRemark, "Description");
        String doctor = suggestion("cl-doc", "Moh", "Doctor");
        addLine("", "the doctor");
        try { page.locator("main tbody input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the doctor could not be selected in the list"); }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Doctor = " + doctor;
    }
}
