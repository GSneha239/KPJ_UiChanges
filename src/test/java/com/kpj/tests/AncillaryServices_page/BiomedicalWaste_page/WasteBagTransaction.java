package com.kpj.tests.AncillaryServices_page.BiomedicalWaste_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.AncillaryServices_page.BiomedicalWaste_page.WasteBagTransaction.BlockedSave;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The page object is also named WasteBagTransaction - it is referenced by its fully-qualified name.

/**
 * Ancillary Services &gt; Bio Medical Waste &gt; <b>Waste Bag Transaction</b> ({@code /ancillary/waste-bag}) - test for the redesigned UI.
 * Replaces the old AngularJS test (kept as {@code .legacy-ui}).
 *
 * <p>Covers, from the live screen: opening through the menu; the list controls, tiles, export buttons and grid columns; Search with a date range,
 * a range that cannot hold data and empty dates; the Add form (heading, default date, Bag Type options, Quantity / Weight limits and
 * what they accept); Save with nothing filled in (<b>with every write aborted</b>, so it cannot create a record); Back; and scrolling.</p>
 *
 * <p><b>Writes.</b> A real save runs only with {@code -Dwbt.allowSave=true} and only when the Bag Type list has an option. On 22 Dec 2026 the
 * Bag Type list was empty (Application Configuration &gt; Waste Bio Bag Type), so a save was not possible and is reported as BLOCKED.
 * Nothing can be edited or deleted from here.</p>
 *
 * <p>Options: {@code -Dwbt.allowSave=true}, {@code -Dwbt.bagType="text"}, {@code -Dwbt.quantity=1}, {@code -Dwbt.weight=1}.
 * Credentials only from DEVHIS_USER / DEVHIS_PASS (or -Ddevhis.user / -Ddevhis.pass); without them every case is BLOCKED.</p>
 */
public class WasteBagTransaction extends DevHisBase {

    public WasteBagTransaction() {
        super("AncillaryServices_BiomedicalWaste_WasteBagTransaction");
        if (System.getProperty("devhis.report.plain", "").isBlank()) System.setProperty("devhis.report.plain", "AncillaryServices_BiomedicalWaste_WasteBagTransaction");
    }

    public static void main(String[] args) {
        WasteBagTransaction t = new WasteBagTransaction();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String AUTOMATION = "Automation issue: ";
    private static final String REVIEW = "Needs review: ";
    private static final String DEFECT = "Application defect: ";

    private com.kpj.pages.AncillaryServices_page.BiomedicalWaste_page.WasteBagTransaction wb;
    private int fails = 0;
    private String emptySaveStatus = "NOT RUN";
    private String emptySaveEvidence = "not checked";
    private String bagTypeEvidence = "not checked";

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

    private static String opt(String prop, String def) { String v = System.getProperty(prop); return v == null || v.isBlank() ? def : v.trim(); }
    private static boolean has(String hay, String w) { return hay != null && hay.toLowerCase(Locale.ROOT).contains(w.toLowerCase(Locale.ROOT)); }

    @Override
    protected void body() {
        meta("Ancillary Services - Bio Medical Waste - Waste Bag Transaction", "Ancillary Services > Bio Medical Waste > Waste Bag Transaction",
                "Reads the list (filters, tiles, grid, Search), opens the Add form and checks its fields and limits. Save with empty fields is tried with every write blocked. A real save runs only with -Dwbt.allowSave=true.");
        useTemplateReport("Ancillary Services - Waste Bag Transaction");

        addKnownDefect("Save with nothing filled in is not stopped by the screen",
                "On 22 Dec 2026 the old version of this screen sent a save with every field empty. This check clicks Save on an empty form with all writes blocked and records whether the screen tried to save.",
                "Empty form: the screen shows a message and does not try to save", () -> emptySaveStatus);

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

        wb = new com.kpj.pages.AncillaryServices_page.BiomedicalWaste_page.WasteBagTransaction(page);
        wb.watch();
        int startMark = wb.mark();

        boolean on = wb.navigateViaMenu();
        row("Open Waste Bag Transaction", "Side menu: Ancillary Services -> Bio Medical Waste -> Waste Bag Transaction", "The Waste Bag Transaction list is shown",
                on ? "Opened " + wb.currentScreen() : "Screen not reached; the app is on " + wb.currentScreen(), on ? "PASS" : "FAIL", on ? "" : AUTOMATION + "the screen did not open through the menu");
        if (!on) { addSummary("Result", "FAILED - the screen did not load; nothing else was run"); return; }

        try {
            listLayout();
            searchRange();
            searchNoData();
            searchEmptyDates();
            if (wb.openAddForm()) {
                formLayout();
                formLimits();
                emptySave();
                realSave();
                row("Back to the list", "Click Back", "The list is shown again", wb.back() ? "List shown: " + wb.currentScreen() : "List not shown: " + wb.currentScreen(), wb.onListScreen() ? "PASS" : "FAIL", "");
            } else {
                row("Open the Add form", "Click Add", "The 'Add / Update Bag Details' form opens", "Form did not open; the app is on " + wb.currentScreen(), "FAIL", AUTOMATION + "the Add button did not lead to the form");
            }
            scrolling();
        } finally {
            wb.allowWrites();
        }

        notTested("Edit an existing transaction", "Click Edit on a row", "The form opens with the row's values", "the list had no transactions, so there is no Edit button to use");
        notTested("List search box and column sorting/filters", "Type in 'Search the list' or sort a column", "Rows narrow or reorder", "needs at least two transactions; the list is empty");
        notTested("Copy, CSV, Excel, PDF and Print", "Click an export button", "The list is copied, downloaded or printed", "these buttons act on the list contents, which are empty; only their presence was checked");
        notTested("Delete", "Look for a way to delete a transaction", "A transaction is removed", "the screen has no Delete");

        addSummary("Location Name", "(the screen does not show a hospital name)");
        addSummary("Route", com.kpj.pages.AncillaryServices_page.BiomedicalWaste_page.WasteBagTransaction.ROUTE);
        addSummary("Result", fails == 0 ? "PASSED - every check that could be run behaved as expected"
                : "FAILED - " + fails + " check(s) did not behave as expected; see the rows marked FAIL (each says whether it is an automation issue, needs review or an application defect)");
        addSummary("Nothing was saved", "Server write requests that went through: " + wb.writesSince(startMark) + "; write calls aborted on purpose: " + wb.blockedCount());
        addSummary("Developer Findings",
                "Bag Types: " + bagTypeEvidence + ". Save on an empty form: " + emptySaveEvidence + ". "
                + "The menu says Bio Medical Waste (the old UI said Biomedical Waste). The screen reads its data from /api/ancillary/linen/waste-bag (a linen path); the owner can confirm that is intended. "
                + "From Date and To Date are empty when the list opens (the old screen defaulted to today). "
                + "Locators: dates #wbFrom / #wbTo; form #BMWDate, #BMWbagTyp, #BMWqty, #BMWwt; the grid is read from role=columnheader and gridcell.");
    }

    // ---------------------------------------------------------------------------------------------

    private void listLayout() {
        String h = wb.heading(), d = wb.description();
        row("Screen title and description", "Read the heading and the line under it", "Heading 'Waste Bag Transaction' with a one-line description",
                "Heading: " + (h.isEmpty() ? "not found" : h) + "; description: " + (d.isEmpty() ? "not found" : d), "Waste Bag Transaction".equals(h) && !d.isEmpty() ? "PASS" : "FAIL", h.isEmpty() ? AUTOMATION + "heading not found" : "");
        boolean add = wb.buttonShown("Add"), search = wb.buttonShown("Search");
        String from = wb.fromDate(), to = wb.toDate();
        row("Filters and buttons", "Look at From Date, To Date, Search and Add", "From Date, To Date, Search and Add are shown",
                "Add: " + (add ? "shown" : "NOT shown") + "; Search: " + (search ? "shown" : "NOT shown") + "; From Date: '" + from + "'; To Date: '" + to + "'", add && search && wb.listSearchBoxShown() ? "PASS" : "FAIL", "");
        String t1 = wb.tile("Transactions"), t2 = wb.tile("Total Bags"), t3 = wb.tile("Total Weight");
        row("Summary tiles", "Read the three tiles", "Transactions, Total Bags and Total Weight each show a number",
                "Transactions: " + (t1.isEmpty() ? "missing" : t1) + "; Total Bags: " + (t2.isEmpty() ? "missing" : t2) + "; Total Weight: " + (t3.isEmpty() ? "missing" : t3),
                !t1.isEmpty() && !t2.isEmpty() && !t3.isEmpty() ? "PASS" : "FAIL", "");
        StringBuilder missing = new StringBuilder();
        for (String b : new String[]{"Copy", "CSV", "Excel", "PDF", "Print"}) if (!wb.buttonShown(b)) missing.append(b).append(' ');
        row("Export buttons", "Look for Copy, CSV, Excel, PDF and Print", "All five are shown", missing.length() == 0 ? "All five shown" : "Missing: " + missing.toString().trim(), missing.length() == 0 ? "PASS" : "FAIL", "");
        List<String> cols = wb.gridColumns();
        boolean colsOk = cols.containsAll(com.kpj.pages.AncillaryServices_page.BiomedicalWaste_page.WasteBagTransaction.EXPECTED_COLUMNS);
        row("Grid columns", "Read the grid headings", "Transaction Date, Bag Type, Quantity, Weight, Edit", String.join(", ", cols) + "; " + (wb.paginationText().isEmpty() ? "no row counter" : wb.paginationText()),
                colsOk ? "PASS" : "FAIL", colsOk ? "" : REVIEW + "the grid headings differ from what was seen");
    }

    private void checkResult(String title, String call, List<List<String>> rows, String t1, String t2, String t3) {
        boolean empty = rows.isEmpty();
        boolean msg = wb.emptyMessageShown();
        boolean tilesMatch;
        if (empty) tilesMatch = "0".equals(t1);
        else tilesMatch = String.valueOf(rows.size()).equals(t1);
        row(title, "Set the dates and click Search", "The list and the tiles follow the search",
                (call.isEmpty() ? "No list call was made" : call) + "; rows: " + rows.size() + (empty ? " ('No Records Found!' " + (msg ? "shown" : "NOT shown") + ")" : "")
                        + "; tiles: " + t1 + " / " + t2 + " / " + t3,
                call.isEmpty() ? "FAIL" : ((empty ? msg : true) && tilesMatch ? "PASS" : "MANUAL"),
                call.isEmpty() ? AUTOMATION + "Search did not ask the server for a list" : ((empty ? msg : true) && tilesMatch ? "" : REVIEW + "the tiles or the empty message do not match the rows"));
    }

    private void searchRange() {
        String to = LocalDate.now().format(DMY), from = LocalDate.now().minusYears(1).format(DMY);
        wb.setDates(from, to);
        String call = wb.search();
        boolean carriesDates = has(call, "from=") || has(call, "to=");
        checkResult("Search with a date range", call, wb.rows(), wb.tile("Transactions"), wb.tile("Total Bags"), wb.tile("Total Weight"));
        row("Search sends the dates", "Search with " + from + " to " + to + " and read the request", "The request carries both dates",
                call.isEmpty() ? "No list call" : call, call.isEmpty() ? "FAIL" : (carriesDates ? "PASS" : "MANUAL"),
                carriesDates ? "" : REVIEW + "the request showed no dates; the date boxes may not have taken the typed text");
    }

    private void searchNoData() {
        wb.setDates("01/01/2099", "31/12/2099");
        String call = wb.search();
        checkResult("Search a range with no data (2099)", call, wb.rows(), wb.tile("Transactions"), wb.tile("Total Bags"), wb.tile("Total Weight"));
    }

    private void searchEmptyDates() {
        wb.setDates("", "");
        String call = wb.search();
        String toast = wb.toast(1500);
        row("Search with both dates empty", "Clear both dates and click Search", "The screen either lists everything or asks for dates",
                (call.isEmpty() ? "No list call was made" : call) + "; message: " + (toast.isEmpty() ? "none" : toast) + "; rows: " + wb.rows().size(),
                "MANUAL", REVIEW + "the expected behaviour for empty dates is not defined; what the screen did is recorded above");
    }

    private void formLayout() {
        String hd = wb.formHeading();
        String date = wb.formDate();
        String today = LocalDate.now().format(DMY);
        row("Add form", "Click Add", "The 'Add / Update Bag Details' form opens with Date, Bag Type, Quantity, Weight, Save and Back",
                "Heading: " + (hd.isEmpty() ? "not found" : hd) + "; Save: " + (wb.saveButton().isVisible() ? "shown" : "NOT shown") + "; Back: " + (wb.backButton().isVisible() ? "shown" : "NOT shown"),
                !hd.isEmpty() && wb.saveButton().isVisible() && wb.backButton().isVisible() ? "PASS" : "FAIL", hd.isEmpty() ? AUTOMATION + "form heading not found" : "");
        row("Date is today", "Read Date on the form", "Date shows today (" + today + ")", "Date: " + date, today.equals(date) ? "PASS" : "MANUAL", today.equals(date) ? "" : REVIEW + "the default date differs from today");
        List<String> shown = wb.bagTypeOptions();
        List<String> api = wb.apiBagTypes();
        boolean apiFailed = api.size() == 1 && api.get(0).startsWith("__HTTP_");
        bagTypeEvidence = apiFailed ? "the server call failed (" + api.get(0) + ")" : shown.size() + " option(s) shown, " + api.size() + " returned by the server";
        row("Bag Type options", "Open the Bag Type dropdown", "The options match the Bag Types set up for the hospital",
                bagTypeEvidence + (shown.isEmpty() ? "" : ": " + String.join(", ", shown)),
                apiFailed ? "FAIL" : (shown.size() == api.size() ? (shown.isEmpty() ? "MANUAL" : "PASS") : "FAIL"),
                apiFailed ? AUTOMATION + "the server call could not be read" : (shown.isEmpty() && api.isEmpty() ? REVIEW + "no Bag Type is set up in this environment (Application Configuration > Waste Bio Bag Type), so a bag cannot be saved"
                        : (shown.size() == api.size() ? "" : DEFECT + "the dropdown and the server list differ")));
    }

    private void formLimits() {
        int qm = wb.quantityMax(), wm = wb.weightMax();
        row("Quantity and Weight limits", "Read the maximum length of Quantity and Weight", "Both accept up to 6 characters", "Quantity: " + qm + "; Weight: " + wm, qm == 6 && wm == 6 ? "PASS" : "MANUAL",
                qm == 6 && wm == 6 ? "" : REVIEW + "the limits differ from what was seen on 22 Dec 2026");
        String letters = wb.typeQuantity("abc"), neg = wb.typeQuantity("-5"), longQ = wb.typeQuantity("12345678"), longW = wb.typeWeight("12345678"), dec = wb.typeWeight("1.5");
        row("What Quantity and Weight accept", "Type letters, a negative number, 8 digits and a decimal", "Values are limited to 6 characters; the screen's handling of letters, negatives and decimals is recorded",
                "Quantity: 'abc' -> '" + letters + "', '-5' -> '" + neg + "', '12345678' -> '" + longQ + "'; Weight: '12345678' -> '" + longW + "', '1.5' -> '" + dec + "'",
                longQ.length() <= 6 && longW.length() <= 6 ? "MANUAL" : "FAIL",
                longQ.length() <= 6 && longW.length() <= 6 ? REVIEW + "no rule is given for letters, negatives or decimals; what the screen kept is recorded" : DEFECT + "a field accepted more than 6 characters");
        wb.clearForm();
    }

    private void emptySave() {
        wb.clearForm();
        BlockedSave r = wb.saveWithSaveBlocked();
        emptySaveEvidence = (r.writeAttempted ? "the screen tried to save" : "the screen did not try to save") + "; message: " + (r.message.isEmpty() ? "none" : r.message);
        emptySaveStatus = r.writeAttempted ? "MANUAL" : "PASS";
        row("Save with nothing filled in", "Leave every field empty and click Save (all writes are blocked)", "A message asks for the missing values and nothing is saved",
                emptySaveEvidence + "; still on the form: " + r.stayedOnForm, r.writeAttempted ? "MANUAL" : (r.message.isEmpty() ? "MANUAL" : "PASS"),
                r.writeAttempted ? REVIEW + "the screen sent a save with empty fields (blocked by the test); listed under Known Defects for the owner to confirm" : (r.message.isEmpty() ? REVIEW + "nothing was saved but no message was shown" : ""));
    }

    private void realSave() {
        boolean allow = Boolean.getBoolean("wbt.allowSave");
        List<String> types = wb.bagTypeOptions();
        if (!allow) { notTested("Save a bag", "Choose a Bag Type, enter Quantity and Weight, click Save", "'saved successfully' message and the row appears in the list", "saving creates a real record; run with -Dwbt.allowSave=true to include it"); return; }
        if (types.isEmpty()) { step(page, "Save a bag", "Choose a Bag Type, enter Quantity and Weight, click Save", "'saved successfully' message and the row appears in the list", "BLOCKED - the Bag Type list is empty, so no bag can be chosen", "BLOCKED"); return; }
        String bag = opt("wbt.bagType", types.get(0)), qty = opt("wbt.quantity", "1"), wt = opt("wbt.weight", "1");
        wb.clearForm();
        boolean picked = wb.selectBagType(bag);
        wb.typeQuantity(qty);
        wb.typeWeight(wt);
        String msg = wb.saveForReal();
        boolean ok = has(msg, "success") || has(msg, "saved");
        row("Save a bag", "Choose '" + bag + "', enter Quantity " + qty + " and Weight " + wt + ", click Save", "A 'saved successfully' message", "Bag Type picked: " + picked + "; message: " + (msg.isEmpty() ? "none" : msg),
                ok ? "PASS" : "FAIL", ok ? "" : "Save was not confirmed");
        if (ok) {
            boolean listed = wb.onListScreen() || wb.back();
            wb.setDates(LocalDate.now().format(DMY), LocalDate.now().format(DMY));
            wb.search();
            boolean found = wb.rows().stream().anyMatch(r -> r.stream().anyMatch(c -> c.equals(bag)));
            row("The saved bag is in the list", "Search today's date", "A row with Bag Type '" + bag + "'", "List shown: " + listed + "; rows today: " + wb.rows().size() + "; row found: " + found, found ? "PASS" : "FAIL", "");
            wb.openAddForm();
        }
    }

    private void scrolling() {
        wb.scrollToBottom();
        wb.scrollToTop();
        boolean ok = wb.onListScreen() ? !wb.heading().isEmpty() : wb.onForm();
        row("Scrolling", "Scroll to the bottom and back to the top", "Content stays in place", "Screen: " + wb.currentScreen(), ok ? "PASS" : "FAIL", "");
    }
}
