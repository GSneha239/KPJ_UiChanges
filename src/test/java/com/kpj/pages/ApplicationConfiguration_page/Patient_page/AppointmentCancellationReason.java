package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Appointment Cancellation Reason</b> in the redesigned nHIS UI. */
public class AppointmentCancellationReason extends MasterScreen {

    public AppointmentCancellationReason(Page page) { super(page, "Appointment Cancellation Reason", "/masters/common/appointment-cancellation-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("AC", "Transport Problem");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
