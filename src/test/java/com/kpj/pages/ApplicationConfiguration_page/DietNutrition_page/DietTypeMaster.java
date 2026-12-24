package com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.kpj.pages.SidebarMenu;
import com.microsoft.playwright.Page;

/**
 * Application Configuration &gt; Diet And Nutrition &gt; <b>Diet Type Master</b> in the redesigned nHIS UI.
 *
 * <p>On 23-12-2026 this menu entry opened "Day Specific Menu", and no other menu entry led to the real screen, so
 * the screen is recognised by its heading rather than by its address.</p>
 */
public class DietTypeMaster extends MasterScreen {

    public DietTypeMaster(Page page) { super(page, "Diet Type Master", ""); }

    @Override
    public boolean navigateViaMenu() {
        problems.clear();
        try {
            if (!SidebarMenu.openByName(page, "Application Configuration", "Diet And Nutrition Configuration", "Diet Type Master")) throw new IllegalStateException("not listed");
            page.waitForURL(url -> !url.contains("/dashboard"), new Page.WaitForURLOptions().setTimeout(15000));
        } catch (Exception e) { problems.add("\"Diet Type Master\" could not be opened from the menu"); }
        page.waitForTimeout(2500);
        return onScreen();
    }

    @Override
    public boolean onScreen() { return heading().toLowerCase().startsWith("diet type"); }

    /** The heading of the screen that is open. */
    public String heading() {
        Object text = page.evaluate("() => { const h = document.querySelector('main h1, main h2, main .page-title'); return h ? h.textContent.replace(/\\s+/g, ' ').trim() : ''; }");
        return text.toString();
    }
}
