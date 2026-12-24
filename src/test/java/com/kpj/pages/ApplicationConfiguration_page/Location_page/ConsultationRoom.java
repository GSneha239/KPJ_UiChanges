package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Consultation Room</b> (menu label "Cabin") in the redesigned nHIS UI. */
public class ConsultationRoom extends LocationScreen {

    public ConsultationRoom(Page page) { super(page, "Cabin", "/masters/common/consultation-room", "Filter Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CR", "Consultation Room");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
