package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.Inventory_page.POS_page.CashDesk;
import com.kpj.pages.Inventory_page.POS_page.CompanyPatient;
import com.kpj.pages.Inventory_page.POS_page.OpdBill;
import com.kpj.pages.Inventory_page.POS_page.PharmacyCompanySettlement;
import com.kpj.pages.Inventory_page.POS_page.PharmacySale;
import com.kpj.pages.Inventory_page.POS_page.SettlementPayment;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Inventory &gt; Point Of Sale &gt; Pharmacy Settlement &gt; Company (the old Payment Settlement &gt; Payor): search, amounts to be settled, bill details, demand letter, and a bill of our own settled by its company. When no patient can be registered, RM 1 is paid on one outstanding bill of the payor instead. */
public class PaymentSettlementPayor extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** -Dsettle.only=own: only the bill of our own and its payments, in a report of its own. */
    private static final boolean OWN = "own".equals(System.getProperty("settle.only", ""));

    public PaymentSettlementPayor() { super(OWN ? "POS_Payment settlement - Company Own" : "POS_Payment settlement - Company"); }

    public static void main(String[] args) {
        PaymentSettlementPayor t = new PaymentSettlementPayor();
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

    /** The letter is a web page (Crystal viewer) with its text inside a frame. It comes from devhis.sancyberhad.com, which has its own data: it passes when it is generated. */
    private void demandLetter(String action, int due, int tabsBefore, PurchaseUi ui) {
        PdfReport.Result r = PdfReport.capture(page, tabsBefore, 20000);
        String text = "";
        java.util.List<com.microsoft.playwright.Page> open = page.context().pages();
        if (open.size() > tabsBefore) for (com.microsoft.playwright.Frame frame : open.get(open.size() - 1).frames()) try {
            String s = PurchaseUi.clean(String.valueOf(frame.evaluate("() => document.body ? document.body.innerText : ''")).replace('\u00a0', ' '));     // the letter is written with fixed spaces
            if (s.contains("Demand Letter")) text = s;
        } catch (RuntimeException ignore) { }
        java.util.regex.Matcher people = java.util.regex.Pattern.compile("No\\. of Patient\\s*:\\s*(\\d+)").matcher(text);
        int listed = people.find() ? Integer.parseInt(people.group(1)) : 0;
        String actual = text.isEmpty() ? r.diagnostics : "The letter is generated. It shows No. of Patient : " + listed + "; the screen lists " + due + " bill(s) for the same payor and dates";
        String expected = "The letter is generated", status = text.isEmpty() ? "FAIL" : "PASS";
        if (r.png != null && r.png.length > 0) step(r.png, "[Button] Demand letter", action, expected, actual, status);
        else step(page, "[Button] Demand letter", action, expected, actual, status);
        ui.closeOtherTabs();
    }

    /** Opens today's till when it is not open yet: no payment can be saved without it. */
    private boolean till(PurchaseUi ui) {
        CashDesk desk = new CashDesk(page, ui);
        if (!check("Open Cash Desk Management", "Click Billing -> Cash Desk Management", "The till status is shown", desk.open() && !desk.status().isEmpty(), "Till status " + desk.status())) return false;
        if (desk.isOpen()) return check("The till is open", "Look at the till status", "Open", true, desk.status());
        String said = desk.openTill(System.getProperty("pay.counter", ""), System.getProperty("pay.shift", "Afternoon Shift"), 10);
        return check("Open the till; verify success toast message", "Afternoon Shift, 10 notes of RM10, Open Till", "The till is open", desk.isOpen(), said + " Till status " + desk.status() + " [" + ui.lastHttp + "]");
    }

    /** Bills the charges of our own new patient on credit in Billing &gt; OPD Bill. */
    private boolean bill(PurchaseUi ui, String store, String mrn, boolean company) {
        OpdBill ob = new OpdBill(page, ui);
        if (!check("Open OPD Bill", "Click Billing -> OPD Bill", "The screen is shown", ob.open(), page.url())) return false;
        String said = ob.find(mrn);
        double part = company ? ob.company() : ob.self();
        String sums = "Net " + ob.net() + ", Self " + ob.self() + ", Corporate / insurance " + ob.company();
        if (!check("[OPD Bill] Enter MRN: the charges are listed", "Enter MRN " + mrn + ", Find patient", (company ? "Corporate / insurance" : "Self") + " is above 0", part > 0, sums + " " + said)) return false;
        int billed = ob.charges(!company, store);
        if (!check(company ? "[OPD Bill] Select Cost center" : "[OPD Bill] Keep only the new sale, select its Cost center", (company ? "" : "Untick Include in bill on the older charges; ") + "Cost center " + store,
                company ? "Every charge has its cost center" : "1 charge stays in the bill", company ? billed > 0 : billed == 1, billed + " charge(s), Net " + ob.net())) return false;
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
        new PharmacyCompanySettlement(page).open();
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
        new PharmacyCompanySettlement(page).open();
        ob.open();
        ob.find(mrn);
        left = ob.unbilledFees();
        return check("[OPD Bill] The fee of the final bill leaves the charges", "Open OPD Bill again, MRN " + mrn + ", Find patient", "The registration fee is not listed any more", left == 0,
                left == 0 ? "Not listed any more" : "The registration fee is still listed");
    }

    /** Ticks the bill, types the amount, pays it in cash; returns the message. */
    private String pay(PharmacyCompanySettlement cs, SettlementPayment window, String bill, String amount) {
        cs.tick(cs.bills().first(), true);
        if (!amount.isEmpty()) cs.typeAmount(bill, amount);
        String said = cs.settle();
        if (!window.opened()) return "The Payment window did not open: " + said;
        window.chooseMode("Cash");
        String added = window.add();
        if (window.lines() == 0) { window.cancel(); return "The payment was not added: " + added; }
        return window.ok();
    }

    /** No patient of our own could be registered: pays RM 1 on one outstanding bill of the payor, so that the payment itself is still tested. */
    private void settleOne(PharmacyCompanySettlement cs, PurchaseUi ui, String payor) {
        cs.open();
        String chosen = cs.choosePayor(payor);
        int n = cs.search();
        if (!check("[RM 1] Search the payor's outstanding bills", "Payor " + payor + ", Search", "One or more bills", chosen.contains(payor) && n > 0 && cs.bills().count() > 0, n + " bill(s), server answered " + ui.searchStatus)) return;
        String bill = PharmacyCompanySettlement.nameOf(cs.bills().first());
        cs.filterBills(bill);
        cs.tick(cs.bills().first(), true);
        double full = PharmacySale.number(cs.amount(bill));
        cs.tick(cs.bills().first(), false);
        if (!check("[RM 1] Tick a bill", "Tick " + bill, "Its company balance is above RM 1", full > 1, "Balance " + String.format("%.2f", full))) return;
        int tabs = page.context().pages().size();
        String said = pay(cs, new SettlementPayment(page, ui), bill, "1.00");
        if (!check("[RM 1] Settle RM 1; verify success toast message", "Bill " + bill + ", amount 1.00, Settle bill, Cash, Add, OK", "Payment Settlement saved successfully", PurchaseUi.isSuccess(said), said + " [" + ui.lastHttp + "]")) return;
        addSummary("Bill", bill + ", RM 1 of " + String.format("%.2f", full));
        report("[RM 1] Verify the receipt opens", "Look for the receipt", tabs, ui);
        cs.search();
        String left = "";
        if (cs.filterBills(bill) == 1) { cs.tick(cs.bills().first(), true); left = cs.amount(bill); cs.tick(cs.bills().first(), false); }
        check("[RM 1] The balance goes down", "Search again, tick " + bill, String.format("%.2f", full) + " - 1.00 = " + String.format("%.2f", full - 1), Math.abs(PharmacySale.number(left) - (full - 1)) < 0.011, left.isEmpty() ? "The bill is not listed any more" : "Balance " + left);
    }

    /** Registers a patient with a company payor, saves a sale and its credit bill, then settles that bill here: a part first, then the rest. */
    private void settleOwn(PharmacyCompanySettlement cs, PurchaseUi ui, String store, String item, String code) {
        String type = System.getProperty("pay.type", "INSURANCE"), payor = System.getProperty("pay.own", "AIA BHD. (INDIVIDUAL)");
        if (!till(ui)) return;
        CompanyPatient patient = new CompanyPatient(page, ui);
        String[] server = {""};
        java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> { if (r.url().contains("/registration/save")) server[0] = "server answered " + r.status() + " " + r.statusText(); };
        page.onResponse(listen);
        PatientProfile p = PatientProfile.random();
        String mrn = patient.register(p, ATTACH, type, payor);
        if (mrn.isEmpty()) patient.said = server[0] + ": " + patient.said;
        page.offResponse(listen);
        if (!check("[Own bill] Register a patient with a company payor", "OP -> Registration, " + p.patientLine() + "; Payor " + payor + ", GL Approved, 500, a guarantee letter attached", "The patient is saved", !mrn.isEmpty(), mrn.isEmpty() ? patient.said : "MRN " + mrn + "; " + patient.payors)) {
            settleOne(cs, ui, payor);
            return;
        }
        PharmacySale ps = new PharmacySale(page);
        String sold = ps.saleTo(store, mrn, payor, item, code, "5");
        addSummary("Patient", mrn);
        if (!check("[Own bill] Save a pharmacy sale for the company", "Pharmacysale: Credit In Bill > OPD, " + store + ", MRN " + mrn + ", " + payor + ", " + code + " x 5, Save", "The sale is saved", PurchaseUi.isSuccess(sold), sold + " " + ps.saleNo + " [" + ps.ui.lastHttp + "]")) return;
        if (!bill(ui, store, mrn, true)) {
            cs.open();
            if (!billFee(ui, store, mrn, true)) return;
        }

        cs.open();
        String chosen = cs.choosePayor(payor);
        cs.ui.findPatient("#cs-mrn", mrn);
        int n = cs.search();
        if (!check("[Own bill] The bill is listed for the company", "Payor " + payor + ", MRN " + mrn + ", Search", "1 bill", chosen.contains(payor) && n == 1, n + " bill(s), server answered " + ui.searchStatus)) return;
        String bill = PharmacyCompanySettlement.nameOf(cs.bills().first());
        cs.tick(cs.bills().first(), true);
        double full = PharmacySale.number(cs.amount(bill));
        if (!check("[Own bill] Tick it", "Tick " + bill, "Its company balance is the amount to be settled", full > 0, "Amount " + full)) return;
        cs.tick(cs.bills().first(), false);
        SettlementPayment window = new SettlementPayment(page, ui);
        String part = String.format("%.2f", Math.floor(full * 50) / 100), rest = String.format("%.2f", full - Double.parseDouble(part));
        int tabs = page.context().pages().size();
        String said = pay(cs, window, bill, part);
        if (!check("[Own bill] Settle a part; verify success toast message", "Amount " + part + ", Settle bill, Cash, Add, OK", "Payment Settlement saved successfully", PurchaseUi.isSuccess(said), said + " [" + ui.lastHttp + "]")) return;
        report("[Own bill] Verify the receipt opens", "Look for the receipt", tabs, ui);
        n = cs.search();
        String left = "";
        if (n == 1) { cs.tick(cs.bills().first(), true); left = cs.amount(bill); cs.tick(cs.bills().first(), false); }
        if (!check("[Own bill] The balance goes down", "Search again, tick " + bill, String.format("%.2f", full) + " - " + part + " = " + rest, n == 1 && Math.abs(PharmacySale.number(left) - Double.parseDouble(rest)) < 0.011, n + " bill(s), balance " + left)) return;
        tabs = page.context().pages().size();
        said = pay(cs, window, bill, "");
        if (!check("[Own bill] Settle the rest; verify success toast message", "Settle bill, Cash, Add, OK", "Payment Settlement saved successfully", PurchaseUi.isSuccess(said), said + " [" + ui.lastHttp + "]")) return;
        report("[Own bill] Verify the second receipt opens", "Look for the receipt", tabs, ui);
        n = cs.search();
        check("[Own bill] The settled bill leaves the list", "Search again", "0 bills", n == 0, n + " bill(s)");
        addSummary("Bill", bill + ", " + full);
    }

    @Override
    protected void body() {
        String store = System.getProperty("pos.store", "Pharmacy Main Store");
        String item = System.getProperty("pos.item", "Panadol"), code = System.getProperty("pos.code", "PH10000000");
        String today = LocalDate.now().format(DAY), wide = LocalDate.now().minusMonths(2).format(DAY);

        meta("Inventory - POS - Payment settlement - Company", "Inventory > Point Of Sale > Pharmacy Settlement > Company", "&#9888; Opens today's till (RM 100), registers a NEW test patient with a company payor, saves a REAL sale and credit bill for it and REAL payments that settle it. When the patient cannot be registered, a REAL payment of RM 1 is saved on one outstanding bill of that company; the other bills are only selected.");
        String[] payors = System.getProperty("pay.payor", "AIA BHD. (EB);AIA BHD").split(";");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        PharmacyCompanySettlement cs = new PharmacyCompanySettlement(page);
        PurchaseUi ui = cs.ui;
        if (!check("Open Company settlement", "Click Inventory -> Point Of Sale -> Pharmacy Settlement -> Company", "The screen is shown", cs.open(), page.url())) return;
        if (OWN) { settleOwn(cs, ui, store, item, code); return; }
        String m = ui.act(ui.button("Search"), 6000);
        check("Search without a Payor", "Click Search", "Please Select The Payor", m.toLowerCase().contains("payor"), m);
        m = cs.settle();
        check("Settle bill with no bill ticked", "Click Settle bill", "Please Select Bills", m.toLowerCase().contains("select"), m);
        m = ui.act(ui.button("Demand letter"), 5000);
        check("Demand letter without a Payor", "Click Demand letter", "A message asks for the payor", m.toLowerCase().contains("receivable") || m.toLowerCase().contains("payor"), m);
        m = ui.findPatient("#cs-mrn", "");
        check("Find patient without an MRN", "Click Find patient with MRN empty", "Please Enter MRN No.", m.toLowerCase().contains("mrn"), m);
        m = ui.findPatient("#cs-mrn", "999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find patient", "Patient Not Found", m.toLowerCase().contains("not found"), m);
        page.locator("#cs-mrn").fill("");
        int people = ui.patientPopup("Linda Carter");
        check("Search patient popup", "Click Search patient, type Linda Carter, Search", "Patients are listed", people > 0, people + " patient(s)");

        // ---- a payor with outstanding bills
        int bills = 0;
        String payor = "";
        for (String name : payors) {
            payor = cs.choosePayor(name.trim());
            if (!check("Choose Payor " + name.trim(), "Type it in the Payor list, pick it", "It is selected", payor.contains(name.trim()), payor)) continue;
            bills = cs.search();
            check("Search " + name.trim(), "Click Search", "The server answers", ui.searchStatus == 200, bills + " bill(s), " + cs.heading("Pending deposit - receipt") + " deposit(s), server answered " + ui.searchStatus);
            if (bills > 0) break;
        }
        if (cs.deposits().count() > 0) {
            String deposit = PharmacyCompanySettlement.nameOf(cs.deposits().first());
            int left = cs.filterDeposits(deposit);
            check("[Deposits] Filter payment no.", "Type " + deposit, "Only deposits with that number are left", left >= 1 && left == page.locator("main input[aria-label^='Select deposit '][aria-label*='" + deposit + "']").count(), left + " deposit(s)");
            cs.tick(cs.deposits().first(), true);
            String total = cs.total("Total amount for allocation");
            check("[Deposits] Tick one", "Tick " + deposit, "Total amount for allocation is above 0", total.matches(".*[1-9].*"), total);
            cs.tick(cs.deposits().first(), false);
            check("[Deposits] Untick it", "Untick " + deposit, "The total is 0 again", !cs.total("Total amount for allocation").matches(".*[1-9].*"), cs.total("Total amount for allocation"));
            cs.filterDeposits("");
        }
        if (bills > 0 && cs.bills().count() > 0) {
            String bill = PharmacyCompanySettlement.nameOf(cs.bills().first());
            check("[Bills] Filter bill no.", "Type " + bill, "Only that bill is left", cs.filterBills(bill) == 1, cs.bills().count() + " bill(s)");
            boolean closed = !cs.amountBox(bill).isEnabled();
            cs.tick(cs.bills().first(), true);
            String balance = cs.amount(bill);
            check("[Bills] Tick a bill", "Tick " + bill, "Its company balance is filled in as the amount to be settled, and the box opens", closed && cs.amountBox(bill).isEnabled() && balance.matches(".*[1-9].*"), "Amount " + balance);
            check("[Bills] Amount to be settled below the list", "Look at the total", balance, cs.total("Amount to be settled").replace(",", "").contains(balance), cs.total("Amount to be settled"));
            double full = Double.parseDouble(balance.isEmpty() ? "0" : balance);
            m = cs.typeAmount(bill, String.format("%.2f", full + 1));
            check("[Bills] Amount above the balance", "Type " + String.format("%.2f", full + 1), "A message says it is above the payor balance", m.toLowerCase().contains("greater"), m);
            m = cs.typeAmount(bill, "0");
            check("[Bills] Amount 0", "Type 0", "A message asks for the amount", m.toLowerCase().contains("enter"), m);
            String half = String.format("%.2f", Math.floor(full * 50) / 100);
            cs.typeAmount(bill, half);
            check("[Bills] A part of the balance", "Type " + half, "The total follows", cs.total("Amount to be settled").replace(",", "").contains(half), cs.total("Amount to be settled"));
            m = cs.settle();
            for (int i = 0; i < 10 && cs.paymentWindow().count() == 0; i++) ui.pause(500);
            boolean window = cs.paymentWindow().count() > 0;
            String text = window ? PurchaseUi.clean(cs.paymentWindow().innerText()) : m;
            if (m.toLowerCase().contains("cash counter")) {
                String counter = ui.choose("cs-cc", 0);
                m = cs.settle();
                ui.pause(3000);
                window = cs.paymentWindow().count() > 0;
                text = "Cash counter " + counter + ": " + (window ? PurchaseUi.clean(cs.paymentWindow().innerText()) : m);
            }
            check("Settle bill: the Payment window opens with the amount", "Click Settle bill", "The Payment window shows " + half, window && text.replace(",", "").contains(half), text.substring(0, Math.min(250, text.length())));
            if (window) cs.closePopup();
            cs.tick(cs.bills().first(), false);
            cs.filterBills("");
        } else skipped("[Bills] Tick, change the amount, Settle bill", "Tick a bill", "The amount is filled in", "No outstanding bill for " + String.join(", ", payors) + " (choose another with -Dpay.payor)");

        int tabs = page.context().pages().size();
        page.getByLabel("From date").first().check();     // the letter takes the dates of the screen; the box is locked until From date is ticked
        ui.pause(600);
        String since = ui.pickDate("cs-from", wide);
        int due = cs.search();
        m = ui.act(ui.button("Demand letter"), 5000);
        demandLetter("From " + since + ", click Demand letter for " + payor + (m.isEmpty() ? "" : " (" + m + ")"), due, tabs, ui);
        page.getByLabel("From date").first().uncheck();
        cs.search();
        check("[Tab] List of allocation", "Click List of allocation", "The tab opens", cs.openTab("List of allocation"), "");
        com.microsoft.playwright.Locator details = page.locator("main button:visible").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText("Bill details"));
        if (details.count() > 0) {
            details.first().scrollIntoViewIfNeeded();
            details.first().click();
            ui.pause(3000);
            boolean open = page.locator("[role=dialog]:visible").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText("Bill Details")).count() > 0;
            check("[Allocation] Bill details", "Click Bill details on the first allocation", "The popup opens", open, open ? "Opened" : ui.toastNow());
            cs.closePopup();
        } else skipped("[Allocation] Bill details", "Click Bill details", "The popup opens", "No allocation is listed for " + payor);
        check("[Tab] List of outstanding bills", "Click List of outstanding bills", "The tab opens", cs.openTab("List of outstanding bills"), "");
        for (String type : new String[]{"OPD", "IPD", "All"}) {
            boolean chosen = ui.option("", type);
            int n = cs.search();
            check("[Patient type] " + type, "Choose " + type + ", Search", "The server answers", chosen && ui.searchStatus == 200, n + " bill(s), server answered " + ui.searchStatus);
        }
        page.getByLabel("From date").first().check();
        String from = ui.pickDate("cs-from", wide);
        int n = cs.search();
        check("[Search] From date two months back", "Tick From date, pick " + wide + ", Search", "The date is shown and the server answers", from.equals(wide) && ui.searchStatus == 200, from + ": " + n + " bill(s)");

        // ---- a company bill of our own, settled in two payments
        settleOwn(cs, ui, store, item, code);
    }
}
