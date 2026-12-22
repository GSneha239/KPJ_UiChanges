package com.kpj.tests.AncillaryServices_page.BloodBank_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.AncillaryServices_page.BloodBank_page.BloodBankPage;
import com.kpj.pages.AncillaryServices_page.BloodBank_page.BloodBankPage.Screen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ancillary Services &gt; <b>Blood Bank</b> - read-only test of all ten screens of the redesigned UI. Report:
 * {@code test-output/reports/AncillaryServices_BloodBank.html}.
 *
 * <p>Navigation: each screen is reached through the real menu tree (drawer -> Ancillary Services -> Blood Bank -> screen label); menu search and typed addresses are never used.</p>
 * <p>Screens (menu name, {@code /ancillary/blood-bank/...}): Current Blood Bag Stock, Blood Bag Opening Stock, Donor Registration, Transfusion
 * Transmitted Diseases, Red Cell Serology, Blood Bag Component Extraction, Patient Requisition, Cross Matching, Issue Blood Bag, Blood Bag Discard.
 * For each one the run checks: it opens through the menu; heading, buttons, filter boxes, tiles and grid columns; Search with the default filters and with a
 * range that cannot hold data; and, where the screen has Add / New: the form opens, its fields, which labels are marked required, which dropdowns are empty,
 * Save on the empty form (<b>with every write aborted</b>) and Back.</p>
 *
 * <p>Nothing is created, accepted, rejected, passed, discarded or issued. On 22 Dec 2026 every list was empty and several master-data dropdowns (for example
 * Blood Bag Type) had no options, so the data-entry flows of the old tests (donor registration, extraction, cross matching, issue and so on) could not be run;
 * they are reported as NOT TESTED with that reason. Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass).</p>
 * <p>Option: {@code -Dbloodbank.only=discard} runs one screen (by its address name, e.g. cross-matching).</p>
 */
public class BloodBankScreens extends DevHisBase {

    public BloodBankScreens() {
        super("AncillaryServices_BloodBank");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "AncillaryServices_BloodBank");
    }

    public static void main(String[] args) {
        BloodBankScreens t = new BloodBankScreens();
        try { t.run(); } finally { t.stop(); }
        if (t.fails > 0) System.exit(1);
    }

    @org.junit.jupiter.api.Test
    void execute() {
        try { run(); } finally { stop(); }
        org.junit.jupiter.api.Assertions.assertEquals(0, fails, "Blood Bank screens: " + fails + " step(s) failed" + (openingIssues.isEmpty() ? "" : " - " + String.join(" ", openingIssues)) + " (see test-output/reports/AncillaryServices_BloodBank.html)");
    }

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String DEFECT = "Application defect: ";
    private static final String AUTOMATION_OR_APP = "Screen-opening issue: ";
    private static final String[] NONE = new String[0];

    private static String[] a(String... s) { return s; }

    /** The ten screens exactly as seen live. */
    private static final List<Screen> SCREENS = List.of(
            new Screen("current-stock", "Current Blood Bag Stock", "Current Blood Bag Stock", null, a("cbsLoc", "cbsComp", "cbsBg"),
                    a("Rows", "Total Available Bags", "Components"), a("Location Name", "Component Name", "Blood Group", "Available Stock"), NONE, NONE, a("Search", "Print", "Copy", "CSV", "Excel", "PDF")),
            new Screen("opening-stock", "Blood Bag Opening Stock", "Blood Bag Opening Stock", "Add", a("osFrom", "osTo"),
                    a("Blood Bags", "Components", "Blood Groups"), a("Blood Bag No", "Blood Bag Type", "Component Name", "Blood Group"),
                    a("osColDate", "osColTime", "osBagNo", "osWt", "osType", "osComp", "osBg", "osTech", "osBto", "osExp", "osRemark"), NONE, a("Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("donor-registration", "Donor Registration", "Donor Registration", "Add", a("drFrom", "drTo"),
                    a("Donors", "Active", "Inactive"), a("Donor No", "Donor Name", "Blood Group", "Blood Bag No", "Registration Date", "Status", "Actions"),
                    a("drRegDate", "drSearchNo", "drTitle", "drFn", "drMn", "drLn", "drGender", "drDob", "drBg", "drOcc", "drEmail", "drMob", "drResAddr", "drResCountry", "drResState", "drResCity", "drResArea", "drResPin", "drOffAddr", "drOffCountry", "drOffPin", "drDup", "drWill"),
                    NONE, a("Accept", "Temporary Reject", "Permanent Reject", "Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("transfusion-transmitted-diseases", "Transfusion Transmitted Diseases", "Transfusion Transmitted Diseases", null, a("ttBag", "ttFrom", "ttTo"),
                    a("Pending bags", "Positive bags"), NONE, a("ttTest", "ttRes", "ttBy", "ttRem"), NONE, a("TTD Testing", "TTD Discard", "Pending", "Complete", "Search")),
            new Screen("red-cell-serology", "Red Cell Serology", "Red Cell Serology", "Add", a("rsFrom", "rsTo", "rsBag"),
                    a("Serology Records", "Blood Groups"), a("Blood Bag No.", "Bag Type", "Donor Name", "Blood Group", "Serology Date", "Status", "Edit"),
                    a("rseBag", "rseDon", "rseDate", "rseBg", "rseIa", "rseHt", "rseBto", "rseTech"),
                    a("Blood Bag", "Irregular Antibodies", "Haemolysis Test", "BTO", "Technician"), a("Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("component-extraction", "Blood Bag Component Extraction", "Blood Bag Component Extraction", "Add", a("exFrom", "exTo", "exBag"),
                    a("Rows", "Collected Bags", "Components"), a("Collected Blood Bag No", "Extracted Bag No", "Blood Bag Type", "Donor Name", "Blood Group", "Component Name", "Extraction Date"),
                    a("exBagNo", "exType", "exFn", "exMn", "exLn", "exBg", "exDate", "exTime", "exCap", "exReason", "exXNo", "exComp", "exWt", "exTech", "exBto", "exExp", "exRem"),
                    NONE, a("Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("patient-requisition", "Patient Requisition", "Patient Requisition", "New", a("prFrom", "prTo"),
                    a("Requisitions", "Emergency", "Crossmatched", "Issued"), a("Patient Req. No.", "Requisition Date", "Required Date", "MRN", "Patient Name", "Status", "Edit"),
                    a("prMrn", "prLoc", "prFirst", "prMid", "prLast", "prAge", "prGen", "prBg", "prDept", "prDoc", "prDiag", "prComp", "prReq", "prRem"),
                    NONE, a("Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("cross-matching", "Cross Matching", "Cross Matching", "Add", a("cmVno", "cmFrom", "cmTo"),
                    a("Cross Matches", "Active", "Infected"), a("Date", "Cross Matching No.", "Patient Requisition No.", "MRN", "Patient Name", "Status", "Edit"),
                    a("cmeV", "cmeBg", "cmeBag", "cmeComp", "cmeSeg", "cmeFn", "cmeMn", "cmeLn", "cmeAge", "cmeBg2", "cmesalineMa", "cmesalineMi", "cmecoombMa", "cmecoombMi", "cmealbuminMa", "cmealbuminMi", "cmeBto", "cmeTech", "cmeRes"),
                    a("Blood Group", "Blood Bag No.", "Major", "Minor", "BTO", "Technician Name", "Result"), a("Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("issue-blood-bag", "Issue Blood Bag", "Issue Blood Bag", "Add", a("ilFrom", "ilTo"),
                    a("Issues", "Adverse Reactions", "Infected"), a("Transfer Date", "MRN", "Patient Name", "Adverse", "Adverse Remark", "Update Remark", "Edit"),
                    a("ibMrn", "ibVno", "ibBto", "ibIss", "ibDate", "ibCnt"), a("BTO", "Transferred By", "Transfer Date"), a("Search", "Copy", "CSV", "Excel", "PDF", "Print")),
            new Screen("discard", "Blood Bag Discard", "Blood Bag Discard", "Add", a("dcFrom", "dcTo"),
                    a("Discarded Bags", "Reasons"), a("Extracted Blood Bag No", "Discard Date", "Discard Time", "Discard Reason"),
                    a("dcDate", "dcTime", "dcBag", "dcBto", "dcReason", "dcTech", "dcAtt", "dcRetTo", "dcRem"), NONE, a("Search", "Copy", "CSV", "Excel", "PDF", "Print")));

    private BloodBankPage bb;
    private int fails = 0;
    private boolean anyEmptySaveAttempted = false;
    private boolean anyEmptySaveChecked = false;
    private final Map<String, String> emptyDropdownsByScreen = new LinkedHashMap<>();
    /** One line per screen that did not open cleanly (business wording) and the technical evidence for developers. */
    private final List<String> openingIssues = new ArrayList<>();
    private final List<String> devEvidence = new ArrayList<>();
    private int opened = 0;
    private int screensChecked = 0;

    private void row(String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        step(page, name, steps, expected, actual + (remark == null || remark.isBlank() ? "" : " - " + remark), status);
    }

    /**
     * Records the "open through the menu" row. Each screen has its own literal step(...) call (instead of one call with a built-up name) so the step name in the
     * report can be found in this source file by the failure-analysis tooling; the menu walk it reports on is {@link BloodBankPage#navigate}, called just before.
     */
    private void openStep(Screen s, BloodBankPage.NavResult nav, String desc, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        String text = actual + (remark == null || remark.isBlank() ? "" : " - " + remark);
        switch (s.slug) {
            case "current-stock": step(page, "Current Blood Bag Stock - open through the menu", desc, expected, text, status); break;
            case "opening-stock": step(page, "Blood Bag Opening Stock - open through the menu", desc, expected, text, status); break;
            case "donor-registration": step(page, "Donor Registration - open through the menu", desc, expected, text, status); break;
            case "transfusion-transmitted-diseases": step(page, "Transfusion Transmitted Diseases - open through the menu", desc, expected, text, status); break;
            case "red-cell-serology": step(page, "Red Cell Serology - open through the menu", desc, expected, text, status); break;
            case "component-extraction": step(page, "Blood Bag Component Extraction - open through the menu", desc, expected, text, status); break;
            case "patient-requisition": step(page, "Patient Requisition - open through the menu", desc, expected, text, status); break;
            case "cross-matching": step(page, "Cross Matching - open through the menu", desc, expected, text, status); break;
            case "issue-blood-bag": step(page, "Issue Blood Bag - open through the menu", desc, expected, text, status); break;
            case "discard": step(page, "Blood Bag Discard - open through the menu", desc, expected, text, status); break;
            default: step(page, s.menuLabel + " - open through the menu", desc, expected, text, status); break;
        }
    }

    private void notTested(String name, String steps, String expected, String reason) { step(page, name, steps, expected, "NOT TESTED - " + reason, "SKIPPED"); }

    private static String credential(String prop, String env) {
        String v = System.getProperty(prop);
        if (v == null || v.isBlank()) v = System.getenv(env);
        return v == null ? "" : v.trim();
    }

    @Override
    protected void body() {
        meta("Ancillary Services - Blood Bank", "Ancillary Services > Blood Bank",
                "Reads all ten Blood Bank screens: controls, tiles, grid columns, Search, and (where there is one) the Add form with its fields and required labels. Save on an empty form is tried with every write blocked. Nothing is created.");
        useTemplateReport("Ancillary Services - Blood Bank");

        addKnownDefect("Save on an empty Add form is not stopped by the screen",
                "This check clicks Save on each empty Add form with every write aborted and records whether the screen tried to save anyway.",
                "Empty form: the screen shows a message and does not try to save", () -> !anyEmptySaveChecked ? "NOT RUN" : (anyEmptySaveAttempted ? "MANUAL" : "PASS"));

        String user = credential("devhis.user", "DEVHIS_USER");
        String pass = credential("devhis.pass", "DEVHIS_PASS");
        if (user.isEmpty() || pass.isEmpty()) {
            step("Login", "Log in with DEVHIS_USER / DEVHIS_PASS", "Logged in", "Not run: DEVHIS_USER / DEVHIS_PASS are not set", "BLOCKED");
            addSummary("Result", "NOT RUN - no credentials supplied (DEVHIS_USER / DEVHIS_PASS)");
            return;
        }
        LoginPage loginPage = new LoginPage(page);
        String loginErr = null;
        try { loginPage.login(BASE, user, pass); } catch (Exception e) { loginErr = e.getMessage(); }
        boolean loggedIn = loginErr == null && !loginPage.isLoginFormVisible();
        row("Login", "Log in to " + BASE + " as " + user, "Authenticated; login form gone",
                loggedIn ? "Logged in" : "Login failed: " + (loginErr == null ? "login form still shown" : loginErr), loggedIn ? "PASS" : "FAIL", loggedIn ? "" : AUTOMATION + "login did not complete");
        if (!loggedIn) { addSummary("Result", "FAILED - login failed; nothing else was run"); return; }

        bb = new BloodBankPage(page);
        bb.watch();
        int startMark = bb.mark();
        String only = System.getProperty("bloodbank.only", "").trim();
        try {
            for (Screen s : SCREENS) {
                if (!only.isEmpty() && !s.slug.equals(only)) continue;
                checkScreen(s);
            }
        } finally { bb.allowWrites(); }
        if (screensChecked == 0) {
            row("Screens checked", "Run the screens selected by -Dbloodbank.only='" + only + "'", "At least one Blood Bank screen is checked", "No screen matched '" + only + "'. Valid names: "
                    + SCREENS.stream().map(x -> x.slug).collect(java.util.stream.Collectors.joining(", ")), "FAIL", AUTOMATION + "nothing was tested");
        }

        notTested("Export buttons", "Click Copy / CSV / Excel / PDF / Print", "The export works", "the lists are empty in this environment; only the presence of the buttons was checked");

        addSummary("Location Name", "(the screens do not show a hospital name)");
        addSummary("Route", BloodBankPage.BASE_ROUTE + "...");
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review or an application defect)");
        addSummary("Screens opened through the menu", opened + " of " + screensChecked + " checked (" + SCREENS.size() + " Blood Bank screens in total)");
        addSummary("Screen-opening issues", openingIssues.isEmpty() ? "None found" : String.join(" ", openingIssues));
        addSummary("Scenarios blocked", blockedCount + (blockedReasons.isEmpty() ? "" : " - " + String.join("; ", blockedReasons)));
        addSummary("Nothing was saved", "Server write requests that went through: " + bb.writesSince(startMark) + "; write calls aborted on purpose: " + bb.blockedCount());
        StringBuilder dd = new StringBuilder();
        for (Map.Entry<String, String> e : emptyDropdownsByScreen.entrySet()) dd.append(e.getKey()).append(": ").append(e.getValue()).append("; ");
        addSummary("Developer Findings",
                (devEvidence.isEmpty() ? "Screen opening: no problem found. " : "Screen opening evidence: " + String.join(" ", devEvidence) + " ")
                + "Dropdowns with no options (master data missing in this environment): " + (dd.length() == 0 ? "none found" : dd.toString().trim()) + " "
                + "Save on empty forms: " + (!anyEmptySaveChecked ? "not run" : (anyEmptySaveAttempted ? "at least one form tried to save with empty fields (blocked by the test)" : "no form tried to save")) + ". "
                + "The menu says Blood Bag Discard and the form heading says Blood Bag Discard / Return. "
                + "Locators: filters and form fields are found by their ids (for example osFrom, drFn, cmeBag); grid columns by role=columnheader; tiles by their label text.");
    }

    // ---------------------------------------------------------------------------------------------

    private void checkScreen(Screen s) {
        screensChecked++;
        int[] ev = bb.evidenceMark();
        BloodBankPage.NavResult nav = bb.navigate(s);
        BloodBankPage.Health hl = nav.ok() ? bb.inspect(s, ev) : null;
        boolean rendered = hl != null && !hl.blocking();
        boolean on = nav.ok() && rendered;
        if (on) opened++;
        String openProblem = nav.ok() ? (rendered ? "" : "The screen opened through the menu but its content did not render") : nav.problem;
        openStep(s, nav,
                "Side menu: Ancillary Services -> Blood Bank -> " + s.menuLabel,
                "The " + s.menuLabel + " screen opens through the menu with the heading '" + s.heading + "' and its content",
                on ? "Opened through the menu (" + nav.actualUrl + ", heading '" + nav.actualHeading + "')"
                   : openProblem + ". Expected: " + s.heading + " (" + s.route() + "). Actual: " + (nav.actualUrl.isEmpty() ? "-" : nav.actualUrl) + ", heading '" + (nav.actualHeading.isEmpty() ? "none" : nav.actualHeading) + "'",
                on ? "PASS" : "FAIL", on ? "" : AUTOMATION_OR_APP + "screen could not be opened (" + (nav.ok() ? "content not rendered" : nav.kind) + ")");
        if (!nav.ok()) {
            openingIssues.add(s.menuLabel + ": " + nav.problem + ".");
            devEvidence.add("Screen " + s.menuLabel + " did not open. Reason: " + nav.problem + ". Expected: " + s.heading + " at " + s.route() + ". Actual route: " + nav.actualUrl
                    + "; actual heading: '" + nav.actualHeading + "'. Console errors: " + (nav.consoleErrors.isEmpty() ? "none" : nav.consoleErrors)
                    + ". Failed requests: " + (nav.apiFailures.isEmpty() ? "none" : nav.apiFailures) + ".");
            return;
        }
        List<String> why = new ArrayList<>();
        if (hl.blank) why.add("the screen is blank or incomplete");
        if (!hl.denied.isEmpty()) why.add("the screen shows an error or access message ('" + hl.denied + "')");
        if (hl.gridMissing) why.add("the list grid did not appear");
        if (hl.loadingStuck) why.add("a loading indicator is still showing after " + (Integer.getInteger("bloodbank.loadTimeout", 20000) / 1000) + " seconds");
        if (!hl.apiFailures.isEmpty()) why.add("a request the screen depends on failed");
        if (!hl.consoleErrors.isEmpty()) why.add("the browser reported errors while the screen loaded");
        String hStatus = hl.clean() ? "PASS" : (hl.blocking() ? "FAIL" : "MANUAL");
        row(s.menuLabel + " - screen loads cleanly", "Look at the screen as it opens: content, loading indicator, error messages, browser errors, failed requests",
                "The screen shows its content, no error message, no loading indicator left and no browser or request errors",
                hl.clean() ? "Screen loaded cleanly" : "Problems: " + String.join("; ", why) + ". Console errors: " + (hl.consoleErrors.isEmpty() ? "none" : hl.consoleErrors) + ". Failed requests: " + (hl.apiFailures.isEmpty() ? "none" : hl.apiFailures),
                hStatus, hl.clean() ? "" : (hl.blocking() ? DEFECT + "the screen opened but did not render properly" : REVIEW + "the screen is usable but the opening was not clean"));
        if (!hl.clean()) {
            openingIssues.add(s.menuLabel + ": " + String.join("; ", why) + ".");
            devEvidence.add("Screen " + s.menuLabel + " opened at " + nav.actualUrl + " (heading '" + hl.heading + "') with: " + String.join("; ", why) + ". Console errors: "
                    + (hl.consoleErrors.isEmpty() ? "none" : hl.consoleErrors) + ". Failed requests: " + (hl.apiFailures.isEmpty() ? "none" : hl.apiFailures) + ".");
        }

        String h = bb.heading(s.heading);
        List<String> mf = bb.missingFields(s.filterIds.length > 0 && s.formIds.length > 0 && s.addButton == null ? concat(s.filterIds, s.formIds) : s.filterIds);
        List<String> mb = bb.missingButtons(s.addButton == null ? s.extraButtons : concat(new String[]{s.addButton}, s.extraButtons));
        List<String> mt = bb.missingTiles(s.tiles);
        List<String> cols = bb.columns();
        List<String> mc = new ArrayList<>();
        for (String c : s.columns) if (!cols.contains(c)) mc.add(c);
        boolean ok = !h.isEmpty() && mf.isEmpty() && mb.isEmpty() && mt.isEmpty() && mc.isEmpty();
        row(s.menuLabel + " - layout", "Read the heading, buttons, filters, tiles and grid columns", "Heading, filters, buttons, tiles and grid columns are all present",
                "Heading: " + (h.isEmpty() ? "NOT found" : h) + "; missing filters: " + (mf.isEmpty() ? "none" : mf) + "; missing buttons: " + (mb.isEmpty() ? "none" : mb)
                        + "; missing tiles: " + (mt.isEmpty() ? "none" : mt) + "; missing columns: " + (mc.isEmpty() ? "none" : mc) + "; description: '" + bb.description() + "'",
                ok ? "PASS" : "FAIL", ok ? "" : REVIEW + "the screen differs from what was seen on 22 Dec 2026");

        // Search with the default filters
        String call = bb.search();
        int rows = bb.rowCount();
        boolean emptyMsg = bb.emptyMessageShown();
        boolean consistent = rows != 0 || emptyMsg;
        row(s.menuLabel + " - Search", "Click Search with the default filters", "The list is asked for again; an empty list says 'No Records Found!'",
                (call.isEmpty() ? "No list call was made" : call) + "; rows: " + rows + (rows == 0 ? "; 'No Records Found!' " + (emptyMsg ? "shown" : "NOT shown") : ""),
                call.isEmpty() ? "FAIL" : (consistent ? "PASS" : "MANUAL"), call.isEmpty() ? AUTOMATION + "Search did not ask the server for a list" : (consistent ? "" : REVIEW + "no rows and no empty message"));

        // a range that cannot hold data
        String fromId = null, toId = null;
        for (String id : s.filterIds) { if (id.endsWith("From")) fromId = id; if (id.endsWith("To")) toId = id; }
        if (fromId != null && toId != null) {
            bb.setFilter(fromId, "01/01/2099");
            bb.setFilter(toId, "31/12/2099");
            String c2 = bb.search();
            int r2 = bb.rowCount();
            boolean e2 = bb.emptyMessageShown();
            row(s.menuLabel + " - Search a range with no data (2099)", "Set both dates in 2099 and click Search", "An empty list with 'No Records Found!'",
                    (c2.isEmpty() ? "No list call was made" : c2) + "; rows: " + r2 + "; message: " + (e2 ? "shown" : "NOT shown"),
                    c2.isEmpty() ? "FAIL" : (r2 == 0 && e2 ? "PASS" : "MANUAL"), c2.isEmpty() ? AUTOMATION + "Search did not ask the server for a list" : (r2 == 0 && e2 ? "" : REVIEW + "the empty result is not shown as expected"));
        }

        if (s.addButton == null) return;
        boolean opened = bb.openForm(s);
        if (!opened) {
            row(s.menuLabel + " - " + s.addButton + " form", "Click " + s.addButton, "The form opens", "Form did not open; the app is on " + bb.currentScreen(), "FAIL", AUTOMATION + "the " + s.addButton + " button did not lead to the form");
            return;
        }
        List<String> mff = bb.missingFields(s.formIds);
        boolean saveOk = bb.buttonShown("Save"), backOk = bb.buttonShown("Back");
        row(s.menuLabel + " - " + s.addButton + " form", "Click " + s.addButton, "The form opens with its fields, Save and Back",
                "Form: " + bb.currentScreen() + "; missing fields: " + (mff.isEmpty() ? "none" : mff) + "; Save: " + (saveOk ? "shown" : "NOT shown") + "; Back: " + (backOk ? "shown" : "NOT shown"),
                mff.isEmpty() && saveOk && backOk ? "PASS" : "FAIL", mff.isEmpty() && saveOk && backOk ? "" : REVIEW + "the form differs from what was seen");

        List<String> req = bb.requiredFormLabels();
        List<String> missingReq = new ArrayList<>();
        for (String r : s.requiredLabels) if (req.stream().noneMatch(x -> x.contains(r))) missingReq.add(r);
        row(s.menuLabel + " - required fields", "Read which labels are marked required (star)", s.requiredLabels.length == 0 ? "No field is marked required" : "These are marked required: " + String.join(", ", s.requiredLabels),
                "Marked: " + (req.isEmpty() ? "none" : String.join(", ", req)), missingReq.isEmpty() && (s.requiredLabels.length > 0 || req.isEmpty()) ? "PASS" : "MANUAL",
                missingReq.isEmpty() && (s.requiredLabels.length > 0 || req.isEmpty()) ? "" : REVIEW + "the required marks differ from what was seen on 22 Dec 2026");

        List<String> emptyDd = bb.emptyDropdowns();
        if (!emptyDd.isEmpty()) emptyDropdownsByScreen.put(s.menuLabel, String.join(", ", emptyDd));
        row(s.menuLabel + " - dropdown options", "Look at every dropdown on the form", "Each dropdown offers options",
                emptyDd.isEmpty() ? "Every dropdown has options" : "No options in: " + String.join(", ", emptyDd), emptyDd.isEmpty() ? "PASS" : "MANUAL",
                emptyDd.isEmpty() ? "" : REVIEW + "master data for these dropdowns is not set up in this environment, so the form cannot be completed");

        Object[] r = bb.saveBlocked(s);
        boolean attempted = Boolean.TRUE.equals(r[0]);
        String msg = String.valueOf(r[2]);
        anyEmptySaveChecked = true;
        if (attempted) anyEmptySaveAttempted = true;
        row(s.menuLabel + " - Save on an empty form", "Click Save with nothing filled in (all writes are blocked)", "A message asks for the missing values and nothing is saved",
                (attempted ? "The screen tried to save" : "The screen did not try to save") + "; message: " + (msg.isEmpty() ? "none" : msg) + "; still on the form: " + r[1],
                attempted ? "MANUAL" : (msg.isEmpty() ? "MANUAL" : "PASS"),
                attempted ? REVIEW + "a save was sent with empty fields (blocked by the test); listed under Known Defects" : (msg.isEmpty() ? REVIEW + "nothing was saved but no message was shown" : ""));
        bb.blockWrites();
        validationRows(s);
        functionalRows(s);
        bb.allowWrites();

        boolean back = bb.back(s);
        row(s.menuLabel + " - Back", "Click Back", "The list is shown again", back ? "List shown: " + bb.currentScreen() : "List not shown: " + bb.currentScreen(), back ? "PASS" : "FAIL", back ? "" : AUTOMATION + "Back did not return to the list");
    }

    // ---- functional checks -------------------------------------------------------------------------------------------------

    private static final boolean WRITES = Boolean.parseBoolean(System.getProperty("bloodbank.writes", "false"));
    private static final boolean CLINICAL = Boolean.parseBoolean(System.getProperty("bloodbank.approveClinical", "false"));
    private final List<String> blockedReasons = new ArrayList<>();
    private int blockedCount = 0;

    private void blocked(String name, String steps, String expected, String reason) {
        blockedCount++;
        blockedReasons.add(name + ": " + reason);
        step(page, name, steps, expected, "BLOCKED - " + reason, "BLOCKED");
    }

    /** Each pair: button, message the screen showed when that button was pressed on the untouched form (read live on 22 Dec 2026). */
    private static String[][] validationCases(String slug) {
        switch (slug) {
            case "opening-stock": return new String[][]{{"Add", "Field required"}};
            case "transfusion-transmitted-diseases": return new String[][]{{"Pass All Selected Bag For All Tests", "Please fill"}};
            case "red-cell-serology": return new String[][]{{"Save", "Please Select Donor"}};
            case "component-extraction": return new String[][]{{"Add", "Please Enter Bag No."}, {"Submit", "Please Select Donor"}};
            case "patient-requisition": return new String[][]{{"Save", "Please Select Patient"}};
            case "cross-matching": return new String[][]{{"Save", "Please Enter Patient Requisition No."}};
            case "issue-blood-bag": return new String[][]{{"Save", "Please Select Patient"}, {"Search", "not Cross Matched"}};
            case "discard": return new String[][]{{"Save", "Please Select Blood Bag"}};
            default: return new String[0][];
        }
    }

    /** Empty-form validation. Every write is blocked, so a pass means the screen refused the empty form with a message. */
    private void validationRows(Screen s) {
        for (String[] c : validationCases(s.slug)) {
            int mark = bb.blockedCount();
            String msg = bb.press(c[0], 4000);
            int sent = bb.blockedCount() - mark;
            boolean ok = msg.toLowerCase(Locale.ROOT).contains(c[1].toLowerCase(Locale.ROOT)) && sent == 0;
            row(s.menuLabel + " - " + c[0] + " with nothing filled in", "Click " + c[0] + " on the empty form (writes are blocked)", "The screen refuses and says: '" + c[1] + "...'",
                    "Message shown: " + (msg.isEmpty() ? "none" : "'" + msg + "'") + (sent == 0 ? "; nothing was sent to the server" : "; the screen tried to send " + sent + " write(s)"),
                    ok ? "PASS" : "FAIL", ok ? "" : DEFECT + "the message differs from the one seen on 22 Dec 2026 (or the screen tried to save)");
        }
        if (s.slug.equals("donor-registration")) donorValidation(s);
        if (s.slug.equals("opening-stock")) openingStockValidation(s);
    }

    /** Donor Registration shows one message at a time, in order. Values are typed into the form only; Save is clicked with writes blocked. */
    private void donorValidation(Screen s) {
        String[][] seq = {{"Please Enter First Name", "-"}, {"Please Enter Last Name", "drFn=AUTO_BB_Donor"}, {"Please Select Gender", "drLn=AUTO_BB_Test"},
                {"Please Enter Birth Date", "drGender=*"}, {"Please Enter Mobile Number", "AGE=30"}, {"Please Select Residence Country", "drMob=9123456789"},
                {"Please Select Residence State", "drResCountry=Australia"}, {"Please Select Residence City", "drResState=Australia"}};
        for (String[] st : seq) {
            String[] kv = st[1].split("=", 2);
            if (!st[1].equals("-")) {
                if (kv[0].equals("AGE")) bb.fillAgeYears(30);
                else if (kv[1].equals("*")) bb.chooseFirst(kv[0]);
                else if (kv[0].equals("drResCountry") || kv[0].equals("drResState")) bb.choose(kv[0], kv[1]);
                else bb.fill(kv[0], kv[1]);
            }
            int mark = bb.blockedCount();
            String msg = bb.press("Save", 4000);
            boolean ok = msg.contains(st[0]) && bb.blockedCount() == mark;
            row("Donor Registration - Save: " + st[0].replace("Please ", "").toLowerCase(Locale.ROOT) + " missing", "Fill the earlier fields and click Save (writes blocked)", "The screen says: '" + st[0] + "'",
                    "Message shown: " + (msg.isEmpty() ? "none" : "'" + msg + "'"), ok ? "PASS" : "FAIL", ok ? "" : DEFECT + "a different message was shown");
            if (!ok) break;
        }
        // mobile number check
        bb.fill("drMob", "abc");
        String v = bb.value("drMob");
        row("Donor Registration - mobile number accepts letters", "Type 'abc' into Mobile Number", "Letters are not accepted", "Value after typing: '" + v + "'", v.isEmpty() ? "PASS" : "FAIL", v.isEmpty() ? "" : DEFECT + "letters were accepted in the mobile number");
    }

    private void openingStockValidation(Screen s) {
        List<String> types = bb.realOptions("osType");
        row("Blood Bag Opening Stock - Blood Bag Type options", "Open the Blood Bag Type dropdown", "Blood bag types are offered", types.isEmpty() ? "No options at all (only the 'Select' prompt)" : "Options: " + types,
                types.isEmpty() ? "MANUAL" : "PASS", types.isEmpty() ? REVIEW + "Blood Bag Type master data is missing in this environment" : "");
        bb.fill("osBagNo", "AUTO_BB_BAG");
        int mark = bb.blockedCount();
        String msg = bb.press("Add", 4000);
        boolean ok = msg.contains("Field required") && !msg.contains("Blood Bag No,") && bb.blockedCount() == mark;
        row("Blood Bag Opening Stock - Add with only the bag number", "Type a bag number and click Add", "The message lists the other required fields but not Blood Bag No", "Message shown: " + (msg.isEmpty() ? "none" : "'" + msg + "'"),
                ok ? "PASS" : "FAIL", ok ? "" : DEFECT + "the required-fields message did not behave as expected");
        bb.fill("osBagNo", "");
    }

    /** Add / search / edit flows. They run only where the data they need exists and the person running the test has approved the write. */
    private void functionalRows(Screen s) {
        String bag = "AUTO_BB_" + System.currentTimeMillis();
        switch (s.slug) {
            case "opening-stock": {
                List<String> types = bb.realOptions("osType");
                if (types.isEmpty()) { blocked("Blood Bag Opening Stock - add a blood bag and save", "Fill every required field, click Add then Save", "The bag is saved and shows in the list",
                        "the Blood Bag Type dropdown has no options in this environment, so the form cannot be completed"); break; }
                if (!WRITES) { blocked("Blood Bag Opening Stock - add a blood bag and save", "Fill every required field, click Add then Save", "The bag is saved and shows in the list",
                        "saving creates a real stock record; run with -Dbloodbank.writes=true to approve it (test bag numbers start with AUTO_BB_)"); break; }
                bb.allowWrites();
                bb.fill("osBagNo", bag); bb.fill("osWt", "450");
                String t = bb.chooseFirst("osType"), c = bb.chooseFirst("osComp"), g = bb.chooseFirst("osBg"), te = bb.chooseFirst("osTech"), bt = bb.chooseFirst("osBto");
                String addMsg = bb.press("Add", 4000);
                String saveMsg = bb.press("Save", 8000);
                boolean saved = "success".equals(bb.toastKind());
                row("Blood Bag Opening Stock - add a blood bag and save", "Fill every required field (type " + t + ", component " + c + ", group " + g + ", technician " + te + ", BTO " + bt + "), Add, Save", "The app confirms the save",
                        "After Add: '" + addMsg + "'. After Save: '" + saveMsg + "' (" + bb.toastKind() + ")", saved ? "PASS" : "FAIL", saved ? "" : DEFECT + "the save was not confirmed");
                if (saved) {
                    bb.back(s);
                    bb.filterList(bag);
                    boolean found = bb.gridRows().stream().anyMatch(r -> r.contains(bag));
                    row("Blood Bag Opening Stock - find the saved bag in the list", "Search the list for " + bag, "The new bag is listed", found ? "Found" : "Not found", found ? "PASS" : "FAIL", found ? "" : DEFECT + "saved bag missing from the list");
                }
                blocked("Blood Bag Opening Stock - edit a saved bag", "Click Edit on the saved bag", "The form opens with the saved values", "the edit screen has not been observed (no stock record existed to open)");
                break;
            }
            case "donor-registration": {
                boolean typeOpts = false, batchOpts = false;
                try { page.getByRole(com.microsoft.playwright.options.AriaRole.TAB, new com.microsoft.playwright.Page.GetByRoleOptions().setName("Blood Bag Collection").setExact(true)).click();
                    page.waitForTimeout(400); typeOpts = !bb.realOptions("bcType").isEmpty(); batchOpts = !bb.realOptions("bcBatch").isEmpty();
                    page.getByRole(com.microsoft.playwright.options.AriaRole.TAB, new com.microsoft.playwright.Page.GetByRoleOptions().setName("Donor Information").setExact(true)).click(); } catch (Exception ignore) { }
                blocked("Donor Registration - register a donor and find the donor in the list", "Fill donor details and blood bag collection, Save, search the list", "The donor is saved and listed",
                        !(typeOpts && batchOpts) ? "Blood Bag Type" + (typeOpts ? "" : " (no options)") + " and Batch No" + (batchOpts ? "" : " (no options)") + " are required on the Blood Bag Collection tab and cannot be chosen; also Malaysia has no cities, so Australia has to be used for residence"
                                : "the donor flow creates real donor and blood bag records and the screen after Save has not been observed; run only with an approved test donor");
                blocked("Donor Registration - Accept / Temporary Reject / Permanent Reject", "Select a donor and click the status button", "The donor status changes", "the list is empty, so there is no donor to act on, and status changes are not made on real donors");
                break;
            }
            case "transfusion-transmitted-diseases":
                blocked("Transfusion Transmitted Diseases - record test results and discard a bag", "Search a bag, choose results, Pass All / Complete; or discard in TTD Discard", "Results are recorded", "'Blood Bag List' shows 'No blood bags.' so there is no collected bag to test, and a TTD result or discard is a clinical action");
                break;
            case "red-cell-serology":
                bb.fill("rseBag", bag);
                String nf = bb.press("Search", 4000);
                row("Red Cell Serology - search for a bag that does not exist", "Type " + bag + " and click Search", "The screen says 'No Records Found!'", "Message shown: " + (nf.isEmpty() ? "none" : "'" + nf + "'"),
                        nf.contains("No Records Found") ? "PASS" : "FAIL", nf.contains("No Records Found") ? "" : DEFECT + "unexpected message");
                blocked("Red Cell Serology - add serology result and edit it", "Find a donor bag, enter the results, Save", "The result is saved and shown in the list", "no donor or collected blood bag exists to search for, and a serology result must not be recorded against an invented bag");
                break;
            case "component-extraction":
                blocked("Blood Bag Component Extraction - extract components and edit", "Search a collected bag, choose component and weight, Add, Submit", "The extraction is saved", "no collected blood bag exists (the bag search needs one), and extraction changes real blood stock");
                break;
            case "patient-requisition": {
                String mrn = credential("devhis.testMrn", "DEVHIS_TEST_MRN");
                if (mrn.isEmpty()) { blocked("Patient Requisition - find a patient and raise a requisition", "Find an approved test patient, choose component and quantity, Add, Save", "The requisition is saved and shown in the list",
                        "no approved test patient was supplied (set DEVHIS_TEST_MRN); a patient is never invented"); break; }
                bb.fill("prMrn", mrn);
                bb.press("Find Patient", 6000);
                page.waitForTimeout(800);
                String first = bb.value("prFirst");
                row("Patient Requisition - find the approved test patient", "Type the test MRN and click Find Patient", "The patient's name fills in", first.isEmpty() ? "No name filled in" : "Patient found", first.isEmpty() ? "FAIL" : "PASS", first.isEmpty() ? DEFECT + "patient was not found for the supplied MRN" : "");
                blocked("Patient Requisition - save the requisition", "Choose component and quantity, Add, Save", "The requisition is saved", WRITES ? "saving a requisition has not been observed on this screen; automation for it is not added without seeing the real result" : "saving creates a real requisition; run with -Dbloodbank.writes=true to approve it");
                break;
            }
            case "cross-matching":
                blocked("Cross Matching - search a requisition and save the cross match", "Get Requisition Details, pick a requisition, enter results, Save", "The cross match is saved", CLINICAL ? "no requisition and no collected blood bag exist to cross match" : "cross matching is a clinical action on real blood; approve with -Dbloodbank.approveClinical=true and supply an approved test requisition");
                break;
            case "issue-blood-bag":
                blocked("Issue Blood Bag - issue a cross matched bag", "Find the patient, search the cross matched bag, Save", "The bag is issued", CLINICAL ? "no cross matched blood bag exists" : "issuing blood is a clinical action; approve with -Dbloodbank.approveClinical=true and supply an approved test patient and bag");
                break;
            case "discard":
                blocked("Blood Bag Discard - discard or return a bag", "Choose a bag, reason, Add, Save", "The bag is discarded or returned", CLINICAL ? "no blood bag exists to discard or return" : "discarding or returning blood is an irreversible stock action; approve with -Dbloodbank.approveClinical=true and supply a test bag");
                break;
            default: break;
        }
    }

    private static String[] concat(String[] x, String[] y) {
        String[] out = new String[x.length + y.length];
        System.arraycopy(x, 0, out, 0, x.length);
        System.arraycopy(y, 0, out, x.length, y.length);
        return out;
    }
}
