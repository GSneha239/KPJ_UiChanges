package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.AccountingConfigurationPage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * System Configuration &gt; <b>Accounting Configuration</b> ({@code /config/accounting}) - write-enabled test, written to be
 * safe on a shared QA server. Report: {@code test-output/reports/SystemConfiguration_Accounting Configuration.html} (template layout, with
 * Known Defects and Developer Findings; rows carry no numbers).
 *
 * <p>No Excel specification exists for this screen, so the scenarios come from the screen itself: its controls, the
 * "unsaved changes" bar (Discard / Save changes - there is no OK or separate Submit button) and the behaviour seen on the
 * live screen.</p>
 *
 * <p><b>Safety rules built into the run</b></p>
 * <ul>
 *   <li>Every setting (switches, tick boxes, ledger names) is recorded first, in a comparable form and in words for the report.
 *       If a switch cannot be read, nothing is saved.</li>
 *   <li>The ONLY thing ever saved is one switch (IPD voucher mode). Before Save, the form must differ from the recorded values
 *       in exactly that one control; otherwise Save is not attempted. The switch is then put back and saved again, and the
 *       screen is reopened and compared with the recorded values. If it cannot be restored the report says exactly what to
 *       set by hand.</li>
 *   <li>Whether Save works is decided from what the server answers, every run - it is not assumed to fail. A save that was
 *       accepted is always verified and restored, whatever message the screen showed.</li>
 *   <li>Empty ledgers and unknown ledger names are NEVER submitted. Ledger search is checked by typing in a box and then
 *       pressing Discard; Save changes is refused by the page object while search text is in the form.</li>
 *   <li>All other edits (tick boxes, ledger mode, voucher switch for the unsaved-bar check) are thrown away with Discard.
 *       The run ends by checking that no unsaved-changes bar is left. Nothing is deleted.</li>
 *   <li>{@code -Dacc.save=off} runs everything except the one controlled save.</li>
 * </ul>
 *
 * <p>Wording: <i>Automation issue</i> = the test could not find or operate a control. <i>Needs review</i> = the screen differed
 * from what was seen when it was inspected, not yet shown to be a defect. <i>Suspected application issue</i> = behaviour that
 * looks wrong but whose cause is not shown. <i>Application defect</i> is used only where the evidence is direct (the server
 * refused the screen's own save request; a value the server accepted did not persist). Anything the test cannot judge is
 * SKIPPED with "NOT TESTED" and the reason.</p>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.</p>
 */
public class AccountingConfiguration extends DevHisBase {

    public AccountingConfiguration() {
        super("SystemConfiguration_Accounting Configuration");
        // report without row numbers, even when the command line does not ask for it
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "SystemConfiguration_Accounting");
    }

    public static void main(String[] args) {
        AccountingConfiguration t = new AccountingConfiguration();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private AccountingConfigurationPage ap;
    private String original = "";
    private String originalWords = "";
    private String saveRowStatus = "NOT RUN";
    private String searchRowStatus = "NOT RUN";
    private String saveEvidence = "no write request was seen";
    private String probe = "";
    private boolean okSeen = false;
    private int fails = 0;

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String SUSPECTED = "Suspected application issue: ";
    private static final String DEFECT = "Application defect: ";

    private void row(String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        String a = actual + (remark == null || remark.isBlank() ? "" : " - " + remark);
        step(page, name, steps, expected, a, status);
    }

    private void rowPng(byte[] png, String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        String a = actual + (remark == null || remark.isBlank() ? "" : " - " + remark);
        if (png != null && png.length > 0) step(png, name, steps, expected, a, status);
        else step(page, name, steps, expected, a, status);
    }

    private void notTested(String name, String steps, String expected, String reason) {
        step(page, name, steps, expected, "NOT TESTED - " + reason, "SKIPPED");
    }

    private static String credential(String prop, String env) {
        String v = System.getProperty(prop);
        if (v == null || v.isBlank()) v = System.getenv(env);
        return v == null ? "" : v.trim();
    }

    private static boolean contains(String hay, String... words) {
        String h = hay == null ? "" : hay.toLowerCase(Locale.ROOT);
        for (String w : words) if (h.contains(w)) return true;
        return false;
    }

    private static String clean(String msg) {
        return msg == null || msg.isEmpty() ? "none" : msg.replace("error|", "error: ").replace("success|", "success: ").replace("info|", "");
    }

    @Override
    protected void body() {
        meta("System Configuration - Accounting Configuration", "System Configuration > Accounting Configuration",
                "Checks the Billing and Inventory ledger settings, the unsaved-changes bar, ledger search and Save. One switch is changed, saved and put back; nothing else is saved.");
        useTemplateReport("System Configuration - Accounting Configuration");

        addKnownDefect("Saving a change: the server's answer to the screen's own save request",
                "Seen on the screen on 21 Dec 2026: Save changes showed \"Http failure response for .../api/config/system/accounting: 405 Method Not Allowed\" and nothing was saved. "
                + "Whether the screen or the server needs the fix is not yet known. The automated check below reports what the server answers on THIS run.",
                "Saving a change shows a success message", () -> saveRowStatus);
        addKnownDefect("Ledger search does not list the ledger that is already selected (suspected; cause not determined)",
                "Seen on the screen on 21 Dec 2026: typing \"Ca\" and \"Cas\" in the OPD Cash box showed \"No results found\" although the box holds Cash. "
                + "Not yet shown whether the search request failed or returned nothing.",
                "Searching a ledger by its full name", () -> searchRowStatus);

        String user = credential("devhis.user", "DEVHIS_USER");
        String pass = credential("devhis.pass", "DEVHIS_PASS");
        if (user.isEmpty() || pass.isEmpty()) {
            step("Login", "Log in with DEVHIS_USER / DEVHIS_PASS", "Logged in",
                    "Not run: DEVHIS_USER / DEVHIS_PASS are not set", "BLOCKED");
            addSummary("Result", "NOT RUN - no credentials supplied (DEVHIS_USER / DEVHIS_PASS)");
            return;
        }
        LoginPage loginPage = new LoginPage(page);
        String loginErr = null;
        try { loginPage.login(BASE, user, pass); } catch (Exception e) { loginErr = e.getMessage(); }
        boolean loggedIn = loginErr == null && !loginPage.isLoginFormVisible();
        row("Login", "Log in to " + BASE + " as " + user, "Authenticated; login form gone",
                loggedIn ? "Logged in" : "Login failed: " + (loginErr == null ? "login form still shown" : loginErr),
                loggedIn ? "PASS" : "FAIL", loggedIn ? "" : AUTOMATION + "login did not complete");
        if (!loggedIn) { addSummary("Result", "FAILED - login failed; nothing else was run"); return; }

        ap = new AccountingConfigurationPage(page);
        ap.watchSaveRequests();

        boolean on = ap.navigateViaMenu();
        row("Open Accounting Configuration", "Side menu: System Configuration -> Accounting Configuration",
                "The Accounting Configuration screen is shown",
                on ? "Opened " + ap.currentScreen() : "Screen not reached; the app is on " + ap.currentScreen(),
                on ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the Accounting Configuration screen did not load; nothing else was run"); return; }

        // ---- Record every original value BEFORE anything is changed ----
        original = ap.snapshot();
        originalWords = ap.readableState();
        boolean usable = AccountingConfigurationPage.snapshotUsable(original);
        row("Original settings recorded", "Read every switch, tick box and ledger box before any change",
                "Every setting is recorded so it can be compared and restored",
                usable ? "Recorded; the full list is in the report's Execution Details" : "Some settings could not be read",
                usable ? "PASS" : "FAIL", usable ? "" : AUTOMATION + "a switch could not be read, so nothing will be saved in this run");
        String hospital = ap.locationText();

        // ---- Screen layout (read only) ----
        boolean locShown = ap.locationShown(), locReq = ap.locationRequired();
        row("Location is required and already chosen", "Look at the Location box at the top",
                "Location is marked as required and a hospital is already chosen",
                (locShown ? "Shown" : "NOT shown") + "; required mark: " + (locReq ? "yes" : "no") + "; chosen: " + (hospital.isEmpty() ? "none" : hospital),
                locShown && locReq && !hospital.isEmpty() ? "PASS" : "FAIL", locShown ? "" : AUTOMATION + "Location box not found");
        List<String> hospitals = ap.locationOptions();
        row("Hospitals offered in Location", "Open the Location list and close it without choosing",
                "The list offers the hospitals the user can configure",
                hospitals.isEmpty() ? "No hospitals listed" : hospitals.size() + " hospital(s) listed", !hospitals.isEmpty() ? "PASS" : "FAIL",
                hospitals.isEmpty() ? AUTOMATION + "the list could not be read; check the dropdown trigger" : "");

        for (String sec : new String[]{"Billing", "Inventory"}) {
            boolean link = ap.sectionLinkShown(sec);
            boolean open = link && ap.openSection(sec);
            row("Section " + sec, "Click the " + sec + " link at the top", "The " + sec + " section is shown",
                    (link ? "Link shown" : "Link NOT shown") + "; " + (open ? "section reached" : "section NOT reached"),
                    open ? "PASS" : "FAIL", open ? "" : AUTOMATION + "section link or heading not found");
        }

        for (Map.Entry<String, List<String[]>> box : AccountingConfigurationPage.BOXES.entrySet()) {
            List<String> missing = new ArrayList<>();
            int ledgers = 0, filled = 0;
            for (String[] ctl : box.getValue()) {
                if (!ap.controlShown(ctl)) { missing.add(ctl[2]); continue; }
                if ("ledger".equals(ctl[1])) { ledgers++; if (ap.ledgerHasValue(ctl[2], Integer.parseInt(ctl[3]))) filled++; }
            }
            boolean ok = missing.isEmpty();
            row("Settings box " + box.getKey(), "Look at every switch, ledger box and tick box in the " + box.getKey() + " box",
                    "All the settings of the box are shown",
                    ok ? "All " + box.getValue().size() + " settings shown; " + filled + " of " + ledgers + " ledger boxes hold a ledger"
                       : "Missing: " + String.join(", ", missing),
                    ok ? "PASS" : "FAIL", ok ? "" : AUTOMATION + "not found by the test; confirm on the screen before calling it an application defect");
        }

        // ---- How the controls depend on each other (edited in the form, then discarded - never saved) ----
        dependTick("OPD", "Show Concession Ledger", "Discount", 0);
        dependTick("IPD", "Separate Refund/Expense A/c", "Refund", 1);
        dependLedgerMode();
        unsavedBar();

        // ---- Ledger search, checked on its own (typed in the form, then discarded - never saved) ----
        searchLedgerChecks();

        // ---- The one controlled save, its persistence and its restore ----
        saveAndRestore(usable);

        // ---- Deliberately not run ----
        notTested("Saving with a ledger left empty", "Empty a ledger box and click Save changes", "The save is stopped with a message",
                "deliberately not run: a save that is accepted would erase an existing hospital ledger mapping");
        notTested("Saving with a ledger name that does not exist", "Type an unknown name in a ledger box and click Save changes", "The name is rejected",
                "deliberately not run: a save that is accepted could overwrite an existing hospital ledger mapping");
        if (okSeen) row("OK button", "Look for an OK button on the screen and after Save", "The OK button performs its action",
                "An OK button was seen; the test does not click it", "MANUAL", "check what it does by hand");
        else notTested("OK button", "Look for an OK button on the screen and after Save", "The OK button performs its action",
                "the screen has no OK button; changes are confirmed with Save changes (checked before and after Save)");
        notTested("Boundary values", "Enter minimum and maximum values", "Out-of-range values are refused",
                "the screen has no number or length-limited fields; every setting is a switch, a tick box or a ledger chosen from a list");
        notTested("Changing the Location", "Choose another hospital in Location", "That hospital's accounting settings are shown",
                "choosing another hospital opens another hospital's real configuration; only the list of hospitals was read");

        // ---- Leave nothing behind ----
        boolean bar = ap.unsavedBarShown();
        if (bar) ap.discard();
        row("No unsaved changes are left on the screen", "Look for the unsaved changes message at the end of the run",
                "No unsaved changes message is shown", bar ? "The message was still shown and Discard was pressed" : "No message",
                bar ? "FAIL" : "PASS", bar ? "The test left an edit in the form; it was discarded and nothing was saved" : "");
        boolean back = ap.reopenViaMenu();
        String now = back ? ap.snapshot() : "";
        boolean same = back && now.equals(original);
        int diff = back ? AccountingConfigurationPage.diffCount(original, now) : -1;
        row("Configuration is left as it was found", "Reopen the screen and compare every setting with the values recorded at the start",
                "Every setting equals its original value",
                !back ? "Screen could not be reopened to compare" : (same ? "All settings equal the original values" : diff < 0 ? "The screen could not be compared with the recorded values" : diff + " setting(s) differ from the original values"),
                same ? "PASS" : "FAIL", !back ? AUTOMATION + "could not reopen the screen" : (same ? "" : "RESTORE BY HAND using the original values in Execution Details"));

        addSummary("Location Name", hospital.isEmpty() ? "(not read)" : hospital);
        addSummary("Route", AccountingConfigurationPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review, or is a suspected or confirmed application issue)");
        addSummary("Original values recorded at the start", originalWords);
        addSummary("Developer Findings",
                "Save: " + saveEvidence + (probe.isEmpty() ? "" : "; the endpoint answered an OPTIONS request with " + probe)
                + ". The request is made by the screen itself (the test only clicks Save changes). If the answer is 405 the endpoint does not allow the HTTP method the screen used: "
                + "developers should check which side is wrong - the method the screen sends, or the route's allowed methods / gateway rules. "
                + "The Alerts Configuration report shows a 405 on /api/config/system/alerts as well. "
                + "Ledger search: see the search rows - they list the API calls the screen made while typing.");
    }

    /** A tick box turns a ledger box on or off. */
    private void dependTick(String box, String tick, String ledger, int occ) {
        boolean was = ap.tickChecked(tick, occ);
        boolean editableBefore = ap.ledgerEditable(ledger, occ);
        ap.setTick(tick, occ, !was);
        boolean editableAfter = ap.ledgerEditable(ledger, occ);
        ap.setTick(tick, occ, was);
        ap.discard();
        boolean ok = editableBefore == was && editableAfter == !was;
        row(box + ": " + tick + " controls " + ledger,
                "Tick / untick '" + tick + "' in the " + box + " box and watch the " + ledger + " box (nothing is saved)",
                ledger + " can be filled only while '" + tick + "' is ticked",
                "Ticked: " + was + " -> " + ledger + " " + (editableBefore ? "can be filled" : "is greyed out")
                        + "; after the change: " + ledger + " " + (editableAfter ? "can be filled" : "is greyed out"),
                ok ? "PASS" : "FAIL", ok ? "" : REVIEW + "the " + ledger + " box did not follow the tick box the way it did when the screen was inspected (or the box state could not be read); check the screenshot");
    }

    /** Single / Multiple Ledger turns the Income box on or off. */
    private void dependLedgerMode() {
        String sel = ap.switchSelected(AccountingConfigurationPage.LEDGER_MODE, 0);
        String other = ap.otherOption(AccountingConfigurationPage.LEDGER_MODE, 0);
        if (sel.isEmpty() || other.isEmpty()) {
            row("OPD: ledger mode controls Income", "Switch between Single Ledger and Multiple Ledger in the OPD box (nothing is saved)",
                    "Income can be filled only with Single Ledger", "The selected button could not be read", "FAIL",
                    AUTOMATION + "the switch state could not be read from the page");
            return;
        }
        boolean e1 = ap.ledgerEditable("Income", 0);
        ap.clickSwitch(AccountingConfigurationPage.LEDGER_MODE, 0, other);
        boolean e2 = ap.ledgerEditable("Income", 0);
        ap.discard();
        boolean singleNow = sel.toLowerCase(Locale.ROOT).startsWith("single");
        boolean ok = e1 == singleNow && e2 == !singleNow;
        row("OPD: ledger mode controls Income", "Switch between Single Ledger and Multiple Ledger in the OPD box (nothing is saved)",
                "Income can be filled only with Single Ledger",
                sel + ": Income " + (e1 ? "can be filled" : "is greyed out") + "; " + other + ": Income " + (e2 ? "can be filled" : "is greyed out"),
                ok ? "PASS" : "FAIL", ok ? "" : REVIEW + "Income did not follow the ledger mode the way it did when the screen was inspected; check the screenshot");
    }

    private void unsavedBar() {
        String g = AccountingConfigurationPage.VOUCHER;
        String sel = ap.switchSelected(g, 1);
        String other = ap.otherOption(g, 1);
        ap.clickSwitch(g, 1, other.isEmpty() ? "Multiple Voucher/Day" : other);
        boolean bar = ap.unsavedBarShown(), disc = ap.discardShown(), save = ap.saveChangesShown();
        boolean ok = bar && disc && save;
        row("Changing a setting shows the unsaved changes message", "Change the IPD voucher switch and look at the bottom of the screen",
                "A message asks the user to save, with Discard and Save changes buttons",
                "Message: " + (bar ? "shown" : "NOT shown") + "; Discard: " + (disc ? "shown" : "NOT shown") + "; Save changes: " + (save ? "shown" : "NOT shown"),
                ok ? "PASS" : "FAIL", ok ? "" : REVIEW + "the unsaved changes bar did not appear after an edit; check the screenshot");
        ap.discard();
        boolean gone = !ap.unsavedBarShown();
        boolean back = original.equals(ap.snapshot());
        row("Discard puts the original value back", "Click Discard", "The change is undone and the message goes away",
                "Message " + (gone ? "gone" : "still shown") + "; settings " + (back ? "equal the original" : "differ from the original"),
                gone && back ? "PASS" : "FAIL", gone && back ? "" : REVIEW + "Discard did not bring the form back to the recorded values; check the screenshot");
    }

    private void searchLedgerChecks() {
        String current = ap.ledgerValue("Cash", 0);
        if (current.isEmpty()) {
            searchRowStatus = "SKIPPED";
            notTested("Searching a ledger by its full name", "Type the full name of the ledger in the OPD Cash box", "The ledger is listed",
                    "the OPD Cash box holds no ledger to search for");
            notTested("Searching a ledger by the start of its name", "Type the first letters of that ledger", "The ledger is listed",
                    "the OPD Cash box holds no ledger to search for");
        } else {
            int m1 = ap.apiMark();
            String full = ap.searchLedger("Cash", 0, current);
            String calls1 = ap.apiSince(m1);
            ap.closeList();
            ap.discard();
            boolean listedFull = contains(full, current.toLowerCase(Locale.ROOT));
            searchRowStatus = listedFull ? "PASS" : "FAIL";
            row("Searching a ledger by its full name", "Type the full name of the ledger already in the OPD Cash box (nothing is saved)",
                    "The ledger is listed", "List shows: " + full + "; calls the screen made: " + calls1,
                    listedFull ? "PASS" : "FAIL", listedFull ? "" : SUSPECTED + "the selected ledger is not found by its own name; the calls listed show whether the search request failed or returned nothing");

            String start = current.length() >= 3 ? current.substring(0, 3) : current;
            int m2 = ap.apiMark();
            String part = ap.searchLedger("Cash", 0, start);
            String calls2 = ap.apiSince(m2);
            ap.closeList();
            ap.discard();
            boolean listedPart = contains(part, current.toLowerCase(Locale.ROOT));
            row("Searching a ledger by the start of its name", "Type the first letters of that ledger (nothing is saved)",
                    "The ledger is listed", "Typed \"" + start + "\" -> " + part + "; calls the screen made: " + calls2,
                    listedPart ? "PASS" : "FAIL", listedPart ? "" : SUSPECTED + "the ledger is not found by the start of its name");
        }
        int m3 = ap.apiMark();
        String none = ap.searchLedger("Cash", 0, "zzzqxnotaledger");
        String calls3 = ap.apiSince(m3);
        ap.closeList();
        ap.discard();
        boolean ok = "No results found".equals(none);
        row("Searching for a ledger that does not exist", "Type a name that is not a ledger in the OPD Cash box (nothing is saved)",
                "\"No results found\" is shown", "List shows: " + none + "; calls the screen made: " + calls3,
                ok ? "PASS" : "FAIL", ok ? "" : REVIEW + "unexpected list for an unknown name; check the screenshot");
        boolean same = original.equals(ap.snapshot());
        row("Ledger search leaves the form unchanged", "Compare the form with the recorded values after the searches",
                "The settings equal the original values", same ? "All settings equal the original values" : "Some settings differ from the original values",
                same ? "PASS" : "FAIL", same ? "" : AUTOMATION + "Discard did not bring the form back; nothing was saved");
    }

    /**
     * The only write of the run: flip the IPD voucher switch, save, check it persisted, put it back, save again, check.
     * Whether Save works is read from what the server answers.
     */
    private void saveAndRestore(boolean usable) {
        String g = AccountingConfigurationPage.VOUCHER;
        boolean off = "off".equalsIgnoreCase(System.getProperty("acc.save", "on"));
        String before = ap.switchSelected(g, 1);
        String other = ap.otherOption(g, 1);
        if (off || !usable || before.isEmpty() || other.isEmpty()) {
            saveRowStatus = off ? "SKIPPED" : "BLOCKED";
            String reason = off ? "saving was switched off with -Dacc.save=off" : "the original settings or the IPD switch could not be read, so saving was not attempted";
            notTested("Saving a change shows a success message", "Change the IPD voucher switch and click Save changes", "A success message is shown and the change is saved", reason);
            notTested("Saved value is still there after reopening", "Leave the screen through the menu and open it again", "The saved value is still shown", reason);
            notTested("Original value is put back", "Put the switch back and save", "The original value is saved again", reason);
            return;
        }
        ap.clickSwitch(g, 1, other);
        int diff = AccountingConfigurationPage.diffCount(original, ap.snapshot());
        if (diff != 1) {
            ap.discard();
            saveRowStatus = "BLOCKED";
            row("Saving a change shows a success message", "Change the IPD voucher switch and click Save changes", "A success message is shown and the change is saved",
                    "Save was NOT attempted: after the change the form differs from the recorded values in " + (diff < 0 ? "an unknown number of" : String.valueOf(diff)) + " settings instead of exactly 1",
                    "BLOCKED", AUTOMATION + "saving more than the one intended change could overwrite other settings");
            return;
        }
        int calls = ap.saveCallCount();
        String msg = ap.saveChanges();
        okSeen = okSeen || ap.okButtonShown();
        boolean sent = ap.saveCallCount() > calls;
        int status = sent ? ap.lastSaveStatus() : -1;
        boolean accepted = status >= 200 && status < 300;
        boolean confirmed = accepted && msg.toLowerCase(Locale.ROOT).startsWith("success");
        saveRowStatus = confirmed ? "PASS" : "FAIL";
        saveEvidence = sent ? "the screen sent " + ap.lastSaveCall() : "no write request was seen after Save changes";
        String remark;
        if (confirmed) remark = "";
        else if (accepted) remark = SUSPECTED + "the server accepted the save but the screen showed no success message";
        else if (status >= 400) {
            if (status == 405) probe = ap.optionsProbe();
            remark = DEFECT + "the server refused the screen's own save request (" + ap.lastSaveCall() + (probe.isEmpty() ? "" : "; OPTIONS answer: " + probe)
                    + "); the test only clicked Save changes, so this is not caused by the test - whether the screen or the server needs the fix is for the developers to confirm";
        }
        else if (!sent && msg.isEmpty()) remark = SUSPECTED + "no save request and no message were seen after Save changes; check the screenshot (or " + AUTOMATION.trim() + " the button was not clicked)";
        else remark = SUSPECTED + "the save did not complete and no clear result was shown; check the screenshot";
        rowPng(ap.messagePng, "Saving a change shows a success message", "Change the IPD voucher switch to " + other + " and click Save changes",
                "A success message is shown and the change is saved",
                "Message: " + clean(msg) + "; save request: " + (sent ? ap.lastSaveCall() : "none seen"),
                confirmed ? "PASS" : "FAIL", remark);

        // Whatever the screen said, the server's answer decides whether something may have been saved.
        if (!accepted) ap.discard();
        boolean reopened = ap.reopenViaMenu();
        boolean persisted = reopened && ap.switchSelected(g, 1).equals(other);
        if (accepted) {
            row("Saved value is still there after reopening", "Leave the screen through the menu and open it again",
                    "The IPD voucher switch still shows " + other, reopened ? "Switch shows " + ap.switchSelected(g, 1) : "Screen could not be reopened",
                    persisted ? "PASS" : "FAIL", persisted ? "" : (reopened ? DEFECT + "the server accepted the save (" + ap.lastSaveCall() + ") but the value was not kept" : AUTOMATION + "could not reopen the screen"));
        } else {
            notTested("Saved value is still there after reopening", "Leave the screen through the menu and open it again",
                    "The saved value is still shown", "the save was not accepted, so there is no saved value to check");
        }

        // Put it back whenever the stored value is not the original one (accepted save, or anything unclear).
        String nowSnap = reopened ? ap.snapshot() : "";
        boolean needRestore = reopened && !nowSnap.equals(original);
        if (needRestore) {
            boolean restored = false;
            String detail = "";
            for (int attempt = 1; attempt <= 2 && !restored; attempt++) {
                if (AccountingConfigurationPage.diffCount(original, ap.snapshot()) == 1 && !ap.switchSelected(g, 1).equals(before)) {
                    ap.clickSwitch(g, 1, before);
                    int c2 = ap.saveCallCount();
                    String m2 = ap.saveChanges();
                    int s2 = ap.saveCallCount() > c2 ? ap.lastSaveStatus() : -1;
                    detail = "attempt " + attempt + ": " + clean(m2) + "; " + (s2 < 0 ? "no write request seen" : ap.lastSaveCall());
                    if (s2 < 200 || s2 >= 300) ap.discard();
                } else detail = "attempt " + attempt + ": the form differs in more than the one switch, so no save was sent";
                restored = ap.reopenViaMenu() && ap.snapshot().equals(original);
            }
            row("Original value is put back", "Switch IPD voucher back to " + before + ", click Save changes and reopen the screen",
                    "The original value is saved again and every setting equals the recorded values", detail + "; settings " + (restored ? "equal the original" : "STILL DIFFER from the original"),
                    restored ? "PASS" : "FAIL", restored ? "" : "RESTORE BY HAND: set IPD voucher mode back to " + before + " in Accounting Configuration (" + hospitalName() + ")");
        } else {
            notTested("Original value is put back", "Put the switch back and save", "The original value is saved again",
                    reopened ? "nothing was changed on the server, so nothing needed restoring" : "the screen could not be reopened to compare");
        }
    }

    private String hospitalName() { String h = ap.locationText(); return h.isEmpty() ? "the hospital selected at the start" : h; }
}
