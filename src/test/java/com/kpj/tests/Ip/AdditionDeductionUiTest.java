package com.kpj.tests.Ip;

import com.kpj.pages.newui.AdditionDeductionPage;

import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Doctor Share &gt; Addition-Deduction on the new UI, following Billing_page/DoctorAdditionDeduction: defaults,
 * required fields, save, search by Addition/Deduction/ALL, delete. Also a Deduction entry and Clear. Only the two
 * entries the run creates (unique remark) are deleted.
 */
public class AdditionDeductionUiTest extends IpUiBase {

    private static final String TYPE = System.getProperty("ad.type", "Doctor");

    public AdditionDeductionUiTest() { super("Billing_AdditionDeduction", "Addition-Deduction", "/billing/doctor-addition-deduction", "Doctor Share"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    private static boolean ok(String message) {
        String m = message.toLowerCase();
        return m.matches("(?s).*(success|saved|added|deleted).*") && !m.matches("(?s).*(error|fail).*");
    }

    @Override
    protected void screen() {
        List<String> saves = new ArrayList<>(), serverErrors = new ArrayList<>();
        page.onRequest(r -> { if (r.url().contains("/api/") && !r.method().equals("GET") && !r.url().toLowerCase().matches(".*(search|fetch|list).*")) saves.add(r.url().replaceAll(".*/api/", "")); });
        page.onResponse(r -> { if (r.url().contains("/api/") && r.status() >= 400) serverErrors.add(r.status() + " " + r.url().replaceAll(".*/api/", "")); });
        AdditionDeductionPage ad = new AdditionDeductionPage(page);
        check("Screen sections", "Read the screen", "New entry form, search and list", ad.headers(),
                has("Clear") && has("Save") && has("Search"));
        String today = ad.value("ad-date");
        check("Default values", "Read the dates", "Entry date and search dates are today", "Date " + today + ", From " + ad.value("ad-from") + ", To " + ad.value("ad-to"),
                !today.isEmpty() && today.equals(ad.value("ad-from")) && today.equals(ad.value("ad-to")));

        validation("Payable type required", ad, saves, "Nothing filled, click Save", "type");
        String type = ad.choose(0, TYPE);
        List<String> names = ad.options(1);
        check("Payable names follow the type", "Payable type " + type + ", open Payable name", "Names are listed", names.size() + ": " + names.stream().limit(8).toList(), !names.isEmpty());
        if (names.isEmpty()) return;
        validation("Payable name required", ad, saves, "Type chosen, click Save", "name|doctor|payable");
        String name = ad.choose(1, names.get(0));
        validation("Amount required", ad, saves, "Name " + name + ", Amount empty, click Save", "amount");
        ad.amount("0");
        validation("Amount must not be zero", ad, saves, "Amount 0, click Save", "amount");
        String typed = ad.amountAfterTyping("abc");
        check("Amount takes numbers only", "Type abc in Amount", "Nothing is accepted", "Amount shows \"" + typed + "\"", typed.isEmpty());

        ad.amount("5");
        ad.remark("to be cleared");
        ad.click("Clear");
        String cleared = "Type " + ad.shown(0) + ", name " + ad.shown(1) + ", amount \"" + ad.value("ad-amt") + "\", remark \"" + ad.value("ad-rem") + "\"";
        check("Clear", "Fill the entry, click Clear", "The entry form is emptied", cleared,
                ad.shown(0).equals("Select") && ad.value("ad-rem").isEmpty() && (ad.value("ad-amt").isEmpty() || ad.value("ad-amt").equals("0")));

        String stamp = String.valueOf(System.currentTimeMillis() % 1_000_000);
        String addition = "AUTO ADD " + stamp, deduction = "AUTO DED " + stamp;
        add(ad, "Addition", type, name, "1", addition);
        add(ad, "Deduction", type, name, "2", deduction);

        ad.choose(2, type);
        ad.choose(3, name);
        find(ad, "Addition", addition, deduction);
        find(ad, "Deduction", deduction, addition);
        ad.show("ALL");
        ad.click("Search");
        String a = ad.row(addition), d = ad.row(deduction);
        check("Show ALL", "ALL, Search", "Both entries are listed", "Addition: " + (a.isEmpty() ? "not listed" : a) + " || Deduction: " + (d.isEmpty() ? "not listed" : d),
                !a.isEmpty() && !d.isEmpty());

        ad.type("ad-from", "31/12/2027");
        String m = ad.click("Search");
        check("From date after To date", "From 31/12/2027, Search", "A message rejects the dates", shown(m), m.toLowerCase().contains("date"));
        ad.type("ad-from", today);
        ad.click("Search");

        for (String remark : new String[] {addition, deduction}) {
            String filter = remark.equals(addition) ? "Addition" : "Deduction";      // ALL returns nothing
            ad.show(filter);
            ad.click("Search");
            String said = ad.delete(remark);
            if (said != null) { ad.click("Search"); }
            boolean gone = ad.row(remark).isEmpty();
            check("Delete the " + filter, "Show " + filter + ", click Delete on \"" + remark + "\", confirm, Search again",
                    "The entry is removed", said == null ? "No Delete button on the row (or the row is not listed)" : shown(said) + (gone ? "; removed" : "; STILL listed"), said != null && gone);
        }
        addSummary("Entries", addition + " and " + deduction + " (" + type + " / " + name + ")");
        addSummary("Server errors", serverErrors.isEmpty() ? "none" : serverErrors.toString());
    }

    /** Save must be refused with a message naming the missing field, and nothing may be sent. */
    private void validation(String title, AdditionDeductionPage ad, List<String> saves, String did, String word) {
        int before = saves.size();
        String m = ad.click("Save");
        boolean sent = saves.size() > before;
        check(title, did, "A message asks for it; nothing is saved", shown(m) + (sent ? "; SENT " + saves.subList(before, saves.size()) : ""),
                !sent && m.toLowerCase().matches("(?s).*(" + word + ").*"));
    }

    private void add(AdditionDeductionPage ad, String which, String type, String name, String amount, String remark) {
        ad.entryType(which);
        ad.choose(0, type);
        ad.choose(1, name);
        ad.amount(amount);
        ad.remark(remark);
        String m = ad.click("Save");
        check("Save " + which + " - success message", which + " of " + amount + " for " + name + ", remark \"" + remark + "\", Save", "A success toast message is shown", shown(m), ok(m));
        page.waitForTimeout(1500);
    }

    private void find(AdditionDeductionPage ad, String which, String wanted, String other) {
        ad.show(which);
        ad.click("Search");
        String row = ad.row(wanted);
        boolean excluded = ad.row(other).isEmpty();
        check("Show " + which, which + ", Search", "The " + which + " entry is listed, the other is not",
                (row.isEmpty() ? "Not listed" : row) + (excluded ? "; other excluded" : "; the other entry is ALSO listed"), !row.isEmpty() && excluded);
    }
}
