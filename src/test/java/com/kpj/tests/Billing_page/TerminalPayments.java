package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.TerminalPaymentsPage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Billing &gt; Terminal Payments - one sign-in and one visit to the screen for the whole class. Each test puts the search
 * panel back to its starting values through the screen's own controls; nothing is reloaded or reopened.
 *
 * <p>No payment is started, voided or refunded: the screen offers no such action, and any such request is aborted.</p>
 *
 * <p>FAIL means the application behaved wrongly. A check the automation could not carry out is reported BLOCKED as an
 * "automation problem" and still fails the Maven run.</p>
 *
 * <p>Optional approved test data for the matching search: {@code -Dtp.mrn=...} or {@code -Dtp.receipt=...}.</p>
 */
public class TerminalPayments extends BillingTestBase<TerminalPaymentsPage> {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    static {
        // the screens take "today" from the browser, so it runs on the hospital's clock
        if (System.getProperty("devhis.timezone") == null) System.setProperty("devhis.timezone", "Asia/Kuala_Lumpur");
    }
    private static final String NONE = "No records found";
    private static final String REF = "Txn Ref (TI / PTRID)";
    private static final String[] COLUMNS = {"Date / Time", "Terminal", "Type", "Status", "Amount", "Terminal Message",
            "Receipt No", "MRN", "Patient", "Pay Type", "Card", "Card Type", "Code", "Approval Code", "RRN", "Trace No",
            "Host No", REF, "MID", "TID", "Done By"};
    private static final Path DOWNLOADS = Path.of("test-output", "downloads", "terminal-payments");

    private int blocked;
    private int pageLoads;
    private boolean open;
    private final List<String> automationProblems = new ArrayList<>();
    private final List<String> downloads = new ArrayList<>();
    private final List<String> findings = new ArrayList<>();

    public TerminalPayments() {
        super("Billing_Terminal_Payments");
        useTemplateReport("Billing > Terminal Payments");
    }

    @Override protected TerminalPaymentsPage createScreen(Page page) { return new TerminalPaymentsPage(page); }
    @Override protected String reportTitle() { return "Billing > Terminal Payments"; }
    @Override protected String reportModule() { return "Billing"; }
    @Override protected String reportNote() { return "Search, filters, date checks and exports. No payment is made or changed."; }
    @Override protected String dataSummary() { return "no payment was made or changed"; }
    @Override protected String readOnlyNote() { return "Payment and save requests are blocked"; }

    @Override protected int load() {
        records();
        return screen.lastListStatus;
    }

    @Override protected String searched() {
        return noHistory ? " (searched " + historyStart().format(DMY) + " to " + day(0) + " with every terminal, type and status; "
                + "these records come only from card terminal payments made at the counter)" : "";
    }

    private boolean noHistory;          // true once the widest search has found nothing

    private static LocalDate historyStart() { return LocalDate.of(TerminalPaymentsPage.hospitalToday().getYear() - 5, 1, 1); }

    /** The payments the data cases work on: the last 30 days, otherwise everything since {@link #historyStart()}. */
    private List<Map<String, String>> records() {
        reset();
        List<Map<String, String>> rows = find();
        if (rows.isEmpty() && !noHistory) {
            screen.setDate(screen.fromDate(), historyStart());
            rows = find();
            noHistory = rows.isEmpty();
        }
        return rows;
    }

    private String[] noPayments(String note) {
        return blockedBy("there are no payments to check" + searched() + (note.isEmpty() ? "" : ". " + note));
    }
    @Override protected String sortColumn() { return "MRN"; }
    @Override protected List<String> knownButtons() { return List.of("Search", "Copy", "CSV", "Excel", "PDF", "Print"); }

    // ---- report ------------------------------------------------------------

    @Override
    public void step(Page p, String name, String desc, String expected, String actual, String status) {
        if ("Read-only guard".equals(name)) {
            name = "Safety lock on payments and saving";
            desc = "Confirm that nothing can be changed";
            expected = "Changes are locked";
            actual = "PASS".equals(status) ? "Safety lock confirmed" : "Safety lock could not be confirmed";
        } else if ("Login".equals(name)) {
            desc = "Sign in to DevHIS";
            if ("PASS".equals(status)) actual = "Signed in";
        }
        super.step(p, name, desc, expected, actual, status);
    }

    /** Technical evidence goes to a separate developer file, not the business report. */
    @Override
    public void addSummary(String key, String value) {
        if (key.startsWith("Developer findings") || key.equals("Failed API responses") || key.equals("Console errors")) {
            developerNote(key + ": " + value);
            return;
        }
        if (key.equals("Blocked write calls")) {
            developerNote(key + ": " + value);
            super.addSummary("Transaction-changing requests attempted",
                    screen.blockedWrites.isEmpty() ? "None" : screen.blockedWrites.size() + " (all blocked)");
            return;
        }
        if (key.equals("Scenarios")) {
            super.addSummary("Page reloads during the run", String.valueOf(pageLoads));
            super.addSummary("Download checks", downloads.isEmpty() ? "none were run" : String.join("; ", downloads));
            super.addSummary("Terminal / configuration findings", findings.isEmpty() ? "none in the dates searched" : String.join("; ", findings));
            super.addSummary("Automation problems (not application defects)",
                    automationProblems.isEmpty() ? "none" : String.join("; ", automationProblems));
            value = (pass + fail + skipped + blocked) + " - PASS " + pass + " / FAIL " + fail + " / BLOCKED " + blocked
                    + " / SKIPPED " + skipped;
        }
        super.addSummary(key, value);
    }

    private void developerNote(String text) {
        try {
            Files.writeString(reportDir.getParent().resolve("Billing_Terminal_Payments-developer.txt"),
                    LocalDate.now() + " | " + text + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Could not write developer evidence: " + e.getMessage());
        }
    }

    // ---- plumbing ----------------------------------------------------------

    @Override
    protected void check(String name, String steps, String expected, Check c) {
        String status, actual;
        boolean automation = false;
        if (!notReady.isEmpty()) {
            status = "SKIPPED";
            actual = "SKIPPED - " + notReady;
        } else if (!open && !name.startsWith("Terminal Payments opens")) {
            status = "BLOCKED";
            actual = "BLOCKED - the screen did not open";
        } else {
            try {
                String[] r = c.run();
                status = r[0];
                actual = r[1];
            } catch (Throwable e) {
                automation = true;
                automationProblems.add(name);
                String why = String.valueOf(e.getMessage()).replaceAll("\\s+", " ");
                int log = why.indexOf("Call log");            // names the element that was waited for
                developerNote(name + ": " + (log < 0 ? trim(why, 900) : trim(why, 150) + " " + trim(why.substring(log), 700)));
                status = "BLOCKED";
                actual = "BLOCKED - automation problem, not an application defect. Details are in the developer file.";
            }
        }
        step(page, name, steps, expected, actual, status);
        if ("PASS".equals(status)) { pass++; return; }
        if ("SKIPPED".equals(status)) { skipped++; Assumptions.abort(actual); }
        if ("FAIL".equals(status)) fail++;
        else blocked++;
        if (automation || "FAIL".equals(status)) Assertions.fail(name + ": " + actual);
        Assumptions.abort(actual);
    }

    private static String[] blockedBy(String reason) { return new String[]{"BLOCKED", "BLOCKED - " + reason}; }
    private static String[] verdict(boolean ok, String good, String bad) { return ok ? passed(good) : defect(bad); }
    private static String day(int offset) { return TerminalPaymentsPage.hospitalToday().plusDays(offset).format(DMY); }

    /** Starting values: all dropdowns on All, search boxes and column filter empty, the last 30 days. */
    private void reset() {
        setDate(screen.toDate(), 0);          // To first: From cannot be picked after a To date left in the past
        setDate(screen.fromDate(), -30);
        screen.columnFilter("Terminal", "");
        screen.choose(screen.terminalList(), "All");
        screen.choose(screen.typeList(), "All");
        screen.choose(screen.statusList(), "All");
        screen.mrnBox().fill("");
        screen.receiptBox().fill("");
    }

    private void setDate(Locator box, int offset) {
        if (!screen.pickDate(box, TerminalPaymentsPage.hospitalToday().plusDays(offset))) {
            throw new IllegalStateException("could not pick " + day(offset) + "; the box shows '" + box.inputValue() + "'");
        }
    }

    private List<Map<String, String>> find() {
        if (!screen.search()) {
            throw new IllegalStateException("Search sent no list request. From '" + screen.fromDate().inputValue() + "', To '"
                    + screen.toDate().inputValue() + "', messages: " + screen.messagesShown());
        }
        List<Map<String, String>> rows = screen.rows();
        for (Map<String, String> row : rows) {
            if (row.getOrDefault("Status", "").equalsIgnoreCase("Not sent to terminal")) {
                String note = "Payment not sent to " + row.get("Terminal") + " on " + row.get("Date / Time") + ": " + row.get("Terminal Message");
                if (!findings.contains(note) && findings.size() < 10) findings.add(note);
            }
        }
        return rows;
    }

    private static List<String> refs(List<Map<String, String>> rows) {
        return rows.stream().map(r -> r.getOrDefault(REF, "") + "|" + r.getOrDefault("Date / Time", "")).sorted().collect(Collectors.toList());
    }

    /** A filter is right when it returns exactly the matching rows of the unfiltered search. */
    private String[] filtered(Locator list, String choice, Predicate<Map<String, String>> matches) {
        List<Map<String, String>> all = records();
        if (all.isEmpty()) {
            screen.choose(list, choice);
            find();                                   // still exercise the filter; there is nothing for it to narrow
            return noPayments(choice + " was chosen and the search ran, but the filter cannot be shown to change anything");
        }
        List<Map<String, String>> expected = all.stream().filter(matches).collect(Collectors.toList());
        screen.choose(list, choice);
        List<Map<String, String>> got = find();
        if (!refs(got).equals(refs(expected))) {
            return defect("Expected " + expected.size() + " matching payment(s), the list shows " + got.size());
        }
        if (expected.size() == all.size()) {
            return blockedBy("there is no payment of another kind to exclude, so the " + choice + " filter cannot be shown to change the list");
        }
        return passed(got.size() + " of " + all.size() + " payment(s) shown, all matching " + choice);
    }

    // ==== screen and listing =====================================================

    @Test @Order(1)
    void opensFromBillingMenu() {
        check("Terminal Payments opens from the Billing menu", "Open Billing, then Terminal Payments",
                "The screen opens and the list request succeeds", () -> {
                    page.onLoad(p -> pageLoads++);      // counts full reloads from here on
                    open = screen.openFromMenu();
                    return verdict(open && screen.lastListStatus == 200, "The screen opened and the list loaded",
                            open ? "The list request answered " + screen.lastListStatus : "The screen did not open");
                });
    }

    @Test @Order(2)
    void startsOnTodayWithNoFilters() {
        check("The screen starts on today with no filters", "Review the search panel",
                "Both dates are today and every dropdown shows All", () -> {
                    // the screen fills the dates itself; give it time before judging them
                    for (int i = 0; i < 20 && (screen.fromDate().inputValue().isEmpty() || screen.toDate().inputValue().isEmpty()); i++) {
                        screen.pause(500);
                    }
                    String from = screen.fromDate().inputValue(), to = screen.toDate().inputValue();
                    boolean all = screen.selected(screen.terminalList()).equals("All") && screen.selected(screen.typeList()).equals("All")
                            && screen.selected(screen.statusList()).equals("All");
                    return verdict(from.equals(day(0)) && to.equals(day(0)) && all, "Today and All are preselected",
                            "From '" + from + "', To '" + to + "'" + (all ? "" : ", a dropdown is not on All"));
                });
    }

    @Test @Order(3)
    void showsColumnsAndControls() {
        check("Columns and controls are shown", "Review the table headings and buttons",
                "All 21 columns, Search and the CSV, Excel and PDF buttons are available", () -> {
                    List<String> missing = new ArrayList<>();
                    List<String> shown = screen.columns();
                    for (String c : COLUMNS) if (!shown.contains(c)) missing.add(c);
                    if (!screen.searchButton().isVisible()) missing.add("Search button");
                    for (String b : new String[]{"CSV", "Excel", "PDF"}) if (!screen.button(b).isVisible()) missing.add(b + " button");
                    return verdict(missing.isEmpty(), "All are shown", "Missing: " + String.join(", ", missing));
                });
    }

    @Test @Order(4)
    void paymentDetailsAreComplete() {
        check("Listed payments show their details", "Search the last 30 days and review each row",
                "Each row has date and time, terminal, type, status, amount, reference and user", () -> {
                    List<Map<String, String>> rows = records();
                    if (rows.isEmpty()) return noPayments("");
                    List<String> wrong = new ArrayList<>();
                    for (Map<String, String> r : rows) {
                        String when = r.getOrDefault("Date / Time", "");
                        if (!when.matches("\\d{2}[-/]\\d{2}[-/]\\d{4} \\d{2}:\\d{2}(:\\d{2})?( [AP]M)?")) wrong.add("date '" + when + "'");
                        if (!r.getOrDefault("Terminal", "").matches("Maybank|Pine Labs")) wrong.add(when + " terminal '" + r.get("Terminal") + "'");
                        if (!r.getOrDefault("Amount", "").replace(",", "").matches("-?\\d+(\\.\\d+)?")) wrong.add(when + " amount '" + r.get("Amount") + "'");
                        for (String c : new String[]{"Type", "Status", REF, "Done By"}) {
                            if (r.getOrDefault(c, "").isEmpty()) wrong.add(when + " has no " + c);
                        }
                    }
                    return verdict(wrong.isEmpty(), rows.size() + " payment(s) with complete details",
                            wrong.stream().limit(6).collect(Collectors.joining("; ")));
                });
    }

    // ==== search ===================================================================

    private void unknownValue(String name, String what, boolean mrn) {
        check(name, "Enter a " + what + " that does not exist and press Search", "No rows, and 'No records found!'", () -> {
            reset();
            (mrn ? screen.mrnBox() : screen.receiptBox()).fill("ZZQA000000");
            List<Map<String, String>> rows = find();
            boolean told = screen.messageSeen(NONE, 3000);
            return verdict(rows.isEmpty() && told, "No rows and the message was shown",
                    rows.size() + " row(s) shown; message " + (told ? "shown" : "not shown"));
        });
    }

    @Test @Order(5) void unknownMrn() { unknownValue("An unknown MRN finds nothing", "MRN", true); }
    @Test @Order(6) void unknownReceipt() { unknownValue("An unknown Receipt No finds nothing", "Receipt No", false); }

    @Test @Order(7)
    void clearingTheSearchRestoresTheList() {
        check("Clearing the search brings the list back", "Search an unknown MRN, empty the box and search again",
                "The same payments as before are listed", () -> {
                    List<Map<String, String>> before = records();
                    if (before.isEmpty()) return noPayments("");
                    screen.mrnBox().fill("ZZQA000000");
                    find();
                    screen.mrnBox().fill("");
                    List<Map<String, String>> after = find();
                    return verdict(refs(after).equals(refs(before)), after.size() + " payment(s) listed again",
                            before.size() + " before, " + after.size() + " after clearing");
                });
    }

    @Test @Order(8)
    void knownValueIsFound() {
        check("A known MRN or Receipt No is found", "Search for a listed (or supplied) MRN or Receipt No", "Only matching payments are listed", () -> {
            String mrn = cfgValue("tp.mrn", "TP_MRN"), receipt = cfgValue("tp.receipt", "TP_RECEIPT");
            if (mrn.isEmpty() && receipt.isEmpty()) {          // take one from the payments on the list
                for (Map<String, String> r : records()) {
                    if (mrn.isEmpty()) mrn = r.getOrDefault("MRN", "");
                    if (receipt.isEmpty()) receipt = r.getOrDefault("Receipt No", "");
                }
                if (mrn.isEmpty() && receipt.isEmpty()) return noPayments("No test MRN or Receipt No was supplied either");
            }
            // a Receipt No search covers all dates, an MRN search without dates only 90 days
            boolean byReceipt = !receipt.isEmpty();
            String column = byReceipt ? "Receipt No" : "MRN", value = byReceipt ? receipt : mrn;
            reset();
            if (!byReceipt) screen.setDate(screen.fromDate(), historyStart());
            (byReceipt ? screen.receiptBox() : screen.mrnBox()).fill(value);
            List<Map<String, String>> rows = find();
            boolean ok = !rows.isEmpty() && rows.stream().allMatch(r -> r.getOrDefault(column, "").equalsIgnoreCase(value));
            return verdict(ok, rows.size() + " matching payment(s) for the " + column, rows.size() + " row(s) shown for the " + column + " searched");
        });
    }

    // ==== dropdown filters ==========================================================

    private static String text(Map<String, String> row, String column) { return row.getOrDefault(column, "").toLowerCase(); }

    @Test @Order(9)
    void statusApproved() {
        check("Status: Approved", "Choose Approved and press Search", "Only approved payments are listed", () ->
                filtered(screen.statusList(), "Approved", r -> text(r, "Status").startsWith("approved") && !text(r, "Status").contains("not receipted")));
    }

    @Test @Order(10)
    void statusNoReply() {
        check("Status: No reply / not sent", "Choose No reply / not sent and press Search", "Only unanswered or unsent payments are listed", () ->
                filtered(screen.statusList(), "No reply / not sent", r -> text(r, "Status").contains("not sent") || text(r, "Status").contains("no reply")));
    }

    @Test @Order(11)
    void typeSale() {
        check("Payment type: Sale", "Choose Sale and press Search", "Only sales are listed", () ->
                filtered(screen.typeList(), "Sale", r -> text(r, "Type").equals("sale")));
    }

    @Test @Order(12)
    void typeVoid() {
        check("Payment type: Void", "Choose Void and press Search", "Only voids are listed", () ->
                filtered(screen.typeList(), "Void", r -> text(r, "Type").equals("void")));
    }

    @Test @Order(13)
    void terminalMaybank() {
        check("Terminal: Maybank", "Choose Maybank and press Search", "Only Maybank payments are listed", () ->
                filtered(screen.terminalList(), "Maybank", r -> text(r, "Terminal").equals("maybank")));
    }

    @Test @Order(14)
    void terminalPineLabs() {
        check("Terminal: Pine Labs", "Choose Pine Labs and press Search", "Only Pine Labs payments are listed", () ->
                filtered(screen.terminalList(), "Pine Labs", r -> text(r, "Terminal").equals("pine labs")));
    }

    // ==== dates =====================================================================

    @Test @Order(15)
    void validDateRange() {
        check("A valid date range is applied", "Choose a From and To date in the calendars and search", "Only payments in those dates are listed", () -> {
            List<Map<String, String>> history = records();
            if (history.isEmpty()) {
                reset();
                screen.setDate(screen.fromDate(), TerminalPaymentsPage.hospitalToday().minusDays(7));
                find();
                return noPayments(day(-7) + " to " + day(0) + " was picked in the calendars and the search was accepted");
            }
            LocalDate wanted = dateOf(history.get(0));          // a day that is known to hold a payment
            screen.setDate(screen.fromDate(), wanted);
            screen.setDate(screen.toDate(), wanted);
            List<Map<String, String>> rows = find();
            List<String> outside = rows.stream().filter(r -> !dateOf(r).equals(wanted)).map(r -> r.get("Date / Time")).collect(Collectors.toList());
            return verdict(!rows.isEmpty() && outside.isEmpty(), rows.size() + " payment(s), all on " + wanted.format(DMY),
                    rows.isEmpty() ? "No payment listed for " + wanted.format(DMY) + ", although one has that date" : "Outside the dates: " + outside);
        });
    }

    private static LocalDate dateOf(Map<String, String> row) {
        return LocalDate.parse(row.getOrDefault("Date / Time", "").substring(0, 10).replace('-', '/'), DMY);
    }

    @Test @Order(16)
    void fromAfterToIsWarned() {
        check("A From Date after the To Date is warned about", "Set From Date to today and To Date to five days ago, then Search",
                "A message says the dates are wrong", () -> {
                    reset();
                    setDate(screen.fromDate(), 0);
                    if (!screen.pickDate(screen.toDate(), TerminalPaymentsPage.hospitalToday().minusDays(5))) {
                        return passed("The calendar does not allow a To Date before the From Date");
                    }
                    screen.clearMessages();
                    boolean searched = screen.search();
                    boolean warned = screen.messageSeen("date", 3000) || screen.messageSeen("greater", 500);
                    return verdict(warned, "A date warning was shown", searched
                            ? "No date warning; the search ran" + (screen.messageSeen(NONE, 500) ? " and only said 'No records found!'" : "")
                            : "No date warning was shown");
                });
    }

    private static String digits(String date) { return date.replaceAll("[^0-9]", ""); }

    /** Whether a normal past date typed as digits is accepted; the typed-input checks depend on it. */
    private boolean typingWorks() {
        return screen.typeInto(screen.fromDate(), digits(day(-1))).replace('-', '/').equals(day(-1));
    }

    private void badDate(String name, String steps, String value) {
        check(name, steps, "The date is rejected, cleared or warned about", () -> {
            reset();
            if (!typingWorks()) {
                String before = screen.fromDate().inputValue();
                String after = screen.typeInto(screen.fromDate(), digits(value));
                return verdict(after.equals(before), "The box takes dates from the calendar only; typing left it at '" + after + "'",
                        "Typing changed the box to '" + after + "'");
            }
            screen.clearMessages();
            String held = screen.typeInto(screen.fromDate(), digits(value));
            boolean warnedOnEntry = screen.messageSeen("date", 1500);
            boolean searched = screen.search();
            boolean warned = warnedOnEntry || screen.messageSeen("date", 2000);
            boolean kept = held.replace('-', '/').equals(value);
            developerNote(name + ": box '" + held + "', messages: " + screen.messagesShown());
            return verdict(warned || !kept, warned ? "A date warning was shown" : "The box did not keep the date; it shows '" + held + "'",
                    "The box kept '" + held + "' with no warning" + (searched ? " and the search ran" : ""));
        });
    }

    @Test @Order(17) void futureDate() { badDate("A future date is not accepted", "Type tomorrow as From Date and Search", day(1)); }
    @Test @Order(18) void impossibleDate() { badDate("A date that does not exist is not accepted", "Type 31/02/2026 as From Date and Search", "31/02/2026"); }

    @Test @Order(19)
    void dateTypingFormats() {
        check("A date can be typed with slashes or dashes", "Type yesterday both ways", "The box keeps the whole date", () -> {
            reset();
            if (!typingWorks()) {
                return new String[]{"SKIPPED", "Not checked: the date boxes on the new screen do not accept typing; dates are picked from the calendar"};
            }
            String slashes = day(-1), dashes = slashes.replace('/', '-');
            String first = screen.typeInto(screen.fromDate(), slashes);
            String second = screen.typeInto(screen.fromDate(), dashes);
            return verdict(first.replace('-', '/').equals(slashes) && second.replace('-', '/').equals(slashes),
                    "Both were kept", "Typed " + slashes + " shows '" + first + "'; typed " + dashes + " shows '" + second + "'");
        });
    }

    // ==== column filter, export, actions ==============================================

    @Test @Order(20)
    void terminalColumnFilter() {
        check("The Terminal column filter narrows the list", "Type a listed terminal, then an unknown one, then empty the box",
                "Matching rows, then none, then all rows again", () -> {
                    List<Map<String, String>> all = records();
                    if (all.isEmpty()) return noPayments("");
                    String terminal = all.get(0).get("Terminal");
                    long expected = all.stream().filter(r -> r.get("Terminal").toLowerCase().contains(terminal.toLowerCase())).count();
                    screen.columnFilter("Terminal", terminal);
                    int matching = screen.rows().size();
                    screen.columnFilter("Terminal", "zzqa-none");
                    int none = screen.rows().size();
                    screen.columnFilter("Terminal", "");
                    int restored = screen.rows().size();
                    return verdict(matching == expected && none == 0 && restored == all.size(), "The list narrowed and came back",
                            "Matching " + matching + " of " + expected + ", unknown " + none + ", restored " + restored + " of " + all.size());
                });
    }

    private void export(String name, String entry, String extension, byte[] signature) {
        check(name, "Press " + entry, "A " + extension.toUpperCase() + " file is downloaded with content", () -> {
            List<Map<String, String>> rows = records();
            Path file = screen.export(entry, DOWNLOADS);
            if (rows.isEmpty()) {
                String seen = file == null ? "no file was offered for the empty list"
                        : file.getFileName() + " (" + Files.size(file) + " bytes) downloaded";
                downloads.add(extension.toUpperCase() + ": empty list, " + seen);
                return noPayments(entry + " was pressed: " + seen + "; record contents cannot be checked");
            }
            if (file == null) {
                downloads.add(extension.toUpperCase() + ": no download started");
                return defect("No file was downloaded." + screen.gridError());
            }
            byte[] bytes = Files.readAllBytes(file);
            boolean right = bytes.length > signature.length && file.getFileName().toString().toLowerCase().endsWith("." + extension);
            for (int i = 0; right && i < signature.length; i++) right = bytes[i] == signature[i];
            String detail = file.getFileName() + ", " + bytes.length + " bytes";
            if (right && extension.equals("csv")) {
                String text = TerminalPaymentsPage.textOf(file);
                long missing = rows.stream().filter(r -> !text.contains(r.getOrDefault(REF, ""))).count();
                right = text.contains("Terminal") && missing == 0;
                detail += missing == 0 ? ", contains all " + rows.size() + " listed payment(s)" : ", " + missing + " listed payment(s) missing";
            }
            downloads.add(extension.toUpperCase() + ": " + detail + (right ? "" : " (not correct)"));
            return verdict(right, "Downloaded " + detail, "The file is not correct: " + detail);
        });
    }

    @Test @Order(21) void exportCsv() { export("Export to CSV", "CSV", "csv", new byte[0]); }
    @Test @Order(22) void exportExcel() { export("Export to Excel", "Excel", "xlsx", new byte[]{'P', 'K'}); }
    @Test @Order(23) void exportPdf() { export("Export to PDF", "PDF", "pdf", new byte[]{'%', 'P', 'D', 'F'}); }

    @Test @Order(24)
    void offersNoPaymentActions() {
        check("No payment actions are offered here", "Look for Start, Void, Refund or Retry buttons",
                "The screen only searches and exports", () -> {
                    reset();
                    find();
                    List<String> found = screen.paymentActions();
                    return verdict(found.isEmpty(), "Only search and export are offered", "Payment actions found: " + found);
                });
    }
}
