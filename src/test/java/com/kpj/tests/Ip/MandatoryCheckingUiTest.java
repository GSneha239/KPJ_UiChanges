package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/**
 * Application Configuration > General > View &amp; Mandatory Checking on the redesigned UI (no old script). The settings control what
 * every user sees on a transaction, so this saves them exactly as they are and checks nothing changed.
 */
public class MandatoryCheckingUiTest extends GeneralMasterUiBase {

    public MandatoryCheckingUiTest() { super("ApplicationConfiguration_General_MandatoryChecking", "View & Mandatory Checking", "/config/general/mandatory-checking"); }

    private String ticks() {
        return String.valueOf(page.locator("main").evaluate("m => [...m.querySelectorAll('input[type=checkbox]')].map(c => c.checked ? '1' : '0').join('')"));
    }

    @Override
    protected void screen() {
        page.waitForTimeout(3500);
        String transaction = page.locator("main p-select").first().innerText().trim();
        int boxes = page.locator("main input[type=checkbox]").count();
        check("Field list", "Look at the Transaction Name and its field list", "The fields are listed with View and Mandatory boxes", transaction + ": " + boxes + " checkboxes", boxes > 0);
        if (boxes == 0) return;
        String before = ticks();
        submit();
        ui.go("/config/general/mandatory-checking");
        quiet();
        page.waitForTimeout(4000);
        if (page.locator("main input[type=checkbox]").count() == 0) choose(0, transaction);
        page.waitForTimeout(1500);
        String after = ticks();
        check("Settings unchanged", "Reload the screen and compare every box", "The boxes are as they were before Submit",
                before.equals(after) ? "All " + before.length() + " boxes are unchanged" : "Changed: before " + before + " / after " + after, before.equals(after));
    }
}
