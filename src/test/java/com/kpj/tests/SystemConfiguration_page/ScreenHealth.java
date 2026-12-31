package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.ScreenHealthPage;
import com.kpj.pages.SystemConfiguration_page.ScreenHealthPage.Record;

import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Screen Health Check</b> ({@code /config/screen-health}) - read-only test. Report:
 * {@code test-output/reports/SystemConfiguration_Screen Health Check.html} (template layout, with Known Defects and Developer Findings;
 * rows carry no numbers).
 *
 * <p>This is a different screen from Configuration Health. It times how long every screen of the application takes to show its
 * data. It has no data entry and no Save. The run looks at the heading, the actions, the six result tiles (they are also filters),
 * the Module filter, the search box, every record, scrolling, and runs the check of ONE screen twice (default: Telemedicine &gt;
 * Appointment List; change with {@code -Dscreenhealth.module=} and {@code -Dscreenhealth.screen=}). Running a check only opens
 * that screen and times its data calls; it changes no configuration.</p>
 *
 * <p>Excel and CSV are checked by downloading the file only (name, size, format; saved in test-output/screen-health-downloads).
 * Not done on purpose (reported as NOT TESTED): Run all / Run shown over many screens (it would open up to hundreds of screens on a
 * shared server) and Clear results (it may delete the earlier times the Change column compares with).</p>
 *
 * <p>Nothing is hard-coded about today's numbers: counts and records are compared with each other (tiles against records,
 * module lists against the total, time against status band). A screen that is slow or fails is not an application defect:
 * it is shown as information, because only the screen's own contradictions are failures.</p>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.</p>
 */
public class ScreenHealth extends DevHisBase {

    public ScreenHealth() {
        super("SystemConfiguration_Screen Health Check");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "SystemConfiguration_ScreenHealth");
    }

    public static void main(String[] args) {
        ScreenHealth t = new ScreenHealth();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private ScreenHealthPage sp;
    private int fails = 0;
    private String bandRowStatus = "NOT RUN";
    private String runEvidence = "no screen was run";
    private String actionStates = "not read";

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String DEFECT = "Application defect: ";

    private static final String RUN_MODULE = System.getProperty("screenhealth.module", "Telemedicine");
    private static final String RUN_SCREEN = System.getProperty("screenhealth.screen", "Appointment List");

    private void row(String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        step(page, name, steps, expected, actual + (remark == null || remark.isBlank() ? "" : " - " + remark), status);
    }

    private void notTested(String name, String steps, String expected, String reason) {
        step(page, name, steps, expected, "NOT TESTED - " + reason, "SKIPPED");
    }

    private static String credential(String prop, String env) {
        String v = System.getProperty(prop);
        if (v == null || v.isBlank()) v = System.getenv(env);
        return v == null ? "" : v.trim();
    }

    private static String tilesText(Map<String, Integer> t) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : t.entrySet()) { if (sb.length() > 0) sb.append(", "); sb.append(e.getValue()).append(" ").append(e.getKey()); }
        return sb.toString();
    }

    private String states() {
        return "Run: " + (sp.runButtonEnabled() ? "enabled" : "disabled") + ", Excel: " + (sp.actionEnabled("Excel") ? "enabled" : "disabled")
                + ", CSV: " + (sp.actionEnabled("CSV") ? "enabled" : "disabled") + ", Clear results: " + (sp.actionEnabled("Clear results") ? "enabled" : "disabled");
    }

    @Override
    protected void body() {
        meta("System Configuration - Screen Health Check", "System Configuration > Screen Health Check",
                "Reads the screen health page: summary tiles, Module filter, search, every screen record, scrolling, and runs the check of one screen twice. "
                + "Nothing is changed; running a check only opens that screen and times it.");
        useTemplateReport("System Configuration - Screen Health");

        addKnownDefect("The status band does not match the measured time",
                "On 22 Dec 2026 Telemedicine > Appointment List showed 1.39 s then 1.49 s with the status '1 to 2 s', and the tiles moved with it. "
                + "This check compares time, status and tiles again on every run.",
                "Status band and tiles follow the time that was measured", () -> bandRowStatus);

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
                loggedIn ? "Logged in" : "Login failed: " + (loginErr == null ? "login form still shown" : loginErr),
                loggedIn ? "PASS" : "FAIL", loggedIn ? "" : AUTOMATION + "login did not complete");
        if (!loggedIn) { addSummary("Result", "FAILED - login failed; nothing else was run"); return; }

        sp = new ScreenHealthPage(page);
        boolean on = sp.navigateViaMenu();
        row("Open Screen Health Check", "Side menu: System Configuration -> Screen Health Check", "The Screen Health Check screen is shown at /config/screen-health",
                on ? "Opened " + sp.currentScreen() : "Screen not reached; the app is on " + sp.currentScreen(),
                on && sp.currentScreen().equals(ScreenHealthPage.ROUTE) ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the screen did not load; nothing else was run"); return; }

        String hospital = hospitalName();
        screenLayout();
        actionStates = "at the start - " + states();
        summaryTiles();
        records();
        moduleFilter();
        searchBox();
        tileFilters();
        runOneScreen();
        exportChecks();
        scrolling();

        notTested("Run all / Run shown over many screens", "Click Run all (or Run shown with many screens)", "Every listed screen is opened and timed",
                "it would open up to hundreds of screens on a shared server; the check of one screen was run instead and a run over a module is left to a person");
        notTested("Clear results", "Click Clear results", "The results are cleared and every screen shows Not run",
                "it may delete the earlier times that the Change column compares with, which another tester may rely on");
        notTested("Slow screens and server errors", "Find a screen over 2 s or with a server error", "It is counted under Over 2 s or Server errors and listed with its details",
                "no such screen can be produced on purpose without changing the application; those tiles and statuses are only compared with each other when they appear");

        addSummary("Location Name", hospital.isEmpty() ? "(not read)" : hospital);
        addSummary("Route", ScreenHealthPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review or an application defect)");
        addSummary("Screen that was run", RUN_MODULE + " > " + RUN_SCREEN + ": " + runEvidence);
        addSummary("Developer Findings",
                "Buttons " + actionStates + ". The records are read from each Check button's row; the tiles from the 'Show screens by result' group; "
                + "the Module list from the 'dropdown trigger' button. The screen has a hidden 'Screen check frame' that it uses to open the screens. "
                + "A check run twice shows a different number of API calls (the second run was served partly from cache), so API calls are shown, not compared. "
                + "The run only opens and times the screen; nothing is saved by it.");
    }

    private String hospitalName() {
        try {
            Matcher m = Pattern.compile("Welcome:?\\s*\\(([^)]+)\\)").matcher(page.locator("header, [role=banner]").first().innerText().replaceAll("\\s+", " "));
            return m.find() ? m.group(1).trim() : "";
        } catch (Exception e) { return ""; }
    }

    // ---------------------------------------------------------------------------------------------

    private void screenLayout() {
        String h = sp.heading(), d = sp.description();
        row("Screen title and description", "Read the heading and the line under it", "Heading 'Screen Health Check' with a description that gives the 2 second limit",
                "Heading: " + (h.isEmpty() ? "not found" : h) + "; description: " + (d.isEmpty() ? "not found" : d),
                ScreenHealthPage.HEADING.equals(h) && d.toLowerCase(Locale.ROOT).contains("2 seconds") ? "PASS" : "FAIL", h.isEmpty() ? AUTOMATION + "heading not found" : "");
        boolean all = sp.runButtonShown() && sp.actionShown("Excel") && sp.actionShown("CSV") && sp.actionShown("Clear results");
        row("Actions on the screen", "Look for the run button, Excel, CSV and Clear results", "All four are shown",
                "Run button: " + (sp.runButtonShown() ? sp.runButtonText() : "NOT shown") + "; Excel: " + (sp.actionShown("Excel") ? "shown" : "NOT shown")
                        + "; CSV: " + (sp.actionShown("CSV") ? "shown" : "NOT shown") + "; Clear results: " + (sp.actionShown("Clear results") ? "shown" : "NOT shown"),
                all ? "PASS" : "FAIL", all ? "" : AUTOMATION + "a button was not found; check the screenshot");
        row("Filters on the screen", "Look for the Module dropdown and the search box", "Module (showing All modules) and Search screen",
                "Module: " + (sp.moduleShown() ? "shown, placeholder \"" + sp.modulePlaceholder() + "\"" : "NOT shown") + "; search: " + (sp.searchShown() ? "shown" : "NOT shown"),
                sp.moduleShown() && sp.searchShown() ? "PASS" : "FAIL", "");
    }

    private void summaryTiles() {
        Map<String, Integer> t = sp.tiles();
        boolean all = t.values().stream().allMatch(v -> v >= 0);
        row("Result tiles", "Read the six tiles", "Screens, Under 1 s, 1 to 2 s, Over 2 s, Server errors and Not run yet each show a number", tilesText(t),
                all ? "PASS" : "FAIL", all ? "" : AUTOMATION + "a tile was not found");
        int parts = t.get("Under 1 s") + t.get("1 to 2 s") + t.get("Over 2 s") + t.get("Server errors") + t.get("Not run yet");
        row("Tiles add up to the number of screens", "Add the five result tiles and compare with Screens", "They are equal",
                parts + " in the five result tiles, " + t.get("Screens") + " screens", all && parts == t.get("Screens") ? "PASS" : "FAIL",
                all && parts == t.get("Screens") ? "" : (all ? DEFECT + "the tiles do not add up on the same screen" : AUTOMATION + "a tile was not read"));
    }

    private void records() {
        Map<String, Integer> t = sp.tiles();
        List<Record> all = sp.records();
        int n = sp.recordCount();
        row("Every screen is listed", "Count the records and compare with the Screens tile and the Run all button", "All three give the same number",
                n + " records; Screens tile " + t.get("Screens") + "; " + sp.runButtonText(),
                n > 0 && n == t.get("Screens") && n == sp.runButtonCount() ? "PASS" : "FAIL",
                n == t.get("Screens") ? "" : REVIEW + "the list may load in parts; check the screenshot");
        List<String> bad = new ArrayList<>();
        for (Record r : all) {
            if (r.name.isBlank() || r.path.isBlank() || !r.path.endsWith(r.name) || r.time.isBlank() || r.change.isBlank() || r.apiCalls.isBlank() || r.slowest.isBlank() || r.status.isBlank())
                bad.add(r.name + " (" + r.path + ")");
        }
        row("Each record shows its details", "Read name, path, Time, Change, API calls, Slowest call and Status of every record", "Every record shows all of them (a dash before it is run)",
                all.size() + " records read; " + (bad.isEmpty() ? "all complete" : bad.size() + " incomplete, for example: " + String.join("; ", bad.subList(0, Math.min(3, bad.size())))),
                all.isEmpty() ? "BLOCKED" : (bad.isEmpty() ? "PASS" : "FAIL"),
                all.isEmpty() ? AUTOMATION + "no records were read; check the locators" : (bad.isEmpty() ? "" : REVIEW + "a record lacks a part; check on the screen"));

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (String k : new String[]{"Not run yet", "Under 1 s", "1 to 2 s", "Over 2 s", "Server errors"}) byStatus.put(k, 0);
        for (Record r : all) {
            String s = r.status.toLowerCase(Locale.ROOT);
            String k = s.startsWith("not run") ? "Not run yet" : s.startsWith("under") ? "Under 1 s" : s.startsWith("1 to") ? "1 to 2 s" : s.startsWith("over") ? "Over 2 s" : "Server errors";
            byStatus.merge(k, 1, Integer::sum);
        }
        boolean same = true;
        StringBuilder diff = new StringBuilder();
        for (Map.Entry<String, Integer> e : byStatus.entrySet()) if (!e.getValue().equals(t.get(e.getKey()))) { same = false; diff.append(e.getKey()).append(": tile ").append(t.get(e.getKey())).append(", records ").append(e.getValue()).append("; "); }
        row("Tiles match the records", "Count the records by status and compare with each result tile", "Each tile equals the number of records with that status",
                tilesText(t) + " / records: " + byStatus, all.isEmpty() ? "BLOCKED" : (same ? "PASS" : "FAIL"),
                all.isEmpty() ? AUTOMATION + "no records were read" : (same ? "" : DEFECT + "the tiles and the records disagree: " + diff));
    }

    private void moduleFilter() {
        List<String> mods = sp.moduleOptions();
        row("All modules is the default", "Read the Module box when the screen opens", "It shows All modules (no module chosen)",
                "Placeholder \"" + sp.modulePlaceholder() + "\"; chosen module: " + (sp.moduleValue().isEmpty() ? "none" : sp.moduleValue()),
                sp.modulePlaceholder().equalsIgnoreCase("All modules") && sp.moduleValue().isEmpty() ? "PASS" : "FAIL", "");
        int total = sp.tiles().get("Screens");
        int expectedMods = Integer.getInteger("screenhealth.modules", 14);
        row("Module list", "Open the Module list and close it without choosing", "All " + expectedMods + " modules seen on 22 Dec 2026 are offered",
                mods.isEmpty() ? "No options read" : mods.size() + " modules: " + String.join(", ", mods),
                mods.isEmpty() ? "FAIL" : (mods.size() == expectedMods ? "PASS" : "MANUAL"),
                mods.isEmpty() ? AUTOMATION + "options could not be read" : (mods.size() == expectedMods ? "" : REVIEW + "the number of modules differs from " + expectedMods + "; modules may have been added or removed (set -Dscreenhealth.modules to the new number)"));
        int sum = 0;
        List<String> wrong = new ArrayList<>();
        int worked = 0;
        for (String m : mods) {
            if (!sp.chooseModule(m)) { wrong.add(m + ": could not be chosen"); continue; }
            worked++;
            List<Record> r = sp.records();
            sum += r.size();
            long off = r.stream().filter(x -> !x.path.startsWith(m)).count();
            if (r.isEmpty() || off > 0 || sp.runButtonCount() != r.size() || !sp.runButtonText().startsWith("Run shown"))
                wrong.add(m + ": " + r.size() + " listed, " + off + " from another module, button \"" + sp.runButtonText() + "\"");
        }
        row("Choosing a module", "Choose each module in turn", "Only screens of that module are listed and the run button says Run shown with that number",
                worked + " of " + mods.size() + " modules chosen; " + (wrong.isEmpty() ? "each listed only its own screens" : String.join("; ", wrong.subList(0, Math.min(3, wrong.size())))),
                mods.isEmpty() ? "BLOCKED" : (wrong.isEmpty() ? "PASS" : "FAIL"), wrong.isEmpty() ? "" : REVIEW + "check the module on the screen");
        boolean cleared = sp.clearModule();
        int back = sp.recordCount();
        row("Clearing the module", "Remove the chosen module", "All screens are listed again and the button says Run all",
                "Records " + back + " of " + total + "; button \"" + sp.runButtonText() + "\"", cleared && back == total && sp.runButtonText().startsWith("Run all") ? "PASS" : "FAIL",
                cleared ? "" : AUTOMATION + "the module could not be cleared; later checks may be affected");
    }

    private void searchBox() {
        List<Record> all = sp.records();
        if (all.isEmpty()) {
            notTested("Search", "Type a screen name in the search box", "Matching screens are listed", "no records were read, so there is nothing to search for");
            return;
        }
        int total = sp.tiles().get("Screens");
        String full = all.get(0).name;
        sp.search(full);
        List<Record> hit = sp.records();
        boolean ok = !hit.isEmpty() && hit.stream().anyMatch(r -> r.name.equals(full)) && hit.stream().allMatch(r -> matches(r, full));
        row("Search by the complete screen name", "Type the full name of the first screen ('" + full + "')", "That screen is listed, and only screens that match",
                hit.size() + " records listed; run button \"" + sp.runButtonText() + "\"", ok && sp.runButtonCount() == hit.size() ? "PASS" : "FAIL", ok ? "" : REVIEW + "the screen was not listed, or a record that does not match was listed");
        String part = full.length() > 4 ? full.substring(0, Math.min(5, full.length())).trim() : full;
        sp.search(part);
        List<Record> partial = sp.records();
        boolean partOk = partial.size() >= hit.size() && !partial.isEmpty() && partial.stream().allMatch(r -> matches(r, part));
        row("Search by part of the name", "Type the first letters of that name ('" + part + "')", "The screen and every other screen that contains those letters are listed",
                partial.size() + " records listed (the full name gave " + hit.size() + ")", partOk ? "PASS" : "FAIL", partOk ? "" : REVIEW + "fewer screens than the full name, or one that does not match");
        sp.search(full.toUpperCase(Locale.ROOT));
        int upper = sp.recordCount();
        sp.search(full.toLowerCase(Locale.ROOT));
        int lower = sp.recordCount();
        row("Search with capital and small letters", "Type the same name in capitals, then in small letters", "The same screens are listed as for the normal spelling",
                "Capitals " + upper + ", small letters " + lower + ", normal " + hit.size(), upper == hit.size() && lower == hit.size() ? "PASS" : "MANUAL",
                upper == hit.size() && lower == hit.size() ? "" : REVIEW + "the search may be case sensitive; confirm it is intended");
        sp.search("zzzqxnomatch");
        boolean empty = sp.recordCount() == 0 && sp.emptyMessageShown();
        row("Search with no match", "Type a word that matches no screen", "\"" + ScreenHealthPage.EMPTY + "\" is shown and the run button shows 0",
                "Records " + sp.recordCount() + "; message " + (sp.emptyMessageShown() ? "shown" : "not shown") + "; button \"" + sp.runButtonText() + "\"",
                empty && sp.runButtonCount() == 0 ? "PASS" : "FAIL", empty ? "" : REVIEW + "the empty message differs from the one seen on 22 Dec 2026");
        sp.clearSearch();
        int back = sp.recordCount();
        row("Clearing the search", "Empty the search box", "All screens are listed again", "Records " + back + " of " + total, back == total ? "PASS" : "FAIL", "");

        // Module and search together
        List<String> mods = sp.moduleOptions();
        if (mods.isEmpty()) {
            notTested("Module and search together", "Choose a module and type a screen name", "Only matching screens of that module are listed", "the module list could not be read");
            return;
        }
        String mod = mods.contains(RUN_MODULE) ? RUN_MODULE : mods.get(0);
        sp.chooseModule(mod);
        List<Record> inMod = sp.records();
        if (inMod.isEmpty()) { sp.clearModule(); return; }
        String own = inMod.get(0).name;
        sp.search(own);
        List<Record> both = sp.records();
        boolean bothOk = !both.isEmpty() && both.stream().allMatch(r -> r.path.startsWith(mod) && matches(r, own));
        row("Module and search together", "Choose '" + mod + "' and type the name of one of its screens ('" + own + "')", "Only screens of that module that match the name are listed",
                both.size() + " records listed; button \"" + sp.runButtonText() + "\"", bothOk && sp.runButtonCount() == both.size() ? "PASS" : "FAIL", bothOk ? "" : REVIEW + "a record from another module, or one that does not match, was listed");
        sp.clearSearch();
        sp.clearModule();
        Record other = null;
        for (Record r : sp.records()) if (!r.path.startsWith(mod)) { other = r; break; }
        if (other != null) {
            final String otherName = other.name;
            sp.chooseModule(mod);
            sp.search(otherName);
            List<Record> cross = sp.records();
            boolean crossOk = cross.stream().allMatch(r -> r.path.startsWith(mod));
            row("Module limits the search", "Choose '" + mod + "' and type the name of a screen of another module ('" + otherName + "')", "Screens of other modules are not listed",
                    cross.size() + " records listed, all from " + mod + ": " + (crossOk ? "yes" : "no"), crossOk ? "PASS" : "FAIL", crossOk ? "" : DEFECT + "a screen of another module was listed under the module filter");
            sp.clearSearch();
            sp.clearModule();
        }
    }

    private static boolean matches(Record r, String text) {
        String s = text.toLowerCase(Locale.ROOT);
        return r.name.toLowerCase(Locale.ROOT).contains(s) || r.path.toLowerCase(Locale.ROOT).contains(s);
    }

    /** Excel and CSV: only the download is checked (file name, size, format); nothing in the application is changed. */
    private void exportChecks() {
        java.nio.file.Path dir = Paths.get("test-output", "screen-health-downloads");
        for (String b : new String[]{"Excel", "CSV"}) {
            if (!sp.actionShown(b) || !sp.actionEnabled(b)) {
                row(b + " export", "Click " + b, "A file with the results is downloaded", b + " is " + (sp.actionShown(b) ? "disabled" : "not shown") + " after the check was run",
                        "BLOCKED", REVIEW + "the button could not be used, so no download was tried");
                continue;
            }
            ScreenHealthPage.Download d = sp.export(b, dir, 30000);
            if (d == null) {
                row(b + " export", "Click " + b + " after a screen has been run", "A file with the results is downloaded", "No download started within 30 seconds",
                        "BLOCKED", AUTOMATION + "the file was not offered as a browser download; check by hand whether the button works");
                continue;
            }
            String name = d.fileName.toLowerCase(Locale.ROOT);
            boolean formatOk = b.equals("Excel") ? (name.endsWith(".xlsx") || name.endsWith(".xls")) && d.start.startsWith("PK") || name.endsWith(".xls") : name.endsWith(".csv");
            boolean hasScreen = b.equals("CSV") && d.start.toLowerCase(Locale.ROOT).contains("screen");
            boolean ok = d.size > 0 && formatOk;
            row(b + " export", "Click " + b + " after a screen has been run", "A " + (b.equals("Excel") ? ".xlsx" : ".csv") + " file is downloaded and is not empty",
                    "File " + d.fileName + ", " + d.size + " bytes" + (b.equals("CSV") ? "; starts: " + (d.start.length() > 120 ? d.start.substring(0, 120) : d.start) + " (mentions Screen: " + (hasScreen ? "yes" : "no") + ")" : "")
                            + "; saved in " + d.saved,
                    ok ? "PASS" : "FAIL", ok ? "" : REVIEW + "the file is empty or not in the expected format");
        }
    }

    private void tileFilters() {
        Map<String, Integer> t = sp.tiles();
        List<String> wrong = new ArrayList<>();
        for (String label : ScreenHealthPage.TILES) {
            if (!sp.clickTile(label)) { wrong.add(label + ": could not be clicked"); continue; }
            int n = sp.recordCount();
            int want = t.get(label);
            boolean zero = want == 0;
            boolean count = n == want;
            boolean emptyOk = !zero || sp.emptyMessageShown();
            boolean statusOk = true;
            String key = label.equals("Under 1 s") || label.equals("1 to 2 s") || label.equals("Over 2 s") ? label : label.equals("Not run yet") ? "not run" : "";
            if (!key.isEmpty()) for (Record r : sp.records()) if (!r.status.toLowerCase(Locale.ROOT).startsWith(key.toLowerCase(Locale.ROOT))) statusOk = false;
            if (!count || !emptyOk || !statusOk) wrong.add(label + ": tile " + want + ", listed " + n + (emptyOk ? "" : ", no empty message") + (statusOk ? "" : ", wrong status shown"));
        }
        sp.clickTile("Screens");
        row("Result tiles filter the list", "Click each result tile in turn", "Only screens with that result are listed (as many as the tile says); the empty message shows when the tile is 0",
                wrong.isEmpty() ? "All six tiles listed exactly the screens they count" : String.join("; ", wrong), wrong.isEmpty() ? "PASS" : "FAIL",
                wrong.isEmpty() ? "" : DEFECT + "a tile and the list it opens disagree");
        row("Returning to all screens", "Click the Screens tile", "All screens are listed", "Records " + sp.recordCount() + " of " + t.get("Screens"),
                sp.recordCount() == t.get("Screens") ? "PASS" : "FAIL", "");
    }

    private void runOneScreen() {
        boolean mod = sp.chooseModule(RUN_MODULE);
        sp.search(RUN_SCREEN);
        Record before = sp.record(RUN_SCREEN);
        if (!mod || before == null || sp.recordCount() != 1) {
            bandRowStatus = "BLOCKED";
            String why = !mod ? "the module '" + RUN_MODULE + "' is not in the list" : (before == null ? "'" + RUN_SCREEN + "' was not found" : "more than one screen matched");
            row("Run the check of one screen", "Choose module '" + RUN_MODULE + "', search '" + RUN_SCREEN + "' and click its Run button", "The screen is opened and timed",
                    "Not run: " + why, "BLOCKED", AUTOMATION + "set -Dscreenhealth.module and -Dscreenhealth.screen to a screen that exists");
            sp.clearSearch(); sp.clearModule();
            return;
        }
        Map<String, Integer> t0 = sp.tiles();
        boolean ran = sp.runOne(RUN_SCREEN, 90000);
        Record r1 = sp.record(RUN_SCREEN);
        Map<String, Integer> t1 = sp.tiles();
        double ms = r1 == null ? Double.NaN : ScreenHealthPage.toMs(r1.time);
        boolean timeOk = !Double.isNaN(ms);
        boolean apiOk = r1 != null && r1.apiCalls.matches("\\d+");
        boolean slowOk = r1 != null && r1.slowest.contains("/api/") && r1.slowest.toLowerCase(Locale.ROOT).contains("ms");
        boolean stampOk = r1 != null && r1.stamp.matches("\\d{1,2} [A-Za-z]{3},? \\d{1,2}:\\d{2}.*");
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH));
        boolean stampToday = stampOk && r1.stamp.toLowerCase(Locale.ROOT).startsWith(today.toLowerCase(Locale.ROOT));
        String band = timeOk ? ScreenHealthPage.bandOf(ms) : "";
        boolean serverError = r1 != null && !r1.notRun() && !r1.status.toLowerCase(Locale.ROOT).matches("^(under 1 s|1 to 2 s|over 2 s).*");
        boolean bandOk = r1 != null && (r1.status.equalsIgnoreCase(band) || serverError);
        runEvidence = r1 == null ? "not read" : r1.time + ", " + r1.apiCalls + " API calls, slowest " + r1.slowest + ", status " + r1.status + ", at " + r1.stamp;
        row("Run the check of one screen", "Choose module '" + RUN_MODULE + "', search '" + RUN_SCREEN + "' and click its Run button", "The screen is opened and timed; time, API calls, slowest call, status and the time of the run are shown",
                ran && r1 != null ? "Time " + r1.time + "; change " + r1.change + "; API calls " + r1.apiCalls + "; slowest " + r1.slowest + "; status " + r1.status + "; run at " + r1.stamp
                        : "The check did not finish within 90 seconds",
                ran && timeOk && apiOk && slowOk && stampOk ? "PASS" : "FAIL",
                !ran ? AUTOMATION + "the result did not appear; check the screenshot (or the screen was slower than 90 s, which would itself be worth reporting)" : (timeOk && apiOk && slowOk && stampOk ? "" : REVIEW + "a result field is missing or in a new format"));
        row("The run is stamped with today's date and time", "Read the date and time shown under the status", "Today's date and the time of the run",
                r1 == null ? "no result" : "Stamp \"" + r1.stamp + "\"; today is " + today, !ran || r1 == null ? "BLOCKED" : (stampToday ? "PASS" : "MANUAL"),
                stampToday || !ran ? "" : REVIEW + "the date differs from this computer's date; the application may use another time zone");

        boolean sameStatus = ran && r1 != null && bandOk;
        bandRowStatus = !ran || !timeOk ? "BLOCKED" : (sameStatus ? "PASS" : "FAIL");
        row("Status follows the measured time", "Compare the time with the status band", "Under 1 s, 1 to 2 s or Over 2 s as the time says (or a server error)",
                timeOk ? r1.time + " -> status \"" + r1.status + "\" (expected \"" + band + "\")" : "no time to compare", !timeOk ? "BLOCKED" : (bandOk ? "PASS" : "FAIL"),
                !timeOk ? AUTOMATION + "no time was read" : (bandOk ? "" : DEFECT + "the status does not match the time on the same record"));

        boolean wasNotRun = before.notRun();
        String bandKey = serverError ? "Server errors" : band;
        boolean tilesOk = t1.get("Screens").equals(t0.get("Screens"))
                && (!wasNotRun || t1.get("Not run yet") == t0.get("Not run yet") - 1)
                && (!wasNotRun || t1.get(bandKey) == t0.get(bandKey) + 1);
        row("Tiles move with the result", "Compare the tiles before and after the run", "Not run yet goes down by one and the matching band goes up by one; Screens stays the same",
                "Before: " + tilesText(t0) + "; after: " + tilesText(t1), !ran ? "BLOCKED" : (!wasNotRun ? "MANUAL" : (tilesOk ? "PASS" : "FAIL")),
                !wasNotRun ? REVIEW + "the screen already had a result, so the move of Not run yet cannot be checked" : (tilesOk ? "" : DEFECT + "the tiles did not follow the new result"));
        if (!tilesOk && wasNotRun && ran) bandRowStatus = "FAIL";

        boolean ran2 = ran && sp.runOne(RUN_SCREEN, 90000);
        Record r2 = sp.record(RUN_SCREEN);
        double ms2 = r2 == null ? Double.NaN : ScreenHealthPage.toMs(r2.time);
        double shown = r2 == null ? Double.NaN : ScreenHealthPage.toMs(r2.change);
        boolean calc = !Double.isNaN(ms2) && !Double.isNaN(ms) && !Double.isNaN(shown) && Math.abs((ms2 - ms) - shown) <= 30;
        row("Run it again: Change shows the difference", "Click Run on the same screen again", "Change shows how much slower (+) or faster (-) this run was than the one before",
                ran2 && r2 != null ? "First " + (r1 == null ? "?" : r1.time) + ", second " + r2.time + ", change shown " + r2.change : "The second run did not finish",
                !ran2 ? "BLOCKED" : (calc ? "PASS" : "FAIL"), !ran2 ? AUTOMATION + "second result did not appear" : (calc ? "" : REVIEW + "the change differs from the two times by more than 30 ms (times are rounded to 10 ms); check the screen"));
        runEvidence = (r1 == null ? "?" : r1.time) + " then " + (r2 == null ? "?" : r2.time) + " (change " + (r2 == null ? "?" : r2.change) + "), status " + (r2 == null ? "?" : r2.status);
        actionStates += "; after the run - " + states();
        sp.clearSearch();
        sp.clearModule();
    }

    private void scrolling() {
        sp.clickTile("Screens");
        sp.scrollToBottom();
        boolean last = sp.lastRecordVisible();
        sp.scrollToTop();
        boolean top = sp.headingInView();
        row("Scrolling the list", "Scroll to the bottom of the list and back to the top", "The last screen can be reached and the heading is visible again at the top",
                "Last record visible at the bottom: " + (last ? "yes" : "no") + "; heading visible at the top: " + (top ? "yes" : "no") + "; records: " + sp.recordCount(),
                last && top ? "PASS" : "FAIL", last && top ? "" : AUTOMATION + "scrolling did not move the page; confirm by hand");
    }
}
