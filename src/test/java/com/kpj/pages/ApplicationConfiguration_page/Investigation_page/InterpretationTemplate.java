package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Interpretation Template</b> in the redesigned nHIS UI. */
public class InterpretationTemplate extends MasterScreen {

    public InterpretationTemplate(Page page) { super(page, "Interpretation Template", "/investigation/config/interpretation-template"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IT", "Within Normal Range");
        type("tp-code", lastCode, "Code");
        type("tp-name", lastRemark, "Template Name");
        try { page.locator("main [contenteditable=true]").first().fill("The result is " + lastRemark, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Description could not be entered"); }
        return "Code = " + lastCode + ", Template Name = " + lastRemark + ", Description entered (new text on every run, as the screen does not accept a repeated one)";
    }

    @Override
    protected Locator searchBox() {
        return page.locator("main input[aria-label='Filter Template Code']");
    }
}
