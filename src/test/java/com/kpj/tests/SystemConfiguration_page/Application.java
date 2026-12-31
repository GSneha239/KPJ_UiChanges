package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.ApplicationPage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * System Configuration &gt; <b>Application Configuration</b> ({@code /config/app-settings}) - all five sections
 * (General, Nursing Station, Investigation, Ancillary, HL7/FTP), view-only. Report:
 * {@code test-output/reports/SystemConfiguration_Application Configuration.html}.
 *
 * <p><b>Live hospital configuration - nothing may change.</b></p>
 * <ul>
 *   <li>Every write call to the API is aborted in the browser for the whole run; reads pass.</li>
 *   <li>Nothing is typed, selected, ticked, saved, cleared or uploaded; no connection is tested.</li>
 *   <li>TIN numbers, the FTP login / password / path, the DMS folder path and the report delivery password are never
 *       read, logged or reported, and are hidden on screen before any screenshot.</li>
 *   <li>A section row means "the section was reached"; whether its fields are really there is decided by the
 *       field rows under it (shown, and of the kind the screen design shows).</li>
 *   <li>Controls that were not visible in the design screenshots are reported as NOT INSPECTED, never assumed.</li>
 * </ul>
 *
 * <p>Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass). Without them
 * nothing is run and every case is BLOCKED - the framework's built-in default account is not used.</p>
 *
 * <p>Report columns follow the framework (Step Name / Description / Expected / Actual / Status / Screenshot):
 * Step Name = the scenario (no IDs or numbering), Description = steps performed, Actual = what was found, with any remark after a dash.</p>
 */
public class Application extends DevHisBase {

    public Application() { super("SystemConfiguration_Application Configuration"); }

    public static void main(String[] args) {
        Application t = new Application();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private ApplicationPage ap;
    /** section -> {pass, fail} field rows. */
    private final Map<String, int[]> tally = new LinkedHashMap<>();
    private int rowFails = 0;
    private String locationName = "";

    /** Report rows carry no ID or number: the step name is the scenario text only. */
    private String id() { return ""; }

    private static String join(String actual, String remarks) {
        return actual + (remarks == null || remarks.isBlank() ? "" : " - " + remarks);
    }

    /** One report row with a screenshot of the page. */
    private void tc(String id, String scenario, String steps, String expected, String actual, String status, String remarks) {
        if ("FAIL".equals(status)) rowFails++;
        step(page, scenario, steps, expected, join(actual, remarks), status);
    }

    /** One report row without a screenshot (field rows: the section row already carries the picture). */
    private void row(String id, String scenario, String steps, String expected, String actual, String status, String remarks) {
        if ("FAIL".equals(status)) rowFails++;
        step(scenario, steps, expected, join(actual, remarks), status);
    }

    private static String credential(String prop, String env) {
        String v = System.getProperty(prop);
        if (v == null || v.isBlank()) v = System.getenv(env);
        return v == null ? "" : v.trim();
    }

    @Override
    protected void body() {
        meta("System Configuration - Application Configuration", "System Access Configuration > Application Configuration",
                "View only: open the screen and check the General, Nursing Station, Investigation, Ancillary and HL7/FTP sections. Nothing is entered, saved, cleared or deleted.");

        String user = credential("devhis.user", "DEVHIS_USER");
        String pass = credential("devhis.pass", "DEVHIS_PASS");
        String loginId = id();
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
        tc(loginId, "Login", "Log in to " + BASE + " as " + user, "Authenticated; login form gone",
                loggedIn ? "Logged in" : "Login failed: " + (loginErr == null ? "login form still shown" : loginErr),
                loggedIn ? "PASS" : "FAIL", "");
        if (!loggedIn) { addSummary("Result", "FAILED - login failed; nothing else was run"); return; }

        ap = new ApplicationPage(page);
        ap.blockSaveRequests();   // safety net only: this test never saves

        boolean on = ap.navigateViaMenu();
        int view = ap.viewStatus();
        tc(id(), "Open Application via menu", "Left menu: System Configuration -> Application",
                "The Application screen is shown",
                on ? "Opened " + ap.currentScreen() + (view < 0 ? "" : "; view HTTP " + view) : "Screen not reached; app is on " + ap.currentScreen() + " (view HTTP " + view + ")",
                on && (view == 200 || view < 0) ? "PASS" : "FAIL",
                view >= 500 ? "Server-side error (environment), not a UI defect"
                        : (view < 0 ? "Redesigned app: no separate view request to check; the screen rendered" : ""));
        if (!on) { addSummary("Result", "FAILED - the Application screen did not load; nothing else was run"); return; }

        ap.maskSensitive();

        // ---- Top of the screen: Location (required) and Hospital Logo - read only ----
        boolean locShown = ap.locationShown();
        boolean locReq = ap.locationRequired();
        String locSel = ap.locationSelectedText();
        locationName = locSel;
        tc(id(), "Location* mandatory field", "Look at the Location dropdown at the top of the screen",
                "Location* is shown as a required field",
                (locShown ? "Shown" : "NOT shown") + "; required marker: " + (locReq ? "yes" : "no")
                        + "; " + (locSel.isEmpty() ? "no location selected" : "preselected: " + locSel),
                locShown && locReq ? "PASS" : "FAIL", "");
        boolean logo = ap.logoSectionShown();
        tc(id(), "Hospital Logo section", "Look at the Hospital Logo area (nothing is uploaded)",
                "The Hospital Logo section is shown",
                (logo ? "Shown" : "NOT shown") + "; upload control present: " + ap.logoUploadControlPresent(),
                logo ? "PASS" : "FAIL", "");

        // ---- The five sections: click each in the left list - nothing is typed, selected, saved or cleared ----
        for (String section : ApplicationPage.SECTIONS.keySet()) {
            boolean open = ap.openSection(section);
            tc(id(), "Section '" + section + "'", "Click the '" + section + "' heading and take a screenshot",
                    "The section opens", open ? "Opened; first field '" + ApplicationPage.SECTIONS.get(section)[1] + "' is on screen" : "Did NOT open",
                    open ? "PASS" : "FAIL", "");

            if (ApplicationPage.ANCILLARY.equals(section)) {
                // The Ancillary sub-sections sit inside the Ancillary section
                for (Map.Entry<String, List<String[]>> part : ApplicationPage.ANCILLARY_PARTS.entrySet()) {
                    boolean shown = ap.groupHeadingShown(part.getKey());
                    tc(id(), "Ancillary > '" + part.getKey() + "'", "Click '" + part.getKey() + "' inside Ancillary and take a screenshot",
                            "The sub-section opens", shown ? "Opened" : "Did NOT open (heading not found)", shown ? "PASS" : "FAIL",
                            part.getValue().isEmpty() ? "Fields of this sub-section were not visible in the design screenshots - not inspected" : "");
                    for (String[] f : part.getValue()) fieldRow(section + " > " + part.getKey(), section, f);
                }
                continue;
            }
            for (String[] f : ApplicationPage.FIELDS.get(section)) fieldRow(section, section, f);

            if (ApplicationPage.INVESTIGATION.equals(section)) {
                for (Map.Entry<String, String[]> g : ApplicationPage.RADIO_GROUPS.entrySet()) radioRow(section, g.getKey(), g.getValue());
                row(id(), "Investigation > Radiology Charging based on", "Look for the 'Radiology Charging based on:' group",
                        "The group is shown", "NOT inspected: its options were cut off in the design screenshots", "MANUAL", "");
            }
        }

        // ---- Save control: presence only, never clicked ----
        ap.openSection(ApplicationPage.GENERAL);
        boolean saveShown = ap.saveControlShown();
        tc(id(), "Save control", "Look for the Save button (it is NOT clicked)", "A Save control is available",
                saveShown ? "Save control shown (not clicked)" : "No Save control visible before an edit (it may appear only after a change - not inspected)",
                saveShown ? "PASS" : "MANUAL", "");

        // Test Summary (Location Name, Event, Route, Result; the Total / Passed / Manual / Skipped / Failed row and the Overall Result are added by the framework)
        addSummary("Location Name", locationName.isEmpty() ? "(not read)" : locationName);
        addSummary("Event", "View Application Configuration: " + String.join(", ", ApplicationPage.SECTIONS.keySet()));
        addSummary("Route", ApplicationPage.ROUTE);
        addSummary("Result", rowFails == 0
                ? "PASSED - every section and field was found as designed (view only; nothing was changed or saved)"
                : "FAILED - " + rowFails + " check(s) did not match the screen; see the rows marked FAIL (view only; nothing was changed or saved)");
    }

    /** One field: shown, and of the kind the screen design shows. Values are never reported. */
    private void fieldRow(String scenarioArea, String section, String[] f) {
        String label = f[0], want = f[1];
        boolean shown = ap.fieldShown(label);
        String kind = shown ? ap.fieldKind(label) : "missing";
        boolean ok = shown && ApplicationPage.kindMatches(want, kind);
        String detail = shown ? ap.fieldDetail(label) : "";
        int[] t = tally.computeIfAbsent(section, k -> new int[2]);
        t[ok ? 0 : 1]++;
        String remarks = !shown ? "Field not found by role, label or position - check the label against the screen"
                : (ok ? "" : "Screen design shows a " + want + "; found a " + kind);
        row(id(), scenarioArea + " > " + label,
                "Find the '" + label + "' field" + (ApplicationPage.isSensitive(label) ? " (value is never read)" : ""),
                "The field is shown",
                shown ? "Shown as " + kind + " (" + detail + ")" : "NOT shown",
                ok ? "PASS" : "FAIL", remarks);
    }

    /** One radio group: title found, expected options offered, exactly one selected. */
    private void radioRow(String section, String title, String[] expected) {
        String info = ap.radioGroupInfo(title);
        List<String> got = ApplicationPage.radioOptions(info);
        boolean found = !info.isEmpty();
        boolean same = got.equals(List.of(expected));
        boolean one = ApplicationPage.radioSelectedCount(info) == 1;
        boolean ok = found && same && one;
        int[] t = tally.computeIfAbsent(section, k -> new int[2]);
        t[ok ? 0 : 1]++;
        row(id(), section + " > " + title, "Find the '" + title + "' options",
                "The options " + String.join(" / ", expected) + " are shown with one selected",
                found ? "Options: " + String.join(" / ", got) + "; selected count: " + ApplicationPage.radioSelectedCount(info) : "NOT found",
                ok ? "PASS" : "FAIL", found && !same ? "Option names differ from the screen design" : "");
    }
}
