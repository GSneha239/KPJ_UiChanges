package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Application Configuration &gt; OT Configuration &gt; <b>Anesthesia Notes Master</b> in the redesigned nHIS UI. */
public class AnesthesiaNotesMaster extends MasterScreen {

    public AnesthesiaNotesMaster(Page page) { super(page, "Anesthesia Notes Master", "/ot/config/anesthesia-notes"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("AN", "Airway Check");
        type("nt-code", lastCode, "Code");
        type("nt-short", lastRemark, "Short Description");
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Pre\\s*$"))).locator("input").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the Stage Pre could not be selected"); }
        type("nt-desc", "Airway assessed before anesthesia", "Remark");
        return "Code = " + lastCode + ", Short Description = " + lastRemark + ", Stage = Pre, Remark = Airway assessed before anesthesia";
    }
}
