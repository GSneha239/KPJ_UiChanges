package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Depreciation Master</b> (menu label "Depreciation Master List") in the redesigned nHIS UI. */
public class DepreciationMaster extends MasterScreen {

    public DepreciationMaster(Page page) { super(page, "Depreciation Master", "/inventory/config/depreciation"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DP", "Straight Line");
        type("dm-code", lastCode, "Depreciation code");
        type("dm-desc", lastRemark, "Depreciation description");
        press("(");
        addToFormula("Asset cost");
        press("-");
        addToFormula("Residual Value");
        press(")");
        press("/");
        addToFormula("Useful life of the asset");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Formula = (Asset cost-Residual Value)/Useful life of the asset";
    }

    private void addToFormula(String name) {
        select("dm-field", name, "Depreciation name");
        press("Add depreciation");
    }

    private void press(String label) {
        String literal = label.replaceAll("([()+*^/-])", "\\\\$1");
        try { button(literal).click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the " + label + " button could not be clicked"); }
        page.waitForTimeout(300);
    }
}
