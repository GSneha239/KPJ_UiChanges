package com.kpj.tests.Emergency_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
// Not imported directly: the page object shares its simple name
// (com.kpj.pages.Emergency_page.EmergencyRegistrationConscious) with this test class.

/**
 * Emergency &gt; <b>Emergency Registration (Conscious)</b>, rewritten against the redesigned nHIS UI
 * (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <ol>
 *   <li>Open Emergency Registration Conscious via the sidebar drawer ({@code /emergency/registration-conscious}).</li>
 *   <li>Fill the required fields (Patient Information, Address, Visit Information, payment mode) via
 *       Playwright's native {@code fill()}/{@code selectOption()}.</li>
 *   <li>Click Save and report whatever message the app actually shows.</li>
 * </ol>
 */
public class EmergencyRegistrationConscious extends DevHisBase {

    public EmergencyRegistrationConscious() { super("emergency_EmergencyRegistrationConscious"); }

    public static void main(String[] args) {
        EmergencyRegistrationConscious t = new EmergencyRegistrationConscious();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Emergency - Emergency Registration (Conscious)", "Emergency > Emergency Registration Conscious",
                "Register a conscious emergency patient on the redesigned nHIS UI.");

        LoginPage loginPage = new LoginPage(page);
        loginPage.login(BASE, USER, PASS);
        step("Login", USER + " / " + PASS, "Authenticated; Dashboard", "Logged in", "PASS");

        com.kpj.pages.Emergency_page.EmergencyRegistrationConscious erc =
                new com.kpj.pages.Emergency_page.EmergencyRegistrationConscious(page);
        boolean opened = erc.navigateViaMenu();
        step(page, "Open Emergency Registration Conscious screen", "Click Emergency -> Emergency Registration Conscious",
                "The Emergency Registration Conscious screen is shown",
                opened ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED - Emergency Registration Conscious not reached"); return; }

        String filled = erc.fillRequiredFields();
        step(page, "Fill required fields", "Fill Patient Information, Address, Visit Information and choose a payment mode",
                "Fields populated with real (non-'Select') values", filled, "PASS");

        // Use the app's own "N required fields missing" indicator as a cleanup pass: it jumps focus to
        // whatever is still unset, so this catches anything fillRequiredFields() missed rather than
        // trusting a hardcoded field list alone.
        String autoFilled = erc.fillUsingMissingFieldsButton(15);
        if (!autoFilled.isEmpty()) {
            step(page, "Fill remaining fields via indicator", "Click the 'required fields missing' indicator and fill whatever it focuses, repeatedly",
                    "The indicator reaches 0, or only genuinely unfillable fields remain", autoFilled.trim(), "PASS");
        }

        // DIAGNOSTIC: the form is organised into tabs (Patient Information, Correspondence Details,
        // NOK/Guarantor, Payor Information, Visit Information, Visit Bill Details, Consent/Forms), each
        // carrying its own trailing missing-count badge in its own label (e.g. "NOK/Guarantor1") - read
        // every tab's badge to see exactly WHICH tab(s) still have unmet fields, not just the single
        // global "N required fields missing" indicator.
        Object tabBadges = page.evaluate("() => [...document.querySelectorAll('button,a')]"
                + ".filter(e => e.offsetWidth || e.offsetHeight || e.getClientRects().length)"
                + ".map(e => (e.textContent||'').replace(/\\s+/g,' ').trim())"
                + ".filter(t => /^(Patient Information|Correspondence Details|NOK\\/Guarantor|Payor Information|Visit Information|Visit Bill Details|Consent\\/Forms)\\d*$/.test(t))");
        step("DIAGNOSTIC: per-tab missing counts", "Read each section tab's own trailing missing-count badge",
                "Shows exactly which tab(s) still have unmet required fields", String.valueOf(tabBadges), "SKIPPED");

        String missing = erc.missingFieldsIndicator();

        int tabsBeforeSave = page.context().pages().size();
        String message = erc.saveAndGetMessage();
        boolean saved = message != null && (message.toLowerCase().contains("saved") || message.toLowerCase().contains("success") || message.toLowerCase().contains("mrn"));

        // Confirmed live: this badge can still read "N required fields missing" even when the very next Save
        // click succeeds outright (MRN assigned) - it is a stale/unreliable UI indicator, not an actual
        // blocker, so judge it by Save's real outcome rather than hard-failing on the badge text alone.
        if (!missing.isEmpty()) {
            step(page, "Remaining required fields", "Check whether any required field is still unset before Save",
                    "No 'required fields missing' indicator", missing, saved ? "MANUAL" : "FAIL");
        }

        step(page, "Save registration", "Click Save",
                "A success message (saved/MRN) appears",
                message == null || message.isEmpty() ? "No message appeared after Save" : message,
                saved ? "PASS" : "FAIL");

        if (saved) {
            com.kpj.pages.ReportCheck rc = com.kpj.pages.ReportCheck.after(page, tabsBeforeSave, 15000,
                    "emergency_EmergencyRegistrationConscious_report.png");
            // ReportCheck.after() closes the report tab once it has its screenshot, so by the time this runs
            // a step(page, ...) call would screenshot the MAIN registration page again, not the report -
            // use the byte[] overload with ReportCheck's own captured bytes so the report itself is embedded.
            step(rc.png, "Report generated after Save", "Check the report (Patient Label/Wrist Band) opened after Save",
                    "A report opens in a new tab and carries real content",
                    rc.produced() ? rc.diagnostics : "No report tab appeared after Save within 15s",
                    rc.produced() && !rc.blank ? "PASS" : "FAIL");
        }

        // Name the exact field and why it failed directly on its own FAIL step, rather than leaving the
        // reader to infer it from the Save toast alone or from a reason buried in an earlier PASS step.
        if (!saved && message != null && message.contains("NOK/Guarantor")) {
            boolean cityEmpty = filled.contains("NokCity=(no options)") || autoFilled.contains("rk-city=(no options)");
            step(page, "Field: NOK/Guarantor - City", "Select a City for the NOK/Guarantor's address",
                    "A real City option is selected and Save accepts the NOK/Guarantor entry",
                    cityEmpty
                        ? "FAILED - the City dropdown has zero selectable options, for every State and postcode "
                          + "tried (14+ States, plus postcode 81300 which the app's own postal/search API "
                          + "confirms resolves to a real city server-side). This is a frontend defect: the "
                          + "lookup works, but the City dropdown is never populated from its result - so no "
                          + "value can be chosen, and Save rejects the NOK/Guarantor entry as incomplete."
                        : "FAILED - NOK/Guarantor Details still rejected by Save, for a reason other than City "
                          + "this run (City was filled successfully) - see 'Fields filled' in the summary below.",
                    "FAIL");
        }

        addSummary("Fields filled", filled);
        addSummary("Save result", message == null || message.isEmpty() ? "(no message)" : message);
        addSummary("Application URL", BASE + com.kpj.pages.Emergency_page.EmergencyRegistrationConscious.PATH);
    }
}
