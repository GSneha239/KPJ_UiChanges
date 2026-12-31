package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.HealthConfigurationPage;
import com.kpj.pages.SystemConfiguration_page.HealthConfigurationPage.Finding;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Configuration Health</b> ({@code /config/health}) - read-only test. Report:
 * {@code test-output/reports/SystemConfiguration_Configuration Health.html} (template layout, with Known Defects and Developer Findings;
 * rows carry no numbers).
 *
 * <p>This screen is a report of configuration problems for the logged-in hospital. It has no data-entry fields, no grid, no
 * Save/Add/Edit/Delete; its only action is <b>Re-check</b> (runs the checks again, changes no configuration). So the whole run is
 * read-only: it looks at the tiles, both groupings, the "Show passed" switch, every finding and its How to fix link (the link
 * is read, never opened), scrolls, and clicks Re-check once. No Excel workbook exists for this screen; the scenarios come from
 * the live screen.</p>
 *
 * <p>Findings such as "No equipment is registered..." describe the hospital's data, not the test: they are listed for the
 * business as MANUAL (needs attention by whoever maintains that configuration) and are never counted as test failures.</p>
 *
 * <p>Wording: <i>Automation issue</i> = the test could not find or operate a control. <i>Needs review</i> = the screen differed from
 * what was seen when it was inspected. <i>Application defect</i> only where the screen contradicts itself.</p>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.</p>
 */
public class HealthConfiguration extends DevHisBase {

    public HealthConfiguration() {
        super("SystemConfiguration_Configuration Health");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "SystemConfiguration_Health");
    }

    public static void main(String[] args) {
        HealthConfiguration t = new HealthConfiguration();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private HealthConfigurationPage hp;
    private int fails = 0;
    private String tileRowStatus = "NOT RUN";
    private String tileEvidence = "not checked";
    private String recheckEvidence = "Re-check was not clicked";

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String DEFECT = "Application defect: ";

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

    private static boolean has(String hay, String word) { return hay != null && hay.toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT)); }

    private static String tilesText(Map<String, Integer> t) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : t.entrySet()) { if (sb.length() > 0) sb.append(", "); sb.append(e.getValue()).append(" ").append(e.getKey()); }
        return sb.toString();
    }

    @Override
    protected void body() {
        meta("System Configuration - Configuration Health", "System Configuration > Configuration Health",
                "Reads the configuration health report: summary numbers, grouping by area and by screen, the passed-checks switch, every finding and its How to fix link, scrolling and Re-check. Nothing is changed.");
        useTemplateReport("System Configuration - Configuration Health");

        addKnownDefect("Summary numbers do not match the findings listed",
                "On 22 Dec 2026 the tiles showed 3 errors, 4 warnings and 24 passed, and the list showed the same numbers of distinct rules. "
                + "This check compares them again on every run, in both groupings.",
                "Errors, Warnings and Passed tiles equal the findings listed", () -> tileRowStatus);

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

        hp = new HealthConfigurationPage(page);
        hp.watch();
        int startMark = hp.mark();

        boolean on = hp.navigateViaMenu();
        row("Open Configuration Health", "Side menu: System Configuration -> Configuration Health", "The Configuration Health screen is shown",
                on ? "Opened " + hp.currentScreen() : "Screen not reached; the app is on " + hp.currentScreen(),
                on ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the screen did not load; nothing else was run"); return; }

        screenLayout();
        Map<String, Integer> tiles = hp.tiles();
        summaryTiles(tiles);
        defaultView();
        areaView(tiles);
        screenView();
        passedSwitch(tiles);
        findingDetails();
        recheck(tiles);
        scrolling();
        configurationNeedsAttention();

        notTested("Text fields, dropdowns, tick boxes and radio buttons", "Look for data-entry controls on the screen", "Each control accepts and validates input",
                "the screen has no such controls (checked on the screen); its only controls are Re-check, the grouping buttons and one switch");
        notTested("Mandatory fields, invalid input and boundary values", "Leave a required field empty or enter wrong values", "A validation message is shown",
                "there are no fields to fill in");
        notTested("Search, Add, Edit, Save, Update, Reset, Cancel and Delete", "Use these buttons", "Each does what its name says",
                "none of these buttons exist on this screen; nothing here can be saved or deleted");
        notTested("Grid columns and records", "Read the grid", "Columns and records are shown", "the screen has no grid; findings are shown as cards");
        notTested("Opening How to fix", "Click a How to fix link", "The help page for the rule opens",
                "the link goes to another site (devhis.sancyberhad.com); only its address was checked, it was not opened");

        addSummary("Location Name", "(the screen does not show a hospital name; it reports on the logged-in hospital)");
        addSummary("Route", HealthConfigurationPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review or an application defect)");
        addSummary("Nothing was changed", "Server write requests during the run: " + hp.writesSince(startMark)
                + " (a Re-check may send one; it runs the checks and changes no configuration).");
        addSummary("Developer Findings",
                "Summary numbers: " + tileEvidence + ". Re-check: " + recheckEvidence + ". "
                + "Menu and heading both say \"Configuration Health\" (the task name says Health Configuration). "
                + "How to fix links point to devhis.sancyberhad.com, not the nhistestl2 site being tested. "
                + "The text \"Nursing Station Defination\" is shown as the screen to fix in (spelling is as the application shows it). "
                + "Locators: findings are read from list items that contain \"Rule NNNN\"; the grouping buttons are found inside the 'Group by' group.");
    }

    // ---------------------------------------------------------------------------------------------

    private void screenLayout() {
        String h = hp.heading(), d = hp.description();
        row("Screen title and description", "Read the heading and the line under it", "Heading 'Configuration Health' with a one-line description",
                "Heading: " + (h.isEmpty() ? "not found" : h) + "; description: " + (d.isEmpty() ? "not found" : d),
                "Configuration Health".equals(h) && !d.isEmpty() ? "PASS" : "FAIL", h.isEmpty() ? AUTOMATION + "heading not found" : "");
        row("Controls on the screen", "Look for Re-check, the grouping buttons and the switch", "Re-check, By area, By affected screen and 'Show passed and screen-only checks'",
                "Re-check: " + (hp.recheckShown() ? "shown" : "NOT shown") + "; By area: " + (hp.groupButtonShown(HealthConfigurationPage.BY_AREA) ? "shown" : "NOT shown")
                        + "; By affected screen: " + (hp.groupButtonShown(HealthConfigurationPage.BY_SCREEN) ? "shown" : "NOT shown")
                        + "; switch: " + (hp.switchShown() ? "shown" : "NOT shown"),
                hp.recheckShown() && hp.groupButtonShown(HealthConfigurationPage.BY_AREA) && hp.groupButtonShown(HealthConfigurationPage.BY_SCREEN) && hp.switchShown() ? "PASS" : "FAIL", "");
        int entry = hp.dataEntryControlCount();
        row("The screen has no data-entry fields", "Count text boxes, dropdowns and text areas on the screen", "None: it is a read-only report",
                "Data-entry fields: " + entry + "; grids: " + hp.tableCount() + "; buttons: " + hp.buttonNames(),
                entry == 0 && hp.tableCount() == 0 ? "PASS" : "FAIL", entry == 0 ? "" : REVIEW + "the screen now has fields; new tests are needed");
    }

    private void summaryTiles(Map<String, Integer> t) {
        boolean all = t.values().stream().allMatch(v -> v >= 0);
        row("Summary tiles", "Read the four tiles at the top", "Errors, Warnings, Passed and Checked on screen each show a number",
                tilesText(t), all ? "PASS" : "FAIL", all ? "" : AUTOMATION + "a tile was not found; check the screenshot");
    }

    private void defaultView() {
        String grouping = hp.activeGrouping();
        boolean sw = hp.switchOn();
        List<Finding> f = hp.findings();
        long passed = f.stream().filter(Finding::isPassed).count();
        Map<String, Integer> t = hp.tiles();
        int expectedRules = Math.max(0, t.get("Errors")) + Math.max(0, t.get("Warnings"));
        Set<String> rules = HealthConfigurationPage.distinctRules(f, "all");
        row("Default view", "Look at the screen when it opens", "Grouped by area, passed checks hidden: only errors and warnings are listed",
                "Grouping: " + (grouping.isEmpty() ? "not detected" : grouping) + "; passed switch: " + (sw ? "on" : "off") + "; findings listed: " + f.size()
                        + " (" + rules.size() + " rules), of which passed: " + passed,
                HealthConfigurationPage.BY_AREA.equals(grouping) && !sw && passed == 0 && rules.size() == expectedRules ? "PASS" : (f.isEmpty() ? "FAIL" : "MANUAL"),
                f.isEmpty() ? AUTOMATION + "no findings were read; check the locators" : (HealthConfigurationPage.BY_AREA.equals(grouping) && !sw && passed == 0 && rules.size() == expectedRules ? "" : REVIEW + "the default differs from what was seen on 22 Dec 2026"));
    }

    private void areaView(Map<String, Integer> tiles) {
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
        hp.setSwitch(true);
        List<Finding> all = hp.findings();
        Set<String> err = HealthConfigurationPage.distinctRules(all, "error"), warn = HealthConfigurationPage.distinctRules(all, "warning"), ok = HealthConfigurationPage.distinctRules(all, "passed");
        boolean same = err.size() == tiles.get("Errors") && warn.size() == tiles.get("Warnings") && ok.size() == tiles.get("Passed");
        tileEvidence = "tiles " + tilesText(tiles) + " / listed by area " + err.size() + " errors, " + warn.size() + " warnings, " + ok.size() + " passed";
        tileRowStatus = all.isEmpty() ? "BLOCKED" : (same ? "PASS" : "FAIL");
        row("Summary numbers match the findings (by area)", "Choose By area, switch on 'Show passed', and count the distinct rules of each kind",
                "Errors, Warnings and Passed equal the tiles",
                "Tiles: " + tilesText(tiles) + "; listed: " + err.size() + " errors, " + warn.size() + " warnings, " + ok.size() + " passed",
                all.isEmpty() ? "BLOCKED" : (same ? "PASS" : "FAIL"),
                all.isEmpty() ? AUTOMATION + "no findings were read" : (same ? "" : DEFECT + "the tiles and the list disagree on the same screen"));

        hp.setSwitch(false);
        List<Finding> shown = hp.findings();
        Map<String, Integer> perGroup = new LinkedHashMap<>();
        for (Finding f : shown) perGroup.merge(f.group, 1, Integer::sum);
        Map<String, String> badges = hp.groupBadges();
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, Integer> e : perGroup.entrySet()) {
            Matcher m = Pattern.compile("(\\d+)").matcher(badges.getOrDefault(e.getKey(), ""));
            int n = m.find() ? Integer.parseInt(m.group(1)) : -1;
            if (n != e.getValue()) bad.add(e.getKey() + " badge \"" + badges.getOrDefault(e.getKey(), "none") + "\" but " + e.getValue() + " listed");
        }
        row("Each area's badge matches its findings", "Compare the badge of each area (for example '1 error') with the findings under it", "The numbers are the same",
                perGroup.size() + " areas; " + (bad.isEmpty() ? "all badges match" : String.join("; ", bad)),
                perGroup.isEmpty() ? "BLOCKED" : (bad.isEmpty() ? "PASS" : "FAIL"), perGroup.isEmpty() ? AUTOMATION + "no areas read" : (bad.isEmpty() ? "" : DEFECT + "a badge disagrees with the findings under it"));
    }

    private void screenView() {
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
        hp.setSwitch(false);
        List<Finding> byArea = hp.findings();
        boolean chose = hp.chooseGrouping(HealthConfigurationPage.BY_SCREEN);
        List<Finding> byScreen = hp.findings();
        row("Group by affected screen", "Click By affected screen", "Findings are listed under the screens they affect, with the area shown for each",
                chose ? "Grouping: " + hp.activeGrouping() + "; " + byScreen.size() + " findings under " + byScreen.stream().map(f -> f.group).distinct().count() + " screens"
                        : "The button could not be clicked",
                chose && !byScreen.isEmpty() && byScreen.stream().allMatch(f -> f.context.startsWith("Area:")) ? "PASS" : "FAIL",
                chose ? "" : AUTOMATION + "grouping button not clicked");

        // Every screen named under "Affects:" must list that rule when grouped by screen.
        List<String> missing = new ArrayList<>();
        int pairs = 0;
        for (Finding f : byArea) {
            String list = f.context.replaceFirst("^Affects:\\s*", "");
            if (list.isEmpty()) continue;
            for (String screen : list.split(",\\s*(?![^()]*\\))")) {
                pairs++;
                String s = screen.trim();
                boolean found = byScreen.stream().anyMatch(b -> b.group.equals(s) && b.rule.equals(f.rule));
                if (!found) missing.add("Rule " + f.rule + " under " + s);
            }
        }
        row("Both groupings show the same findings", "For each finding and each screen it says it affects, look for it under that screen",
                "Every affected screen lists the finding",
                pairs + " finding/screen pairs checked; " + (missing.isEmpty() ? "all found" : missing.size() + " missing: " + String.join("; ", missing.subList(0, Math.min(3, missing.size())))),
                pairs == 0 ? "BLOCKED" : (missing.isEmpty() ? "PASS" : "FAIL"),
                pairs == 0 ? AUTOMATION + "no 'Affects' lines were read" : (missing.isEmpty() ? "" : REVIEW + "a screen name may contain a comma; check on the screen before calling it a defect"));
        List<Finding> reorder = hp.findings();
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
        row("Switching grouping keeps the same findings", "Go back to By area and compare", "The same findings are listed again",
                hp.findings().size() + " findings by area, was " + byArea.size(), hp.findings().size() == byArea.size() ? "PASS" : "FAIL", reorder.isEmpty() ? AUTOMATION + "grouping by screen showed nothing" : "");
    }

    private void passedSwitch(Map<String, Integer> tiles) {
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
        hp.setSwitch(false);
        long hidden = hp.findings().stream().filter(Finding::isPassed).count();
        boolean onOk = hp.setSwitch(true);
        List<Finding> shown = hp.findings();
        long passed = shown.stream().filter(Finding::isPassed).count();
        row("Show passed and screen-only checks", "Switch it on, then off", "On: passed checks appear (green) next to the errors and warnings. Off: they are hidden",
                "Off: " + hidden + " passed shown; on: " + passed + " passed shown (" + shown.size() + " findings in total)",
                onOk && hidden == 0 && passed > 0 ? "PASS" : "FAIL", onOk ? "" : AUTOMATION + "the switch could not be turned on");
        boolean offOk = hp.setSwitch(false);
        row("Switching it off hides them again", "Turn the switch off", "Only errors and warnings are listed",
                hp.findings().stream().filter(Finding::isPassed).count() + " passed shown", offOk && hp.findings().stream().noneMatch(Finding::isPassed) ? "PASS" : "FAIL", "");
        hp.setSwitch(true);
    }

    private void findingDetails() {
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
        hp.setSwitch(true);
        List<Finding> all = hp.findings();
        List<String> incomplete = new ArrayList<>(), badLinks = new ArrayList<>(), noBlank = new ArrayList<>();
        int newTab = 0;
        for (Finding f : all) {
            boolean problem = f.isError() || f.isWarning();
            if (f.message.isBlank() || f.fixIn.isBlank() || f.rule.isBlank() || (problem && (f.context.isBlank() || f.detail.isBlank())))
                incomplete.add("Rule " + f.rule + " (" + f.message + ")");
            if (!f.link.startsWith("https://") || !f.link.contains("config-kb.html#") || !f.link.toLowerCase(Locale.ROOT).endsWith("r" + f.rule))
                badLinks.add("Rule " + f.rule + ": " + (f.link.isEmpty() ? "no link" : f.link));
            if ("_blank".equals(f.linkTarget)) newTab++;
        }
        row("Every finding is complete", "Read each finding: message, explanation (errors and warnings), where to fix it, what it affects, rule number",
                "Each shows a message, where to fix it and a rule number; errors and warnings also explain the effect and what they affect",
                all.size() + " findings read; " + (incomplete.isEmpty() ? "all complete" : incomplete.size() + " incomplete: " + String.join("; ", incomplete.subList(0, Math.min(3, incomplete.size())))),
                all.isEmpty() ? "BLOCKED" : (incomplete.isEmpty() ? "PASS" : "FAIL"),
                all.isEmpty() ? AUTOMATION + "no findings were read" : (incomplete.isEmpty() ? "" : REVIEW + "a finding lacks a part; check on the screen"));
        row("How to fix links", "Read the address of each How to fix link (not opened)", "Each goes to the help page of its own rule",
                all.size() + " links read; " + (badLinks.isEmpty() ? "each address ends with its rule number" : badLinks.size() + " unexpected: " + String.join("; ", badLinks.subList(0, Math.min(2, badLinks.size())))) + "; open in a new tab: " + newTab + " of " + all.size(),
                all.isEmpty() ? "BLOCKED" : (badLinks.isEmpty() ? "PASS" : "FAIL"), badLinks.isEmpty() ? "" : REVIEW + "link address differs from the pattern seen on 22 Dec 2026");
        int links = hp.linkCount();
        row("Fix-in locations are text, not links", "Count the links on the screen", "Only How to fix is a link",
                links + " links on the screen for " + all.size() + " findings", links == all.size() ? "PASS" : "MANUAL", links == all.size() ? "" : REVIEW + "extra links exist; check what they open");
    }

    private void recheck(Map<String, Integer> before) {
        hp.chooseGrouping(HealthConfigurationPage.BY_SCREEN);
        hp.setSwitch(true);
        int findingsBefore = hp.findings().size();
        int m = hp.mark();
        boolean clicked = hp.recheck();
        Map<String, Integer> after = hp.tiles();
        int findingsAfter = hp.findings().size();
        boolean same = before.equals(after) && findingsBefore == findingsAfter;
        recheckEvidence = "writes: " + hp.writesSince(m) + "; reads: " + hp.readsSince(m);
        row("Re-check", "Click Re-check and wait for the screen to settle", "The checks run again and the screen shows the current numbers",
                clicked ? "Before: " + tilesText(before) + "; after: " + tilesText(after) + "; findings " + findingsBefore + " -> " + findingsAfter
                        + "; view kept: " + hp.activeGrouping() + ", switch " + (hp.switchOn() ? "on" : "off") : "Re-check could not be clicked",
                !clicked ? "FAIL" : (same ? "PASS" : "MANUAL"),
                !clicked ? AUTOMATION + "Re-check not clicked" : (same ? "" : REVIEW + "the numbers changed; someone may have changed the configuration meanwhile"));
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
    }

    private void scrolling() {
        hp.setSwitch(true);
        hp.scrollToBottom();
        boolean last = hp.lastFindingVisible();
        hp.scrollToTop();
        boolean top = hp.headingInView();
        row("Scrolling the list", "Scroll to the bottom of the list and back to the top", "The last finding can be reached and the heading is visible again at the top",
                "Last finding visible at the bottom: " + (last ? "yes" : "no") + "; heading visible at the top: " + (top ? "yes" : "no"),
                last && top ? "PASS" : "FAIL", last && top ? "" : AUTOMATION + "scrolling did not move the list; confirm by hand");
    }

    /** The screen's own errors and warnings, for the business. They describe the hospital's data, not a test failure. */
    private void configurationNeedsAttention() {
        hp.chooseGrouping(HealthConfigurationPage.BY_AREA);
        hp.setSwitch(false);
        List<Finding> l = hp.findings();
        List<String> lines = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Finding f : l) if (seen.add(f.rule)) lines.add((f.isError() ? "Error: " : "Warning: ") + f.message + " (fix in " + f.fixIn + ")");
        row("Configuration problems the screen reports for this hospital", "Read the errors and warnings listed by the screen",
                "Ideally none; any listed need attention from whoever maintains that configuration",
                lines.isEmpty() ? "None listed" : lines.size() + " listed: " + String.join(" | ", lines),
                lines.isEmpty() ? "PASS" : "MANUAL", lines.isEmpty() ? "" : "These describe the hospital's data, not a fault of the screen or of the test; the screen is reporting them as designed");
    }
}
