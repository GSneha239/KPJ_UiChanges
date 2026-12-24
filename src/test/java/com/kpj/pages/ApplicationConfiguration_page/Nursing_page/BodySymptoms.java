package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Body Symptoms</b> in the redesigned nHIS UI. */
public class BodySymptoms extends NursingScreen {

    public BodySymptoms(Page page) { super(page, "Body Symptoms", "/masters/body-symptoms"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BS", "Night Sweats");
        type("m-code", lastCode, "Code");
        type("m-desc", lastRemark, "Symptom");
        String category = select(page.locator("[role=dialog] p-select").first(), "Chest", new Locator.FilterOptions().setHasText("Chest"), "Category");
        return "Code = " + lastCode + ", Symptom = " + lastRemark + ", Category = " + category;
    }

    /** The form is a pop-up on the same page. */
    @Override
    public boolean clickAdd() {
        problems.clear();
        try {
            super.button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("[role=dialog] #m-code").waitFor(new Locator.WaitForOptions().setTimeout(10000));
            page.waitForTimeout(500);
        } catch (Exception e) { problems.add("the Add form did not open"); }
        return ok();
    }

    @Override
    protected Locator button(String text) {
        return page.locator("[role=dialog] button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + text + "\\s*$"))).first();
    }

    @Override
    protected Locator searchBox() {
        return page.locator("main input[aria-label='Search Body Symptoms']");
    }
}
