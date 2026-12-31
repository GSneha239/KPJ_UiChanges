package com.kpj.tests.Ip;

import com.kpj.pages.Billing_page.TrackingListCreditAdmin;
import com.kpj.pages.newui.TrackingListPage;
import com.kpj.pages.newui.TrackingListPage.Bill;
import com.microsoft.playwright.Page;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Billing &gt; Tracking List For Credit Admin on the new UI, the same flow as the old Billing_page script: assign a
 * bill, re-assign it, Remark, Reminder, Demand letter, filters, MRN search, Export to Excel, Helpdesk.
 * Saves on every run (one more bill is taken for follow-up). Send email is never clicked.
 */
public class TrackingListCreditAdminUiTest extends IpUiBase {

    private static final String WHO = "(?i).*(test|qa |\\bts ).*";
    private static final String ASSIGN = System.getProperty("tcc.assignee", "Muniroh binti Azizan");
    private static final String REASSIGN = System.getProperty("tcc.updateTo", "Kamal Azmi bin Zainuddin");

    public TrackingListCreditAdminUiTest() { super("Billing_TrackingListCreditAdmin", "Tracking List For Credit Admin", "/billing/credit-admin-tracking", "Tracking"); }

    @Override
    protected String area() { return "Billing"; }

    private static boolean ok(String message) {
        String m = message.toLowerCase();
        return m.matches("(?s).*(success|saved).*") && !m.matches("(?s).*(error|fail).*");
    }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    private static boolean asksForBill(String message) { return message.toLowerCase().contains("select") && message.toLowerCase().contains("bill"); }

    @Override
    protected void screen() {
        TrackingListPage t = new TrackingListPage(page);
        List<String> serverErrors = new java.util.ArrayList<>();
        page.onResponse(r -> { if (r.url().contains("/api/") && r.status() >= 400) serverErrors.add(r.status() + " " + r.url().replaceAll(".*/api/", "")); });
        check("Screen sections", "Read the screen", "Filters, both tabs, Export to Excel, Save and Update", t.tabTitles(),
                has("Search") && has("Save") && has("Update") && has("Export to Excel"));

        String from = t.fromDate(LocalDate.now().minusMonths(6).withDayOfMonth(7).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        t.search();
        Bill bill = t.pick(false, WHO);
        check("Search", "From date " + from + ", Search", "Bills not yet followed up are listed", t.tabTitles(), bill != null);
        if (bill == null) return;

        String m = t.save();
        check("Save with nothing ticked", "Click Save", "A message asks to select a bill", shown(m), asksForBill(m));
        t.tab(true);
        m = t.update();
        check("Update with nothing ticked", "Tracking list tab, click Update", "A message asks to select a bill", shown(m), asksForBill(m));

        t.tab(false);
        t.tick(false, bill.number());
        String assigned = t.assign(false, bill.number(), ASSIGN);
        check("Tick a bill and assign it", "Tick " + bill.number() + " (" + bill.name() + "), Follow-up assigned to " + ASSIGN, "The person is shown",
                assigned, assigned.equals(ASSIGN));
        m = t.save();
        check("Save - success message", "Click Save", "A success toast message is shown", shown(m), ok(m));

        t.mrn(bill.mrn());        // the lists show 10 bills only: search by MRN to find this one
        t.search();
        t.tab(false);
        boolean left = t.listed(false, bill.number()) == 0;
        t.tab(true);
        int records = t.listed(true, bill.number());
        String now = records > 0 ? t.assignee(true, bill.number()) : "";
        check("Verify the bill moved", "Search by MRN " + bill.mrn() + ", read both tabs", "Gone from the first tab, on Tracking list with " + assigned,
                (left ? "left the first tab" : "STILL on the first tab") + "; " + (records > 0 ? "on Tracking list with " + now : "NOT on Tracking list"), left && records > 0 && now.equals(assigned));
        if (records == 0) return;

        t.tick(true, bill.number());
        String reassigned = t.assign(true, bill.number(), REASSIGN);
        m = t.update();
        check("Re-assign and Update", "Follow-up assigned to " + REASSIGN + ", Update", "A success toast message is shown", shown(m), ok(m));
        t.search();
        t.tab(true);
        now = t.listed(true, bill.number()) > 0 ? t.assignee(true, bill.number()) : "not listed";
        check("Verify the update is kept", "Search again", bill.number() + " shows " + reassigned, now, now.equals(reassigned));

        int before = t.listed(true, bill.number());
        t.tick(true, bill.number());
        m = t.save();
        t.search();
        t.tab(true);
        int after = t.listed(true, bill.number());
        check("Save on the Tracking list tab", "Tick the already tracked bill, click Save", "No second tracking record",
                shown(m) + "; listed " + before + " -> " + after + " time(s)", after == before);

        String stamp = String.valueOf(System.currentTimeMillis() % 1_000_000);
        section("Remark", () -> remark(t, bill, stamp));
        section("Reminder", () -> letter(t, bill, "Reminder", "Reminder", "Payment reminder for bill " + bill.number() + " (ref " + stamp + ")"));
        section("Demand letter", () -> letter(t, bill, "Demand letter", "Demand", "Demand for payment of bill " + bill.number() + " within 14 days (ref " + stamp + ")"));
        section("Filters", () -> filters(t, bill, reassigned));
        section("MRN search", () -> { reopen(t, from); mrnSearch(t, bill); });
        section("Export to Excel", () -> export(t, bill, from));
        section("Helpdesk", () -> { reopen(t, from); helpdesk(t, bill); });
        addSummary("Bill followed up", bill.number() + " (MRN " + bill.mrn() + ", " + bill.name() + "), assigned to " + assigned + " then " + reassigned);
        addSummary("Server errors", serverErrors.isEmpty() ? "none" : serverErrors.toString());
        addSummary("Not clicked", "Send email (it would message the patient)");
    }

    private void remark(TrackingListPage t, Bill bill, String stamp) {
        t.tick(true, bill.number());
        boolean opened = t.open(bill.number(), "Remark");
        check("Open Remark", "Click Remark on the row", "The Remark popup opens", opened ? dialogText() : "Did not open", opened);
        if (!opened) return;
        String m = t.saveRemark("");
        check("Save an empty remark", "Leave Remark empty, Save", "A message asks for the remark", shown(m) + (m.isEmpty() ? "; popup: " + t.popupText() : ""), !m.isEmpty() && !ok(m));
        String text = "Patient contacted by phone about the balance (ref " + stamp + ")";
        m = t.saveRemark(text);
        check("Save a remark", text, "A success toast message is shown", shown(m), ok(m));
        if (page.locator("[role=dialog]:visible:not(.p-datepicker-panel)").count() == 0) {
            t.tick(true, bill.number());        // the row buttons are off until the bill is ticked
            t.open(bill.number(), "Remark");
        }
        String history = t.viewRemarks();
        check("View remark", "Open View remark", "The saved remark is listed", history, history.contains("ref " + stamp));
        t.close();
    }

    private void letter(TrackingListPage t, Bill bill, String name, String button, String text) {
        t.tick(true, bill.number());
        boolean opened = t.open(bill.number(), button);
        check("Open " + name, "Click " + button + " on the row", "The " + name + " popup opens", opened ? "Opened" : "Did not open", opened);
        if (!opened) return;
        String m = t.saveLetter(text);
        check("Save the " + name, text, "A success toast message is shown", shown(m), ok(m));
        if (page.locator("[role=dialog]:visible:not(.p-datepicker-panel)").count() > 0) t.close();
        t.tick(true, bill.number());
        if (t.open(bill.number(), button)) {
            String kept = t.letterText();
            check("Reopen the " + name, "Click " + button + " again", "The saved text is loaded", kept, kept.contains(text));
            t.close();
        }
    }

    /** Clears the MRN and both filters (the screen keeps them), sets the From date and searches. */
    private void reopen(TrackingListPage t, String from) {
        closeDialog();
        t.mrn("");
        t.filter(0, "");
        t.filter(1, "");
        t.fromDate(from);
        t.search();
    }

    private void filters(TrackingListPage t, Bill bill, String person) {
        String to = t.filter(0, person);
        t.search();
        t.tab(true);
        boolean listed = t.listed(true, bill.number()) > 0;
        check("Filter by Assign to", "Assign to " + person + ", Search", bill.number() + " is listed", "Assign to shows " + to + "; " + (listed ? "listed" : "not listed"), listed);
        t.filter(0, "");
        String other = ASSIGN;
        String by = t.filter(1, other);
        t.search();
        t.tab(true);
        boolean absent = t.listed(true, bill.number()) == 0;
        check("Filter by Assign by (someone else)", "Assign by " + other + ", Search", bill.number() + " is not listed", "Assign by shows " + by + "; " + (absent ? "not listed" : "LISTED"),
                by.equals(other) && absent);
        t.filter(1, "");

        String me = System.getProperty("tl.me", "Employee 1301");
        by = t.filter(1, me);
        t.search();
        t.tab(true);
        boolean mine = t.listed(true, bill.number()) > 0;
        check("Filter by Assign by (yourself)", "Assign by " + me + " (the logged-in user), Search", bill.number() + " is listed",
                "Assign by shows " + by + "; " + (mine ? "listed" : "not listed"), by.equals(me) && mine);
        t.filter(1, "");
    }

    private void mrnSearch(TrackingListPage t, Bill bill) {
        t.mrn("");
        String m = t.findPatient();
        check("Find patient with no MRN", "Click Find patient", "A message asks for the MRN", shown(m), m.toLowerCase().contains("mrn"));
        t.mrn("9999999999");
        m = t.findPatient();
        check("Find patient with a wrong MRN", "MRN 9999999999, Find patient", "Patient not found", shown(m), m.toLowerCase().contains("not found") || m.toLowerCase().contains("no patient"));
        t.mrn(bill.mrn());
        t.findPatient();
        t.search();
        t.tab(true);
        List<String> mrns = t.mrns();
        check("Search by MRN", "MRN " + bill.mrn() + ", Search", "Only this patient's bills",
                mrns + " | " + t.tabTitles() + " | From " + page.locator("#cat-from").inputValue() + ", MRN box " + page.locator("#cat-mrn").inputValue(), !mrns.isEmpty() && mrns.stream().allMatch(bill.mrn()::equals));

        t.mrn("");
        String picked = t.searchPatient(bill.mrn());
        check("Search patient popup", "Click Search patient, MRN " + bill.mrn() + ", Search, pick the patient", "The MRN and patient details are filled",
                "MRN box " + picked + (has(bill.mrn()) ? "; details shown" : ""), picked.equals(bill.mrn()));
        t.search();
        t.tab(true);
        mrns = t.mrns();
        check("Search after picking the patient", "Click Search", "Only this patient's bills", mrns.toString(), !mrns.isEmpty() && mrns.stream().allMatch(bill.mrn()::equals));
    }

    private void export(TrackingListPage t, Bill bill, String from) {
        reopen(t, from);
        t.tab(false);
        List<String> onScreen = t.numbers(false);
        try {
            Path file = t.export(Paths.get(System.getProperty("devhis.outdir", "test-output-nhistestl2"), "downloads", "TrackingListCreditAdmin"));
            List<List<String>> rows = TrackingListCreditAdmin.readXlsx(file);
            String text = rows.toString();
            check("Export to Excel", "Click Export to Excel, read the workbook", "An .xlsx with the column headings is downloaded",
                    file.getFileName() + ": " + rows.size() + " rows; " + (text.length() > 600 ? text.substring(0, 600) : text), text.contains("Bill") && rows.size() > 1);
            List<String> missing = onScreen.stream().filter(n -> !text.contains(n)).toList();
            check("Export matches the screen", "Look for the listed bills in the workbook", "All " + onScreen.size() + " bills of the first tab are in it",
                    missing.isEmpty() ? "All found" : "Missing: " + missing, missing.isEmpty() && !onScreen.isEmpty());
        } catch (Exception e) {
            check("Export to Excel", "Click Export to Excel", "An .xlsx is downloaded", String.valueOf(e.getMessage()).split("\n")[0], false);
        }
    }

    private void helpdesk(TrackingListPage t, Bill bill) {
        t.mrn(bill.mrn());
        t.search();
        t.tab(true);
        t.tick(true, bill.number());
        Page help = t.helpdesk(bill.number());
        String text = help.locator("body").innerText();
        boolean ok = help.url().toLowerCase().matches(".*(patient-history|help).*") && text.contains(bill.mrn());
        step(help, "Open Helpdesk", "Click the Helpdesk button on the row", "The patient's history opens for MRN " + bill.mrn(),
                help.url() + (text.contains(bill.mrn()) ? "; shows the MRN" : "; the MRN is not shown"), ok ? "PASS" : "FAIL");
        if (help != page) { help.close(); page.bringToFront(); }
    }
}
