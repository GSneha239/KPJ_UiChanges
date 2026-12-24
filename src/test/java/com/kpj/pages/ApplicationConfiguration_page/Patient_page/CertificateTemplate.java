package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Certificate Template</b> in the redesigned nHIS UI. */
public class CertificateTemplate extends PatientScreen {

    public CertificateTemplate(Page page) { super(page, "Certificate Template", "/config/app-masters/certificate-template"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CT", "Fitness Certificate");
        type("ct-code", lastCode, "Code");
        type("ct-desc", lastRemark, "Description");
        selectBox("Certificate Template");
        if (tableRows().stream().noneMatch(r -> r.startsWith("Remarks"))) {
            type("ct-fn", "Remarks", "Field Name");
            choose("ct-cb", "Text", "Control Binding");
            addLine("Remarks", "the field");
        }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Certificate Template selected, Field = Remarks (Text)";
    }
}
