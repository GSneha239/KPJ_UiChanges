package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Intake Output Master</b> in the redesigned nHIS UI. */
public class IntakeOutputMaster extends NursingScreen {

    public IntakeOutputMaster(Page page) { super(page, "Intake Output Master", "/nursing/config/intake-output"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IO", "Fruit Juice");
        type("nc-code", lastCode, "Code");
        type("nc-description", lastRemark, "Description");
        type("nc-intakeoutputunit", "ML", "Intake Output Unit");
        try { page.locator("#nc-isintake").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Intake could not be selected"); }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Intake Output Unit = ML, Intake selected";
    }
}
