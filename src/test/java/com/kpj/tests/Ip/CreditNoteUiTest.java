package com.kpj.tests.Ip;

import com.kpj.pages.newui.CreditNoteUiPage;
import com.kpj.pages.newui.CreditNoteUiPage.Bill;
import com.kpj.pages.newui.CreditNoteUiPage.Service;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Credit Note on the new UI, from the user's recorded steps (2026-12-30): From date, Search, pick a bill, tick a
 * service, Credit note to / reason / code paymode, amount, Save, success message, report in another tab.
 * Each run saves one real credit note of 1.00 on a test patient's self-pay bill that still has an amount available.
 * Options: -Dcn.from, -Dcn.bill, -Dcn.amount.
 */
public class CreditNoteUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("cn.from", "02/02/2026");
    private static final String BILL = System.getProperty("cn.bill", "");
    private static final String AMOUNT = System.getProperty("cn.amount", "1");

    public CreditNoteUiTest() { super("Billing_CreditNote", "Credit Note", "/billing/credit-note", "Billing"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    @Override
    protected void screen() {
        CreditNoteUiPage cn = new CreditNoteUiPage(page);
        String from = cn.fromDate(FROM);
        cn.search();
        List<Bill> bills = cn.bills();
        check("Search", "From date " + FROM + ", Search", "Bills are listed", "From " + from + "; " + bills.size() + " bill(s) shown", from.equals(FROM) && !bills.isEmpty());

        double amount = Double.parseDouble(AMOUNT);
        List<String> tried = new ArrayList<>();
        Bill bill = null;
        Service service = null;
        for (Bill b : bills) {
            boolean test = b.mrn().startsWith("PRN-") || b.patient().matches("(?i).*(test|auto|\\bts ).*");
            if (BILL.isEmpty() ? !test || !b.company().startsWith("SELFPAY") : !b.number().equals(BILL)) continue;
            cn.open(b);
            service = cn.services().stream().filter(s -> s.available() >= amount).findFirst().orElse(null);
            tried.add(b.number() + (service == null ? ": nothing left to credit" : ": " + service.name() + ", " + service.available() + " available"));
            if (service != null) { bill = b; break; }
        }
        check("Pick a bill", "Click a test patient's self-pay bill that still has an amount available", "Its services are listed", String.join("; ", tried), service != null);
        if (service == null) return;
        String name = service.name();
        double consumed = service.consumed();
        List<String> before = cn.creditNotes();

        String m = cn.tickService(name);
        check("Tick a service before the drop-downs", "Tick " + name, "\"Please select Credit Note To\" is shown", shown(m), m.contains("Credit Note To"));
        String to = cn.choose("Credit note to", "Patient"), reason = cn.choose("Credit note reason", "AmendBill-DR"), mode = cn.choose("Credit note code paymode", "Cash Refund");
        check("Choose the drop-downs", "Credit note to, reason, code paymode", "All three are chosen", to + " / " + reason + " / " + mode,
                List.of(to, reason, mode).stream().noneMatch(v -> v.isEmpty() || v.contains("Select")));
        if (!cn.isTicked(name)) cn.tickService(name);
        String typed = cn.amount(name, AMOUNT);
        check("Enter the credit note amount", "Amount " + AMOUNT + " for " + name, "The amount is kept", typed + (cn.isTicked(name) ? ", ticked" : ", NOT ticked"), typed.matches("0*" + AMOUNT + "(\\.0+)?") && cn.isTicked(name));

        List<Page> tabs = new ArrayList<>();
        List<Response> reports = new ArrayList<>();
        page.context().onPage(tabs::add);
        page.context().onResponse(r -> { if (r.url().contains("Report") || String.valueOf(r.headers().get("content-type")).contains("pdf")) reports.add(r); });
        m = cn.save();
        check("Save - success message", "Click Save", "\"Credit Note Saved Successfully\" is shown", shown(m), m.contains("Credit Note Saved Successfully"));

        for (int i = 0; i < 20 && tabs.isEmpty(); i++) page.waitForTimeout(500);
        report(tabs, reports, bill, name);

        cn.fromDate(FROM);
        cn.search();
        final String number = bill.number();
        Bill again = cn.bills().stream().filter(b -> b.number().equals(number)).findFirst().orElseThrow();
        cn.open(again);
        List<String> added = new ArrayList<>(cn.creditNotes());
        added.removeAll(before);
        double now = cn.services().stream().filter(s -> s.name().equals(name)).findFirst().map(Service::consumed).orElse(-1.0);
        check("Verify it is kept", "Search again, click bill " + number, "One new credit note; CN amount consumed goes up by " + AMOUNT,
                (added.isEmpty() ? "No new credit note listed for the bill" : cn.creditNoteRow(added.get(0))) + "; consumed " + consumed + " -> " + now, added.size() == 1 && Math.abs(now - consumed - amount) < 0.001);
        addSummary("Credit note", (added.isEmpty() ? "?" : added.get(0)) + " of " + AMOUNT + " on " + number + " (MRN " + bill.mrn() + ")");
        addSummary("Not clicked", "Verify / reject, Approve / decline");
    }

    /** The report must open in another tab and hold this patient's credit note, not a sign-in page or an error. */
    private void report(List<Page> tabs, List<Response> reports, Bill bill, String service) {
        String did = "Look at the tab that opens after Save", expected = "The credit note report opens in another tab with bill " + bill.number();
        if (tabs.isEmpty()) { check("Report in another tab", did, expected, "No tab opened", false); return; }
        Page tab = tabs.get(0);
        try { tab.waitForLoadState(); } catch (Exception slow) { /* judged by what it shows */ }
        String text = "", kind = "";
        for (int i = 0; i < 40 && !text.contains(bill.number()); i++) {
            tab.waitForTimeout(1000);
            text = "";
            for (var f : tab.frames()) try { text += f.locator("body").innerText() + " "; } catch (Exception loading) { /* still loading */ }
            kind = "web page";
            for (Response r : new ArrayList<>(reports)) {
                try {
                    byte[] body = r.body();
                    if (body.length > 4 && new String(body, 0, 4).equals("%PDF")) {
                        try (var doc = org.apache.pdfbox.pdmodel.PDDocument.load(body)) { text += new org.apache.pdfbox.text.PDFTextStripper().getText(doc); }
                        kind = "PDF";
                    }
                } catch (Exception gone) { /* no body to read */ }
            }
        }
        text = text.replaceAll("\\s+", " ").trim();
        String errors = String.join(", ", reports.stream().filter(r -> r.status() >= 400).map(r -> r.status() + " " + r.url().replaceAll("\\?.*", "")).toList());
        boolean ok = text.contains(bill.number()) && !tab.url().contains("/login");
        step(tab, "Report in another tab", did, expected, tab.url().replaceAll("\\?.*", "") + " (" + kind + "); " + (ok ? "shows bill " + bill.number() : "bill not found") + (errors.isEmpty() ? "" : "; " + errors)
                + "; text: " + (text.isEmpty() ? "none" : text.substring(0, Math.min(300, text.length()))), ok ? "PASS" : "FAIL");
        tab.close();
        page.bringToFront();
    }
}
