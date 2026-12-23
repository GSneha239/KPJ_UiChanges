package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Inventory &gt; Purchase &gt; Enquiry Dashboard: save an item enquiry and check that the dashboard counts and lists it, then the tiles,
 * sorting, search, export buttons and date checks. Creates a REAL item enquiry.
 */
public class EnquiryDashboard extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public EnquiryDashboard() { super("Inventory_Purchase_EnquiryDashboard"); }

    public static void main(String[] args) {
        EnquiryDashboard t = new EnquiryDashboard();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private boolean check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        return ok;
    }

    /** Judges the report tab opened by the last click and closes it. */
    private void report(String name, String action, int tabsBefore, PurchaseUi ui) {
        PdfReport.Result r = PdfReport.capture(page, tabsBefore, 20000);
        String expected = "The report opens in a new tab and carries content";
        if (r.png != null && r.png.length > 0) step(r.png, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        else step(page, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        ui.closeOtherTabs();
    }

    @Override
    protected void body() {
        meta("Enquiry Dashboard", "Inventory > Purchase > Enquiry Dashboard",
                "&#9888; Creates a REAL item enquiry and checks that the dashboard counts it as Pending and lists it.");
        String store = System.getProperty("store", "Pharmacy Main Store");
        LocalDate today = LocalDate.now();
        String from = today.minusMonths(2).format(DAY), to = today.plusDays(1).format(DAY);

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.EnquiryDashboard ed =
                new com.kpj.pages.Inventory_page.Purchase_page.EnquiryDashboard(page);
        PurchaseUi ui = ed.ui;
        if (!check("Open Enquiry Dashboard", "Click Inventory -> Purchase -> Enquiry Dashboard", "The dashboard is shown", ed.navigateViaMenu(), page.url())) return;
        String now = today.format(DAY);
        String shown = ui.value("#ed-from") + " to " + ui.value("#ed-to");
        check("Default dates", "Look at From Date and To Date", "Both show today", shown.equals(now + " to " + now), shown);

        List<Integer> before = open(ed, store, from, to);
        if (!check("Search", "Store " + store + ", last 2 months, Search", "Six tiles show their numbers", before.size() == 6, String.valueOf(before))) return;
        ed.openTile(1);
        List<String> old = ed.numbers(0);

        // ---- save an enquiry, the dashboard must count and list it
        String toast = saveEnquiry(store);
        boolean saved = PurchaseUi.isSuccess(toast);
        check("[Prepare] Save an item enquiry", "Item Enquiry: New, store, item, supplier, terms, quantity, Save", "The enquiry is saved", saved, toast);
        ed.navigateViaMenu();
        List<Integer> after = open(ed, store, from, to);
        if (saved && after.size() == 6) {
            check("Enquiry Pending goes up", "Search the dashboard again", "Pending is " + (before.get(1) + 1), after.get(1) == before.get(1) + 1,
                    "Before " + before.get(1) + ", now " + after.get(1));
            ed.openTile(1);
            List<String> added = new ArrayList<>(ed.numbers(0));
            added.removeAll(old);
            check("The new enquiry is listed", "Click Enquiry Pending", "The new enquiry number is in the list", added.size() == 1, "New in the list: " + added);
            addSummary("Enquiry", String.valueOf(added));
        }
        if (after.size() != 6) return;

        for (int tile = 0; tile < 6; tile++) {
            int section = tile / 2;
            ed.openTile(tile);
            int rows = ed.numbers(section).size();
            String name = com.kpj.pages.Inventory_page.Purchase_page.EnquiryDashboard.SECTIONS[section] + (tile % 2 == 0 ? " Complete" : " Pending");
            check("[Tile] " + name, "Click " + name, "The list holds " + after.get(tile) + " record(s)",
                    rows == after.get(tile) || rows >= 10 && rows < after.get(tile), rows + " row(s) listed" + (rows == 0 ? "" : ", first: " + ed.firstRow(section)));
        }

        int section = after.get(5) > 0 ? 2 : after.get(3) > 0 ? 1 : 0;
        String list = com.kpj.pages.Inventory_page.Purchase_page.EnquiryDashboard.SECTIONS[section];
        List<String> asIs = ed.numbers(section);
        ed.sortByFirstColumn(section);
        List<String> up = ed.numbers(section);
        ed.sortByFirstColumn(section);
        List<String> down = ed.numbers(section);
        List<String> sorted = new ArrayList<>(up);
        java.util.Collections.sort(sorted);
        List<String> reversed = new ArrayList<>(down);
        reversed.sort(java.util.Collections.reverseOrder());
        check("[" + list + "] Sort", "Click the first column twice", "Ascending, then descending", up.equals(sorted) && down.equals(reversed), up + " then " + down);
        if (!asIs.isEmpty()) {
            ed.filterList(section, asIs.get(0));
            List<String> hit = ed.numbers(section);
            check("[" + list + "] Search box", "Type " + asIs.get(0), "Only that record is left", hit.size() == 1 && hit.get(0).equals(asIs.get(0)), hit.toString());
            ed.filterList(section, "zzzz");
            check("[" + list + "] Search box, no match", "Type zzzz", "The list is empty", ed.numbers(section).isEmpty(), ed.firstRow(section));
            ed.filterList(section, "");
        }
        for (String b : new String[]{"Copy", "CSV", "Excel", "PDF", "Print"}) {
            String did = ui.reaction(ed.listButton(section, b));
            check("[" + list + "] " + b, "Click " + b, "The list is copied, downloaded or printed", !did.isEmpty(), did);
        }

        ed.pickDates(today.format(DAY), today.minusMonths(1).format(DAY));
        String refused = ed.searchRefused();
        check("From Date after To Date", "Pick From Date today and To Date last month, Search", "The search is refused",
                refused.toLowerCase().contains("greater"), refused);
        addSummary("Tiles", before + " before, " + after + " after");
    }

    private List<Integer> open(com.kpj.pages.Inventory_page.Purchase_page.EnquiryDashboard ed, String store, String from, String to) {
        ed.chooseStore(store);
        ed.pickDates(from, to);
        ed.search();
        return ed.counts();
    }

    private String saveEnquiry(String store) {
        com.kpj.pages.Inventory_page.Purchase_page.ItemEnquiry ie = new com.kpj.pages.Inventory_page.Purchase_page.ItemEnquiry(page);
        if (!ie.navigateViaMenu(BASE)) return "Item Enquiry did not open";
        ie.clickNew();
        ie.selectStore();
        ie.clickGetItems();
        ie.selectPickerStore();
        ie.enterItemName("Panadol");
        ie.clickSearch();
        ie.tickFirstItem();
        ie.clickOk();
        ie.selectSupplier();
        ie.clickAddTermsAndCondition();
        if (ie.termsDialogOpen()) {
            ie.selectPaymentTerms();
            ie.selectTermsCondition();
            ie.clickAddInTermsDialog();
            ie.clickOkTermsDialog();
        }
        ie.enterQuantityAndRemarks("10", "Enquiry dashboard check");
        String toast = ie.saveAndGetToast();
        return toast.isEmpty() ? ie.lastSaveDiagnostics : toast;
    }
}
