package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Surgical Procedure CheckList</b> in the redesigned nHIS UI. */
public class SurgeryProcedureChecklist extends MasterScreen {

    public SurgeryProcedureChecklist(Page page) { super(page, "Surgical Procedure CheckList", "/ot/config/surgical-procedure-checklist"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SP", "Allergy Confirmed");
        String category = select("sc-cat", "SIGN IN", "Category");
        type("sc-code", lastCode, "Code");
        type("sc-desc", lastRemark, "Description");
        if (tableRows().stream().noneMatch(r -> r.contains("Confirmed with patient"))) {
            type("sc-ans", "Yes", "Answer");
            type("sc-rem", "Confirmed with patient", "Remark");
            try {
                button("Add").click(new Locator.ClickOptions().setTimeout(8000));
                page.waitForTimeout(800);
            } catch (Exception e) { problems.add("the answer could not be added"); }
            if (tableRows().stream().noneMatch(r -> r.contains("Confirmed with patient"))) problems.add("the answer is not listed after clicking Add");
        }
        return "Category = " + category + ", Code = " + lastCode + ", Description = " + lastRemark + ", Answer = Yes (Confirmed with patient)";
    }
}
