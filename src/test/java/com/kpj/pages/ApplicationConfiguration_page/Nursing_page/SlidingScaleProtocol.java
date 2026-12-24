package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Sliding Scale Protocol</b> in the redesigned nHIS UI. */
public class SlidingScaleProtocol extends NursingScreen {

    public SlidingScaleProtocol(Page page) { super(page, "Sliding Scale Protocol", "/nursing/config/sliding-scale-protocol"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SS", "Insulin Protocol");
        type("ss-code", lastCode, "Code");
        type("ss-name", lastRemark, "Protocol Name");
        choose("ss-vital", "Capillary Blood Glucose (Random)", "Parameter");
        choose("ss-unit", "%", "Unit");
        typeIn(page.locator("main [aria-label^='Range From']").first(), "4", "Range From");
        typeIn(page.locator("main [aria-label^='Range To']").first(), "8", "Range To");
        typeIn(page.locator("main input[aria-label^='Dose']").first(), "2", "Dose");
        try { page.locator("main select[aria-label^='Dose Unit']").first().selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("AMP"), new Locator.SelectOptionOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Dose Unit could not be selected"); }
        return "Code = " + lastCode + ", Protocol Name = " + lastRemark + ", Parameter = Capillary Blood Glucose (Random), Range = 4 to 8, Dose = 2 AMP";
    }
}
