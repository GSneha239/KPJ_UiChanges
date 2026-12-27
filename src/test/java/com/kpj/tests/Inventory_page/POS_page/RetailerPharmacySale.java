package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.Inventory_page.POS_page.SettlementPayment;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Inventory &gt; Point Of Sale &gt; Retailer Pharmacy Sale: items per salesman number, their totals, and a REAL sale saved from them. */
public class RetailerPharmacySale extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public RetailerPharmacySale() { super("Inventory_POS_RetailerPharmacySale"); }

    public static void main(String[] args) {
        RetailerPharmacySale t = new RetailerPharmacySale();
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

        meta("Retailer Pharmacy Sale", "Inventory > Point Of Sale > Retailer Pharmacy Sale", "&#9888; Saves a REAL pharmacy sale for a test patient from the items keyed in here.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.POS_page.RetailerPharmacySale rs = new com.kpj.pages.Inventory_page.POS_page.RetailerPharmacySale(page);
        PurchaseUi ui = rs.ui;
        if (!check("Open Retailer Pharmacy Sale", "Click Inventory -> Point Of Sale -> Retailer Pharmacy Sale", "The screen is shown", rs.open(), page.url())) return;
        String chosen = rs.selectStore(store);
        check("Select Store", "Select " + store, "It is selected", chosen.contains(store), chosen);
        String supplier = ui.choose("rs-sup", 0);
        check("Supplier", "Open Supplier, choose the first", "A supplier can be chosen", !supplier.isEmpty() && !supplier.contains("No results"), supplier);
        String tax = ui.choose("rs-tax", 0);
        check("Tax Type", "Open Tax Type, choose the first", "A tax type can be chosen", !tax.isEmpty() && !tax.contains("No results"), tax);
        String noItem = rs.enterIn("main #rs-qty");
        check("Quantity without an item", "Press Enter in Quantity", "A message asks for an item", noItem.toLowerCase().contains("please"), noItem);

        String byName = rs.pickItem(true, item, code);
        check("Pick the item by Item Name", "Type " + item + ", pick " + code, "Its Item Code is filled in", ui.value("main #rs-code").contains(code) || byName.contains(code), byName + " / code " + ui.value("main #rs-code"));
        String byCode = rs.pickItem(false, code.substring(0, code.length() - 1), code);
        if (!check("Pick the item by Item Code", "Type " + code.substring(0, code.length() - 1) + ", pick " + code, "Its Item Name is filled in", !ui.value("main #rs-name").isEmpty(), byCode + " / name " + ui.value("main #rs-name"))) return;
        java.util.List<String> batches = rs.openBatches();
        if (!check("Batch List", "Enter in Item Code", "The batches are listed", !batches.isEmpty(), batches.size() + " batch(es): " + String.join(" // ", batches.subList(0, Math.min(3, batches.size()))))) return;
        String batch = "";
        int lines = 0, used = 0;
        for (; used < Math.min(5, batches.size()) && lines == 0; used++) {
            if (used > 0) { rs.pickItem(false, code.substring(0, code.length() - 1), code); rs.openBatches(); }
            batch = rs.chooseBatch(used);
            lines = rs.addLine("3");
        }
        used--;
        double price = PharmacySale.number(ui.value("main #rs-mrp"));
        if (!check("Choose a batch, Quantity 3, Enter", "Click a batch, Quantity 3, Enter, Free Qty Enter", "The item is listed", lines == 1, "Batch " + batch + ", " + lines + " line(s) " + rs.lastMessage)) return;
        if (Double.isNaN(price)) price = PharmacySale.number(rs.mrp(0));
        String three = rs.net(0);
        check("Net Amount of the total", "Look at the total of quantity 3", "3 x " + price + " = " + String.format("%.2f", 3 * price), Math.abs(PharmacySale.number(three) - 3 * price) < 0.011, "Net Amount " + three + " (" + rs.totalsText() + ")");
        String tooMany = rs.changeQuantity(0, "99999");
        check("Quantity above the stock", "Quantity 99999 on the line", "A message says the stock is not enough", tooMany.toLowerCase().contains("stock"), tooMany + " Quantity is now " + rs.quantity(0));
        String before = rs.net(0);
        String zero = rs.quantity(0).equals("0") ? "" : rs.changeQuantity(0, "0");
        String zeroSale = rs.send(0, "Sale");
        check("Sale with quantity 0", "Quantity 0, click Sale", "A message asks for the quantity; Pharmacy Sale does not open", !rs.onSaleScreen(),
                (rs.onSaleScreen() ? "Pharmacy Sale opened with the item" : "Stayed here") + " " + zero + " " + zeroSale + " (Net Amount was " + before + ")");
        if (rs.onSaleScreen() || rs.lineCount() == 0) { rs.open(); rs.selectStore(store); }
        while (rs.lineCount() > 0) if (rs.deleteLine(0) > 5) break;
        for (int i = 0; i < 5 && rs.totalCount() > 0; i++) rs.deleteTotal(0);

        // ---- two salesman numbers
        lines = 0;
        for (int i = 0; i < 2; i++) { rs.pickItem(false, code.substring(0, code.length() - 1), code); rs.openBatches(); rs.chooseBatch(used); lines = rs.addLine("2"); }
        if (check("Add the item twice", "Quantity 2, twice", "Two lines", lines == 2, lines + " line(s) " + rs.lastMessage)) {
            String other = String.valueOf((int) PharmacySale.number(rs.salesman(1).isEmpty() ? "1" : rs.salesman(1)) + 1);
            rs.changeSalesman(1, other);
            check("Another Salesman number", "Salesman number " + other + " on the second line", "A total for each number", rs.totalCount() == 2, rs.totalCount() + " total(s): " + rs.totalsText());
            int left = rs.deleteLine(1);
            check("[Button] Delete line", "Delete the second line", "One line is left", left == 1, left + " line(s)");
            check("The total of the deleted line goes too", "Look at the totals", "One total is left", rs.totalCount() == 1, rs.totalCount() + " total(s): " + rs.totalsText());
            if (rs.totalCount() > 1) check("[Button] Delete total", "Delete the second total", "One total is left", rs.deleteTotal(1) == 1, rs.totalCount() + " total(s)");
        }
        if (rs.totalCount() == 0) return;

        // ---- External Sale, then Sale
        String external = rs.send(0, "External Sale");
        PharmacySale ps = new PharmacySale(page);
        boolean opened = rs.onSaleScreen();
        check("Click External Sale", "Click External Sale on the total", "Pharmacy Sale opens with the item", opened && ps.lineCount() > 0, page.url() + ", " + (opened ? ps.lineCount() + " item line(s) " : "") + external);
        rs.open();
        rs.selectStore(store);
        if (rs.totalCount() == 0) { rs.pickItem(false, code.substring(0, code.length() - 1), code); rs.openBatches(); rs.chooseBatch(used); rs.addLine("2"); }
        if (!check("The item is ready for Sale", "Open the screen again, add the item when it is gone", "A total is listed", rs.totalCount() > 0, rs.totalsText())) return;
        String sale = rs.send(0, "Sale");
        opened = rs.onSaleScreen();
        if (!check("Click Sale", "Click Sale on the total", "Pharmacy Sale opens with the item", opened && ps.lineCount() > 0, page.url() + ", " + (opened ? ps.lineCount() + " item line(s) " : "") + sale)) return;
        ps.closeMimsBanner();
        PharmacySale.Outcome patient = ps.searchMrn(mrn);
        if (patient == PharmacySale.Outcome.MARK_VISIT_CONFIRM && ps.yesToMarkVisit()) { ps.chooseDepartmentWithDoctor("PHYSICIAN", 5); ps.clickMarkVisit(); ps.closeMarkVisit(); ui.pause(2000); }
        check("[Sale] Enter MRN", "Enter MRN " + mrn + ", Find patient", "The patient loads and the item stays", ps.shows(mrn) && ps.lineCount() > 0, patient + ", " + ps.lineCount() + " item line(s) " + ps.lastMessage);
        if (!ps.shows(mrn) || ps.lineCount() == 0) return;
        if (ui.chosen("ps-payor").toLowerCase().contains("select")) ui.choose("ps-payor", 0, "SELFPAY");
        int tabs = page.context().pages().size();
        String toast = ps.save();
        SettlementPayment pay = new SettlementPayment(page, ps.ui);
        if (check("[Sale] Click Save", "Click Save", "The Payment window opens for this cash sale", pay.opened(), pay.opened() ? "Opened, Amount " + pay.amount() : toast)) {
            pay.chooseMode("Cash");
            String added = pay.add();
            if (check("[Payment] Add a Cash payment", "Payment mode Cash, Add", "The payment is listed", pay.lines() == 1, pay.lines() + " payment(s) " + added)) {
                toast = pay.ok();
                if (toast.toLowerCase().matches(".*(till|cash counter).*")) skipped("[Payment] OK; verify success toast message", "Click OK", "The sale is saved", toast + " Open the till in Billing > Cash Desk Management first");
                else if (check("[Payment] OK; verify success toast message", "Click OK", "The sale is saved", PurchaseUi.isSuccess(toast), toast + " [" + ps.ui.lastHttp + "]")) report("[Sale] Verify the sale report opens", "Look for the report", tabs, ui);
            }
        }
        addSummary("Sale", toast);

        addSummary("Patient", mrn);
    }
}
