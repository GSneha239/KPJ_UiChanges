package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.ListingDefaultsPage;
import com.kpj.pages.SystemConfiguration_page.ListingDefaultsPage.ColumnRow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * System Configuration &gt; <b>Listing Screen Defaults</b> ({@code /config/listing-defaults}) - read-only test. Report:
 * {@code test-output/reports/SystemConfiguration_Listing Screen Defaults.html} (template layout, with Known Defects and Developer Findings;
 * rows carry no numbers).
 *
 * <p>The screen lets an administrator choose, for one listing screen at one hospital, the Old layout or a New layout with chosen
 * columns (visible, pinned, order). When it was inspected on 22 Dec 2026 (user Poovin) the layout choice, every column tick box and
 * every Move button were switched off, and there is no Save, Cancel or Reset button. So nothing on it can be changed by this user
 * and the run only reads: it opens the screen, reads the screen list, picks screens (this only fills the form, nothing is saved),
 * compares the columns shown with the columns the server returned, and checks the switched-off controls. Anything that would
 * change hospital configuration (New layout, hide or pin a column, reorder, save) is reported as NOT TESTED with the reason,
 * and the run checks that no write request was sent. No Excel workbook exists for this screen; the scenarios come from the live screen.</p>
 *
 * <p>Wording: <i>Automation issue</i> = the test could not find or operate a control. <i>Needs review</i> = the screen differed
 * from what was seen when it was inspected, or looks wrong but needs the owner to confirm. <i>Application defect</i> only where the
 * screen contradicts itself.</p>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.</p>
 * <p>Options: {@code -Dlisting.screen="Module - Screen"} (default "Ancillary Services - Fleet Requisition"),
 * {@code -Dlisting.screen2="Module - Screen"} (default "Ancillary Services - Ambulance Booking").</p>
 */
public class ListingDefaults extends DevHisBase {

    public ListingDefaults() {
        super("SystemConfiguration_Listing Screen Defaults");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "SystemConfiguration_ListingDefaults");
    }

    public static void main(String[] args) {
        ListingDefaults t = new ListingDefaults();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private ListingDefaultsPage lp;
    private int fails = 0;
    private String placeholderStatus = "NOT RUN";
    private String placeholderEvidence = "not checked";
    private String switchedOffEvidence = "not checked";

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String DEFECT = "Application defect: ";
    private static final String PLACEHOLDER = "<Module> - <Screen>";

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

    private static String option(String prop, String def) {
        String v = System.getProperty(prop);
        return v == null || v.isBlank() ? def : v.trim();
    }

    private static boolean has(String hay, String word) { return hay != null && hay.toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT)); }

    @Override
    protected void body() {
        meta("System Configuration - Listing Screen Defaults", "System Configuration > Listing Screen Defaults",
                "Reads the Listing Screen Defaults screen: fields, screen list, columns of chosen screens, layout choice and the switched-off controls. Nothing is changed or saved.");
        useTemplateReport("System Configuration - Listing Screen Defaults");

        addKnownDefect("A sample entry \"" + PLACEHOLDER + "\" can be chosen as a listing screen",
                "On 22 Dec 2026 the first item in the Listing screen list read \"" + PLACEHOLDER + "\" and, when chosen, listed two columns named \"<Display Name 1>\" and \"<Display Name 2>\". "
                + "It looks like template text left in the data; the owner should confirm. This check reads the list again on every run.",
                "The Listing screen list has no entry made of template text", () -> placeholderStatus);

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

        lp = new ListingDefaultsPage(page);
        lp.watch();
        int startMark = lp.mark();

        boolean on = lp.navigateViaMenu();
        row("Open Listing Screen Defaults", "Side menu: System Configuration -> Listing Screen Defaults", "The Listing Screen Defaults screen is shown",
                on ? "Opened " + lp.currentScreen() : "Screen not reached; the app is on " + lp.currentScreen(),
                on ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the screen did not load; nothing else was run"); return; }

        screenLayout();
        fieldsAndDefaults();
        screenList();
        String s1 = option("listing.screen", "Ancillary Services - Fleet Requisition");
        String s2 = option("listing.screen2", "Ancillary Services - Ambulance Booking");
        columnsOf(s1);
        columnsOf(s2);
        layoutChoice();
        switchedOffControls();
        locationList();
        scrolling();

        notTested("Choosing New layout", "Click 'New layout'", "Users see the columns chosen below",
                "the layout choice is switched off for this user (nothing happened when it was clicked), and changing it would change what every user at the hospital sees");
        notTested("Hide or show a column, Show every column, Pin", "Untick or tick the column boxes", "The summary line and the grid follow",
                "every column box is switched off while Old layout is chosen; it could not be operated");
        notTested("Change column order", "Use Move up / Move down", "The column moves one place",
                "every Move button is switched off; reordering would also change a live hospital setting");
        notTested("Save, Cancel, Reset and unsaved-change warning", "Use the buttons that save or undo a change", "Changes are kept or undone",
                "the screen has no Save, Cancel or Reset button in this state, so nothing can be saved or undone");
        notTested("Required fields with nothing chosen", "Leave Listing screen or Location empty and try to continue", "A message says the field is required",
                "there is no button that submits the form, so no message can be triggered; the stars on both labels were checked instead");
        notTested("Different locations", "Choose another hospital in Location", "Columns shown follow the hospital",
                "the Location list holds only the logged-in hospital for this user");
        notTested("What users see on the real listing screen", "Open the listing screen as another user", "Old or new layout is applied",
                "needs a second user and a saved New layout; nothing was saved");

        addSummary("Location Name", lp.locationValue().isEmpty() ? "(not read)" : lp.locationValue());
        addSummary("Route", ListingDefaultsPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review or an application defect)");
        addSummary("Nothing was changed", "Server write requests during the run: " + lp.writesSince(startMark) + " (expected: none; choosing a screen only reads its columns).");
        addSummary("Developer Findings",
                "Layout choice, column boxes and Move buttons were switched off for user Poovin: " + switchedOffEvidence + ". "
                + "Template entry: " + placeholderEvidence + ". "
                + "The screen has no Save, Cancel or Reset button while everything is switched off, so it is not clear how an administrator would save a New layout; the owner should confirm which permission or state switches the controls on. "
                + "Locators: the dropdowns are found by their combobox role and 'dropdown trigger' buttons; the list has its own search box; the grid is read from table rows with 'Show ...', 'Pin ...' and 'Move ... up/down' controls.");
    }

    // ---------------------------------------------------------------------------------------------

    private void screenLayout() {
        String h = lp.heading(), d = lp.description();
        row("Screen title and description", "Read the heading and the line under it", "Heading 'Listing Screen Defaults' with a one-line description",
                "Heading: " + (h.isEmpty() ? "not found" : h) + "; description: " + (d.isEmpty() ? "not found" : d),
                ListingDefaultsPage.HEADING.equals(h) && !d.isEmpty() ? "PASS" : "FAIL", h.isEmpty() ? AUTOMATION + "heading not found" : "");
        boolean screenCard = lp.cardShown("Screen"), colCard = lp.cardShown("Columns");
        row("Sections on the screen", "Look for the Screen and Columns sections", "Both sections are shown",
                "Screen: " + (screenCard ? "shown" : "NOT shown") + "; Columns: " + (colCard ? "shown" : "NOT shown"),
                screenCard && colCard ? "PASS" : "FAIL", "");
    }

    private void fieldsAndDefaults() {
        String ls = lp.label("Listing screen"), lo = lp.label("Location");
        row("Required fields are marked", "Read the labels of Listing screen and Location", "Both labels end with a star",
                "Labels: '" + ls + "' and '" + lo + "'", ls.endsWith("*") && lo.endsWith("*") ? "PASS" : "FAIL", ls.isEmpty() || lo.isEmpty() ? AUTOMATION + "a label was not found" : "");
        String screen = lp.screenValue(), loc = lp.locationValue();
        boolean blank = screen.isEmpty() || has(screen, "Select a screen");
        row("Opening state", "Look at the fields when the screen opens", "Hospital is filled in; no listing screen is chosen yet",
                "Listing screen: " + (screen.isEmpty() ? "empty" : screen) + "; Location: " + (loc.isEmpty() ? "empty" : loc)
                        + "; Old layout: " + (lp.layoutSelected(ListingDefaultsPage.OLD_LAYOUT) ? "selected" : "not selected")
                        + "; columns line: " + (lp.columnsSummary().isEmpty() ? "none" : lp.columnsSummary()),
                blank && !loc.isEmpty() ? "PASS" : "MANUAL", blank && !loc.isEmpty() ? "" : REVIEW + "the opening state differs from what was seen on 22 Dec 2026");
    }

    private void screenList() {
        List<String> api = lp.apiScreenTitles();
        boolean opened = lp.openDropdown(0);
        boolean search = lp.dropdownHasSearch();
        boolean searchOk = false;
        String fleetRes = "not searched", noneRes = "not searched";
        if (opened && search) {
            lp.searchOptions("Fleet");
            List<String> r = lp.visibleOptions();
            searchOk = r.stream().anyMatch(o -> o.contains("Fleet Requisition"));
            fleetRes = r.size() + " shown, " + (searchOk ? "includes Fleet Requisition" : "Fleet Requisition missing");
            lp.searchOptions("zzzzqqqq");
            List<String> n = lp.visibleOptions();
            noneRes = n.isEmpty() ? "no options" + (lp.emptyMessage().isEmpty() ? "" : " (" + lp.emptyMessage() + ")") : n.size() + " option(s) shown";
            row("Searching the screen list", "Open Listing screen, type 'Fleet', then a text that matches nothing", "Matching screens appear; no match shows no options",
                    "'Fleet': " + fleetRes + "; no match: " + noneRes, searchOk && n.isEmpty() ? "PASS" : "FAIL", searchOk ? "" : REVIEW + "the search result differs from what was seen");
        } else {
            row("Searching the screen list", "Open Listing screen and use its search box", "The list opens with a search box",
                    "Opened: " + opened + "; search box: " + search, "FAIL", AUTOMATION + "the dropdown or its search box was not found");
        }
        lp.closeDropdown();

        long badFormat = api.stream().filter(t -> !t.equals(PLACEHOLDER) && !t.matches("^[^-]+ - .+$")).count();
        boolean sorted = true;
        List<String> real = new ArrayList<>();
        for (String t : api) if (!t.equals(PLACEHOLDER)) real.add(t);
        for (int i = 1; i < real.size(); i++) if (real.get(i - 1).compareToIgnoreCase(real.get(i)) > 0) { sorted = false; break; }
        long dup = real.stream().distinct().count();
        row("Screen list contents", "Read every screen the list offers", "Each entry reads 'Module - Screen', no repeats, in order",
                api.size() + " entries; wrong format: " + badFormat + "; repeated: " + (real.size() - dup) + "; in order: " + (sorted ? "yes" : "no"),
                api.isEmpty() ? "FAIL" : (badFormat == 0 && real.size() == dup && sorted ? "PASS" : "MANUAL"),
                api.isEmpty() ? AUTOMATION + "the list could not be read" : (badFormat == 0 && real.size() == dup && sorted ? "" : REVIEW + "the list differs from what was seen"));

        boolean hasPlaceholder = api.contains(PLACEHOLDER);
        placeholderEvidence = hasPlaceholder ? "the list contains \"" + PLACEHOLDER + "\"" : "no template entry found in the list";
        placeholderStatus = api.isEmpty() ? "NOT RUN" : (hasPlaceholder ? "MANUAL" : "PASS");
        row("No sample entry in the screen list", "Look for entries made of template text such as <Module> - <Screen>", "Every entry is a real screen",
                hasPlaceholder ? "An entry reads \"" + PLACEHOLDER + "\" and can be chosen" : "No template entry found",
                api.isEmpty() ? "FAIL" : (hasPlaceholder ? "MANUAL" : "PASS"),
                hasPlaceholder ? REVIEW + "looks like template text left in the data; listed under Known Defects for the owner to confirm" : "");
    }

    private void columnsOf(String title) {
        boolean chosen = lp.selectScreen(title);
        if (!chosen) {
            row("Columns of " + title, "Choose '" + title + "' in Listing screen", "The columns of that screen are listed",
                    "The screen could not be chosen; field shows '" + lp.screenValue() + "'", "FAIL", AUTOMATION + "the option was not found or not clickable");
            lp.closeDropdown();
            return;
        }
        List<ColumnRow> rows = lp.columnRows();
        List<String> api = lp.apiColumns(title);
        int[] c = lp.columnsCount();
        long visible = rows.stream().filter(r -> r.visible).count();
        boolean sequential = true;
        for (int i = 0; i < rows.size(); i++) if (!String.valueOf(i + 1).equals(rows.get(i).number)) sequential = false;
        List<String> shown = new ArrayList<>(), server = new ArrayList<>();
        for (ColumnRow r : rows) shown.add(r.name);
        for (String a : api) server.add(a.split("\\|")[0]);
        boolean same = !rows.isEmpty() && shown.equals(server);
        row("Columns of " + title, "Choose '" + title + "' and read the Columns grid", "Grid lists the screen's columns; the line above says how many are visible",
                rows.size() + " columns: " + String.join(", ", shown) + "; line: " + (lp.columnsSummary().isEmpty() ? "none" : lp.columnsSummary()),
                !rows.isEmpty() && c[0] == visible && c[1] == rows.size() ? "PASS" : (rows.isEmpty() ? "FAIL" : "MANUAL"),
                rows.isEmpty() ? AUTOMATION + "no rows were read" : (c[0] == visible && c[1] == rows.size() ? "" : DEFECT + "the visible/total line does not match the grid"));
        row("Columns match the server for " + title, "Compare the grid with the column settings the server returned", "Same columns in the same order; numbered 1 to N",
                "Server: " + server.size() + " columns" + (same ? ", same order" : ", different from the grid") + "; numbered in order: " + (sequential ? "yes" : "no"),
                api.isEmpty() ? "FAIL" : (same && sequential ? "PASS" : "FAIL"), api.isEmpty() ? AUTOMATION + "the server call could not be read" : (same && sequential ? "" : DEFECT + "the grid and the stored settings disagree"));
        boolean unsaved = api.stream().allMatch(a -> a.endsWith("|false"));
        row("Old layout is the starting point for " + title, "Check the layout and whether any setting was saved", "Old layout selected when nothing is saved",
                "Old layout: " + (lp.layoutSelected(ListingDefaultsPage.OLD_LAYOUT) ? "selected" : "not selected") + "; saved settings on the server: " + (unsaved ? "none" : "some"),
                lp.layoutSelected(ListingDefaultsPage.OLD_LAYOUT) == unsaved ? "PASS" : "MANUAL", lp.layoutSelected(ListingDefaultsPage.OLD_LAYOUT) == unsaved ? "" : REVIEW + "layout and saved settings do not agree; confirm with the owner");
    }

    private void layoutChoice() {
        boolean o = lp.layoutShown(ListingDefaultsPage.OLD_LAYOUT), n = lp.layoutShown(ListingDefaultsPage.NEW_LAYOUT);
        row("Layout choices", "Look at the Layout choices", "Old layout and New layout, each with a one-line explanation",
                "Old: " + lp.layoutHelp(ListingDefaultsPage.OLD_LAYOUT) + "; New: " + lp.layoutHelp(ListingDefaultsPage.NEW_LAYOUT),
                o && n ? "PASS" : "FAIL", o && n ? "" : AUTOMATION + "a layout choice was not found");
        boolean oldOn = lp.layoutEnabled(ListingDefaultsPage.OLD_LAYOUT), newOn = lp.layoutEnabled(ListingDefaultsPage.NEW_LAYOUT);
        switchedOffEvidence = "Old layout " + (oldOn ? "enabled" : "disabled") + ", New layout " + (newOn ? "enabled" : "disabled");
        row("Layout choice can be changed", "Check whether the layout choices accept a click", "Both choices can be operated",
                switchedOffEvidence + "; Old layout selected: " + lp.layoutSelected(ListingDefaultsPage.OLD_LAYOUT),
                oldOn && newOn ? "PASS" : "MANUAL",
                oldOn && newOn ? "" : REVIEW + "both choices are switched off for this user, so a New layout cannot be chosen; confirm whether that is by permission or by design");
    }

    private void switchedOffControls() {
        List<ColumnRow> rows = lp.columnRows();
        long boxesOn = rows.stream().filter(r -> r.visibleEnabled).count() + rows.stream().filter(r -> r.pinEnabled).count();
        long moveOn = rows.stream().filter(r -> r.moveUpEnabled).count() + rows.stream().filter(r -> r.moveDownEnabled).count();
        boolean everyCol = lp.showEveryColumnShown();
        row("Column controls follow the layout", "Check the Show, Pin and Move controls while Old layout is chosen", "Switched off, since users see the screen as built",
                "Show every column: " + (everyCol ? (lp.showEveryColumnEnabled() ? "enabled" : "disabled") + ", " + (lp.showEveryColumnChecked() ? "ticked" : "not ticked") : "not found")
                        + "; Show/Pin boxes enabled: " + boxesOn + " of " + (rows.size() * 2) + "; Move buttons enabled: " + moveOn + " of " + (rows.size() * 2),
                boxesOn == 0 && moveOn == 0 && !lp.showEveryColumnEnabled() ? "PASS" : "MANUAL",
                boxesOn == 0 && moveOn == 0 ? "" : REVIEW + "controls are now on; new tests are needed for them");
        List<String> others = lp.otherButtons();
        row("No buttons that save or undo", "List the buttons on the screen", "Only the dropdown and Move buttons; no Save, Cancel or Reset",
                "Other buttons: " + (others.isEmpty() ? "none" : String.join(", ", others)) + "; Save/Cancel/Reset shown: " + lp.saveShown(),
                !lp.saveShown() ? "PASS" : "MANUAL", !lp.saveShown() ? "" : REVIEW + "the screen now has save controls; new tests are needed");
        List<String> heads = lp.columnHeaders();
        row("Grid headings", "Read the grid headings", "#, COLUMN, VISIBLE, PIN, ORDER",
                String.join(", ", heads), heads.size() == 5 && has(heads.get(1), "COLUMN") && has(heads.get(2), "VISIBLE") && has(heads.get(3), "PIN") && has(heads.get(4), "ORDER") ? "PASS" : "FAIL", "");
    }

    private void locationList() {
        boolean opened = lp.openDropdown(1);
        List<String> opts = lp.visibleOptions();
        lp.closeDropdown();
        String cur = lp.locationValue();
        row("Location list", "Open the Location dropdown", "The logged-in hospital is selected and listed",
                "Selected: " + cur + "; options: " + (opts.isEmpty() ? "none read" : String.join(", ", opts)),
                opened && !cur.isEmpty() && (opts.isEmpty() || opts.stream().anyMatch(x -> x.contains(cur))) ? "PASS" : (opened ? "MANUAL" : "FAIL"),
                opened ? "" : AUTOMATION + "the Location dropdown did not open");
    }

    private void scrolling() {
        lp.scrollToBottom();
        boolean cols = lp.cardShown("Columns");
        lp.scrollToTop();
        row("Scrolling", "Scroll to the bottom and back to the top", "Everything stays in place and the heading is shown again",
                "Columns section at bottom: " + (cols ? "shown" : "NOT shown") + "; heading after scrolling back: " + (lp.heading().isEmpty() ? "NOT shown" : "shown"),
                cols && !lp.heading().isEmpty() ? "PASS" : "FAIL", "");
    }
}
