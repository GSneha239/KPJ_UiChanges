package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.SidebarMenu;
import com.microsoft.playwright.Page;

/** A Nursing master whose menu entry leads to another screen: opens the entry and tells which screen came up. */
public class NursingMenuEntry extends NursingScreen {

    private final String words;

    /** @param words the words to look for in the menu; an entry must start with them */
    public NursingMenuEntry(Page page, String words) { super(page, words, ""); this.words = words; }

    /** The name of the screen that opened, or "" when the menu has no such entry. */
    public String openFromMenu() {
        try {
            if (!SidebarMenu.openByName(page, "Application Configuration", "Nursing Configuration", words)) return "";
            page.waitForTimeout(3000);
            return page.locator("main h1, main h2").first().innerText().trim();
        } catch (Exception e) { return ""; }
    }
}
