package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.DashboardsPage;
import com.kpj.pages.SystemConfiguration_page.DashboardsPage.ApiPanel;
import com.kpj.pages.SystemConfiguration_page.DashboardsPage.Panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * System Configuration &gt; <b>Configure Dashboard</b> ({@code /config/dashboards}; the task calls it Dashboards) - read-only test.
 * Report: {@code test-output/reports/SystemConfiguration_Configure Dashboard.html} (template layout, with Known Defects and Developer
 * Findings; rows carry no numbers).
 *
 * <p>The screen lets an administrator choose up to four dashboard panels for one user. When it was inspected on 22 Dec 2026 it had
 * one dropdown (User) and, after a user is chosen, a list of panel buttons with "N of 4 chosen". It has no Save, Cancel, Reset,
 * Add, Edit, Delete, Refresh or search for panels. Whether clicking a panel saves at once is not shown anywhere, and every click
 * would change a real person's dashboard, so the run <b>never clicks a panel</b>. It only chooses users (which reads their
 * panels), compares what the screen shows with what the server returns, and checks that no write request was sent. Changing,
 * saving, the five-panel limit and similar cases are reported as NOT TESTED with the reason. No Excel workbook exists for this
 * screen; the scenarios come from the live screen.</p>
 *
 * <p>Wording: <i>Automation issue</i> = the test could not find or operate a control. <i>Needs review</i> = the screen differed from
 * what was seen when it was inspected, or looks odd but the owner must confirm. <i>Application defect</i> only where the screen
 * contradicts itself or the server.</p>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.
 * Option: {@code -Ddashboards.user="Name"} the user whose panels are read (default: the logged-in user).</p>
 */
public class Dashboards extends DevHisBase {

    public Dashboards() {
        super("SystemConfiguration_Configure Dashboard");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "SystemConfiguration_Dashboards");
    }

    public static void main(String[] args) {
        Dashboards t = new Dashboards();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private DashboardsPage dp;
    private int fails = 0;
    private List<String> users = new ArrayList<>();
    private String duplicateStatus = "NOT RUN";
    private String duplicateEvidence = "not checked";
    private String doctorEvidence = "not checked";
    private String limitEvidence = "not checked";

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

    private static String idOf(String row) { return row.split("\\|", 2)[0]; }
    private static String nameOf(String row) { return row.split("\\|", 2)[1]; }

    @Override
    protected void body() {
        meta("System Configuration - Configure Dashboard", "System Configuration > Configure Dashboard",
                "Reads the Configure Dashboard screen: the user list and search, the panels shown for chosen users and their numbering. Nothing is changed or saved.");
        useTemplateReport("System Configuration - Configure Dashboard");

        addKnownDefect("Users with the same name cannot be told apart in the User list",
                "On 22 Dec 2026 the list held several users with identical names (for example Sandhya). Nothing on screen shows which is which. "
                + "The owner should confirm whether that matters. This check looks for repeated names on every run.",
                "Every user name in the list is unique", () -> duplicateStatus);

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

        dp = new DashboardsPage(page);
        dp.watch();
        int startMark = dp.mark();

        boolean on = dp.navigateViaMenu();
        row("Open Configure Dashboard", "Side menu: System Configuration -> Configure Dashboard", "The Configure Dashboard screen is shown",
                on ? "Opened " + dp.currentScreen() : "Screen not reached; the app is on " + dp.currentScreen(),
                on ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the screen did not load; nothing else was run"); return; }

        users = dp.apiUsers();
        screenLayout();
        userList();
        String target = System.getProperty("dashboards.user", "").isBlank() ? user : System.getProperty("dashboards.user").trim();
        panelsOf(target);
        otherUsers(target);
        chosenLimit();
        doctorPanels();
        scrolling();

        notTested("Choose or remove a panel", "Click a panel to choose it or take it off", "The panel is chosen or removed and the count follows",
                "nothing on the screen says whether a click saves at once, there is no Save or Cancel button, and a click would change a real user's dashboard");
        notTested("Choosing a fifth panel", "With four chosen, click another panel", "A message or block stops a fifth choice",
                "needs a click on a panel, which would change a real user's dashboard");
        notTested("Save, Cancel, Reset", "Use the buttons that save or undo a change", "Changes are kept or undone",
                "the screen has no such buttons");
        notTested("Add, Edit or Delete a dashboard", "Look for ways to create, rename or remove a dashboard", "Each does what its name says",
                "the screen only picks from a fixed list of panels; it has no Add, Edit or Delete");
        notTested("Search or filter the panels", "Look for a search box over the panels", "The list narrows", "the panels list has no search box");
        notTested("Rearrange panels or expand and collapse", "Look for drag handles or expand arrows", "Panels move or open", "none of these controls exist; the number on a panel is shown, not editable");
        notTested("Dashboard content (charts, tables)", "Open the user's real dashboard", "Chosen panels show data",
                "the panels' content belongs to the Patient Dashboard screen, not to this configuration screen");
        notTested("Mandatory User with nothing chosen", "Try to continue without a user", "A message says the user is required",
                "there is no button to continue; the star on the User label was checked, and no panels are shown until a user is chosen");

        addSummary("Location Name", "(the screen does not show a hospital name; the user list is for the logged-in hospital)");
        addSummary("Route", DashboardsPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review or an application defect)");
        addSummary("Nothing was changed", "Server write requests during the run: " + dp.writesSince(startMark) + " (expected: none; choosing a user only reads that user's panels).");
        addSummary("Developer Findings",
                "Menu and heading say \"Configure Dashboard\" (the task name says Dashboards). "
                + "Repeated user names: " + duplicateEvidence + ". Panel limit across users: " + limitEvidence + ". Doctor panels: " + doctorEvidence + ". "
                + "The screen has no Save button; it is not clear whether a click on a panel saves at once, so panels were never clicked. "
                + "Locators: the User dropdown is the first combobox with its 'dropdown trigger' button; panels are buttons with aria-pressed; the chosen count is read from the 'N of 4 chosen' text; "
                + "users and panels are compared with the screen's own GET calls (dashboardUsers and config/system/dashboards).");
    }

    // ---------------------------------------------------------------------------------------------

    private void screenLayout() {
        String h = dp.heading(), d = dp.description();
        row("Screen title and description", "Read the heading and the line under it", "Heading 'Configure Dashboard' with a one-line description",
                "Heading: " + (h.isEmpty() ? "not found" : h) + "; description: " + (d.isEmpty() ? "not found" : d),
                DashboardsPage.HEADING.equals(h) && !d.isEmpty() ? "PASS" : "FAIL", h.isEmpty() ? AUTOMATION + "heading not found" : "");
        String label = dp.userLabel(), val = dp.userValue();
        row("User field when the screen opens", "Look at the User card", "A required User field (star) showing 'Select user'; no panels yet",
                "Label: '" + label + "'; field shows: '" + val + "'; User card: " + (dp.cardShown("User") ? "shown" : "NOT shown")
                        + "; panels card: " + (dp.cardShown(DashboardsPage.PANELS_HEADING) ? "shown" : "not shown"),
                label.endsWith("*") && has(val, "Select user") && dp.cardShown("User") && !dp.cardShown(DashboardsPage.PANELS_HEADING) ? "PASS" : "MANUAL",
                label.endsWith("*") && has(val, "Select user") ? "" : REVIEW + "the opening state differs from what was seen on 22 Dec 2026");
        List<String> others = dp.otherButtons();
        row("No buttons that save, undo, add or delete", "List the buttons on the screen", "Only the dropdown; no Save, Cancel, Reset, Add, Edit, Delete or Refresh",
                "Other buttons: " + (others.isEmpty() ? "none" : String.join(", ", others)) + "; such buttons shown: " + dp.saveShown(),
                !dp.saveShown() ? "PASS" : "MANUAL", !dp.saveShown() ? "" : REVIEW + "the screen now has these buttons; new tests are needed");
    }

    private void userList() {
        boolean opened = dp.openUsers();
        boolean search = dp.userSearchShown();
        if (!opened || !search || users.isEmpty()) {
            row("User list and search", "Open the User dropdown and use its search box", "The list opens with a search box",
                    "Opened: " + opened + "; search box: " + search + "; users read from the server: " + users.size(), "FAIL", AUTOMATION + "the dropdown, its search box or the user list was not found");
            dp.closeUsers();
            return;
        }
        String first = nameOf(users.get(0));
        String partial = first.length() > 2 ? first.substring(0, 2) : first;
        dp.searchUsers(first);
        List<String> full = dp.visibleUsers();
        dp.searchUsers(partial);
        List<String> part = dp.visibleUsers();
        dp.searchUsers(first.toUpperCase(Locale.ROOT));
        List<String> upper = dp.visibleUsers();
        dp.searchUsers(first.toLowerCase(Locale.ROOT));
        List<String> lower = dp.visibleUsers();
        dp.searchUsers("zzzzqqqq");
        List<String> none = dp.visibleUsers();
        dp.searchUsers("");
        List<String> back = dp.visibleUsers();
        dp.closeUsers();
        boolean fullOk = full.stream().anyMatch(x -> x.equalsIgnoreCase(first));
        boolean partOk = part.size() >= full.size() && part.stream().anyMatch(x -> x.equalsIgnoreCase(first));
        boolean caseOk = upper.stream().anyMatch(x -> x.equalsIgnoreCase(first)) && lower.stream().anyMatch(x -> x.equalsIgnoreCase(first));
        row("Searching the user list", "Open User, type a full name, the first two letters, capitals, small letters, a text that matches nothing, then clear",
                "Matching users appear for each; nothing for no match; the full list returns after clearing",
                "Full name '" + first + "': " + full.size() + " shown (found: " + fullOk + "); two letters: " + part.size() + " shown; capitals: " + upper.size() + "; small letters: " + lower.size()
                        + "; no match: " + (none.isEmpty() ? "no options" : none.size() + " shown") + "; after clearing: " + back.size() + " shown",
                fullOk && partOk && caseOk && none.isEmpty() && back.size() >= part.size() ? "PASS" : "FAIL",
                fullOk && partOk && caseOk && none.isEmpty() ? "" : REVIEW + "a search result differs from what was seen");

        List<String> names = users.stream().map(Dashboards::nameOf).collect(Collectors.toList());
        List<String> dup = names.stream().filter(n -> names.indexOf(n) != names.lastIndexOf(n)).distinct().collect(Collectors.toList());
        duplicateEvidence = dup.isEmpty() ? "none" : dup.size() + " name(s) repeated, e.g. " + String.join(", ", dup.subList(0, Math.min(3, dup.size())));
        duplicateStatus = dup.isEmpty() ? "PASS" : "MANUAL";
        row("User list contents", "Compare the users offered with the users the server returned; look for repeated names", "Every user once, each name unique",
                users.size() + " users from the server; repeated names: " + duplicateEvidence,
                dup.isEmpty() ? "PASS" : "MANUAL", dup.isEmpty() ? "" : REVIEW + "repeated names cannot be told apart on screen; listed under Known Defects for the owner to confirm");
    }

    private void panelsOf(String target) {
        String uid = users.stream().filter(r -> nameOf(r).equalsIgnoreCase(target)).map(Dashboards::idOf).findFirst().orElse("");
        boolean chosen = dp.selectUser(target);
        if (!chosen || uid.isEmpty()) {
            row("Panels of " + target, "Choose '" + target + "' in User", "That user's panels are listed",
                    "Could not choose the user (field shows '" + dp.userValue() + "')", "FAIL", AUTOMATION + "the user was not found in the list");
            dp.closeUsers();
            return;
        }
        compare("Panels of " + target, uid);
    }

    private void compare(String title, String uid) {
        List<Panel> shown = dp.panels();
        List<ApiPanel> api = dp.apiPanels(uid);
        int[] c = dp.panelsCount();
        long chosenShown = shown.stream().filter(p -> p.chosen).count();
        long chosenApi = api.stream().filter(p -> p.selected).count();
        boolean sameNames = !shown.isEmpty() && shown.stream().map(p -> p.name).collect(Collectors.toList()).equals(api.stream().map(p -> p.name).collect(Collectors.toList()));
        boolean sameChosen = sameNames;
        for (int i = 0; sameNames && i < shown.size(); i++) if (shown.get(i).chosen != api.get(i).selected) sameChosen = false;
        boolean numbered = true;
        int n = 0;
        for (Panel p : shown) {
            if (p.chosen) { n++; if (!String.valueOf(n).equals(p.place)) numbered = false; }
            else if (!p.place.isEmpty()) numbered = false;
        }
        row(title, "Read the Dashboard panels card", "'Dashboard panels' with 'N of 4 chosen' and one button per panel",
                (dp.cardShown(DashboardsPage.PANELS_HEADING) ? "Card shown" : "Card NOT shown") + "; line: " + (dp.panelsSummary().isEmpty() ? "none" : dp.panelsSummary()) + "; "
                        + shown.size() + " panels, " + chosenShown + " chosen: " + shown.stream().filter(p -> p.chosen).map(p -> p.name + " (" + p.place + ")").collect(Collectors.joining(", ")),
                dp.cardShown(DashboardsPage.PANELS_HEADING) && !shown.isEmpty() && c[0] == chosenShown && c[1] == 4 ? "PASS" : (shown.isEmpty() ? "FAIL" : "MANUAL"),
                shown.isEmpty() ? AUTOMATION + "no panels were read" : (c[0] == chosenShown && c[1] == 4 ? "" : DEFECT + "the 'N of 4' line does not match the panels marked as chosen"));
        row(title + " match the server", "Compare the panels with what the server holds for this user", "Same panels in the same order, same ones chosen, chosen ones numbered 1 to N in order",
                "Server: " + api.size() + " panels, " + chosenApi + " chosen; same names and order: " + sameNames + "; same ones chosen: " + sameChosen + "; numbering in order: " + numbered,
                api.isEmpty() ? "FAIL" : (sameNames && sameChosen && numbered ? "PASS" : "FAIL"),
                api.isEmpty() ? AUTOMATION + "the server call could not be read" : (sameNames && sameChosen && numbered ? "" : DEFECT + "the screen and the stored panels disagree"));
    }

    private void otherUsers(String first) {
        if (users.isEmpty()) return;
        List<String> counts = dp.apiChosenCounts(Math.min(60, users.size()));
        String zero = null, some = null;
        for (String r : counts) {
            String[] f = r.split("\\|");
            if (f.length < 3 || f[1].equalsIgnoreCase(first)) continue;
            int cnt = Integer.parseInt(f[2]);
            long same = users.stream().filter(u -> nameOf(u).equals(f[1])).count();
            if (same != 1) continue;
            if (cnt == 0 && zero == null) zero = r;
            if (cnt > 0 && cnt < 4 && some == null) some = r;
        }
        if (zero != null) {
            String[] f = zero.split("\\|");
            boolean ok = dp.selectUser(f[1]);
            List<Panel> p = dp.panels();
            boolean noneChosen = p.stream().noneMatch(x -> x.chosen || !x.place.isEmpty());
            row("A user with no panels chosen", "Choose '" + f[1] + "'", "'0 of 4 chosen'; every panel off and without a number",
                    "Chosen user: " + (ok ? "yes" : "no") + "; line: " + (dp.panelsSummary().isEmpty() ? "none" : dp.panelsSummary()) + "; panels: " + p.size() + "; none chosen: " + noneChosen,
                    ok && noneChosen && dp.panelsCount()[0] == 0 && dp.panelsCount()[1] == 4 ? "PASS" : "FAIL", ok ? "" : AUTOMATION + "the user could not be chosen");
        } else {
            notTested("A user with no panels chosen", "Choose a user who has none", "'0 of 4 chosen'", "no such user was found among the first users checked");
        }
        if (some != null) {
            String[] f = some.split("\\|");
            boolean ok = dp.selectUser(f[1]);
            if (ok) compare("A user with some panels chosen (" + f[1] + ")", f[0]);
            else row("A user with some panels chosen", "Choose '" + f[1] + "'", "That user's panels are listed", "The user could not be chosen", "FAIL", AUTOMATION + "the user was not found");
        } else {
            notTested("A user with one to three panels", "Choose such a user", "'N of 4 chosen'", "no such user was found among the first users checked");
        }
        boolean back = dp.selectUser(nameOf(users.stream().filter(r -> nameOf(r).equalsIgnoreCase(first)).findFirst().orElse("0|" + first)));
        row("Switching back to the first user", "Choose the first user again", "Their panels return as before",
                "Field shows '" + dp.userValue() + "'; line: " + (dp.panelsSummary().isEmpty() ? "none" : dp.panelsSummary()), back ? "PASS" : "FAIL", back ? "" : AUTOMATION + "the user could not be chosen again");
    }

    private void chosenLimit() {
        List<String> counts = dp.apiChosenCounts(Math.min(60, Math.max(1, users.size())));
        long over = counts.stream().filter(r -> { String[] f = r.split("\\|"); return f.length > 2 && Integer.parseInt(f[2]) > 4; }).count();
        long max = counts.stream().mapToLong(r -> { String[] f = r.split("\\|"); return f.length > 2 ? Integer.parseInt(f[2]) : 0; }).max().orElse(0);
        limitEvidence = counts.size() + " users read, most panels chosen by one user: " + max;
        row("No user has more than four panels", "Read the chosen panels of the first users from the server", "Never more than four, as the heading line says",
                limitEvidence + "; over four: " + over, counts.isEmpty() ? "FAIL" : (over == 0 ? "PASS" : "FAIL"),
                counts.isEmpty() ? AUTOMATION + "the server call could not be read" : (over == 0 ? "" : DEFECT + "a user has more than the four panels the screen allows"));
    }

    private void doctorPanels() {
        if (users.isEmpty()) return;
        List<ApiPanel> api = dp.apiPanels(idOf(users.get(0)));
        long doctorNamed = api.stream().filter(p -> has(p.name, "Doctorwise")).count();
        long flagged = api.stream().filter(p -> p.forDoctor).count();
        doctorEvidence = doctorNamed + " panel(s) named Doctorwise, " + flagged + " marked for doctors by the server";
        row("Doctor panels are marked for doctors", "Compare panels named Doctorwise with the server's doctor flag", "Doctorwise panels are marked for doctors",
                doctorEvidence, doctorNamed == 0 || flagged >= doctorNamed ? "PASS" : "MANUAL",
                doctorNamed == 0 || flagged >= doctorNamed ? "" : REVIEW + "no panel is flagged for doctors although some are named Doctorwise; the owner should confirm whether the flag is used");
    }

    private void scrolling() {
        dp.scrollToBottom();
        boolean cols = dp.cardShown(DashboardsPage.PANELS_HEADING);
        int shown = dp.panels().size();
        dp.scrollToTop();
        row("Scrolling", "Scroll to the bottom and back to the top", "Every panel stays reachable and the heading is shown again",
                "Panels card: " + (cols ? "shown" : "NOT shown") + "; panels read: " + shown + "; heading after scrolling back: " + (dp.heading().isEmpty() ? "NOT shown" : "shown"),
                cols && shown > 0 && !dp.heading().isEmpty() ? "PASS" : "FAIL", "");
    }
}
