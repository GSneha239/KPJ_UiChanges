package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Modality</b> (menu label "Modality Master") in the redesigned nHIS UI. */
public class Modality extends MasterScreen {

    public Modality(Page page) { super(page, "Modality Master", "/investigation/config/modality"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MO", "Ultrasound Room");
        type("mo-code", lastCode, "Code");
        type("mo-desc", lastRemark, "Description");
        type("mo-ae", "US" + lastCode.substring(2), "Ae Title");
        String department = select("mo-dep", "RADIOLOGY", "Department");
        String equipment = select("mo-eq", "Uniform", "Equipment");
        type("mo-slot", "15", "Time Slot");
        type("mo-pat", "4", "No. of Patient");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Ae Title = US" + lastCode.substring(2) + ", Department = " + department
                + ", Equipment = " + equipment + ", Time Slot = 15, No. of Patient = 4";
    }
}
