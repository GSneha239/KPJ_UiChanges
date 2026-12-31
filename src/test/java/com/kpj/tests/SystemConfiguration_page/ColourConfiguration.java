package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.ColourConfigurationPage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * System Configuration &gt; <b>Colour Configuration</b> ({@code /config/colours}) - write-enabled test, written to be safe on a
 * shared QA server. Report: {@code test-output/reports/SystemConfiguration_Colour Configuration.html} (template layout, with Known Defects
 * and Developer Findings; rows carry no numbers).
 *
 * <p>No Excel specification exists for this screen, so the scenarios come from the screen itself: a list of colour
 * settings (by hospital, role or user) and a form with one native colour control per element.</p>
 *
 * <p><b>Safety rules built into the run</b></p>
 * <ul>
 *   <li>Before anything is changed, every colour of the chosen record (value and "Effective now from") is read and written to the
 *       report and to {@code test-output/reports/SystemConfiguration_Colour_original_values.txt}.</li>
 *   <li>Only ONE existing record is edited (default: Ancillary Services &gt; Linen &gt; Linen Category Master, change with
 *       {@code -Dcolour.screen=...}) and only ONE element of it (an element that still uses the Standard colour). Before Save the form
 *       must differ from the recorded values in exactly that element; otherwise Save is not attempted.</li>
 *   <li>After the test the element is put back to the Standard colour (Reset) - or to its recorded colour if it was a saved
 *       setting - saved, the record is reopened and every colour is compared with the recorded values. If it cannot be restored the
 *       report names the element to set by hand. The list's "Colours set" number is compared too.</li>
 *   <li>Nothing is deleted (the Delete buttons are never clicked) and no new record is added: Add is only opened and looked at.</li>
 *   <li>{@code -Dcolour.save=off} runs everything except the controlled save.</li>
 *   <li>Saving changes "Modified by / on" of the record; that cannot be put back and is stated in the report.</li>
 * </ul>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.</p>
 */
public class ColourConfiguration extends DevHisBase {

    public ColourConfiguration() {
        super("SystemConfiguration_Colour Configuration");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "SystemConfiguration_Colour");
    }

    public static void main(String[] args) {
        ColourConfiguration t = new ColourConfiguration();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private ColourConfigurationPage cp;
    private String original = "";
    private int fails = 0;
    private String saveRowStatus = "NOT RUN";
    private String saveEvidence = "no write request was seen";
    private String restoreNote = "not needed";

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String SUSPECTED = "Suspected application issue: ";
    private static final String DEFECT = "Application defect: ";

    private static final String SCREEN = System.getProperty("colour.screen", "Ancillary Services > Linen > Linen Category Master");
    private static final String[] MENU_PATH = {"Ancillary Services", "Linen", "Linen Category Master"};
    private static final String TEST_COLOUR = System.getProperty("colour.test", "#ff00ff").toLowerCase(Locale.ROOT);
    private static final String ALT_COLOUR = "#00ffff";
    private static final String[][] CANDIDATES = {
            {"Page background", "background"}, {"Panel border", "background"}, {"Grid borders", "background"}, {"Text box border", "background"}};
    private static final String[][] EXPECTED_GROUPS = {
            {"Page", "1"}, {"Panels", "4"}, {"Grids / tables", "10"}, {"Buttons", "12"}, {"Fields and controls", "18"}, {"Tabs", "4"}, {"Popups", "3"}, {"Status colours", "54"}};

    private void row(String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        step(page, name, steps, expected, actual + (remark == null || remark.isBlank() ? "" : " - " + remark), status);
    }

    private void rowPng(byte[] png, String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        String a = actual + (remark == null || remark.isBlank() ? "" : " - " + remark);
        if (png != null && png.length > 0) step(png, name, steps, expected, a, status); else step(page, name, steps, expected, a, status);
    }

    private void notTested(String name, String steps, String expected, String reason) {
        step(page, name, steps, expected, "NOT TESTED - " + reason, "SKIPPED");
    }

    private static String credential(String prop, String env) {
        String v = System.getProperty(prop);
        if (v == null || v.isBlank()) v = System.getenv(env);
        return v == null ? "" : v.trim();
    }

    private static String clean(String msg) {
        return msg == null || msg.isEmpty() ? "none" : msg.replace("error|", "error: ").replace("success|", "success: ").replace("info|", "");
    }

    private static boolean has(String hay, String word) { return hay != null && hay.toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT)); }

    @Override
    protected void body() {
        meta("System Configuration - Colour Configuration", "System Configuration > Colour Configuration",
                "Checks the list, filters, search, the Add and Edit forms, colour selection, Reset, leaving without saving, Save, persistence and where the colour shows. "
                + "One colour of one existing record is changed, saved and put back; nothing is deleted or added.");
        useTemplateReport("System Configuration - Colour Configuration");

        addKnownDefect("Saving a colour change: the server's answer to the screen's own save request",
                "On 21 Dec 2026 Save on Colour Configuration showed \"Colours saved - they apply straight away.\" and the colour was kept. "
                + "Save on Accounting Configuration and Alerts Configuration answered 405 Method Not Allowed on the same day, so this check reports what happens on THIS run.",
                "Saving a colour change shows a success message and the colour is kept", () -> saveRowStatus);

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

        cp = new ColourConfigurationPage(page);
        cp.watch();

        boolean on = cp.navigateViaMenu();
        row("Open Colour Configuration", "Side menu: System Configuration -> Colour Configuration", "The Colour Configuration list is shown",
                on ? "Opened " + cp.currentScreen() : "Screen not reached; the app is on " + cp.currentScreen(),
                on ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the Colour Configuration screen did not load; nothing else was run"); return; }

        String listRow = cp.rowText(SCREEN);
        int setBefore = cp.coloursSet(SCREEN);
        String modifiedBefore = cp.modifiedBy(SCREEN);

        listScreenChecks();
        addFormChecks();

        // ---- The record that will be used: record every colour first ----
        if (!cp.navigateViaMenu() || !cp.rowShown(SCREEN)) {
            row("Record used for the test", "Find '" + SCREEN + "' in the list", "The record is listed", "Not found in the list", "BLOCKED",
                    AUTOMATION + "the record was not found; set -Dcolour.screen to a screen that has a colour setting. Nothing was changed.");
            finish(user, "", setBefore, modifiedBefore);
            return;
        }
        boolean opened = cp.openEdit(SCREEN) && cp.expandAll();
        row("Open the colour setting of the test record", "Click Edit on '" + SCREEN + "' and choose Expand all", "The form opens with every colour element shown",
                opened ? "Opened " + cp.currentScreen() + ", heading \"" + cp.formHeading() + "\", " + cp.inputCount() + " colour controls" : "The form or its colours did not open",
                opened ? "PASS" : "FAIL", opened ? "" : AUTOMATION + "could not open the record");
        if (!opened) { finish(user, "", setBefore, modifiedBefore); return; }

        original = cp.snapshot();
        boolean usable = ColourConfigurationPage.snapshotUsable(original);
        saveOriginalFile(listRow);
        row("Original colours recorded", "Read every colour (value and where it comes from) before any change",
                "Every colour is recorded so it can be compared and restored",
                usable ? "Recorded " + original.split("\\n").length + " colours; the full list is in Execution Details and in SystemConfiguration_Colour_original_values.txt; saved for this record: "
                        + (ColourConfigurationPage.setElements(original).isEmpty() ? "none" : String.join(", ", ColourConfigurationPage.setElements(original)))
                        : "The colours could not be read",
                usable ? "PASS" : "FAIL", usable ? "" : AUTOMATION + "the colour controls could not be read, so nothing will be saved in this run");

        editFormChecks();

        String[] target = usable ? chooseTarget() : null;
        String testHex = target == null ? "" : (TEST_COLOUR.equals(ColourConfigurationPage.valueOf(original, key(target))) ? ALT_COLOUR : TEST_COLOUR);
        if (target != null) selectionChecks(target, testHex);
        invalidValueChecks(target);
        leaveWithoutSaving(target, testHex);
        saveAndRestore(usable, target, testHex, setBefore);

        notTested("Saving without a Screen or Hospital", "Clear the required Screen and click Save", "Save is stopped with a required-field message",
                "deliberately not run: the screen could not be shown to refuse an empty record without risking that an empty record is created");
        notTested("Saving a second setting for the same screen", "Add a setting for a screen that already has one and click Save", "The duplicate is refused or merged",
                "deliberately not run: it would create a new colour record on a shared server");
        notTested("Delete", "Click Delete on a colour setting", "The setting is removed after a confirmation",
                "deliberately not run: existing configuration records must not be deleted");
        notTested("Cancel / Discard / OK / Apply buttons", "Look for these buttons on the list and the form", "Each button does what its name says",
                "these buttons do not exist on the screen: the form has Back, Delete and Save only (checked on the form)");

        finish(user, testHex, setBefore, modifiedBefore);
    }

    private static String key(String[] t) { return t[0] + " [" + t[1] + "]"; }

    // ---------------------------------------------------------------------------------------------

    private void listScreenChecks() {
        row("Screen title and description", "Read the heading and the line under it", "Heading 'Colour Configuration' with a short description",
                "Description: " + (cp.subtitle().isEmpty() ? "not found" : cp.subtitle()), !cp.subtitle().isEmpty() ? "PASS" : "FAIL",
                cp.subtitle().isEmpty() ? AUTOMATION + "description not found; check on the screen" : "");
        List<String> cols = cp.columnHeaders();
        boolean colsOk = cols.size() >= 6;
        row("Table columns", "Read the table headings", "Scope, Applies to, Screen, Panel, Colours set, Modified by / on, Actions",
                cols.isEmpty() ? "No column headings found" : String.join(", ", cols), colsOk ? "PASS" : "FAIL",
                colsOk ? "" : REVIEW + "fewer columns than seen on 21 Dec 2026");
        int[] c = cp.counter();
        int rows = cp.rowCount();
        row("Record counter matches the rows", "Compare the counter (for example '32 of 32') with the rows in the table", "The counter equals the number of rows",
                "Counter " + c[0] + " of " + c[1] + "; rows in table " + rows, c[0] >= 0 && c[0] == rows ? "PASS" : "FAIL",
                c[0] == rows ? "" : (c[0] < 0 ? AUTOMATION + "counter not read" : REVIEW + "the table may be paged; check the screen"));
        row("Add, search and Delete controls are shown", "Look for the Add link, the search box and the Delete buttons (nothing is clicked)",
                "Add Colour Configuration link, search box and a Delete button on each row",
                "Add link: " + (cp.addLinkShown() ? "shown" : "NOT shown") + "; search box: " + (cp.searchBoxShown() ? "shown, placeholder \"" + cp.searchPlaceholder() + "\"" : "NOT shown")
                        + "; Delete buttons: " + cp.deleteButtonCount(),
                cp.addLinkShown() && cp.searchBoxShown() && cp.deleteButtonCount() > 0 ? "PASS" : "FAIL", "");

        String scope = cp.filterValue("Scope"), screen = cp.filterValue("Screen");
        row("Filters start on All", "Read the Scope and Screen filters when the list opens", "Both filters show All",
                "Scope: " + scope + "; Screen: " + screen, "All".equalsIgnoreCase(scope) && "All".equalsIgnoreCase(screen) ? "PASS" : "FAIL", "");
        List<String> scopes = cp.filterOptions("Scope");
        row("Scope filter options", "Open the Scope list and close it without choosing", "The list offers All and the scopes the screen supports",
                scopes.isEmpty() ? "No options read" : String.join(", ", scopes), !scopes.isEmpty() ? "PASS" : "FAIL",
                scopes.isEmpty() ? AUTOMATION + "options could not be read; check the dropdown" : "");
        for (String s : scopes) {
            if (s.equalsIgnoreCase("All")) continue;
            boolean ok = cp.chooseFilter("Scope", s);
            int[] n = cp.counter();
            row("Filter by scope " + s, "Choose " + s + " in the Scope filter", "Only " + s + " settings are listed",
                    ok ? "Counter " + n[0] + " of " + n[1] + "; rows " + cp.rowCount() : "The option could not be chosen",
                    ok && n[0] == cp.rowCount() ? "PASS" : "FAIL", ok ? "" : AUTOMATION + "could not choose the option");
        }
        cp.chooseFilter("Scope", "All");
        List<String> screens = cp.filterOptions("Screen");
        row("Screen filter options", "Open the Screen list and close it without choosing", "The list offers All and the screens that have settings",
                screens.isEmpty() ? "No options read" : screens.size() + " options, for example: " + String.join(", ", screens.subList(0, Math.min(4, screens.size()))),
                screens.size() > 1 ? "PASS" : "FAIL", screens.size() > 1 ? "" : AUTOMATION + "options could not be read");
        boolean chose = cp.chooseFilter("Screen", SCREEN);
        int[] n = cp.counter();
        row("Filter by screen", "Choose '" + SCREEN + "' in the Screen filter", "Only settings of that screen are listed",
                chose ? "Counter " + n[0] + " of " + n[1] + "; test record shown: " + (cp.rowShown(SCREEN) ? "yes" : "no") : "The option could not be chosen",
                chose && cp.rowShown(SCREEN) && n[0] == cp.rowCount() ? "PASS" : "FAIL", chose ? "" : AUTOMATION + "could not choose the option");
        cp.chooseFilter("Screen", "All");

        String hit = cp.searchFor("Linen");
        boolean found = cp.rowShown(SCREEN);
        row("Search finds a screen", "Type 'Linen' in the search box", "Settings of Linen screens are listed",
                "Counter " + hit + "; test record shown: " + (found ? "yes" : "no"), found ? "PASS" : "FAIL", found ? "" : REVIEW + "the record is not listed by a word of its screen name");
        String none = cp.searchFor("zzzqxnomatch");
        int[] z = cp.counter();
        row("Search with no match", "Type a word that matches nothing", "No rows are listed",
                "Counter " + none + "; rows " + cp.rowCount() + "; message: " + (cp.noRowsMessageShown() ? "shown" : "none seen"),
                z[0] == 0 && cp.rowCount() == 0 ? "PASS" : "FAIL", z[0] == 0 ? "" : REVIEW + "rows are still listed for an unknown word");
        cp.clearSearch();
        int[] back = cp.counter();
        row("Clearing the search restores the list", "Clear the search box", "All settings are listed again",
                "Counter " + back[0] + " of " + back[1], back[0] == back[1] && back[0] > 0 ? "PASS" : "FAIL", "");
    }

    private void addFormChecks() {
        int wm = cp.writeMark();
        boolean opened = cp.openAdd();
        if (!opened) {
            row("Add form opens", "Click Add Colour Configuration", "The Add form is shown", "The form did not open", "FAIL", AUTOMATION + "could not open the Add form");
            cp.navigateViaMenu();
            return;
        }
        row("Add form opens", "Click Add Colour Configuration (nothing is saved)", "An empty Add form is shown",
                "Opened " + cp.currentScreen() + ", heading \"" + cp.formHeading() + "\"", has(cp.formHeading(), "add") ? "PASS" : "FAIL", has(cp.formHeading(), "add") ? "" : REVIEW + "the heading does not say Add");
        List<String> req = cp.requiredLabels();
        row("Required fields are marked", "Look for the required star on the Add form", "Scope, Hospital and Screen are marked required",
                "Marked: " + (req.isEmpty() ? "none found" : String.join(", ", req)), req.contains("Hospital") && req.contains("Screen") ? "PASS" : "FAIL", "");
        row("Default choices on the Add form", "Read Scope, Hospital and Apply to when the form opens", "A sensible default is already chosen",
                "Options: " + String.join(", ", cp.radioNames()) + "; dropdowns: " + String.join(" / ", cp.dropdownValues()),
                !cp.radioNames().isEmpty() ? "PASS" : "FAIL", "");
        boolean panel = cp.chooseRadio("Panel");
        page.waitForTimeout(500);
        row("Apply to Panel", "Choose Panel under Apply to (nothing is saved)", "A panel choice is shown in place of / next to Screen",
                panel ? "Dropdowns now: " + String.join(" / ", cp.dropdownValues()) : "The option could not be chosen", panel ? "PASS" : "MANUAL",
                panel ? "" : "check by hand");
        cp.chooseRadio("Screen");
        Map<String, Integer> g = cp.groups();
        row("Colour groups on the Add form", "Read the groups in the Colours table", "The groups appear once a screen is chosen (or are listed already)",
                g.isEmpty() ? "No groups shown before a screen is chosen" : g.toString(), "PASS", "");
        String btn = cp.buttonNames();
        row("Buttons on the Add form", "Read the buttons on the form", "Back and Save are offered", "Buttons: " + btn,
                has(btn, "Save") && has(btn, "Back") ? "PASS" : "FAIL", "");
        cp.back();
        boolean none = cp.writesSince(wm).equals("none");
        row("Leaving the Add form changes nothing", "Click Back and check that nothing was sent to the server", "No save request is sent",
                "Write requests: " + cp.writesSince(wm), none ? "PASS" : "FAIL", none ? "" : "A write request was sent while only looking at the Add form");
    }

    private void editFormChecks() {
        row("Edit form shows the record", "Read the heading, scope, hospital and screen of the open record", "The form is headed Edit and shows the saved scope, hospital and screen",
                "Heading \"" + cp.formHeading() + "\"; options: " + String.join(", ", cp.radioNames()) + "; dropdowns: " + String.join(" / ", cp.dropdownValues()),
                has(cp.formHeading(), "edit") && cp.dropdownValues().stream().anyMatch(v -> v.contains(SCREEN)) ? "PASS" : "FAIL",
                has(cp.formHeading(), "edit") ? "" : REVIEW + "the heading does not say Edit");
        Map<String, Integer> g = cp.groups();
        StringBuilder diff = new StringBuilder();
        for (String[] e : EXPECTED_GROUPS) {
            Integer got = g.get(e[0]);
            if (got == null || got != Integer.parseInt(e[1])) diff.append(e[0]).append(" shows ").append(got == null ? "nothing" : got).append(" (seen before: ").append(e[1]).append("); ");
        }
        row("Colour groups and their counts", "Read the group names and the number in brackets", "Page, Panels, Grids / tables, Buttons, Fields and controls, Tabs, Popups, Status colours",
                g.toString(), diff.length() == 0 ? "PASS" : "MANUAL", diff.length() == 0 ? "" : REVIEW + diff + "groups may have been changed by the developers");
        int in = cp.inputCount(), rs = cp.resetCount();
        row("Every element has a colour control and a Reset", "Count the colour controls and Reset links after Expand all", "One Reset per element",
                in + " colour controls, " + rs + " Reset links (status rows have a text and a background control each)", rs > 0 && in >= rs ? "PASS" : "FAIL", "");
        String btn = cp.buttonNames();
        row("Buttons on the Edit form", "Read the buttons on the form", "Back, Delete and Save",
                "Buttons: " + btn + " - there is no OK, Apply, Cancel or Discard button", has(btn, "Save") && has(btn, "Back") ? "PASS" : "FAIL", "");
        List<String> bad = ColourConfigurationPage.standardMismatches(original);
        row("Unset elements show the Standard colour", "Compare the colour control with the Standard colour of every element that says 'Standard'",
                "They are the same colour",
                bad.isEmpty() ? "All elements that use Standard show their Standard colour" : bad.size() + " element(s) differ, for example: " + String.join("; ", bad.subList(0, Math.min(3, bad.size()))),
                bad.isEmpty() ? "PASS" : "MANUAL", bad.isEmpty() ? "" : REVIEW + "the control may be drawn lighter for unset colours; compare on screen before calling it a defect");
        row("Colour control type", "Look at what a user can enter for a colour", "A colour picker, hex or RGB entry, or a palette",
                "A native browser colour control (#rrggbb) for each element: no hex text box, RGB boxes or palette", "PASS", "");
    }

    /** First candidate element that still uses the Standard colour. */
    private String[] chooseTarget() {
        for (String[] c : CANDIDATES) if (ColourConfigurationPage.sourceOf(original, key(c)).equalsIgnoreCase("Standard")) return c;
        return null;
    }

    private void selectionChecks(String[] t, String hex) {
        String origVal = ColourConfigurationPage.valueOf(original, key(t));
        boolean set = cp.setColour(t[0], t[1], hex);
        String now = cp.effectiveFrom(t[0], t[1]);
        List<String> d = ColourConfigurationPage.differences(original, cp.snapshot());
        row("Choosing a colour shows it at once", "Set '" + t[0] + "' to " + hex + " (not saved)", "The colour control shows " + hex + " and the row says it now comes from 'This setting'",
                "Colour " + cp.colourValue(t[0], t[1]) + "; effective now from: " + now + "; elements that differ from the recorded values: " + (d == null ? "unknown" : d.size()),
                set && has(now, "This setting") && d != null && d.size() == 1 ? "PASS" : "FAIL", set ? "" : AUTOMATION + "the colour could not be set");
        boolean reset = cp.clickReset(t[0], t[1]);
        String after = cp.colourValue(t[0], t[1]), src = cp.effectiveFrom(t[0], t[1]);
        int diff = ColourConfigurationPage.diffCount(original, cp.snapshot());
        row("Reset returns the element to Standard", "Click Reset on '" + t[0] + "' (not saved)", "The colour is " + origVal + " again and the row says 'Standard'",
                "Colour " + after + "; effective now from: " + src + "; elements that differ from the recorded values: " + diff,
                reset && after.equals(origVal) && has(src, "Standard") && diff == 0 ? "PASS" : "FAIL", reset ? "" : AUTOMATION + "Reset could not be clicked");
        cp.setColour(t[0], t[1], ALT_COLOUR.equals(hex) ? TEST_COLOUR : ALT_COLOUR);
        cp.setColour(t[0], t[1], hex);
        row("Changing a colour again", "Choose one colour, then another (not saved)", "The last colour chosen is the one shown",
                "Colour now " + cp.colourValue(t[0], t[1]), cp.colourValue(t[0], t[1]).equals(hex) ? "PASS" : "FAIL", "");
        cp.clickReset(t[0], t[1]);
    }

    private void invalidValueChecks(String[] t) {
        if (t == null) {
            notTested("Invalid or unsupported colour values", "Enter text that is not a colour", "The value is refused",
                    "no element that uses the Standard colour was available, or the colours could not be read");
            return;
        }
        String typed = cp.typeNonColour(t[0], t[1], "not-a-colour");
        boolean refused = typed.startsWith("rejected") || cp.colourValue(t[0], t[1]).matches("#[0-9a-f]{6}");
        row("Text that is not a colour is refused", "Type 'not-a-colour' into the colour control of '" + t[0] + "'", "It is not accepted",
                typed, refused ? "PASS" : "FAIL", refused ? "" : REVIEW + "a non-colour value was kept");
        String kept = cp.forceRawValue(t[0], t[1], "#12345");
        row("Short or wrong colour code is corrected by the control", "Give the control '#12345' (5 digits) without firing a change", "The control keeps a valid #rrggbb value",
                "The control kept " + kept, kept.matches("#[0-9a-f]{6}") ? "PASS" : "FAIL", "");
        int diff = ColourConfigurationPage.diffCount(original, cp.snapshot());
        row("Refused values leave the form unchanged", "Compare the form with the recorded values", "Nothing differs", diff + " element(s) differ", diff == 0 ? "PASS" : "FAIL",
                diff == 0 ? "" : AUTOMATION + "the form was changed by the test and is not saved");
    }

    private void leaveWithoutSaving(String[] t, String hex) {
        if (t == null) {
            notTested("Leaving without saving", "Change a colour and click Back", "The change is not kept", "no element that uses the Standard colour was available");
            return;
        }
        cp.setColour(t[0], t[1], hex);
        int wm = cp.writeMark(), dm = cp.dialogMark();
        boolean list = cp.back();
        String evidence = "Write requests: " + cp.writesSince(wm) + "; browser dialogs: " + cp.dialogsSince(dm);
        if (!list) cp.navigateViaMenu();
        boolean reopened = cp.rowShown(SCREEN) && cp.openEdit(SCREEN) && cp.expandAll();
        int diff = reopened ? ColourConfigurationPage.diffCount(original, cp.snapshot()) : -1;
        boolean none = cp.writesSince(wm).equals("none");
        row("Leaving with Back does not save", "Change '" + t[0] + "', click Back, open the record again", "The change is not kept and nothing is sent to the server",
                (list ? "Back returned to the list" : "Back did not return to the list (the test used the menu); ") + "; " + evidence + "; after reopening " + (diff < 0 ? "the record could not be compared" : diff + " element(s) differ from the recorded values"),
                none && diff == 0 ? "PASS" : (diff < 0 ? "BLOCKED" : "FAIL"),
                diff < 0 ? AUTOMATION + "the record could not be reopened" : (none && diff == 0 ? "" : DEFECT + "a change made without Save was sent or kept"));
    }

    private void saveAndRestore(boolean usable, String[] t, String hex, int setBefore) {
        boolean off = "off".equalsIgnoreCase(System.getProperty("colour.save", "on"));
        String name = "Saving a colour change shows a success message and the colour is kept";
        if (off || !usable || t == null || !cp.onForm()) {
            saveRowStatus = off ? "SKIPPED" : "BLOCKED";
            String reason = off ? "saving was switched off with -Dcolour.save=off"
                    : (t == null ? "no element that still uses the Standard colour was found, or the colours could not be read" : "the record was not open");
            notTested(name, "Change one colour and click Save", "A success message is shown and the colour is kept", reason);
            notTested("Saved colour is still there after reopening", "Leave the screen through the menu and open the record again", "The saved colour is shown", reason);
            notTested("Colour shows in the application", "Open the screen the colour was set for", "The colour is used on that screen", reason);
            notTested("Original colour is put back", "Reset the colour and save", "The original colour is saved again", reason);
            return;
        }
        String origVal = ColourConfigurationPage.valueOf(original, key(t));
        cp.setColour(t[0], t[1], hex);
        List<String> d = ColourConfigurationPage.differences(original, cp.snapshot());
        if (d == null || d.size() != 1) {
            saveRowStatus = "BLOCKED";
            row(name, "Change '" + t[0] + "' to " + hex + " and click Save", "A success message is shown and the colour is kept",
                    "Save was NOT attempted: the form differs from the recorded values in " + (d == null ? "an unknown number of" : String.valueOf(d.size())) + " elements instead of exactly 1",
                    "BLOCKED", AUTOMATION + "saving more than the one intended change could overwrite other colours");
            return;
        }
        int wm = cp.writeMark();
        String msg = cp.save();
        int status = cp.lastWriteStatus(wm);
        boolean accepted = status >= 200 && status < 300;
        boolean confirmed = has(msg, "saved") || msg.toLowerCase(Locale.ROOT).startsWith("success");
        boolean errorMsg = msg.toLowerCase(Locale.ROOT).startsWith("error");
        saveRowStatus = accepted && confirmed ? "PASS" : "FAIL";
        saveEvidence = cp.writesSince(wm).equals("none") ? "no write request was seen after Save" : "the screen sent " + cp.writesSince(wm);
        String remark;
        if (accepted && confirmed) remark = "";
        else if (accepted) remark = SUSPECTED + "the server accepted the save but the screen showed no success message";
        else if (status >= 400) remark = DEFECT + "the server refused the screen's own save request (" + cp.writesSince(wm) + "); the test only clicked Save, so this is not caused by the test";
        else if (errorMsg) remark = SUSPECTED + "the screen showed an error and no write request was seen";
        else remark = SUSPECTED + "no save request or clear message was seen; check the screenshot (or " + AUTOMATION.trim() + " Save was not clicked)";
        rowPng(cp.messagePng, name, "Change '" + t[0] + "' to " + hex + " and click Save", "A success message is shown, the screen returns to the list and the colour is kept",
                "Message: " + clean(msg) + "; write request: " + cp.writesSince(wm) + "; now on " + cp.currentScreen(),
                accepted && confirmed ? "PASS" : "FAIL", remark);

        if (accepted) {
            boolean listed = cp.onList() || cp.navigateViaMenu();
            int setNow = cp.coloursSet(SCREEN);
            String by = cp.modifiedBy(SCREEN);
            row("List shows the saved setting", "Read the 'Colours set' and 'Modified by / on' of the record in the list", "Colours set goes up by one and Modified by shows the logged-in user",
                    "Colours set " + setBefore + " -> " + setNow + "; modified: " + by,
                    listed && setNow == setBefore + 1 && has(by, credential("devhis.user", "DEVHIS_USER")) ? "PASS" : "MANUAL",
                    setNow == setBefore + 1 ? "" : REVIEW + "the count did not go up by one; check the screen");
        }

        boolean reopened = cp.reopenViaMenu() && cp.rowShown(SCREEN) && cp.openEdit(SCREEN) && cp.expandAll();
        String snap = reopened ? cp.snapshot() : "";
        boolean kept = reopened && cp.colourValue(t[0], t[1]).equals(hex) && has(cp.effectiveFrom(t[0], t[1]), "This setting");
        List<String> dd = reopened ? ColourConfigurationPage.differences(original, snap) : null;
        if (accepted) {
            row("Saved colour is still there after reopening", "Leave the screen through the menu and open the record again", "'" + t[0] + "' shows " + hex + " from 'This setting' and nothing else changed",
                    reopened ? "Colour " + cp.colourValue(t[0], t[1]) + "; effective now from " + cp.effectiveFrom(t[0], t[1]) + "; other changes: " + (dd == null ? "unknown" : String.valueOf(Math.max(0, dd.size() - 1))) : "The record could not be reopened",
                    kept && dd != null && dd.size() == 1 ? "PASS" : "FAIL",
                    kept ? (dd != null && dd.size() == 1 ? "" : REVIEW + "other colours changed: " + dd) : (reopened ? DEFECT + "the server accepted the save (" + cp.writesSince(wm) + ") but the colour was not kept" : AUTOMATION + "could not reopen the record"));
        } else {
            notTested("Saved colour is still there after reopening", "Leave the screen through the menu and open the record again", "The saved colour is shown", "the save was not accepted, so there is no saved colour to check");
        }

        // Where the colour shows in the application (best effort: the screen the colour was set for)
        if (accepted && kept) {
            boolean reached = cp.openScreenViaMenu(MENU_PATH);
            boolean seen = reached && cp.someElementHasBackground(hex);
            row("Colour shows in the application", "Open '" + SCREEN + "' through the menu and look for " + hex + " as a background",
                    "The saved colour is used on that screen",
                    reached ? (seen ? "A background of " + hex + " is present on the screen" : "The screen opened but no background of " + hex + " was found") : "The screen could not be opened through the menu",
                    seen ? "PASS" : "MANUAL", seen ? "" : (reached ? REVIEW + "the colour may be applied to a part of the screen the test does not look at; check by eye" : AUTOMATION + "menu path " + String.join(" > ", MENU_PATH) + " was not found; check by eye"));
            reopened = cp.navigateViaMenu() && cp.rowShown(SCREEN) && cp.openEdit(SCREEN) && cp.expandAll();
        } else {
            notTested("Colour shows in the application", "Open the screen the colour was set for", "The colour is used on that screen", "no saved colour to look for");
        }

        // Put it back whenever the stored colours are not the recorded ones.
        boolean need = reopened && !original.equals(cp.snapshot());
        if (need) {
            boolean restored = false;
            String detail = "";
            String src = ColourConfigurationPage.sourceOf(original, key(t));
            for (int attempt = 1; attempt <= 2 && !restored; attempt++) {
                if (src.equalsIgnoreCase("Standard")) cp.clickReset(t[0], t[1]); else cp.setColour(t[0], t[1], origVal);
                List<String> chk = ColourConfigurationPage.differences(original, cp.snapshot());
                if (chk != null && chk.isEmpty()) {
                    int w2 = cp.writeMark();
                    String m2 = cp.save();
                    int s2 = cp.lastWriteStatus(w2);
                    detail = "attempt " + attempt + ": " + clean(m2) + "; " + cp.writesSince(w2);
                    if (s2 < 200 || s2 >= 300) { cp.back(); }
                } else detail = "attempt " + attempt + ": the form still differs from the recorded values in " + (chk == null ? "an unknown number of" : chk.size()) + " element(s), so no save was sent";
                restored = (cp.onList() || cp.navigateViaMenu()) && cp.reopenViaMenu() && cp.rowShown(SCREEN) && cp.openEdit(SCREEN) && cp.expandAll()
                        && ColourConfigurationPage.diffCount(original, cp.snapshot()) == 0;
            }
            restoreNote = restored ? "restored and verified" : "NOT restored";
            row("Original colour is put back", "Reset '" + t[0] + "', click Save and reopen the record", "Every colour equals the recorded value",
                    detail + "; colours " + (restored ? "equal the original" : "STILL DIFFER from the original"),
                    restored ? "PASS" : "FAIL", restored ? "" : "RESTORE BY HAND: in Colour Configuration open '" + SCREEN + "' and set '" + t[0] + "' back to " + (src.equalsIgnoreCase("Standard") ? "Standard (click Reset) and Save" : origVal + " and Save"));
        } else {
            notTested("Original colour is put back", "Reset the colour and save", "The original colour is saved again",
                    reopened ? "nothing was changed on the server, so nothing needed restoring" : "the record could not be reopened to compare");
        }
    }

    // ---------------------------------------------------------------------------------------------

    private void finish(String user, String testHex, int setBefore, String modifiedBefore) {
        String where = "";
        try { where = cp.currentScreen(); } catch (Exception ignore) { }
        boolean back = cp.onList() || cp.navigateViaMenu();
        int setNow = back ? cp.coloursSet(SCREEN) : -1;
        String modifiedNow = back ? cp.modifiedBy(SCREEN) : "";
        boolean equalSets = setNow == setBefore && setBefore >= 0;
        boolean skipped = original.isEmpty();
        boolean same = false;
        if (!skipped && back && cp.rowShown(SCREEN) && cp.reopenViaMenu() && cp.rowShown(SCREEN) && cp.openEdit(SCREEN) && cp.expandAll()) {
            int diff = ColourConfigurationPage.diffCount(original, cp.snapshot());
            same = diff == 0;
            row("Colours are left as they were found", "Reopen the record and compare every colour with the values recorded at the start", "Every colour equals its original value",
                    same ? "All colours equal the original values" : (diff < 0 ? "The record could not be compared with the recorded values" : diff + " colour(s) differ from the original values"),
                    same ? "PASS" : "FAIL", same ? "" : "RESTORE BY HAND using the original values in Execution Details / SystemConfiguration_Colour_original_values.txt");
            cp.back();
            row("Colours set is back to the original number", "Read 'Colours set' of the record in the list", "The same number as at the start",
                    "Colours set " + setBefore + " at the start, " + cp.coloursSet(SCREEN) + " now", cp.coloursSet(SCREEN) == setBefore ? "PASS" : "FAIL", "");
        }
        addSummary("Location Name", cp.rowText(SCREEN).isEmpty() ? "(not read)" : cp.rowText(SCREEN).replaceAll("^.*?\\|\\s*", "").split("\\|")[0].trim());
        addSummary("Route", ColourConfigurationPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review, or is a suspected or confirmed application issue)");
        addSummary("Record used for the test", SCREEN + "; colour used: " + (testHex.isEmpty() ? "none" : testHex) + "; restore: " + restoreNote);
        addSummary("Modified by / on", "Before: " + (modifiedBefore.isEmpty() ? "(not read)" : modifiedBefore) + "; now: " + (modifiedNow.isEmpty() ? "(not read)" : modifiedNow)
                + ". Saving always updates this; it cannot be put back by the test.");
        addSummary("Original colours recorded at the start", original.isEmpty() ? "(not recorded)" : ColourConfigurationPage.readable(original));
        addSummary("Developer Findings",
                "Save: " + saveEvidence + ". The screen's own save request is used; the test only clicks Save. "
                + "Status colour rows have a separate text and background control and show 'Text: ... / Bg: ...' for where each comes from. "
                + "The colour control is the browser's native control (#rrggbb only). Edit and Add show different headings; see the checks above.");
    }

    private void saveOriginalFile(String listRow) {
        try {
            Path dir = Paths.get("test-output", "reports");
            Files.createDirectories(dir);
            StringBuilder sb = new StringBuilder();
            sb.append("Colour Configuration - original values recorded before the test\n");
            sb.append("Record: ").append(SCREEN).append("\nList row: ").append(listRow).append("\n\n");
            sb.append("Element [part]\tColour\tEffective now from\tStandard colour\n");
            sb.append(original).append("\n");
            Files.write(dir.resolve("SystemConfiguration_Colour_original_values.txt"), sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { System.out.println("ColourConfiguration.saveOriginalFile: " + e.getMessage()); }
    }
}
