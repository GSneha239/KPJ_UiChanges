package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/** OP > Token Display (/opd/token-display). Also calls a test patient from the queue and looks for the token. */
public class TokenDisplayUiTest extends DevHisBase {

    public TokenDisplayUiTest() { super("Op_TokenDisplay"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private String board() { return page.locator("main").innerText().replaceAll("\\s+", " "); }

    private void area(String name) {
        new NewUi(page).select("td-area", name);
        page.waitForTimeout(1500);
    }

    @Override
    protected void body() {
        meta("OP - Token Display", "OP > Token Display", "&#9888; Calls a test patient, then finds the token on the board.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        ui.go("/opd/token-display");
        boolean opened = page.locator("#td-area").isVisible();
        step("Open Token Display", "OP > Token Display", "Board with Waiting Area list", page.url(), opened ? "PASS" : "FAIL");
        if (!opened) return;
        java.util.List<String> areas = ui.optionTexts("td-area").stream().map(String::trim).toList();
        step("Waiting Area list", "Open the list", "Waiting areas listed", areas.size() + " areas", areas.isEmpty() ? "FAIL" : "PASS");
        for (String name : new String[]{"General", "Accident & Emergency"}) {
            area(name);
            step("Waiting Area · " + name, "Select it", "The board shows", board(), board().contains("TOKEN") || board().contains("Token") ? "PASS" : "FAIL");
        }

        // call a test patient from the queue
        String[] mrns = System.getProperty("queue.mrns", "1200009219,1200009214,1200009218").split(",");
        ui.go("/opd/queue");
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(4000);
        String mrn = "";
        for (String m : mrns) if (page.locator("button[aria-label='Actions for " + m + "']").count() > 0) { mrn = m; break; }
        if (mrn.isEmpty()) {
            step("Call a patient", "Find a waiting test patient in the queue", "One is waiting", "No active test visit in today's queue", "FAIL");
            return;
        }
        String row = page.locator("button[aria-label='Actions for " + mrn + "']").first().locator("xpath=ancestor::*[@row-index][1]").getAttribute("row-index");
        page.locator(".ag-row[row-index='" + row + "'] .ag-cell[col-id=patientname]").first().click();
        page.waitForTimeout(800);
        page.locator("main button:text-is('Generate Queue')").click();
        page.waitForTimeout(2500);
        Locator cab = page.locator("#tk-cab");
        // the room must belong to a waiting area, or no board can show it; alternate so there is a change to save
        String current = String.valueOf(cab.evaluate("e => e.options[e.selectedIndex].text")).trim();
        String[] linked = System.getProperty("token.rooms", "C-G-03A,C-L2-03A").split(",");
        cab.selectOption(new SelectOption().setLabel(current.equals(linked[0]) ? linked[1] : linked[0]));
        String room = String.valueOf(cab.evaluate("e => e.options[e.selectedIndex].text")).trim();
        page.locator("[role=dialog]:visible button:text-is('Save')").click();
        page.waitForTimeout(3000);
        String token = page.locator("#tk-no").count() > 0 ? page.locator("#tk-no").inputValue() : "";
        Locator close = page.locator("[role=dialog]:visible button:text-is('Close')");
        if (close.count() > 0) close.first().click();
        page.waitForTimeout(1000);
        page.locator("main button:text-is('Call Patient')").click();
        boolean called = ui.waitPopup("success", 15000);
        step("Call a patient", "Queue: set room " + room + ", Call Patient", "Token called", "MRN " + mrn + ". " + ui.popups(), called ? "PASS" : "FAIL");

        ui.go("/opd/token-display");
        String where = "";
        for (String name : areas) {
            area(name);
            if (board().contains(room)) { where = name; break; }
        }
        step("Token on the display board", "Look through the waiting areas for room " + room, "The called token is listed",
                where.isEmpty() ? "Room " + room + " is on none of the " + areas.size() + " boards" : where + ": " + board(), where.isEmpty() ? "FAIL" : "PASS");
    }
}
