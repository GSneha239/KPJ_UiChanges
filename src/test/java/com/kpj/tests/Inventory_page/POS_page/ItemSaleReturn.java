package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Inventory &gt; Point Of Sale &gt; Item Sale Return: saves a REAL sale, returns a part of it, and looks for the return in the list. */
public class ItemSaleReturn extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ItemSaleReturn() { super("Inventory_POS_ItemSaleReturn"); }

    public static void main(String[] args) {
        ItemSaleReturn t = new ItemSaleReturn();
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

    /** The whole return for a new patient: a sale, Get sales, quantity 1 with a reason, Save. Returns the message shown. */
    private String returnOne(com.kpj.pages.Inventory_page.POS_page.ItemSaleReturn sr, PharmacySale ps, String mrn, String store, String item, String code, String remark) {
        String sold = ps.saleTo(store, mrn, "SELFPAY", item, code, "2");
        if (!PurchaseUi.isSuccess(sold)) return "No sale could be saved for MRN " + mrn + ": " + sold;
        if (!sr.openList() || !sr.openNew()) return "The new return form did not open";
        sr.ui.findPatient("#r-mrn", mrn);
        if (!sr.ui.chosen("r-store").contains(store)) sr.ui.choose("r-store", 0, store);
        if (sr.getSales() <= 0) return "Get sales shows no sale of MRN " + mrn;
        sr.pickSale(ps.saleNo);
        sr.tickLine();
        sr.returnQuantity("1");
        sr.lineRemark();
        sr.remark(remark);
        return sr.save();
    }

    @Override
    protected void body() {
        String mrn = System.getProperty("mrn", "1100338867");
        String store = System.getProperty("pos.store", "Pharmacy Main Store");
        String item = System.getProperty("pos.item", "Panadol"), code = System.getProperty("pos.code", "PH10000000");
        String today = LocalDate.now().format(DAY), wide = LocalDate.now().minusMonths(2).format(DAY);

        meta("Item Sale Return", "Inventory > Point Of Sale > Item Sale Return", "&#9888; Saves a REAL pharmacy sale for a test patient and a REAL return of a part of it; registers a NEW test patient when the first one has a return waiting for approval.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        // ---- a sale of our own
        PharmacySale ps = new PharmacySale(page);
        String sold = ps.quickSale(store, mrn, item, code, "2");
        boolean saved = PurchaseUi.isSuccess(sold);
        if (saved) mrn = ps.saleMrn;
        check("Save a pharmacy sale to work with", "Pharmacysale: store " + store + ", MRN " + mrn + ", " + code + " x 2, Save", "The sale is saved", saved,
                sold + " " + ps.saleNo + " [" + ps.ui.lastHttp + "]");

        com.kpj.pages.Inventory_page.POS_page.ItemSaleReturn sr = new com.kpj.pages.Inventory_page.POS_page.ItemSaleReturn(page);
        PurchaseUi ui = sr.ui;
        if (!check("Open Item Sale Return", "Click Inventory -> Point Of Sale -> Item Sale Return", "The list is shown", sr.openList(), page.url())) return;
        String none = sr.print();
        check("Print with no return ticked", "Click Print", "A message asks to select a return", none.toLowerCase().contains("select"), none);
        ui.pickDate("sr-from", wide);
        ui.pickDate("sr-to", today);
        String unknown = ui.findPatient("#sr-mrn", "999999999999");
        check("[List] MRN that does not exist", "Enter MRN 999999999999, Find Patient", "Patient Not Found", unknown.toLowerCase().contains("not found"), unknown);
        int people = ui.patientPopup("Linda Carter");
        check("[List] Search Patient popup", "Click Search Patient, type Linda Carter, Search", "Patients are listed", people > 0, people + " patient(s)");

        if (!check("Click New", "Click New", "The return form opens", sr.openNew(), page.url())) return;
        String empty = sr.save();
        check("Save an empty form", "Click Save", "A message asks for the patient", empty.toLowerCase().contains("patient"), empty);
        unknown = ui.findPatient("#r-mrn", "999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find patient", "Patient Not Found", unknown.toLowerCase().contains("not found"), unknown);
        String noNumber = sr.searchBySaleNo("");
        check("Sale search without a number", "Click Sale search with the number empty", "A message asks for the sale number", noNumber.toLowerCase().contains("sales no") || noNumber.toLowerCase().contains("select patient"), noNumber);
        String found = ui.findPatient("#r-mrn", mrn);
        check("Enter MRN and click Find patient", "Enter MRN " + mrn + ", Find patient", "The patient is loaded", !found.toLowerCase().contains("not found"), found.isEmpty() ? "No error" : found);
        String chosenStore = ui.chosen("r-store");
        if (!chosenStore.contains(store)) chosenStore = ui.choose("r-store", 0, store);
        check("Select Store", "Select " + store, "It is selected", chosenStore.contains(store), chosenStore);

        int sales = sr.getSales();
        if (!check("Click Get sales", "Click Get sales, Search in the popup", "The patient's sales are listed", sales > 0, sales < 0 ? "The popup did not open " + sr.lastMessage : sales + " sale(s)")) return;
        String picked = sr.pickSale(ps.saleNo);
        if (!check("Tick a sale and its item, OK", "Tick " + (ps.saleNo.isEmpty() ? "the first sale" : ps.saleNo) + ", tick its item, OK", "The item comes to the form", sr.lineCount() > 0, picked + ": " + sr.lineCount() + " item line(s)")) return;
        if (!ps.saleNo.isEmpty()) check("The sale saved above is offered", "Look at the ticked sale", ps.saleNo, picked.contains(ps.saleNo), picked);
        sr.tickLine();
        String zero = sr.returnQuantity("0");
        String zeroSave = sr.save();
        check("Return quantity 0", "Return quantity 0, Save", "A message asks for a quantity or the remark", !zeroSave.isEmpty() && !PurchaseUi.isSuccess(zeroSave), "Quantity " + zero + ": " + zeroSave);
        String tooMany = sr.returnQuantity("999");
        check("Return more than was sold", "Return quantity 999", "It is brought down to what was sold", !tooMany.equals("999"), "The box shows " + tooMany);
        String one = sr.returnQuantity("1");
        String net = sr.netReturn();
        check("Return a part", "Return quantity 1", "Net return amount is above 0", one.equals("1") && net.matches(".*[1-9].*"), "Quantity " + one + ", Net return amount " + net);
        String reason = sr.lineRemark();
        check("Reason on the line", "Open Remark on the line", "A reason can be chosen", !reason.isEmpty(), reason);
        String noRemark = sr.save();
        check("Save without the Remark", "Click Save", "Please Enter Remark", noRemark.toLowerCase().contains("remark"), noRemark);
        String remark = "AUTO return " + System.currentTimeMillis() % 100000;
        sr.remark(remark);
        int tabs = page.context().pages().size();
        String toast = sr.save();
        // a return waits for approval and blocks the patient's next one, and the list does not show it to approve: use a new patient
        if (toast.toLowerCase().contains("pending for approval")) {
            skipped("Save the return for MRN " + mrn, "Remark " + remark + ", Save", "The return is saved", toast + " A new patient is used");
            com.kpj.pages.Inventory_page.POS_page.CompanyPatient patient = new com.kpj.pages.Inventory_page.POS_page.CompanyPatient(page, ui);
            com.kpj.pages.Op_page.RegistrationPage.PatientProfile p = com.kpj.pages.Op_page.RegistrationPage.PatientProfile.random();
            String fresh = patient.register(p, ATTACH, "", "");
            if (!check("Register a new patient for the return", "OP -> Registration, " + p.patientLine() + ", self pay, Save", "The patient is saved", !fresh.isEmpty(), fresh.isEmpty() ? patient.said : "MRN " + fresh)) return;
            mrn = fresh;
            toast = returnOne(sr, ps, mrn, store, item, code, remark);
        }
        boolean done = PurchaseUi.isSuccess(toast);
        if (!check("Click Save; verify success toast message", "Remark " + remark + ", Save", "The return is saved", done, toast + " [" + ui.lastHttp + "]")) return;
        report("Verify the return report opens", "Look for the report", tabs, ui);

        // ---- the return in the list
        if (!page.url().replaceFirst("\\?.*", "").endsWith(com.kpj.pages.Inventory_page.POS_page.ItemSaleReturn.ROUTE)) sr.openList();
        ui.ready("Search");
        ui.choose("sr-store", 0, store);
        ui.pickDate("sr-from", wide);
        ui.pickDate("sr-to", today);
        ui.findPatient("#sr-mrn", mrn);
        String seen = "";
        for (String type : new String[]{"Normal", "Credit Note", "All"}) {
            boolean chosen = ui.option("Return type", type);
            int n = sr.search();
            if (seen.isEmpty()) seen = sr.rowWith(remark);
            check("[Return type] " + type, "Choose " + type + ", Search", "The server answers", chosen && ui.searchStatus == 200, n + " return(s), server answered " + ui.searchStatus);
        }
        String from = ui.pickDate("sr-from", wide);
        ui.pickDate("sr-to", today);
        int n = sr.search();
        if (seen.isEmpty()) seen = sr.rowWith(remark);
        check("Find the saved return in the list", from + " - " + today + ", " + store + ", MRN " + mrn + ", All, Search", "The return is listed", !seen.isEmpty(),
                seen.isEmpty() ? "Not listed: " + n + " return(s) shown, server answered " + ui.searchStatus : seen);
        if (seen.isEmpty()) {
            for (String s : new String[]{"Print the return", "[Button] Modify"}) skipped(s, "Tick the saved return", "It works on the return", "The saved return is not in the list, so it cannot be ticked");
        } else {
            sr.tick(remark);
            tabs = page.context().pages().size();
            sr.print();
            report("Print the return", "Tick it, click Print", tabs, ui);
            ui.action("Modify").click();
            ui.pause(4000);
            check("[Button] Modify", "Click Modify on the return", "It opens with its remark", ui.value("#r-rmk").equals(remark), ui.value("#r-rmk") + " " + page.url());
        }
        check("[Button] Back", "Click New, then Back", "The list is shown", sr.openList() && sr.openNew() && sr.back(), page.url());
        addSummary("Return", toast);

        addSummary("Patient", mrn);
    }
}
