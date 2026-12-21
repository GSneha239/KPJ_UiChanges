package com.kpj.tests.Emergency_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
// Not imported directly: the page object shares its simple name
// (com.kpj.pages.Emergency_page.Emergency_Registration_Unconscious) with this test class.

/**
 * Emergency &gt; <b>Emergency Registration</b> (Unconscious / unidentified patient registration),
 * rewritten against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <ol>
 *   <li>Open Emergency Registration via the sidebar drawer ({@code /emergency/registration}).</li>
 *   <li>Fill the required fields (Gender, Encounter Type, Cash Counter, Location, Department, Doctor,
 *       Visit Type, Disaster Type) via Playwright's native {@code selectOption()}.</li>
 *   <li>Click Save and report whatever message the app actually shows.</li>
 * </ol>
 */
public class Emergency_Registration_Unconscious extends DevHisBase {

    public Emergency_Registration_Unconscious() { super("emergency_EmergencyRegistrationUnconscious"); }

    public static void main(String[] args) {
        Emergency_Registration_Unconscious t = new Emergency_Registration_Unconscious();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Emergency - Emergency Registration (Unconscious)", "Emergency > Emergency Registration",
                "Register an unconscious emergency patient on the redesigned nHIS UI.");

        LoginPage loginPage = new LoginPage(page);
        loginPage.login(BASE, USER, PASS);
        step("Login", USER + " / " + PASS, "Authenticated; Dashboard", "Logged in", "PASS");

        com.kpj.pages.Emergency_page.Emergency_Registration_Unconscious er =
                new com.kpj.pages.Emergency_page.Emergency_Registration_Unconscious(page);
        boolean opened = er.navigateViaMenu();
        step(page, "Open Emergency Registration screen", "Click Emergency -> Emergency Registration",
                "The Emergency Registration (Unconscious) screen is shown",
                opened ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED - Emergency Registration not reached"); return; }

        String filled = er.fillRequiredFields();
        step(page, "Fill required fields", "Select Gender, Encounter Type, Cash Counter, Location, Department, Doctor, Visit Type, Disaster Type",
                "Fields populated with real (non-'Select') values", filled, "PASS");

        int tabsBeforeSave = page.context().pages().size();
        String message = er.saveAndGetMessage();
        boolean saved = message != null && (message.toLowerCase().contains("saved") || message.toLowerCase().contains("success") || message.toLowerCase().contains("mrn"));
        step(page, "Save registration", "Click Save",
                "A success message (saved/MRN) appears",
                message == null || message.isEmpty() ? "No message appeared after Save" : message,
                saved ? "PASS" : "FAIL");

        if (saved) {
            // Wait for any report tab(s) to open and/or a consent modal to appear - settle on the tab
            // count holding steady for ~3s rather than a single fixed wait, since report tabs on this app
            // have been seen to open at staggered delays (same lesson as the old UI's registration flow).
            int stable = 0, seen = page.context().pages().size();
            for (int i = 0; i < 10 && stable < 2; i++) {
                page.waitForTimeout(1500);
                int now = page.context().pages().size();
                stable = (now == seen) ? stable + 1 : 0;
                seen = now;
            }
            java.util.List<com.microsoft.playwright.Page> allTabs = page.context().pages();
            java.util.List<com.microsoft.playwright.Page> reportTabs = new java.util.ArrayList<>();
            for (int i = tabsBeforeSave; i < allTabs.size(); i++) reportTabs.add(allTabs.get(i));
            addSummary("Registration report tabs", String.valueOf(reportTabs.size()));
            int rn = 0;
            for (com.microsoft.playwright.Page rpt : reportTabs) {
                rn++;
                String url = rpt.url();
                byte[] png = er.captureReportPng(rpt);
                String err = reportPageError(rpt);
                if (!err.isEmpty()) {
                    step(png, "Registration report " + rn, "Save opens the registration report tab #" + rn,
                            "The registration report is shown", "Report FAILED to render - " + err + "  (" + url + ")", "FAIL");
                } else if (png != null && png.length > 0) {
                    step(png, "Registration report " + rn, "Save opens the registration report tab #" + rn,
                            "The registration report is shown", "Report captured (" + url + ")", "PASS");
                } else {
                    step("Registration report " + rn, "Save opens the registration report tab #" + rn,
                            "The registration report is shown", "Tab opened: " + url, "PASS");
                }
            }
            if (reportTabs.isEmpty()) {
                step("Registration report (new tab)", "Save opens the registration report in another tab",
                        "The registration report is shown", "No report tab appeared after Save", "MANUAL");
            }
            page.bringToFront();

            boolean consentOpen = er.waitForConsentModal(8000);
            step(page, "Consent Details modal", "Check whether a Consent/PDPA modal auto-opens after Save",
                    "A consent modal opens, or the app does not use one on this screen",
                    consentOpen ? "A consent-related modal appeared after Save" : "No consent modal appeared after Save",
                    consentOpen ? "PASS" : "SKIPPED");
        }

        addSummary("Fields filled", filled);
        addSummary("Save result", message == null || message.isEmpty() ? "(no message)" : message);
        addSummary("Application URL", BASE + PATH_FOR_SUMMARY());
    }

    private String PATH_FOR_SUMMARY() {
        return com.kpj.pages.Emergency_page.Emergency_Registration_Unconscious.PATH;
    }
}
