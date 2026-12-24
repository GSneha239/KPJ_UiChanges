package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Investigation Template</b> in the redesigned nHIS UI. */
public class InvestigationTemplate extends MasterScreen {

    public InvestigationTemplate(Page page) { super(page, "Investigation Template", "/investigation/config/investigation-template"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IN", "Full Blood Count");
        type("it-code", lastCode, "Code");
        type("it-name", lastRemark, "Template Name");
        String gender = select("it-gender", "Female", "Gender");
        try { page.locator("main [contenteditable=true]").first().fill("Report details of " + lastRemark, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Description could not be entered"); }
        return "Code = " + lastCode + ", Template Name = " + lastRemark + ", Gender = " + gender + ", Description entered (new text on every run, as the screen does not accept a repeated one)";
    }
}
