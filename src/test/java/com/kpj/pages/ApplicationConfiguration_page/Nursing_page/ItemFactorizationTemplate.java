package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Item Factorization Template</b> in the redesigned nHIS UI. */
public class ItemFactorizationTemplate extends NursingScreen {

    public ItemFactorizationTemplate(Page page) { super(page, "Item Factorization Template", "/inventory/config/item-factorization-template"); }

    @Override
    public boolean clickAdd() {
        problems.clear();
        try {
            button("New").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("#ift-code").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(1500);
        } catch (Exception e) { problems.add("the New form did not open"); }
        return ok();
    }

    /** The form works only for the login's own default store; it has no box to select one. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IF", "Dressing Set");
        type("ift-code", lastCode, "Code");
        type("ift-name", lastRemark, "Template name");
        if (page.locator("main").innerText().matches("(?s).*Store:\\s*—.*")) {
            problems.add("the form shows no Store, because this login has no default store, and the form has no box to select one. Items cannot be searched or saved without a store."
                    + " Please ask the administrator to give the login a default store");
            return "";
        }
        problems.add("the form shows a Store now, but the item steps still need to be written because they could not be tried before");
        return "";
    }
}
