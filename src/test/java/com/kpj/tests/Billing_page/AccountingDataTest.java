package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.AccountingDataPage;
import com.kpj.pages.Billing_page.AccountingDataPage.Line;
import com.kpj.tests.BillingFlow;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Billing &gt; Accounting Data of the redesigned nHIS UI: dates, patient types, store, the ledger lines, the searches in the list, the five
 * exports, Clear and Save. Save sends every listed line to the accounting records, so the browser always stops it.
 */
public class AccountingDataTest extends BillingFlow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String STORE = System.getProperty("ad.store", "CSSD");

    private AccountingDataPage ad;
    private LocalDate today, from;
    private List<Line> opd = List.of();

    public AccountingDataTest() { super("Billing_Accounting data"); }

    public static void main(String[] args) {
        AccountingDataTest t = new AccountingDataTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Accounting data", "Billing > Accounting Data", "Search the ledger lines in every way, check their amounts, use the searches in the list and every export, and check Clear and Save. Nothing is saved.");
        ad = new AccountingDataPage(page);
        if (!start(ad)) return;
        ad.neverSave();
        today = ad.now();
        from = today.minusDays(30); // 1 month: the screen refuses a range of more than 31 days

        firstView();
        action("opd", () -> { if (month(0, "OPD", "OP")) opd = ad.lines; });
        if (!opd.isEmpty()) { details(); listSearches(); exports(); }
        action("ipd", () -> month(1, "IPD", "IP"));
        action("all", this::everything);
        emptyPeriod();
        store();
        clearAndSave();
        summary();
    }

    private void firstView() {
        action("first view", () -> {
            String location = ad.chosen("acc-loc"), store = ad.chosen("acc-store");
            result("Values when the page opens", "Look at the filters and the list", "The Location is selected, OPD is selected and the list is empty", location.startsWith("KPJ") && page.locator("#acc-pt-0").isChecked() && ad.records() == 0,
                    "Location " + location + ", Store " + store + ", Patient Type OPD, 0 records", "Location shows \"" + location + "\" and the list shows " + ad.records() + " record(s).");
            String said = ad.tapAndWait("Save", 4000);
            result("Save with an empty list", "Click Save before a search", "A message asks to select accounting data", said.toLowerCase().contains("select accounting data"), "Message shown: \"" + said + "\"", "No message was shown.");
        });
    }

    private void emptyPeriod() {
        action("empty period", () -> {
            ad.dates(LocalDate.of(2001, 1, 1), LocalDate.of(2001, 1, 5));
            boolean set = ad.ok();
            String said = ad.searchLedger();
            result("Search a period without records", "Enter 01/01/2001 to 05/01/2001 and click Search", "The list is empty and a message says that no records are found", set && ad.records() == 0 && said.toLowerCase().contains("no record"), "Message shown: \"" + said + "\"",
                    "The list shows " + ad.records() + " record(s)" + (said.isEmpty() ? " and no message is shown." : "."));
        });
    }

    /** Searches the last 30 days for OPD or IPD; true when ledger lines were listed. */
    private boolean month(int type, String name, String visit) {
        String dates = ad.dates(from, today);
        boolean set = ad.ok() && ad.patientType(type);
        ad.searchLedger();
        int n = ad.lines.size();
        if (!result("Search with a date range of 1 month - " + name, "Enter a date range of 1 month, select " + name + " and click Search", "The ledger lines are listed", set && n > 0 && ad.records() >= n, dates + ". " + n + " ledger line(s). First: " + first(ad.rows()), "No ledger lines are listed.")) return false;
        long other = count(l -> !l.visit().startsWith(visit)), stock = count(l -> l.visit().startsWith("INV"));
        result(name + " lists only " + name + " records", "Look at the visit type of the ledger lines", "Only " + name + " records are listed", other == 0, "All " + n + " lines are " + name,
                other + " of the " + n + " lines are not " + name + (stock == other ? ": they are inventory records, such as " + example(l -> l.visit().startsWith("INV")) : "") + ".");
        return true;
    }

    private void everything() {
        String dates = ad.dates(from, today);
        boolean set = ad.ok() && ad.patientType(2);
        ad.searchLedger();
        int n = ad.lines.size();
        long op = count(l -> l.visit().startsWith("OP")), ip = count(l -> l.visit().startsWith("IP"));
        if (!result("Search with a date range of 1 month - All", "Enter a date range of 1 month, select All and click Search", "OPD and IPD records are listed", set && op > 0 && ip > 0, dates + ". " + n + " ledger line(s): " + op + " OPD, " + ip + " IPD, " + (n - op - ip) + " others", "OPD and IPD records are not both listed (" + op + " OPD, " + ip + " IPD).")) return;
        double debit = 0, credit = 0;
        Map<String, Double> left = new LinkedHashMap<>();
        for (Line l : ad.lines) { debit += l.debit(); credit += l.credit(); left.merge(l.type() + " " + l.number(), l.debit() - l.credit(), Double::sum); }
        String shownDebit = ad.find("Total debit ([\\d,.]+)"), shownCredit = ad.find("Total credit ([\\d,.]+)");
        result("Totals of the list", "Add up the debit and the credit of the lines", "The totals on the screen are the same", same(shownDebit, debit) && same(shownCredit, credit), "Total debit " + shownDebit + ", total credit " + shownCredit,
                "The screen shows debit " + shownDebit + " and credit " + shownCredit + ", but the lines add up to " + money(debit) + " and " + money(credit) + ".");
        List<String> uneven = new ArrayList<>();
        left.forEach((k, v) -> { if (Math.abs(v) > 0.005) uneven.add(k + " (" + money(v) + ")"); });
        result("Debit and credit of each transaction", "Compare the debit and the credit of each transaction", "Debit and credit are equal", uneven.isEmpty(), "Debit and credit are equal in all " + left.size() + " transactions",
                "Total debit " + shownDebit + ", total credit " + shownCredit + ". Debit and credit are not equal in " + uneven.size() + " of " + left.size() + " transactions, such as " + String.join(", ", uneven.subList(0, Math.min(5, uneven.size()))) + ".");
    }

    private void details() {
        action("details", () -> {
            String a = from.toString(), b = today.toString();
            long outside = count(l -> l.date().length() < 10 || l.date().substring(0, 10).compareTo(a) < 0 || l.date().substring(0, 10).compareTo(b) > 0);
            result("Transaction dates", "Look at the transaction date of the ledger lines", "Every date is inside the date range", outside == 0, "All " + ad.lines.size() + " lines are from " + from.format(DAY) + " to " + today.format(DAY), outside + " line(s) have a date outside the range.");
            long incomplete = count(l -> l.number().isEmpty() || l.type().isEmpty() || l.visit().isEmpty()), unnamed = count(l -> l.ledger().isEmpty());
            result("Details of the ledger lines", "Look at the ledger name and the number of each line", "Every line has a ledger name and a number", incomplete == 0 && unnamed == 0, "All " + ad.lines.size() + " lines are complete",
                    unnamed + " of the " + ad.lines.size() + " lines have no ledger name" + (unnamed > 0 ? ", such as " + example(l -> l.ledger().isEmpty()) : "") + (incomplete > 0 ? "; " + incomplete + " have no number or type" : "") + ".");
        });
    }

    private void listSearches() {
        action("list searches", () -> {
            String number = known();
            int all = ad.records();
            ad.searchInList(number);
            result("Search in list", "Enter " + number + " in Search in list", "Only the lines of " + number + " are listed", onlyShows(number, all), ad.records() + " of " + all + " records shown. First: " + first(ad.rows()), "Other records are listed too, or none.");
            ad.searchInList("");
            ad.filter("InvoiceNo", number);
            result("Filter a column", "Enter " + number + " in the box under InvoiceNo", "Only the lines of " + number + " are listed", onlyShows(number, all), ad.records() + " of " + all + " records shown. First: " + first(ad.rows()), "Other records are listed too, or none.");
            ad.filter("InvoiceNo", "");
            result("Remove the filter", "Empty the box", "All records are listed again", ad.records() == all, all + " records", "The list shows " + ad.records() + " of " + all + " records.");
        });
    }

    private boolean onlyShows(String number, int all) {
        List<String> rows = ad.rows();
        return ad.ok() && !rows.isEmpty() && ad.records() < all && rows.stream().allMatch(r -> r.contains(number));
    }

    private void exports() {
        String number = opd.isEmpty() ? "" : known(), empty = "The records are not in it: %s is missing, although the list shows %d records.";
        action("copy", () -> {
            int all = ad.records();
            String said = ad.tapAndWait("Copy", 8000), n = said.replaceAll("(?i).*copied ([\\d,]+) row.*", "$1").replace(",", "");
            result("Copy", "Click Copy", "The listed records are copied", n.equals(String.valueOf(all)), "Message shown: \"" + said + "\"", "The list shows " + all + " records, but they are not copied.");
        });
        for (String kind : List.of("CSV", "Excel")) action(kind, () -> {
            int all = ad.records();
            String text = ad.fileText(kind);
            result(kind, "Click " + kind, "A file with the listed records is downloaded", text != null && text.contains(number), "The file has the records, such as " + number, text == null ? "No file was downloaded." : "The file is downloaded, but it only has the headings. " + String.format(empty, number, all));
        });
        for (String kind : List.of("PDF", "Print")) report(kind, "Click " + kind, "A page with the listed records is shown", number, () -> ad.button(kind));
    }

    private void store() {
        action("store", () -> {
            ad.dates(from, today);
            ad.patientType(0);
            String store = ad.option("acc-store", STORE, "Store");
            boolean set = ad.ok();
            ad.searchLedger();
            long before = opd.stream().filter(l -> l.visit().startsWith("INV")).count(), now = count(l -> l.visit().startsWith("INV"));
            result("Search with a store", "Select the store " + STORE + " and click Search", "Only the inventory records of this store are listed", set && ad.ok() && now < before, store + ": " + now + " inventory line(s), and " + before + " without a store",
                    "The store makes no difference: " + now + " inventory line(s) are listed, the same as without a store (" + before + ").");
        });
    }

    private void clearAndSave() {
        action("clear", () -> {
            int before = ad.records();
            ad.tap("Clear");
            page.waitForTimeout(1200);
            boolean empty = ad.records() == 0 && ad.rows().isEmpty(), dates = ad.value("acc-from").isEmpty() && ad.value("acc-to").isEmpty() && ad.chosen("acc-store").contains("Select") && page.locator("#acc-pt-0").isChecked();
            result("Clear", "Click Clear", "The list is empty and the filters are back to their first values", empty && dates, "The list was emptied (" + before + " records before) and the filters were reset", (empty ? "" : "The list still shows " + ad.records() + " records. ") + (dates ? "" : "The filters were not reset."));
        });
        action("save", () -> {
            ad.fresh();
            manual("Save", "Search and click Save", "A success message appears and the ledger lines are stored", "Save was not tested: it sends every listed ledger line of the hospital to the accounting records at once, without asking \"Are you sure?\", and the screen has no button to undo it.");
        });
    }

    private long count(Predicate<Line> which) { return ad.lines.stream().filter(which).count(); }

    private String example(Predicate<Line> which) { return ad.lines.stream().filter(which).findFirst().map(l -> l.type() + " " + l.number()).orElse(""); }

    /** A bill number to look for in the list and in the exports. */
    private String known() { return opd.stream().filter(l -> l.type().equals("Bill")).findFirst().orElse(opd.get(0)).number(); }

    private static boolean same(String shown, double value) { try { return Math.abs(Double.parseDouble(shown.replace(",", "")) - value) < 0.02; } catch (NumberFormatException e) { return false; } }

    private static String money(double v) { return String.format("%,.2f", v); }
}
