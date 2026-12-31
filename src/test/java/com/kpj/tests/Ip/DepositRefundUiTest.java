package com.kpj.tests.Ip;

import com.kpj.pages.newui.DepositRefundUiPage;
import com.kpj.pages.newui.DepositRefundUiPage.Deposit;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Refund &gt; Patient Advance (Deposit refund) on the new UI; the flows of the old DepositRefund script: patient, filters,
 * validations, Requisition form, payment popup, cash refund, refund list, print, Clear.
 * <p>Each run SAVES one cash refund (default 1.00) on a deposit of a test patient; it stays pending, nothing is approved or rejected.
 * The preferred patient is Test_App; when it has no cash deposit left, the next test-named patient with one is used.
 * Options: -Ddr.mrn, -Ddr.amount.</p>
 */
public class DepositRefundUiTest extends IpUiBase {

    private static final String MRN = System.getProperty("dr.mrn", "1100339760"), AMOUNT = System.getProperty("dr.amount", "1.00");
    private static final String TEST_NAME = "(?i).*(test|auto|\\bts\\b|sa_).*";

    private DepositRefundUiPage dr;

    public DepositRefundUiTest() { super("Billing_DepositRefund", "Patient Advance", "/billing/advance-refund", "Billing", "Refund"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String m) { return m.isEmpty() ? "No message" : m; }

    private static double num(String s) { String n = s.replaceAll("[^0-9.]", ""); return n.isEmpty() ? 0 : Double.parseDouble(n); }

    private static String money(double v) { return String.format("%.2f", v); }

    private String sent() { return dr.saves.isEmpty() ? "; nothing sent" : "; the save WAS SENT (blocked by the test)"; }

    private static Deposit cash(List<Deposit> all, double need, boolean anyPatient) {
        return all.stream().filter(d -> d.payMode().equalsIgnoreCase("CASH") && d.available() >= need && (!anyPatient || d.patient().matches(TEST_NAME))).findFirst().orElse(null);
    }

    @Override
    protected void screen() {
        dr = new DepositRefundUiPage(page);
        double amount = Double.parseDouble(AMOUNT);
        String ref = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));

        section("patient", () -> {
            String m = dr.find("");
            check("Find patient with no MRN", "MRN empty, Find patient", "A message asks for the MRN", shown(m), m.toLowerCase().contains("mrn"));
            m = dr.find("9999999999");
            check("Find patient with a wrong MRN", "MRN 9999999999, Find patient", "\"Patient not found\" is shown", shown(m), m.toLowerCase().contains("not found"));
            m = dr.find(MRN);
            check("Find patient without a deposit type", "Deposit / receipt type empty, MRN " + MRN, "A message asks for the Deposit / receipt type", shown(m) + "; patient: " + dr.banner(), m.toLowerCase().contains("type"));
            dr.clear();
        });

        dr.patientType("ALL");
        dr.choose(0, "Patient");
        section("filters", () -> {
            String[] types = {"OPD", "IPD", "ALL"};
            List<java.util.Map<String, Integer>> refunds = new ArrayList<>();
            int[] deposits = new int[3];
            for (int i = 0; i < 3; i++) { dr.patientType(types[i]); dr.search(); page.waitForTimeout(1500); refunds.add(dr.refundTypes()); deposits[i] = dr.count("List of deposits"); }
            check("Patient type - deposits", "Type Patient, Search with OPD, IPD, ALL", "Deposits are listed; ALL has at least the OPD and IPD ones", "OPD " + deposits[0] + ", IPD " + deposits[1] + ", ALL " + deposits[2],
                    deposits[0] > 0 && deposits[1] > 0 && deposits[2] >= deposits[0] + deposits[1]);
            long ipdInOpd = refunds.get(0).values().stream().filter(v -> v == 1).count(), opdInIpd = refunds.get(1).values().stream().filter(v -> v == 0).count();
            check("Patient type - refunds", "Same searches, refund list", "OPD lists no IPD refund, IPD lists no OPD refund", "OPD: " + refunds.get(0).size() + " refund(s), " + ipdInOpd + " of them IPD; IPD: " + refunds.get(1).size() + " refund(s), " + opdInIpd + " of them OPD", ipdInOpd == 0 && opdInIpd == 0);
            java.util.Set<String> missing = new java.util.TreeSet<>(refunds.get(0).keySet());
            missing.addAll(refunds.get(1).keySet());
            missing.removeAll(refunds.get(2).keySet());
            check("Patient type ALL - refunds", "Compare ALL with OPD and IPD", "ALL lists every refund that OPD or IPD lists", "ALL: " + refunds.get(2).size() + " refund(s); " + (missing.isEmpty() ? "none missing" : missing.size() + " missing: " + String.join(", ", missing)), missing.isEmpty());
            String printable = dr.refunds("receiptno").stream().filter(r -> dr.refund(r, "4").contains("Completed")).findFirst().orElse("");
            if (printable.isEmpty()) step(page, "Print a refund", "Print a completed refund", "The voucher opens", "No completed refund is listed", "MANUAL");
            else newTab("Print a refund", "Click Print of " + printable + " (Completed)", "The voucher opens in another tab and shows " + printable, printable, () -> dr.print(printable));
            dr.dateRange(true);
            dr.search();
            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            List<String> dates = dr.refunds("date1");
            check("Date range", "Tick Date range (today), Search", "Only refunds of " + today, dr.count("Refund list") + " refund(s) " + dates, dates.stream().allMatch(today::equals));
            dr.dateRange(false);
        });

        dr.patientType("ALL");
        dr.choose(0, "Patient");
        dr.find(MRN);
        page.waitForTimeout(2500);
        Deposit dep = cash(dr.deposits(), amount, false);
        String mrn = MRN;
        if (dep == null) {
            dr.clear();
            dr.patientType("ALL");
            dr.choose(0, "Patient");
            dr.search();
            dep = cash(dr.deposits(), amount, true);
            if (dep != null) { mrn = dep.mrn(); dr.find(mrn); page.waitForTimeout(2500); }
        }
        check("Find a patient with a cash deposit", "Patient type ALL, type Patient, MRN " + mrn, "The patient and the deposits are shown",
                dr.banner() + "; " + dr.count("List of deposits") + " deposit(s), " + dr.count("Refund list") + " refund(s)" + (dep == null ? "; no cash deposit with " + AMOUNT + " available" : "; using " + dep.receipt() + ", available " + money(dep.available())),
                dep != null && dr.banner().contains(mrn));
        if (dep == null) return;
        final String receipt = dep.receipt(), patientMrn = mrn;
        final double available = dep.available();

        section("validations", () -> {
            dr.blockSaves = true;
            dr.saves.clear();
            String m = dr.save(5);
            check("Save with no deposit ticked", "Click Save", "\"Please select deposit from the list\"", shown(m) + sent(), m.toLowerCase().contains("deposit") && dr.saves.isEmpty());
            dr.tick(receipt);
            check("Tick a deposit", "Tick " + receipt, "Refund amount is what is available, Refund to is Patient", "Amount " + dr.amount() + ", Refund to " + dr.shown(1) + "; " + dr.totals(),
                    Math.abs(num(dr.amount()) - available) < 0.005 && dr.shown(1).equals("Patient"));
            dr.amount("0");
            dr.cashPay(true);
            dr.saves.clear();
            m = dr.save(5);
            check("Save with amount 0", "Refund amount 0, Save", "A message asks for the amount", shown(m) + sent(), m.toLowerCase().contains("amount") && dr.saves.isEmpty());
            double over = available + 50;
            m = dr.amount(money(over));
            String kept = dr.amount();
            check("Amount above the balance", "Refund amount " + money(over) + " (available " + money(available) + ")", "It is refused", "Amount shows " + kept + "; " + shown(m), num(kept) <= available + 0.005 || !m.isEmpty());
            newTab("Requisition form", "Click Requisition form", "The form opens in another tab", null, dr::requisition);
            dr.amount(AMOUNT);
            dr.remark("Auto check " + ref);
            dr.cashPay(false);
            dr.saves.clear();
            m = dr.save(8);
            String d = dialogText();
            check("Save without Cash pay", "Amount " + AMOUNT + ", Cash pay not ticked, Save", "The payment popup opens with the amount", (d.isEmpty() ? "No popup; " + shown(m) : "Popup: " + d.substring(0, Math.min(350, d.length()))) + sent(), !d.isEmpty() && d.contains(AMOUNT) && dr.saves.isEmpty());
            closeDialog();
        });
        dr.blockSaves = false;

        // the refund that is saved
        dr.clear();
        load(patientMrn);
        List<String> before = dr.refunds("receiptno");
        Deposit now = dr.deposit(receipt);
        double left = now.available();
        String remark = "Bayaran balik deposit, ujian auto " + ref;
        dr.tick(receipt);
        dr.amount(AMOUNT);
        dr.remark(remark);
        dr.cashPay(true);
        check("Fill the cash refund", "Tick " + receipt + ", amount " + AMOUNT + ", remark, tick Cash pay", "The form keeps the values",
                "Amount " + dr.amount() + ", Refund to " + dr.shown(1) + ", counter " + dr.shown(2) + ", Cash pay " + (dr.cashPay() ? "ticked" : "NOT ticked") + "; " + dr.totals(),
                Math.abs(num(dr.amount()) - amount) < 0.005 && dr.cashPay() && dr.remark().equals(remark) && !dr.shown(2).contains("Select"));
        dr.saves.clear();
        String m = dr.save(20), approval = dialogText();
        if (!approval.isEmpty() && dialog().locator("button:text-is('OK'), button:text-is('Yes')").count() > 0)
            m += dr.messagesAfter(() -> dialog().locator("button:text-is('OK'), button:text-is('Yes')").first().click(), 20);
        check("Save - success message", "Click Save" + (approval.isEmpty() ? "" : ", OK on \"" + approval + "\""), "A success message is shown", shown(m) + (dr.saves.isEmpty() ? "; nothing was sent" : ""),
                m.toLowerCase().matches("(?s).*suc+es+.*") && !m.toLowerCase().contains("error"));

        dr.clear();
        load(patientMrn);
        List<String> added = new ArrayList<>(dr.refunds("receiptno"));
        added.removeAll(before);
        String number = added.isEmpty() ? "" : added.get(0);
        Deposit after = dr.deposit(receipt);
        String afterText = after == null ? "deposit no longer listed" : "available " + money(left) + " -> " + money(after.available());
        String row = number.isEmpty() ? "" : dr.refund(number, "date1") + ", " + dr.refund(number, "totalbillamount") + ", " + dr.refund(number, "paymodtype") + ", " + dr.refund(number, "4") + ", " + dr.refund(number, "5");
        check("Verify the refund", "Find the patient again", "One new refund with the amount, CASH and remark; " + AMOUNT + " less is available", (number.isEmpty() ? "No new refund is listed" : number + ": " + row) + "; " + receipt + " " + afterText,
                added.size() == 1 && Math.abs(num(dr.refund(number, "totalbillamount")) - amount) < 0.005 && row.contains("CASH") && row.contains(remark) && (after == null ? Math.abs(left - amount) < 0.005 : Math.abs(left - after.available() - amount) < 0.005));
        if (!number.isEmpty()) {
            addSummary("Refund saved", number + " of " + AMOUNT + " on deposit " + receipt + " (MRN " + patientMrn + ")");
            section("refundlist", () -> {
                boolean done = dr.refund(number, "4").contains("Completed");
                boolean a1 = dr.canTick("1st approval", number), a2 = dr.canTick("2nd approval", number), rej = dr.canTick("Reject", number), print = dr.canPrint(number);
                check("The maker cannot approve", "Read the boxes of " + number, "1st / 2nd approval and Reject are locked; Print only when completed", "1st " + a1 + ", 2nd " + a2 + ", Reject " + rej + ", Print " + print + " (" + dr.refund(number, "4") + ")", !a1 && !a2 && !rej && print == done);
                dr.openLevel(number);
                String d = dialogText();
                check("Current level", "Click \"" + dr.refund(number, "4") + "\"", "The required approvers are shown", d.isEmpty() ? "Nothing opened" : d.substring(0, Math.min(350, d.length())), d.toLowerCase().contains("approv"));
                closeDialog();
            });
        }
        step(page, "Approve the refund", "1st / 2nd approval", "The refund is completed", "Not run: the user who made the refund cannot approve it, another login is needed", "MANUAL");

        section("clear", () -> {
            if (dr.deposit(receipt) != null) dr.tick(receipt);
            dr.remark("Auto clear " + ref);
            dr.clear();
            List<String> still = new ArrayList<>();
            if (!page.locator("#ar-mrn").inputValue().isEmpty()) still.add("MRN");
            if (num(dr.amount()) != 0) still.add("Refund amount " + dr.amount());
            if (!dr.remark().isEmpty()) still.add("Remark");
            if (dr.count("Refund list") != 0) still.add("Refund list");
            if (dr.count("List of deposits") != 0) still.add("List of deposits");
            if (!dr.shown(0).contains("Select")) still.add("Deposit / receipt type " + dr.shown(0));
            if (!dr.shown(1).contains("Select")) still.add("Refund to " + dr.shown(1));
            check("Clear", "Tick a deposit, type a remark, Clear", "Every field and both lists are emptied", still.isEmpty() ? "All cleared" : "STILL FILLED: " + String.join(", ", still), still.isEmpty());
        });
    }

    private void load(String mrn) {
        dr.patientType("ALL");
        dr.choose(0, "Patient");
        dr.find(mrn);
        page.waitForTimeout(3000);
    }

    /** Clicks, then checks the tab that opens: it must load and, when given, contain {@code text}. */
    private void newTab(String name, String did, String expected, String text, Runnable click) {
        List<Page> tabs = new ArrayList<>();
        List<String> asked = new ArrayList<>(), failed = new ArrayList<>();
        java.util.function.Consumer<Page> onPage = p -> {
            tabs.add(p);
            p.onResponse(r -> { if (r.status() >= 400) failed.add(r.status() + " " + r.url().replaceAll("\\?.*", "")); });
        };
        // on the context: a new tab's first request goes out before the tab itself is known
        java.util.function.Consumer<com.microsoft.playwright.Request> onAsk = r -> { if (r.isNavigationRequest()) asked.add(r.url()); };
        java.util.function.Consumer<com.microsoft.playwright.Request> onFail = r -> { if (r.isNavigationRequest()) failed.add(r.failure()); };
        page.context().onRequest(onAsk);
        page.context().onRequestFailed(onFail);
        page.context().onPage(onPage);
        String m = dr.messagesAfter(click, 6);
        page.context().offPage(onPage);
        page.context().offRequest(onAsk);
        page.context().offRequestFailed(onFail);
        if (tabs.isEmpty()) { check(name, did, expected, "No tab opened; " + shown(m), false); return; }
        Page tab = tabs.get(0);
        String body = "";
        for (int i = 0; i < 25 && (text == null ? body.length() < 40 : !body.contains(text)) && !tab.url().startsWith("chrome-error"); i++) {
            tab.waitForTimeout(1000);
            body = "";
            for (var f : tab.frames()) try { body += f.locator("body").innerText() + " "; } catch (Exception loading) { /* still loading */ }
            body = body.replaceAll("\\s+", " ").trim();
        }
        boolean loaded = !tab.url().startsWith("chrome-error") && !tab.url().contains("/login") && !body.isEmpty();
        boolean ok = loaded && (text == null || body.contains(text)) && !body.toLowerCase().matches("(?s).*(server error|not found).*");
        String url = (asked.isEmpty() ? tab.url() : asked.get(0)).replaceAll("\\?.*", "");
        // a host outside the test site that this network cannot find says nothing about the app
        boolean unreachable = String.join(" ", failed).contains("ERR_NAME_NOT_RESOLVED");
        step(tab, name, did, expected, url + (loaded ? "" : " did NOT load") + (failed.isEmpty() ? "" : "; " + String.join(", ", failed)) + (body.isEmpty() ? "" : "; shows: " + body.substring(0, Math.min(250, body.length()))) + (unreachable ? ". This address cannot be reached from this network: check it by hand on the hospital network" : ""), ok ? "PASS" : unreachable ? "MANUAL" : "FAIL");
        tab.close();
        page.bringToFront();
    }
}
