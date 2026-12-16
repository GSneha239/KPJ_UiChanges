package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;

/** OP > Patient Help Desk (/opd/patient-history): read-only look at one test patient (-Dhelpdesk.mrn). */
public class PatientHelpDeskUiTest extends DevHisBase {

    public PatientHelpDeskUiTest() { super("Op_PatientHelpDesk"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private Locator dialog() { return page.locator("[role=dialog]:visible:not(.p-datepicker-panel)").last(); }

    private String text(Locator l) {
        String t = l.innerText().replaceAll("\\s+", " ");
        return t.substring(0, Math.min(350, t.length()));
    }

    private void closePopups() {
        for (int i = 0; i < 3 && dialog().count() > 0; i++) {
            Locator close = dialog().locator("button[aria-label=Close], button:text-is('Close'), button:text-is('Cancel'), button:text-is('No')");
            if (close.count() == 0) page.keyboard().press("Escape"); else close.first().click();
            page.waitForTimeout(800);
        }
    }

    @Override
    protected void body() {
        String mrn = System.getProperty("helpdesk.mrn", "1200009214");
        meta("OP - Patient Help Desk", "OP > Patient Help Desk", "Read-only: finds one test patient and opens each view.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        ui.go("/opd/patient-history");
        boolean opened = page.locator("#ph-mrn").isVisible();
        step("Open Patient Help Desk", "OP > Patient Help Desk", "Screen opens", page.url(), opened ? "PASS" : "FAIL");
        if (!opened) return;

        ui.type("ph-mrn", mrn);
        page.locator("main button:text-is('Find')").click();
        page.waitForTimeout(4000);
        String found = page.locator("main").innerText();
        boolean ok = !found.contains("Enter an MRN and press Find");
        step("Find patient by MRN", "MRN " + mrn + ", Find", "Patient and visits shown", text(page.locator("main")), ok ? "PASS" : "FAIL");
        if (!ok) return;

        Locator visit = page.locator("main input[type=radio]:visible, main input[type=checkbox]:visible");
        if (visit.count() > 0) { visit.first().check(); page.waitForTimeout(2500); }
        step("Select a visit", "Tick the first visit", "Visit selected", visit.count() + " selectable rows", visit.count() > 0 ? "PASS" : "MANUAL");

        for (String name : new String[]{"Company Approved Amount", "Bill", "Unbilled Charges", "Financial Details", "Deposits",
                "Patient Record History", "Patient Task"}) {
            try {
                Locator b = page.locator("main button:text-is('" + name + "')").last();
                if (b.isDisabled()) { step(name, "Look at the button", "Enabled", "Disabled for this patient", "MANUAL"); continue; }
                String before = page.locator("main").innerText();
                b.click();
                page.waitForTimeout(3000);
                String popup = dialog().count() > 0 ? text(dialog()) : "";
                String said = ui.popups();
                boolean changed = !popup.isEmpty() || !said.isEmpty() || !page.locator("main").innerText().equals(before);
                step(name, "Click " + name, "Details or a message are shown",
                        !popup.isEmpty() ? popup : !said.isEmpty() ? said : changed ? text(page.locator("main")) : "Nothing changed on screen", changed ? "PASS" : "MANUAL");
                closePopups();
            } catch (Exception e) {
                step(name, "Click " + name, "No error", String.valueOf(e.getMessage()).split("\\R")[0], "FAIL");
                closePopups();
            }
        }

        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(3000);
        boolean search = dialog().count() > 0;
        step("Search patient popup", "Click Search", "Patient search opens", search ? text(dialog()) : ui.popups(), search ? "PASS" : "FAIL");
    }
}
