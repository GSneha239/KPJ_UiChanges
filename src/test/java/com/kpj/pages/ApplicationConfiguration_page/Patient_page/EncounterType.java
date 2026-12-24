package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/** Application Configuration &gt; Patient &gt; <b>Encounter Type</b> in the redesigned nHIS UI. */
public class EncounterType extends PatientScreen {

    public EncounterType(Page page) { super(page, "Encounter Type", "/config/app-masters/encounter-type"); }

    private static final String HOSPITAL = "KPJ DAMANSARA SPECIALIST HOSPITAL";

    private Locator location() { return page.locator("main input[aria-label='Select " + HOSPITAL + "']"); }

    /** Selects the hospital in Encounter Type Location Details and fills Applicable For, Store and Prefix. */
    public String fillLocation() {
        try {
            location().check(new Locator.CheckOptions().setTimeout(8000));
            page.locator("main [aria-label='Applicable For, " + HOSPITAL + "']").selectOption(new SelectOption().setLabel("OP"));
            page.locator("main [aria-label='Store, " + HOSPITAL + "']").selectOption(new SelectOption().setLabel("Administration"));
            page.locator("main [aria-label='Prefix, " + HOSPITAL + "']").fill("HC");
        } catch (Exception e) { problems.add("the Location Details could not be entered"); }
        return "Location = " + HOSPITAL + ", Applicable For = OP, Store = Administration, Prefix = HC";
    }

    public void clearLocation() {
        try { location().uncheck(new Locator.UncheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the location could not be cleared"); }
    }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("ET", "Home Care");
        type("et-code", lastCode, "Code");
        type("et-desc", lastRemark, "Description");
        try { page.locator("#et-status").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Status could not be selected"); }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Status selected";
    }
}
