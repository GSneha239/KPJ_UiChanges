package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Drug Class</b> in the redesigned nHIS UI. */
public class DrugClass extends MasterScreen {

    public DrugClass(Page page) { super(page, "Drug Class", "/inventory/config/drug-class"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DS", "Antifungal Class");
        type("cm-code", lastCode, "Code");
        type("cm-description", lastRemark, "Remark");
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText("Is Carbapenems")).locator("input").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Is Carbapenems could not be selected"); }
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Is Carbapenems selected";
    }
}
