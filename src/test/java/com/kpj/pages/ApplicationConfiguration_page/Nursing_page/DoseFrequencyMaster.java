package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Dose Frequency Master</b> in the redesigned nHIS UI. */
public class DoseFrequencyMaster extends NursingScreen {

    public DoseFrequencyMaster(Page page) { super(page, "Dose Frequency Master", "/nursing/config/dose-frequency"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DF", "Every evening");
        type("df-code", lastCode, "Code");
        type("df-desc", lastRemark, "Description");
        type("df-abbr", "EE", "Abbreviation");
        if (!lineListed("6:00PM")) { choose("df-time", "6:00PM", "Time"); addLine("6:00PM", "the medication time"); }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Abbreviation = EE, Time = 6:00PM";
    }
}
