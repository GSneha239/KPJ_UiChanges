package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Inventory &gt; Point Of Sale &gt; Item Sale List: saves a REAL sale, looks for it, and checks the search, the filters and both prints. */
public class ItemSaleList extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ItemSaleList() { super("Inventory_POS_ItemSaleList"); }

    public static void main(String[] args) {
        ItemSaleList t = new ItemSaleList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private boolean check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        return ok;
    }

    private void skipped(String name, String action, String expected, String reason) { step(page, name, action, expected, reason, "SKIPPED"); }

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
        String mrn = System.getProperty("mrn", "1100338867");
        String store = System.getProperty("pos.store", "Pharmacy Main Store");
        String item = System.getProperty("pos.item", "Panadol"), code = System.getProperty("pos.code", "PH10000000");
        String today = LocalDate.now().format(DAY), wide = LocalDate.now().minusMonths(2).format(DAY);

        meta("Item Sale List", "Inventory > Point Of Sale > Item Sale List", "&#9888; Saves a REAL pharmacy sale for a test patient, then looks for it in the list and prints from it.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        // ---- a sale of our own
        PharmacySale ps = new PharmacySale(page);
        String sold = ps.quickSale(store, mrn, item, code, "2");
        boolean saved = PurchaseUi.isSuccess(sold);
        if (saved) mrn = ps.saleMrn;
        check("Save a pharmacy sale to work with", "Pharmacysale: store " + store + ", MRN " + mrn + ", " + code + " x 2, Save", "The sale is saved", saved,
                sold + " " + ps.saleNo + " [" + ps.ui.lastHttp + "]");

        String chargeNo = ps.saleNo;
        // ---- a cash sale: it makes a bill at once, a Credit In Bill sale is only a charge
        com.kpj.pages.Inventory_page.POS_page.CashDesk desk = new com.kpj.pages.Inventory_page.POS_page.CashDesk(page, ps.ui);
        boolean till = desk.open() && desk.isOpen();
        String opened = "";
        if (!till) { opened = desk.openTill("", "Afternoon Shift", 10); till = desk.isOpen(); }
        check("The till is open", "Billing -> Cash Desk Management" + (opened.isEmpty() ? "" : ", Afternoon Shift, 10 notes of RM10, Open Till"), "Open", till, desk.status() + " " + opened);
        String cash = till ? ps.cashSale(store, mrn, code, "2") : "The till is closed";
        boolean paid = PurchaseUi.isSuccess(cash);
        String cashNo = ps.saleNo;
        check("Save a cash sale and take the payment", "Retailer Pharmacy Sale: " + code + " x 2, Sale, MRN " + mrn + ", Save, Cash, Add, OK", "The sale is saved", paid,
                cash + " " + cashNo + " [" + ps.ui.lastHttp + "]");

        com.kpj.pages.Inventory_page.POS_page.ItemSaleList list = new com.kpj.pages.Inventory_page.POS_page.ItemSaleList(page);
        PurchaseUi ui = list.ui;
        if (!check("Open Item Sale List", "Click Inventory -> Point Of Sale -> Item Sale List", "The list is shown", list.open(), page.url())) return;
        String dates = ui.value("#is-from") + " - " + ui.value("#is-to");
        check("Default dates", "Look at From date and To date", "Both are today", dates.equals(today + " - " + today), dates);
        String none = list.print();
        check("Print with no sale ticked", "Click Print", "A message asks to select a sale", none.toLowerCase().contains("select"), none);
        none = list.printDrugLabel();
        check("Print drug label with no sale ticked", "Click Print drug label", "A message asks to select a sale", none.toLowerCase().contains("select"), none);
        String unknown = ui.findPatient("#is-mrn", "999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find Patient", "Patient Not Found", unknown.toLowerCase().contains("not found"), unknown);
        int people = ui.patientPopup("Linda Carter");
        check("Search Patient popup", "Click Search Patient, type Linda Carter, Search", "Patients are listed", people > 0, people + " patient(s)");

        // ---- our own sale
        String shown = list.selectStore(store);
        check("Select Store", "Select " + store, "It is selected", shown.contains(store), shown);
        String found = ui.findPatient("#is-mrn", mrn);
        check("Enter MRN and click Find Patient", "Enter MRN " + mrn + ", Find Patient", "No error is shown", found.isEmpty() || PurchaseUi.isSuccess(found), found.isEmpty() ? "No error" : found);
        list.search();
        String own = list.rowWith(chargeNo.isEmpty() ? mrn : chargeNo);
        if (saved) check("Find the sale saved above", "Today, " + store + ", MRN " + mrn + ", Search", "Sale " + chargeNo + " is listed", !own.isEmpty(),
                own.isEmpty() ? "Not listed: " + list.rows().count() + " sale(s) shown, server answered " + ui.searchStatus : own);
        else skipped("Find the sale saved above", "Search", "The sale is listed", "No sale could be saved");

        page.locator("#is-mrn").fill("");
        if (paid) {
            int n = list.search();
            own = list.rowWith(cashNo.isEmpty() ? mrn : cashNo);
            check("Find the cash sale saved above", "Today, " + store + ", no MRN, Search", "Sale " + cashNo + " is listed", !own.isEmpty(),
                    own.isEmpty() ? "Not listed: " + n + " sale(s) shown, server answered " + ui.searchStatus : own);
        } else skipped("Find the cash sale saved above", "Search", "The sale is listed", "No cash sale could be saved");

        // ---- everything of the last two months
        String from = ui.pickDate("is-from", wide);
        check("Pick From date two months back", "Pick " + wide + " in the calendar", "It is shown", from.equals(wide), from);
        for (String type : new String[]{"OPD", "IPD", "External", "All"}) {
            boolean chosen = ui.option("Patient type", type);
            int n = list.search();
            String other = "";
            for (int i = 0; i < Math.min(n, 15) && !type.equals("All"); i++) {
                String t = ui.cell(list.rows().nth(i), "Patient type");
                if (!t.isEmpty() && !t.toLowerCase().contains(type.toLowerCase().substring(0, 3))) other = t;
            }
            check("[Patient type] " + type, "Choose " + type + ", Search", "The server answers and only " + type + " sales are listed", chosen && ui.searchStatus == 200 && other.isEmpty(),
                    n + " sale(s), server answered " + ui.searchStatus + (other.isEmpty() ? "" : ", one is " + other));
        }
        int all = list.rows().count();
        if (all == 0) {
            String why = "No sale is listed for " + store + " from " + wide + " to " + today;
            for (String s : new String[]{"Column filter", "Items of a sale", "Print", "Print drug label"}) skipped(s, "Tick a sale", "It works on the ticked sale", why);
            return;
        }
        String saleNo = java.util.regex.Pattern.compile("SALE\\w+").matcher(list.rows().first().innerText()).results().map(java.util.regex.MatchResult::group).findFirst().orElse("");
        if (!saleNo.isEmpty()) {
            int left = list.filter("saleNo", saleNo);
            check("[Column filter] Item sale no.", "Type " + saleNo, "Only that sale is left", left == 1 && !list.rowWith(saleNo).isEmpty(), "Before " + all + ", now " + left);
            left = list.filter("saleNo", "NOSUCHSALE");
            check("[Column filter] A number that does not exist", "Type NOSUCHSALE", "Nothing is left", left == 0, left + " row(s)");
            list.filter("saleNo", "");
        }
        int lines = list.tick(0);
        check("Tick a sale: its items are listed", "Tick " + saleNo, "One or more item lines", lines > 0, lines + " line(s): " + list.items());
        if (list.tapering().count() > 0 && list.tapering().first().isEnabled()) {
            list.tapering().first().click();
            ui.pause(2000);
            boolean open = page.locator("[role=dialog]:visible").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText("Tapering")).count() > 0;
            check("[Button] View Tapering Dosage", "Click it on the item", "The tapering details open", open, open ? "Opened" : "");
            page.keyboard().press("Escape");
            ui.pause(900);
        } else skipped("[Button] View Tapering Dosage", "Click it on the item", "The tapering details open", "The button is locked: the item has no tapering dosage");
        int tabs = page.context().pages().size();
        String printed = list.print();
        report("Print the ticked sale", "Click Print" + (printed.isEmpty() ? "" : " (" + printed + ")"), tabs, ui);
        tabs = page.context().pages().size();
        printed = list.printDrugLabel();
        report("Print the drug label of the ticked sale", "Click Print drug label" + (printed.isEmpty() ? "" : " (" + printed + ")"), tabs, ui);
        list.untick(0);

        // ---- the other search boxes
        page.locator("#is-item").fill(item);
        int withItem = list.search();
        String lineText = withItem > 0 && list.tick(0) > 0 ? list.items() : "";
        check("[Search] Item name", "Type " + item + ", Search, tick the first sale", "The sale has that item", withItem == 0 ? ui.searchStatus == 200 : lineText.toLowerCase().contains(item.toLowerCase()),
                withItem + " sale(s) " + lineText);
        page.locator("#is-item").fill("NOSUCHITEM999");
        int noItem = list.search();
        check("[Search] An item that does not exist", "Type NOSUCHITEM999, Search", "Nothing is listed", noItem == 0, noItem + " sale(s)");
        page.locator("#is-item").fill("");
        page.locator("#is-bar").fill("NOBARCODE999");
        int noCode = list.search();
        check("[Search] A barcode that does not exist", "Type NOBARCODE999 in QR / Barcode, Search", "Nothing is listed", noCode == 0, noCode + " sale(s)");
        page.locator("#is-bar").fill("");
        page.getByLabel("Consignment").first().check();
        int consignment = list.search();
        check("[Search] Consignment", "Tick Consignment, Search", "The server answers", ui.searchStatus == 200, consignment + " sale(s), server answered " + ui.searchStatus);

        addSummary("Patient", mrn);
    }
}
