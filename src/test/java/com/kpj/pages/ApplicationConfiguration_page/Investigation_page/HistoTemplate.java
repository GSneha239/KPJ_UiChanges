package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Histo Template</b> in the redesigned nHIS UI. */
public class HistoTemplate extends MasterScreen {

    public HistoTemplate(Page page) { super(page, "Histo Template", "/investigation/config/histo-template"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("HT", "Biopsy Report");
        type("tp-code", lastCode, "Code");
        type("tp-name", lastRemark, "Template Name");
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText("Microscopic")).locator("input").first().check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Template Type Microscopic could not be selected"); }
        try { page.locator("main [contenteditable=true]").first().fill("Microscopic findings of " + lastRemark, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Description could not be entered"); }
        return "Code = " + lastCode + ", Template Name = " + lastRemark + ", Template Type = Microscopic, Description entered (new text on every run, as the screen does not accept a repeated one)";
    }

    @Override
    protected Locator searchBox() {
        return page.locator("main input[aria-label='Filter Template Code']");
    }
}
