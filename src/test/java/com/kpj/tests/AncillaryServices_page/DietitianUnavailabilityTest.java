package com.kpj.tests.AncillaryServices_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.AncillaryServices_page.DietitianUnavailabilityPage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ancillary Services &gt; <b>Dietitian Unavailability</b> on the redesigned UI. Report: {@code test-output/reports/Ancillary_Dietitian_Unavailability.html}.
 *
 * <p>Reached through the real menu (drawer, Ancillary Services, Kitchen &amp; Menu, link; the menu text for this route is "Kitchen Order Dispatch").
 * Checks the list (heading, tiles, columns, list search, Edit opening), the Add form (locked Location / Department, required labels, dropdowns, the Add button
 * enabling only when every field is filled, the on-page Unavailability Details list with Modify, Delete and Clear) and the Edit form. <b>Submit and the list
 * Status are never used and every write call is aborted</b>, so nothing is created, changed or deleted. Saving a new record is reported as BLOCKED
 * (needs approval). Credentials come only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass).</p>
 */
public class DietitianUnavailabilityTest extends DevHisBase {

    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String DEFECT = "Application defect: ";

    private DietitianUnavailabilityPage du;
    private int fails = 0;
    private int blockedCount = 0;
    private final List<String> blockedReasons = new ArrayList<>();
    private final List<String> findings = new ArrayList<>();

    public DietitianUnavailabilityTest() {
        super("Ancillary_Dietitian_Unavailability");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "Ancillary_Dietitian_Unavailability");
    }

    public static void main(String[] args) {
        DietitianUnavailabilityTest t = new DietitianUnavailabilityTest();
        try { t.run(); } finally { t.stop(); }
        if (t.fails > 0) System.exit(1);
    }

    @org.junit.jupiter.api.Test
    void execute() {
        try { run(); } finally { stop(); }
        org.junit.jupiter.api.Assertions.assertEquals(0, fails, "Dietitian Unavailability: " + fails + " step(s) failed (see test-output/reports/Ancillary_Dietitian_Unavailability.html)");
    }

    private void row(String name, String steps, String expected, String actual, String status, String remark) {
        if ("FAIL".equals(status)) fails++;
        step(page, name, steps, expected, actual + (remark == null || remark.isBlank() ? "" : " - " + remark), status);
    }

    private void blocked(String name, String steps, String expected, String reason) {
        blockedCount++; blockedReasons.add(name + ": " + reason);
        step(page, name, steps, expected, "BLOCKED - " + reason, "BLOCKED");
    }

    private static String credential(String prop, String env) {
        String v = System.getProperty(prop);
        if (v == null || v.isBlank()) v = System.getenv(env);
        return v == null ? "" : v.trim();
    }

    @Override
    protected void body() {
        meta("Ancillary Services - Dietitian Unavailability", "Ancillary Services > Kitchen & Menu > Dietitian Unavailability",
                "Opens the screen through the menu and checks the list, list search, the Add form and its on-page detail list, and the Edit form. Submit and Status are never used; every write is blocked, so nothing is created or changed.");
        useTemplateReport("Ancillary Services - Dietitian Unavailability");

        String user = credential("devhis.user", "DEVHIS_USER"), pass = credential("devhis.pass", "DEVHIS_PASS");
        if (user.isEmpty() || pass.isEmpty()) {
            step("Login", "Log in with DEVHIS_USER / DEVHIS_PASS", "Logged in", "Not run: DEVHIS_USER / DEVHIS_PASS are not set", "BLOCKED");
            addSummary("Result", "NOT RUN - no credentials supplied (DEVHIS_USER / DEVHIS_PASS)");
            return;
        }
        LoginPage loginPage = new LoginPage(page);
        String loginErr = null;
        try { loginPage.login(BASE, user, pass); } catch (Exception e) { loginErr = e.getMessage(); }
        boolean loggedIn = loginErr == null && !loginPage.isLoginFormVisible();
        row("Login", "Log in to " + BASE + " as " + user, "Authenticated; login form gone", loggedIn ? "Logged in" : "Login failed: " + (loginErr == null ? "login form still shown" : loginErr),
                loggedIn ? "PASS" : "FAIL", loggedIn ? "" : AUTOMATION + "login did not complete");
        if (!loggedIn) { addSummary("Result", "FAILED - login failed; nothing else was run"); return; }

        du = new DietitianUnavailabilityPage(page);
        du.watch();
        du.blockWrites();
        try {
            if (openScreen()) { listChecks(); addFormChecks(); editFormChecks(); }
        } finally { du.allowWrites(); }

        blocked("Dietitian Unavailability - save a new unavailability and find it in the list", "Fill the form, Add, Submit, search the list", "The record is saved and listed",
                "saving puts a real dietitian on leave and the list Status switch saves at once; it needs an approved test dietitian and explicit approval, so Submit is never clicked");
        addSummary("Location Name", "(the screen shows the preset location in the form)");
        addSummary("Event", "Dietitian Unavailability");
        addSummary("Route", DietitianUnavailabilityPage.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected" : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL");
        addSummary("Scenarios blocked", blockedCount + (blockedReasons.isEmpty() ? "" : " - " + String.join("; ", blockedReasons)));
        addSummary("Nothing was saved", "Server write requests that went through: " + du.writesThrough() + "; write calls aborted on purpose: " + du.blockedCount());
        addSummary("Developer Findings", findings.isEmpty() ? "No application finding beyond the rows marked FAIL or 'Needs review'." : String.join(" ", findings));
    }

    // ---------------------------------------------------------------------------------------------

    private boolean openScreen() {
        DietitianUnavailabilityPage.NavResult nav = du.navigate();
        String ev = (nav.consoleErrors.isEmpty() ? "" : " Console errors: " + String.join(" / ", nav.consoleErrors) + ".") + (nav.apiFailures.isEmpty() ? "" : " Failed requests: " + String.join(" / ", nav.apiFailures) + ".");
        row("Dietitian Unavailability - open through the menu", "Ancillary Services > Kitchen & Menu > menu item for " + DietitianUnavailabilityPage.ROUTE,
                "The screen opens on " + DietitianUnavailabilityPage.ROUTE + " with the heading 'Dietitian Unavailability' and its list",
                nav.ok() ? "Opened " + nav.actualUrl + " with heading '" + nav.actualHeading + "'" : nav.kind + ": " + nav.problem + " (URL " + nav.actualUrl + ", heading '" + nav.actualHeading + "')" + ev,
                nav.ok() ? "PASS" : "FAIL", nav.ok() ? "" : AUTOMATION + "the screen could not be opened through the menu; the other checks were not run");
        if (nav.ok() && !nav.menuLabel.toLowerCase(Locale.ROOT).contains("dietitian")) {
            findings.add("The menu item that opens Dietitian Unavailability is labelled '" + nav.menuLabel + "' (the screen heading says Dietitian Unavailability).");
            row("Dietitian Unavailability - menu item name", "Read the name of the menu item that opens the screen", "The menu item is named Dietitian Unavailability",
                    "The menu item is named '" + nav.menuLabel + "'", "MANUAL", REVIEW + "menu name and screen name differ");
        }
        return nav.ok();
    }

    private void listChecks() {
        List<String> cols = du.columns();
        List<String> missing = new ArrayList<>();
        for (String c : DietitianUnavailabilityPage.GRID_COLUMNS) if (!cols.contains(c)) missing.add("column " + c);
        for (String b : List.of("Add", "Copy", "CSV", "Excel", "PDF", "Print")) if (!du.buttonShown(b)) missing.add("button " + b);
        if (!du.fieldShown("duSched")) missing.add("Schedule Type");
        if (du.tile("Records") < 0) missing.add("Records tile");
        if (du.tile("Active") < 0) missing.add("Active tile");
        row("Dietitian Unavailability - list layout", "Read the heading, Schedule Type, tiles, buttons and grid columns", "Heading, Schedule Type, Records and Active tiles, Add and export buttons, columns " + DietitianUnavailabilityPage.GRID_COLUMNS,
                "Columns: " + cols + "; description: '" + du.description() + "'" + (missing.isEmpty() ? "" : "; missing: " + missing), missing.isEmpty() ? "PASS" : "FAIL", missing.isEmpty() ? "" : REVIEW + "the list differs from what was seen on 22 Dec 2026");

        int rows = du.rowCount(), records = du.tile("Records"), active = du.tile("Active");
        String sched = du.selectedText("duSched");
        boolean schedOk = "Employee".equals(sched) && du.isDisabled("duSched");
        boolean countOk = rows == records;
        row("Dietitian Unavailability - default values", "Read Schedule Type and compare the tiles with the grid", "Schedule Type is Employee and locked; the Records tile equals the number of rows listed",
                "Schedule Type '" + sched + "' (" + (du.isDisabled("duSched") ? "locked" : "editable") + "); grid rows " + rows + "; Records tile " + records + "; Active tile " + active + "; pager '" + du.pager() + "'",
                schedOk && countOk ? "PASS" : "FAIL", schedOk && countOk ? "" : DEFECT + "defaults or counts differ");

        List<String> data = du.gridRows();
        if (data.isEmpty()) {
            blocked("Dietitian Unavailability - search the list by employee", "Type an employee name in 'Search the list'", "Only that employee's rows stay", "the list has no records to search");
        } else {
            String employee = data.get(0).split("\\s*\\|\\s*").length > 2 ? data.get(0).split("\\s*\\|\\s*")[2] : "";
            du.filterList(employee);
            List<String> after = du.gridRows();
            boolean allMatch = !after.isEmpty() && after.stream().allMatch(r -> r.contains(employee));
            row("Dietitian Unavailability - search the list by employee", "Type '" + employee + "' (read from the first row) in 'Search the list'", "Only rows of that employee are shown",
                    after.size() + " of " + rows + " rows remain" + (allMatch ? ", all for " + employee : "; some rows are for someone else"), allMatch ? "PASS" : "FAIL", allMatch ? "" : DEFECT + "the search kept unrelated rows");
            du.filterList("AUTO_DU_NOT_THERE");
            boolean none = du.rowCount() == 0;
            row("Dietitian Unavailability - search for a value that does not exist", "Type AUTO_DU_NOT_THERE in 'Search the list'", "No rows are shown", du.rowCount() + " row(s) shown; 'No Records Found!' " + (du.emptyMessageShown() ? "shown" : "not shown"),
                    none ? "PASS" : "FAIL", none ? "" : DEFECT + "rows are shown for a value that is not in the list");
            du.filterList("");
            row("Dietitian Unavailability - clear the list search", "Empty 'Search the list'", "All rows are back", du.rowCount() + " rows shown (" + rows + " before)", du.rowCount() == rows ? "PASS" : "FAIL", du.rowCount() == rows ? "" : AUTOMATION + "rows did not come back");
        }
        row("Dietitian Unavailability - Status switch and exports not used", "(not clicked)", "-", "The Status cell saves at once in the old screen and the export buttons download files, so they are only checked for being shown", "MANUAL", REVIEW + "left to a manual check");
    }

    private void addFormChecks() {
        boolean opened = du.openAdd();
        row("Dietitian Unavailability - Add form opens", "Click Add", "The form opens on " + DietitianUnavailabilityPage.ROUTE + "/new", opened ? "Opened " + du.currentScreen() : "The form did not open; the app is on " + du.currentScreen(),
                opened ? "PASS" : "FAIL", opened ? "" : AUTOMATION + "the Add button did not lead to the form");
        if (!opened) return;

        List<String> missingIds = new ArrayList<>();
        for (String id : DietitianUnavailabilityPage.FORM_IDS) if (!du.fieldShown(id)) missingIds.add(id);
        boolean locked = du.isDisabled("duLoc") && du.isDisabled("duDept") && !du.selectedText("duLoc").isEmpty() && !du.selectedText("duDept").isEmpty();
        row("Dietitian Unavailability - form fields and preset values", "Read the fields and the preset Location and Department", "All nine fields are shown; Location and Department are filled and locked",
                "Missing fields: " + (missingIds.isEmpty() ? "none" : missingIds) + "; Location '" + du.selectedText("duLoc") + "' / Department '" + du.selectedText("duDept") + "' " + (locked ? "(locked)" : "(not locked or empty)"),
                missingIds.isEmpty() && locked ? "PASS" : "FAIL", missingIds.isEmpty() && locked ? "" : REVIEW + "the form differs from what was seen");

        List<String> req = du.requiredLabels();
        List<String> need = List.of("Location", "Department", "Dietitian", "Covering Dietitian", "Unavailable Reason", "From Date", "To Date", "From Time", "To Time");
        List<String> notReq = new ArrayList<>();
        for (String n : need) if (!req.contains(n)) notReq.add(n);
        row("Dietitian Unavailability - required fields", "Read which labels are marked required (star)", "All nine fields are marked required", "Marked: " + req, notReq.isEmpty() ? "PASS" : "MANUAL", notReq.isEmpty() ? "" : REVIEW + "not marked: " + notReq);

        boolean buttonsOff = !du.buttonEnabled("Add") && !du.buttonEnabled("Submit");
        row("Dietitian Unavailability - Add and Submit start disabled", "Look at Add and Submit on the untouched form", "Both are disabled until the details are filled in", "Add " + (du.buttonEnabled("Add") ? "enabled" : "disabled") + "; Submit " + (du.buttonEnabled("Submit") ? "enabled" : "disabled"),
                buttonsOff ? "PASS" : "FAIL", buttonsOff ? "" : DEFECT + "a save button is enabled on an empty form");

        List<String> diets = du.realOptions("duDiet");
        List<String> reasons = du.realOptions("duReason");
        long distinct = reasons.stream().distinct().count();
        row("Dietitian Unavailability - dropdown options", "Read the Dietitian, Covering Dietitian and Unavailable Reason options", "Each dropdown offers options; reasons are not repeated",
                diets.size() + " dietitians; " + du.realOptions("duCov").size() + " covering dietitians; reasons: " + reasons, !diets.isEmpty() && !reasons.isEmpty() && distinct == reasons.size() ? "PASS" : "MANUAL",
                distinct == reasons.size() ? "" : REVIEW + "each unavailable reason is listed twice");
        if (distinct != reasons.size()) findings.add("Unavailable Reason lists each value twice: " + reasons + ".");
        if (diets.isEmpty()) { blocked("Dietitian Unavailability - fill the form and use the detail list", "Choose dietitians, reason, dates and times", "The detail row is added", "the Dietitian dropdown has no options"); du.back(); return; }

        String chosen = diets.get(0);
        du.choose("duDiet", chosen);
        List<String> cov = du.realOptions("duCov");
        boolean excl = !cov.contains(chosen) && !cov.isEmpty();
        row("Dietitian Unavailability - covering dietitian excludes the chosen dietitian", "Choose '" + chosen + "' as Dietitian and read Covering Dietitian", "The same person is not offered as covering dietitian", cov.size() + " covering options; '" + chosen + "' " + (cov.contains(chosen) ? "is listed" : "is not listed"),
                excl ? "PASS" : "FAIL", excl ? "" : DEFECT + "a dietitian can cover themselves");
        if (cov.isEmpty()) { blocked("Dietitian Unavailability - fill the form and use the detail list", "Choose covering dietitian, reason, dates and times", "The detail row is added", "no covering dietitian can be chosen"); du.back(); return; }

        // Add enables only when every field is filled
        du.choose("duCov", cov.get(0));
        du.choose("duReason", reasons.get(0));
        List<String> days = du.pickableDays("duFrom");
        if (days.isEmpty()) { blocked("Dietitian Unavailability - fill the form and use the detail list", "Pick dates", "The detail row is added", "the calendar offers no selectable day this month"); du.back(); return; }
        String d1 = days.get(0), d2 = days.size() > 1 ? days.get(1) : days.get(0);
        du.pickDay("duFrom", d2);
        du.pickDay("duTo", d2);
        du.setTime("duFt", "09:00");
        boolean offBefore = !du.buttonEnabled("Add");
        du.setTime("duTt", "17:00");
        boolean onAfter = du.buttonEnabled("Add");
        row("Dietitian Unavailability - Add enables when every field is filled", "Fill all fields except To Time, then To Time", "Add is disabled until the last field is filled, then enabled",
                "Before the last field: Add " + (offBefore ? "disabled" : "enabled") + "; after: Add " + (onAfter ? "enabled" : "disabled"), offBefore && onAfter ? "PASS" : "FAIL", offBefore && onAfter ? "" : DEFECT + "the Add button does not follow the fields");

        // draft row (on the page only; nothing is sent to the server)
        int mark = du.blockedCount();
        du.press("Add", 2500);
        List<String> rowsNow = du.detailRows();
        boolean added = rowsNow.size() == 1 && rowsNow.get(0).contains(du.realOptions("duReason").get(0)) && du.blockedCount() == mark && du.buttonEnabled("Submit");
        row("Dietitian Unavailability - add a detail row", "Click Add (the row stays on the page until Submit)", "One row is listed with the dates, times and reason, and Submit becomes enabled", "Rows: " + rowsNow + "; Submit " + (du.buttonEnabled("Submit") ? "enabled" : "disabled"),
                added ? "PASS" : "FAIL", added ? "" : DEFECT + "the detail row was not added as expected");

        du.press("Modify", 1500);
        boolean update = du.buttonShown("Update") && du.value("duFt").equals("09:00");
        row("Dietitian Unavailability - modify a detail row", "Click Modify on the row", "The row's values go back into the form and Add becomes Update", "Update button " + (du.buttonShown("Update") ? "shown" : "not shown") + "; From Time '" + du.value("duFt") + "'",
                update ? "PASS" : "FAIL", update ? "" : DEFECT + "Modify did not load the row");
        du.press("Update", 2000);
        row("Dietitian Unavailability - update the detail row", "Click Update", "The row stays listed once", "Rows: " + du.detailRows().size(), du.detailRows().size() == 1 ? "PASS" : "FAIL", du.detailRows().size() == 1 ? "" : DEFECT + "update changed the number of rows");

        du.press("Delete", 2000);
        boolean gone = du.detailRows().isEmpty() && du.noDetailsMessage() && !du.buttonEnabled("Submit");
        row("Dietitian Unavailability - delete the unsaved detail row", "Click Delete on the row (it was never saved)", "The row goes and the list says 'No unavailability records added'; Submit is disabled again", "Rows: " + du.detailRows().size() + "; empty message " + (du.noDetailsMessage() ? "shown" : "not shown"),
                gone ? "PASS" : "FAIL", gone ? "" : DEFECT + "the row was not removed");

        // To date before From date
        if (days.size() > 1) {
            du.choose("duDiet", chosen);
            du.pickDay("duFrom", d2);
            du.pickDay("duTo", d1);
            du.setTime("duFt", "09:00"); du.setTime("duTt", "17:00");
            String msg = du.press("Add", 2500);
            List<String> r = du.detailRows();
            boolean refused = r.isEmpty();
            row("Dietitian Unavailability - To Date earlier than From Date", "Pick From Date " + d2 + " and To Date " + d1 + " of this month, then Add", "The screen refuses and says why",
                    refused ? "Refused. Message: '" + msg + "'" : "Added without a message: " + r + (msg.isEmpty() ? "" : " Message: '" + msg + "'"), refused ? "PASS" : "MANUAL",
                    refused ? "" : REVIEW + "a leave that ends before it starts was accepted into the detail list (Submit not clicked)");
            if (!refused) findings.add("To Date earlier than From Date is accepted by Add (row '" + r.get(0) + "'). Submit was not tried, so it is not known whether the save refuses it.");
            if (!r.isEmpty()) du.press("Delete", 1500);
        }

        // Clear form
        du.press("Clear", 1500);
        boolean cleared = du.value("duFrom").isEmpty() && du.selectedText("duDiet").equalsIgnoreCase("Select");
        row("Dietitian Unavailability - clear the form", "Click the Clear button beside Add", "The entered values are cleared", "From Date '" + du.value("duFrom") + "'; Dietitian '" + du.selectedText("duDiet") + "'", cleared ? "PASS" : "MANUAL", cleared ? "" : REVIEW + "values remain after Clear");

        boolean back = du.back();
        row("Dietitian Unavailability - Back from the Add form", "Click Back", "The list is shown again", back ? "List shown: " + du.currentScreen() : "List not shown: " + du.currentScreen(), back ? "PASS" : "FAIL", back ? "" : AUTOMATION + "Back did not return to the list");
    }

    private void editFormChecks() {
        if (!du.onList() && !du.back()) return;
        List<String> data = du.gridRows();
        if (data.isEmpty()) { blocked("Dietitian Unavailability - open a record to edit", "Click Edit on a row", "The form opens with the record's values", "the list has no records"); return; }
        String[] cells = data.get(0).split("\\s*\\|\\s*");
        String employee = cells.length > 2 ? cells[2] : "";
        boolean opened = du.openEdit(data.get(0).split("\\s*\\|\\s*")[3]);
        String dietitian = du.selectedText("duDiet");
        List<String> detail = opened ? du.detailRows() : new ArrayList<>();
        boolean ok = opened && dietitian.equals(employee) && !detail.isEmpty();
        row("Dietitian Unavailability - open a record to edit", "Click Edit on the first row (" + employee + ")", "The form opens on its own address with that dietitian and the saved detail rows (nothing is changed)",
                opened ? "Opened " + du.currentScreen() + "; Dietitian '" + dietitian + "'; covering '" + du.selectedText("duCov") + "'; detail rows: " + detail : "The edit form did not open; the app is on " + du.currentScreen(),
                ok ? "PASS" : "FAIL", ok ? "" : DEFECT + "the edit form does not show the record that was clicked");
        if (opened) { boolean back = du.back(); row("Dietitian Unavailability - Back from the Edit form", "Click Back", "The list is shown again", back ? "List shown" : "List not shown: " + du.currentScreen(), back ? "PASS" : "FAIL", back ? "" : AUTOMATION + "Back did not return to the list"); }
        blocked("Dietitian Unavailability - change a saved record and update it", "Edit a saved detail row, Submit, reopen the record", "The change is saved", "Submit would change a real dietitian's leave record; it needs explicit approval");
    }
}
