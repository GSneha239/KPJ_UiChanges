package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Equipment screens in the redesigned nHIS UI whose Add form is a pop-up on the same page. */
public class EquipmentPopupScreen extends MasterScreen {

    public EquipmentPopupScreen(Page page, String menuQuery, String path) { super(page, menuQuery, path); }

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
        return page.locator("[role=dialog] button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$"))).first();
    }

    /** Selects {@code text} in the pop-up's only dropdown. */
    protected String selectInPopup(String text, String what) {
        return select(page.locator("[role=dialog] p-select").first(), text, new Locator.FilterOptions().setHasText(text), what);
    }
}
