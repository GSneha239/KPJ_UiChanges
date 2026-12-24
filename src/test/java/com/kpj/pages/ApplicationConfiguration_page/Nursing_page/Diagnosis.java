package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Diagnosis</b> (menu label "Diagnosis Master") in the redesigned nHIS UI. Hospitals can only read it. */
public class Diagnosis extends NursingScreen {

    public Diagnosis(Page page) {
        super(page, "Diagnosis Master", "/nursing/config/diagnosis-master");
        lastCode = "A00";
        lastRemark = "Cholera";
    }

    /** The app's own explanation why nothing can be entered, or "" when the form is open for entry. */
    public String lockedReason() {
        page.waitForTimeout(1500);
        if (page.locator("#dm-code").isEnabled()) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Diagnosis Master is maintained[^.]*\\.").matcher(page.locator("main").innerText().replaceAll("\\s+", " "));
        return m.find() ? m.group() : "The form is locked and gives no reason";
    }
}
