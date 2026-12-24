package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Department</b> (menu label "Department Master") in the redesigned nHIS UI. */
public class Department extends LocationScreen {

    public Department(Page page) { super(page, "Department Master", "/config/location/departments", "Filter Department"); }

    private String defaultCode() {
        String code = "";
        for (int i = 0; i < 20 && code.isEmpty(); i++) {
            code = page.locator("#dp-code").inputValue().trim();
            if (code.isEmpty()) page.waitForTimeout(250);
        }
        return code.isEmpty() ? "given when saved" : code;
    }

    /** Goes back to the list and opens the form again, which gives the next default code. */
    private void reopenForm() {
        try {
            button("Back").click(new Locator.ClickOptions().setTimeout(8000));
            for (int i = 0; i < 40 && !onScreen(); i++) page.waitForTimeout(250);
            page.waitForTimeout(1000);
        } catch (Exception e) { problems.add("the Back button could not be clicked"); return; }
        clickAdd();
    }

    /** Enters a new record; returns what was entered. After "code already exists" the form is opened again first. */
    public String fillDetails() {
        problems.clear();
        if (rejectedAsDuplicate()) reopenForm();
        if (!ok()) return "";
        String code = defaultCode();
        newCodeAndRemark("DP", "Day Surgery");
        // the Code box is filled by the system and is not entered here
        lastCode = lastRemark;
        type("dp-desc", lastRemark, "Department");
        String store = selectExactly("dp-store", "Pharmacy Main Store", "Store");
        try {
            page.locator("main input[aria-label='Select " + LOCATION + "']").check(new Locator.CheckOptions().setTimeout(8000));
            page.locator("main input[aria-label='Time Slot(Min) " + LOCATION + "']").fill("15", new Locator.FillOptions().setTimeout(8000));
            page.locator("main input[aria-label='No. of Patient " + LOCATION + "']").fill("10", new Locator.FillOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("the Department Location Details could not be entered"); }
        try { page.locator("main [contenteditable=true]").first().fill("Case notes of " + lastRemark, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the Case Template could not be entered"); }
        if (tableRows().stream().noneMatch(r -> r.contains("Asthma"))) {
            try {
                page.locator("#dp-dcode").pressSequentially("J45");
                page.locator("li[role=option]:visible, .hits li:visible").first().click(new Locator.ClickOptions().setTimeout(15000));
                page.waitForTimeout(600);
            } catch (Exception e) { problems.add("the Diagnosis Code J45 could not be selected"); }
            clickAddLine("the diagnosis");
        }
        if (ok() && tableRows().stream().noneMatch(r -> r.contains("Asthma"))) problems.add("the diagnosis is not listed after clicking Add");
        return "Code = " + code + " (default value), Department = " + lastRemark + ", Store = " + store + ", Location = " + LOCATION
                + " (Time Slot 15, No. of Patient 10), Case Template entered, Diagnosis = J45 Asthma";
    }
}
