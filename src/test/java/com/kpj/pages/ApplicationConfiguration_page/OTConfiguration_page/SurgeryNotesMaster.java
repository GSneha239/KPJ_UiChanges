package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Application Configuration &gt; OT Configuration &gt; <b>Surgery Notes Master</b> in the redesigned nHIS UI. */
public class SurgeryNotesMaster extends MasterScreen {

    public SurgeryNotesMaster(Page page) { super(page, "Surgery Notes Master", "/ot/config/surgery-notes"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SN", "Wound Closure");
        type("nt-code", lastCode, "Code");
        type("nt-short", lastRemark, "Short Description");
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Post\\s*$"))).locator("input").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the Stage Post could not be selected"); }
        type("nt-desc", "Wound closed in layers", "Remark");
        return "Code = " + lastCode + ", Short Description = " + lastRemark + ", Stage = Post, Remark = Wound closed in layers";
    }
}
