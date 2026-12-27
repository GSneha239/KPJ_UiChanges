package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.Inventory_page.POS_page.CashDesk;
import com.kpj.pages.Inventory_page.POS_page.OpdBill;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.Inventory_page.POS_page.PharmacySelfSettlement;
import com.kpj.pages.Inventory_page.POS_page.SettlementPayment;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.util.List;

/** Inventory &gt; Point Of Sale &gt; Pharmacy Settlement &gt; Self (the old Payment Settlement &gt; Self): saves a REAL credit bill and pays it in cash, in two parts. */
public class PaymentSettlementSelf extends DevHisBase {

    public PaymentSettlementSelf() { super("POS_PaymentSettlement_Self"); }

    public static void main(String[] args) {
        PaymentSettlementSelf t = new PaymentSettlementSelf();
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

    /** Opens the Payment window for the ticked bill, adds one cash line and saves it; returns the message. */
    private String pay(PharmacySelfSettlement ss, SettlementPayment pay, String amount) {
        String said = ss.settle();
        if (!pay.opened()) return "The Payment window did not open: " + said;
        pay.chooseMode("Cash");
        if (!amount.isEmpty()) pay.typeAmount(amount);
        String added = pay.add();
        if (pay.lines() == 0) { pay.cancel(); return "The payment was not added: " + added; }
        return pay.ok();
    }

    /** Opens today's till when it is not open yet: no payment can be saved without it. */
    private boolean till(PurchaseUi ui) {
        CashDesk desk = new CashDesk(page, ui);
        if (!check("Open Cash Desk Management", "Click Billing -> Cash Desk Management", "The till status is shown", desk.open() && !desk.status().isEmpty(), "Till status " + desk.status())) return false;
        if (desk.isOpen()) return check("The till is open", "Look at the till status", "Open", true, desk.status());
        String said = desk.openTill(System.getProperty("pay.counter", ""), System.getProperty("pay.shift", "Afternoon Shift"), 10);
        return check("Open the till; verify success toast message", "Afternoon Shift, 10 notes of RM10, Open Till", "The till is open", desk.isOpen(), said + " Till status " + desk.status() + " [" + ui.lastHttp + "]");
    }

    private void skipped(String name, String action, String expected, String reason) { step(page, name, action, expected, reason, "SKIPPED"); }

    /** Bills the sale just saved on credit in Billing &gt; OPD Bill; the patient's older charges stay unbilled. */
    private boolean bill(PurchaseUi ui, String store, String mrn, boolean company, boolean newestOnly) {
        OpdBill ob = new OpdBill(page, ui);
        if (!check("Open OPD Bill", "Click Billing -> OPD Bill", "The screen is shown", ob.open(), page.url())) return false;
        String said = ob.find(mrn);
        double part = company ? ob.company() : ob.self();
        String sums = "Net " + ob.net() + ", Self " + ob.self() + ", Corporate / insurance " + ob.company();
        if (!check("[OPD Bill] Enter MRN: the charges are listed", "Enter MRN " + mrn + ", Find patient", (company ? "Corporate / insurance" : "Self") + " is above 0", part > 0, sums + " " + said)) return false;
        int billed = ob.charges(newestOnly, store);
        if (!check(newestOnly ? "[OPD Bill] Keep only the new sale, select its Cost center" : "[OPD Bill] Select Cost center", (newestOnly ? "Untick Include in bill on the older charges; " : "") + "Cost center " + store,
                newestOnly ? "1 charge stays in the bill" : "Every charge has its cost center", newestOnly ? billed == 1 : billed > 0, billed + " charge(s), Net " + ob.net())) return false;
        boolean set = ob.set("Generate bill", true) && ob.chooseFinal() && ob.set("Credit", true);
        check("[OPD Bill] Final bill on credit", "Tick Generate bill, Final and Credit", "They are ticked", set, set ? "Ticked" : "Not ticked");
        said = ob.save();
        return check("[OPD Bill] Click Save; verify success toast message", "Save, answer the questions", "The bill is saved", PurchaseUi.isSuccess(said), said + " after: " + ob.asked + " [server answered " + ob.status + "] " + ob.reply);
    }

    /** The bill of a pharmacy sale is refused (see the step above): bills the new patient's registration fee instead, so that the payments can be tested. */
    private boolean billFee(PurchaseUi ui, String store, String mrn, boolean company) {
        OpdBill ob = new OpdBill(page, ui);
        if (!check("[OPD Bill] Open it again", "Click Billing -> OPD Bill", "The screen is shown", ob.open(), page.url())) return false;
        String said = ob.find(mrn);
        int billed = ob.withoutSales(store);
        double part = company ? ob.company() : ob.self();
        if (!check("[OPD Bill] Keep only the registration fee, select its Cost center", "MRN " + mrn + "; untick Include in bill on the pharmacy sale; Cost center " + store, "The fee stays in the bill", billed > 0 && part > 0,
                billed + " charge(s), Net " + ob.net() + " " + said)) return false;
        boolean set = ob.set("Generate bill", true) && ob.set("Final", true) && ob.set("Credit", true);
        said = set ? ob.save() : "Generate bill, Final and Credit could not be ticked";
        if (!check("[OPD Bill] Save the bill of the registration fee; verify success toast message", "Generate bill, Final, Credit, Save, answer the questions", "The bill is saved", PurchaseUi.isSuccess(said),
                said + " after: " + ob.asked + " [server answered " + ob.status + "] " + ob.reply)) return false;
        new PharmacySelfSettlement(page).open();
        ob.open();
        ob.find(mrn);
        int left = ob.unbilledFees();
        if (check("[OPD Bill] The billed fee leaves the charges", "Final was already selected on the screen. Open OPD Bill again, MRN " + mrn + ", Find patient", "The registration fee is not listed any more", left == 0,
                left == 0 ? "Not listed any more" : "The registration fee is still an unbilled charge although the screen said: " + said + ". The bill was saved as an interim bill")) return true;
        ob.withoutSales(store);
        set = ob.set("Generate bill", true) && ob.chooseFinal() && ob.set("Credit", true);
        said = set ? ob.save() : "Generate bill, Final and Credit could not be ticked";
        if (!check("[OPD Bill] Click Interim, then Final, and save again; verify success toast message", "Generate bill, Interim, Final, Credit, Save, answer the questions", "The bill is saved", PurchaseUi.isSuccess(said),
                said + " after: " + ob.asked + " [server answered " + ob.status + "] " + ob.reply)) return false;
        new PharmacySelfSettlement(page).open();
        ob.open();
        ob.find(mrn);
        left = ob.unbilledFees();
        return check("[OPD Bill] The fee of the final bill leaves the charges", "Open OPD Bill again, MRN " + mrn + ", Find patient", "The registration fee is not listed any more", left == 0,
                left == 0 ? "Not listed any more" : "The registration fee is still listed");
    }

    /** Registers a self pay patient with today's visit; returns the MRN, "" when it was not saved. */
    private String newPatient(PurchaseUi ui) {
        com.kpj.pages.Inventory_page.POS_page.CompanyPatient patient = new com.kpj.pages.Inventory_page.POS_page.CompanyPatient(page, ui);
        com.kpj.pages.Op_page.RegistrationPage.PatientProfile p = com.kpj.pages.Op_page.RegistrationPage.PatientProfile.random();
        String fresh = patient.register(p, ATTACH, "", "");
        check("Register a new patient for the bill", "OP -> Registration, " + p.patientLine() + ", self pay, Save", "The patient is saved", !fresh.isEmpty(), fresh.isEmpty() ? patient.said : "MRN " + fresh);
        return fresh;
    }

    @Override
    protected void body() {
        String mrn = System.getProperty("mrn", "1100338867");
        String store = System.getProperty("pos.store", "Pharmacy Main Store");
        String item = System.getProperty("pos.item", "Panadol"), code = System.getProperty("pos.code", "PH10000000");
        meta("Payment Settlement - Self", "Inventory > Point Of Sale > Pharmacy Settlement > Self", "&#9888; Opens today's till (RM 100), saves a REAL sale and credit bill for a test patient and REAL cash payments that settle it. Only that bill is paid.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        PharmacySelfSettlement ss = new PharmacySelfSettlement(page);
        PurchaseUi ui = ss.ui;
        if (!check("Open Self settlement", "Click Inventory -> Point Of Sale -> Pharmacy Settlement -> Self", "The screen is shown", ss.open(), page.url())) return;
        ss.find(mrn);
        List<String> before = ss.billNumbers();

        // ---- a credit bill of our own
        if (!till(ui)) return;
        PharmacySale ps = new PharmacySale(page);
        boolean isNew = false;
        String sold = ps.saleTo(store, mrn, "SELFPAY", item, code, "5");
        if (!PurchaseUi.isSuccess(sold)) {
            // no visit today, or the patient does not load: a new self pay patient has today's visit and no older charges
            skipped("Save a pharmacy sale for MRN " + mrn, "Pharmacysale: MRN " + mrn + ", SELFPAY, " + code + " x 5, Save", "The sale is saved", sold + ". A new patient is used");
            mrn = newPatient(ui);
            if (mrn.isEmpty()) return;
            isNew = true;
            sold = ps.saleTo(store, mrn, "SELFPAY", item, code, "5");
        }
        if (!check("Save a pharmacy sale to bill", "Pharmacysale: Credit In Bill > OPD, " + store + ", MRN " + mrn + ", SELFPAY, " + code + " x 5, Save", "The sale is saved", PurchaseUi.isSuccess(sold),
                sold + " " + ps.saleNo + " [" + ps.ui.lastHttp + "]")) return;
        if (!bill(ui, store, mrn, false, !isNew)) {
            // the bill of a pharmacy sale is refused (the reason is in the step above): pay the registration fee of a new patient instead
            ss.open();
            if (!isNew) {
                mrn = newPatient(ui);
                if (mrn.isEmpty()) return;
                ss.open();
            }
            ss.find(mrn);
            if (ss.billNumbers().isEmpty() && !billFee(ui, store, mrn, false)) return;
        }

        // ---- mandatory fields
        ss.open();
        String m = ss.find("");
        check("Find patient without an MRN", "Click Find patient with MRN empty", "Please Enter MRN No.", m.toLowerCase().contains("mrn"), m);
        m = ss.find("999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find patient", "Patient Not Found", m.toLowerCase().contains("not found"), m);
        int people = ui.patientPopup("Linda Carter");
        check("Search patient popup", "Click Search patient, type Linda Carter, Search", "Patients are listed", people > 0, people + " patient(s)");
        String counter = ui.chosen("ss-cc");
        if (counter.isEmpty() || counter.toLowerCase().contains("select")) {
            m = ss.settle();
            check("Settle bill without a Cash counter", "Click Settle bill", "Please Select Cash Counter", m.toLowerCase().contains("cash counter"), m);
            counter = ui.choose("ss-cc", 0, System.getProperty("pay.counter", ""));
        }
        String till = PurchaseUi.clean(page.locator("main").innerText()).contains("has not been opened today") ? "not opened today" : "open";
        if (!check("Cash counter", "Select a Cash counter", "It is selected and open today", !counter.isEmpty() && till.equals("open"), counter + ": " + till)) return;

        // ---- find the bill
        m = ss.find(mrn);
        List<String> now = ss.billNumbers();
        String bill = now.stream().filter(b -> !before.contains(b)).findFirst().orElse("");
        if (!check("Enter MRN: the bill saved above is listed", "Enter MRN " + mrn + ", Find patient", "A new outstanding bill is listed", !bill.isEmpty(),
                bill.isEmpty() ? now.size() + " bill(s), none is new: " + now + " " + m : "Bill " + bill)) return;
        m = ss.settle();
        check("Settle bill with no bill ticked", "Click Settle bill", "Please Select Bills", m.toLowerCase().contains("select bill"), m);
        ss.tick(bill, true);
        String balance = ss.box("Net amount");
        double full = PharmacySale.number(balance);
        if (!check("Tick the bill", "Tick " + bill, "Net amount shows its balance", full > 0, "Net amount " + balance)) return;
        ss.tick(bill, false);
        check("Untick the bill", "Untick " + bill, "Net amount is 0 again", !(PharmacySale.number(ss.box("Net amount")) > 0), "Net amount " + ss.box("Net amount"));
        ss.tick(bill, true);

        // ---- the Payment window
        SettlementPayment pay = new SettlementPayment(page, ui);
        m = ss.settle();
        if (!check("Click Settle bill", "Click Settle bill", "The Payment window opens", pay.opened(), pay.opened() ? "Opened, Amount " + pay.amount() : m)) return;
        m = pay.add();
        check("[Payment] Add without a mode", "Click Add", "Please Select Payment Mode", m.toLowerCase().contains("payment mode") || m.equals(SettlementPayment.LOCKED), m);
        String mode = pay.chooseMode("Cash");
        check("[Payment] Payment mode", "Select Cash", "It is selected", mode.equalsIgnoreCase("Cash"), mode);
        pay.typeAmount("0");
        m = pay.add();
        check("[Payment] Amount 0", "Amount 0, Add", "Please Enter Amount", (m.toLowerCase().contains("amount") || m.equals(SettlementPayment.LOCKED)) && pay.lines() == 0, m);
        pay.typeAmount(String.format("%.2f", full + 10));
        m = pay.add();
        check("[Payment] Amount above the bill", "Amount " + String.format("%.2f", full + 10) + ", Add", "A message, and nothing is added", !m.isEmpty() && pay.lines() == 0, m + " " + pay.lines() + " line(s)");
        pay.cancel();
        check("[Payment] Cancel", "Click Cancel", "The window closes, the bill stays", pay.window().count() == 0 && ss.billNumbers().contains(bill), ss.billNumbers().toString());

        // ---- pay a part, then the rest
        String part = String.format("%.2f", Math.max(0.05, Math.floor(full * 10) / 20));
        ss.find(mrn);
        ss.tick(bill, true);
        int tabs = page.context().pages().size();
        m = pay(ss, pay, part);
        if (check("Pay a part in cash; verify success toast message", "Settle bill, Cash " + part + ", Add, OK, Yes", "Bill saved successfully", PurchaseUi.isSuccess(m), m + " [" + ui.lastHttp + "]")) report("Verify the receipt opens", "Look for the receipt", tabs, ui);
        else return;
        ss.find(mrn);
        boolean still = ss.billNumbers().contains(bill);
        String rest = "";
        if (still) { ss.tick(bill, true); rest = ss.box("Net amount"); }
        check("The balance goes down", "Find the patient again, tick " + bill, String.format("%.2f - %s = %.2f", full, part, full - Double.parseDouble(part)), still && Math.abs(PharmacySale.number(rest) - (full - Double.parseDouble(part))) < 0.011, still ? "Net amount " + rest : "The bill is gone");
        if (!still) return;
        tabs = page.context().pages().size();
        m = pay(ss, pay, "");
        if (check("Pay the rest; verify success toast message", "Settle bill, Cash, Add, OK", "Bill saved successfully", PurchaseUi.isSuccess(m), m + " [" + ui.lastHttp + "]")) report("Verify the second receipt opens", "Look for the receipt", tabs, ui);
        ss.find(mrn);
        check("The settled bill leaves the list", "Find the patient again", bill + " is not outstanding any more", !ss.billNumbers().contains(bill), ss.billNumbers().toString());
        boolean tab = ss.openTab("List of payments");
        String payments = PurchaseUi.clean(page.locator("main").innerText());
        check("[Tab] List of payments", "Click List of payments", "The payments of " + bill + " are listed", tab && payments.contains(bill), payments.contains(bill) ? "Listed" : "Not listed");
        for (String other : new String[]{"Block patient listing", "Recovery list", "List of outstanding bills"}) check("[Tab] " + other, "Click " + other, "The tab opens", ss.openTab(other), "");
        addSummary("Patient", mrn);
        addSummary("Bill", bill + ", " + balance);
    }
}
