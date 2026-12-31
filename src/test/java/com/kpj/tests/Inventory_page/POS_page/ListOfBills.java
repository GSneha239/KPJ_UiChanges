package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Inventory &gt; Point Of Sale &gt; Bill List: saves a REAL sale with its bill, looks for the bill, and checks the filters, buttons and Consolidated Bills. */
public class ListOfBills extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ListOfBills() { super("Inventory_POS_ListOfBills"); }

    public static void main(String[] args) {
        ListOfBills t = new ListOfBills();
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

        meta("List Of Bills", "Inventory > Point Of Sale > Bill List", "&#9888; Saves a REAL pharmacy sale for a test patient, then looks for its bill. Nothing is sent by SMS or e-Bill.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        // ---- a sale of our own
        PharmacySale ps = new PharmacySale(page);
        String sold = ps.quickSale(store, mrn, item, code, "2");
        boolean saved = PurchaseUi.isSuccess(sold);
        if (saved) mrn = ps.saleMrn;
        check("Save a pharmacy sale to work with", "Pharmacysale: store " + store + ", MRN " + mrn + ", " + code + " x 2, Save", "The sale is saved", saved,
                sold + " " + ps.saleNo + " [" + ps.ui.lastHttp + "]");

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

        com.kpj.pages.Inventory_page.POS_page.ListOfBills bl = new com.kpj.pages.Inventory_page.POS_page.ListOfBills(page);
        PurchaseUi ui = bl.ui;
        if (!check("Open Bill List", "Click Inventory -> Point Of Sale -> Bill List", "The list is shown", bl.open(), page.url())) return;
        String dates = ui.value("#bl-from") + " - " + ui.value("#bl-to");
        check("Default dates", "Look at From and To date", "Both are today", dates.equals(today + " - " + today), dates);
        String noMrn = ui.findPatient("#bl-mrn", "");
        check("Find Patient without an MRN", "Click Find Patient with MRN empty", "Please Enter MRN No.", noMrn.toLowerCase().contains("mrn"), noMrn);
        String unknown = ui.findPatient("#bl-mrn", "999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find Patient", "Patient Not Found", unknown.toLowerCase().contains("not found"), unknown);
        int people = ui.patientPopup("Linda Carter");
        check("Search Patient popup", "Click Search Patient, type Linda Carter, Search", "Patients are listed", people > 0, people + " patient(s)");

        // ---- the buttons at the bottom with nothing ticked (no message = the user is left without an answer)
        for (String[] b : new String[][]{{"Submit e-Bill", "select"}, {"Company Approved Amount", "select"}, {"Submit Text Output", "select"}, {"Submit FTP", "select"}}) {
            String m = ui.act(ui.button(b[0]), 5000);
            check("[Button] " + b[0] + " with no bill ticked", "Click " + b[0], "A message says what to select", m.toLowerCase().contains(b[1]), m);
        }
        boolean locked = ui.button("Generate E-Invoice").isDisabled();
        check("[Button] Generate E-Invoice without a payor", "Look at the button", "It is locked until a Consolidated Payor is chosen", locked, locked ? "Locked" : "Not locked");

        // ---- the bill of the sale saved above
        bl.reopen();
        String from = ui.pickDate("bl-from", wide);
        check("Pick From date two months back", "Pick " + wide + " in the calendar", "It is shown", from.equals(wide), from);
        String found = ui.findPatient("#bl-mrn", mrn);
        check("Enter MRN and click Find Patient", "Enter MRN " + mrn + ", Find Patient", "The patient is found", !found.toLowerCase().contains("not found"), found.isEmpty() ? "No error" : found);
        int mine = bl.search();
        String own = bl.rowWith(mrn);
        if (saved && own.isEmpty()) skipped("Find the bill of the sale saved above", from + " - " + today + ", MRN " + mrn + ", Search", "A bill of MRN " + mrn + " is listed",
                "A Credit In Bill sale is only a charge; its bill is made in Billing > OPD Bill. " + mine + " bill(s), server answered " + ui.searchStatus);
        else if (saved) check("Find the bill of the sale saved above", from + " - " + today + ", MRN " + mrn + ", Search", "A bill of MRN " + mrn + " is listed", !own.isEmpty(),
                own.isEmpty() ? "Not listed: " + mine + " bill(s), server answered " + ui.searchStatus : own);
        else skipped("Find the bill of the sale saved above", "Search", "The bill is listed", "No sale could be saved");

        if (paid) {
            boolean chosen = ui.option("Bill kind", "Pharmacy Bills") && ui.option("Pharmacy bill patient type", "OPD");
            int n = bl.search();
            own = bl.rowWith(mrn);
            check("Find the bill of the cash sale saved above", "Pharmacy Bills, OPD, " + from + " - " + today + ", MRN " + mrn + ", Search", "The bill of sale " + cashNo + " is listed", chosen && !own.isEmpty(),
                    own.isEmpty() ? "Not listed: " + n + " bill(s), server answered " + ui.searchStatus : own);
        } else skipped("Find the bill of the cash sale saved above", "Search", "The bill is listed", "No cash sale could be saved");

        // ---- every kind of bill
        page.locator("#bl-mrn").fill("");
        String kindWithBills = "";
        for (String kind : new String[]{"OPD", "IPD", "External", "Pharmacy Credit Invoice"}) {
            boolean chosen = kind.startsWith("Pharmacy") ? ui.option("Bill kind", kind) : ui.option("Bill kind", "Pharmacy Bills") && ui.option("Pharmacy bill patient type", kind);
            int n = bl.search();
            check("[Search] " + kind + (kind.startsWith("Pharmacy") ? "" : " pharmacy bills"), "Choose " + kind + ", " + from + " - " + today + ", Search", "The server answers", chosen && ui.searchStatus == 200, n + " bill(s), server answered " + ui.searchStatus);
            if (n > 0 && bl.rows().count() > 0) { kindWithBills = kind; break; }
        }
        if (kindWithBills.isEmpty()) {
            String m = ui.act(ui.button("Export to Excel"), 5000);
            check("[Button] Export to Excel with an empty list", "Click Export to Excel", "No data available to export!", m.toLowerCase().contains("no data"), m);
            for (String s : new String[]{"[Search] Bill No.", "[Row] View", "[Button] Export to Excel"}) skipped(s, "Use a listed bill", "It works on the bill", "No bill of any kind is listed from " + from + " to " + today);
        } else {
            String bill = bl.billNo(0);
            String file = ui.reaction(ui.button("Export to Excel"));
            check("[Button] Export to Excel", "Click Export to Excel", "A file is downloaded", file.contains("file"), file);
            page.locator("#bl-no").fill(bill);
            int one = bl.search();
            check("[Search] Bill No.", "Type " + bill + ", Search", "Only that bill is listed", one >= 1 && !bl.rowWith(bill).isEmpty(), one + " bill(s)");
            page.locator("#bl-no").fill("NOSUCHBILL999");
            int nothing = bl.search();
            check("[Search] A Bill No. that does not exist", "Type NOSUCHBILL999, Search", "Nothing is listed", nothing == 0 || bl.rows().count() == 0, bl.rows().count() + " bill(s)");
            page.locator("#bl-no").fill(bill);
            bl.search();
            if (bl.rows().count() > 0) check("[Row] View", "Click View on " + bill, "The pharmacy sale of the bill opens", bl.view(0), page.url());
            bl.open();
        }

        // ---- filters
        bl.reopen();
        ui.pickDate("bl-from", wide);
        for (String[] d : com.kpj.pages.Inventory_page.POS_page.ListOfBills.DROPDOWNS) {
            String value = ui.choose(d[0], 0);
            check("[Filter] " + d[1], "Open " + d[1] + ", choose the first", "It can be chosen", !value.isEmpty() && !value.contains("No results"), value);
        }
        bl.search();
        check("[Filter] All together", "Search with every filter set", "The server answers", ui.searchStatus == 200, bl.rows().count() + " bill(s), server answered " + ui.searchStatus);

        // ---- consolidated bills
        bl.reopen();
        ui.pickDate("bl-from", wide);
        boolean tab = bl.openTab("Consolidated Bills");
        for (int i = 0; i < 16 && bl.consolidatedPrints().count() == 0; i++) ui.pause(1000);
        int consolidated = bl.consolidatedPrints().count();
        check("[Tab] Consolidated Bills", "Click Consolidated Bills", "The tab opens", tab, consolidated + " consolidated bill(s)");
        if (consolidated > 0 && bl.consolidatedPrints().first().isEnabled()) {
            int tabs = page.context().pages().size();
            bl.consolidatedPrints().first().click();
            report("[Consolidated Bills] Print", "Click Print on the first one", tabs, ui);
        } else skipped("[Consolidated Bills] Print", "Click Print on a consolidated bill", "The report opens", consolidated + " consolidated bill(s) listed, none can be printed");
        check("[Tab] List of Bills", "Click List of Bills", "The tab opens", bl.openTab("List of Bills"), "");

        addSummary("Patient", mrn);
    }
}
