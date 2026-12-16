package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;

/** OP > Self Arrival (/opd/self-arrival). Marks arrival for a test patient's appointment due today (-Dself.mrn). */
public class SelfArrivalUiTest extends DevHisBase {

    public SelfArrivalUiTest() { super("Op_SelfArrival"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        String mrn = System.getProperty("self.mrn", "1200009214");
        meta("OP - Self Arrival", "OP > Self Arrival", "&#9888; Marks a test patient's appointment as arrived.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        ui.go("/opd/self-arrival");
        boolean opened = page.locator("#sa-mrn").isVisible();
        step("Open Self Arrival screen", "OP > Self Arrival", "Screen opens", page.url(), opened ? "PASS" : "FAIL");
        if (!opened) return;

        ui.type("sa-mrn", mrn);
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(4000);
        Locator rows = page.locator("main table tbody tr").filter(new Locator.FilterOptions().setHasText(mrn));
        String said = ui.popups();
        step("Search by MRN", "MRN " + mrn + ", Search", "Today's appointment is listed",
                rows.count() > 0 ? rows.first().innerText().replaceAll("\\s+", " ") : "No row. " + said, rows.count() > 0 ? "PASS" : "FAIL");
        if (rows.count() == 0) return;

        Locator tick = rows.first().locator("input[type=checkbox], input[type=radio]");
        if (tick.count() > 0) tick.first().check(); else rows.first().click();
        page.locator("main button:has-text('Mark Arrival')").click();
        page.waitForTimeout(1500);
        if (ui.popups().contains("Confirm")) { if (!ui.press("Yes") && !ui.press("Save")) ui.press("OK"); }
        boolean ok = ui.waitPopup("success", 15000);
        step("Mark Arrival", "Select the row, click Mark Arrival", "Success message", ui.popups(), ok ? "PASS" : "FAIL");
    }
}
