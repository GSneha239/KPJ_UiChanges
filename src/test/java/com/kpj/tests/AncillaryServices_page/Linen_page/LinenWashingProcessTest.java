package com.kpj.tests.AncillaryServices_page.Linen_page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Linen Washing Process on L2: the existing scenarios. Save is clicked when saving is allowed; export and print are never clicked. */
public class LinenWashingProcessTest extends LinenTestBase {

    public LinenWashingProcessTest() { super("Ancillary_Services_Linen_Linen_Washing_Process"); }

    public static void main(String[] args) { new LinenWashingProcessTest().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Linen Washing Process", "Ancillary Services > Linen > Linen Washing Process",
                "List search and grids, entry form, item lookup, Current Schedule add / delete, Back. One washing record is saved when saving is allowed; export and print are never clicked.");
        com.kpj.pages.AncillaryServices_page.Linen_page.LinenWashingProcessPage s = new com.kpj.pages.AncillaryServices_page.Linen_page.LinenWashingProcessPage(page);
        final String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        final String store = System.getProperty("lwp.store", "Housekeeping");
        List<String> serverErrors = new ArrayList<>(), consoleErrors = new ArrayList<>();
        page.onResponse(r -> { if (r.url().contains("/api/") && r.status() >= 400) serverErrors.add(r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", "")); });
        page.onConsoleMessage(m -> { if ("error".equals(m.type()) && !m.text().contains("ERR_BLOCKED") && !m.text().contains("ERR_ABORTED")) consoleErrors.add(m.text()); });

        String why = s.open();
        if (!check("Verify the list screen opens", "Open Ancillary Services > Linen > Linen Washing Process",
                "The screen opens with From Date, To Date, Search, the Washing Header and Washing Details grids and New, without a message",
                why.isEmpty() && s.heading().equalsIgnoreCase("Linen Washing Process") && s.hasButton("New") && s.hasButton("Search"),
                why.isEmpty() ? "Heading '" + s.heading() + "' at " + s.route() : why)) return;
        check("Verify From Date and To Date default to today", "Open the list; read From Date and To Date", "Both show today's date (dd/MM/yyyy)",
                today.equals(s.value("From Date")) && today.equals(s.value("To Date")), "From '" + s.value("From Date") + "', To '" + s.value("To Date") + "'");
        List<String> h = s.headers(0), d = s.headers(1);
        check("Verify the Washing Header grid columns and filters", "Look at the header grid", "Washing No., Washing Start Date, Washing End Date, Store Name, each with a filter",
                h.containsAll(List.of("Washing No.", "Washing Start Date", "Washing End Date", "Store Name")) && s.filterIcons(0) >= 4, "headers " + h + ", filters " + s.filterIcons(0));
        check("Verify the Washing Details grid columns and its empty state", "Look at the details grid before any header row is clicked",
                "Columns Service Name and Quantity, each with a filter; empty", d.containsAll(List.of("Service Name", "Quantity")) && s.filterIcons(1) >= 2 && s.rowCount(1) == 0,
                "headers " + d + ", filters " + s.filterIcons(1) + ", rows " + s.rowCount(1));

        var wide = s.search("01/01/2000", today);
        check("Verify Search over a wide date range loads the washing records", "From 01/01/2000 to today, click Search", "The list is fetched without an error or message",
                wide.sent() && wide.status < 400 && wide.messages.isEmpty(), wide.toString());
        if (wide.rows == 0) {
            not("SKIPPED", "Verify a header row click loads its washing details", "Click the first header row", "The details show the row's items", "no washing record exists on this environment");
        } else {
            s.clickFirstRow(0);
            check("Verify a header row click loads its washing details", "Click the first header row", "The details show the row's items", s.rowCount(1) > 0, s.rowCount(1) + " detail row(s)");
        }
        var inv = s.search("10/12/2026", "01/12/2026");
        check("Verify From Date later than To Date", "From 10/12/2026, To 01/12/2026, click Search", "Refused with a message, or no rows without an error",
                inv.status < 400 && (inv.rows == 0 || !inv.messages.isEmpty()), inv.toString());
        int mark = consoleErrors.size();
        var blank = s.search("", "");
        check("Verify Search with both dates empty completes without error", "Clear both dates, click Search", "No error message or script error",
                blank.status < 400 && consoleErrors.size() == mark, blank.toString());
        var text = s.search("abc", today);
        var impossible = s.search("31/02/2026", today);
        check("Verify invalid date text is handled without a server error", "From 'abc' then 31/02/2026, click Search", "Refused with a message or no rows - no server error",
                text.status < 500 && impossible.status < 500 && (text.rows == 0 || !text.messages.isEmpty()) && (impossible.rows == 0 || !impossible.messages.isEmpty()),
                "'abc': " + text + "; '31/02/2026': " + impossible);
        var none = s.search("01/01/2099", "02/01/2099");
        check("Verify Search for a date range with no washing records shows empty grids", "01/01/2099 - 02/01/2099, click Search", "Both grids empty; no error",
                none.sent() && none.status < 400 && none.rows == 0 && s.rowCount(1) == 0, none.toString());
        if (s.search("01/01/2000", today).rows == 0)
            not("SKIPPED", "Verify the grid toolbar search and pager", "Use the toolbar search and pager", "Non-matching search shows no rows; page sizes offered", "no washing record exists on this environment");
        else {
            var box = page.locator("main [type=search]").first();
            box.fill("QQNOMATCHQQ");
            page.waitForTimeout(1500);
            int hidden = s.rowCount(0);
            box.fill("");
            page.waitForTimeout(1500);
            check("Verify the grid toolbar search and pager", "Search for a non-matching value, then clear", "No rows, then the list is restored; Copy, CSV, Excel, PDF, Print shown",
                    hidden == 0 && s.rowCount(0) > 0 && s.hasButton("Copy") && s.hasButton("CSV") && s.hasButton("Excel") && s.hasButton("PDF") && s.hasButton("Print"),
                    "rows while searching " + hidden + ", after clearing " + s.rowCount(0));
        }

        why = s.openForm();
        if (!check("Verify New opens the washing entry form", "Click New", "The entry form opens; nothing is sent to the server", why.isEmpty(), why.isEmpty() ? "form at " + s.route() : why)) return;
        List<String> missing = new ArrayList<>();
        for (String f : List.of("Machine", "Process Start Date", "Process End Date", "Process Start By", "Process End By", "Store", "Item Code", "Item Name", "Quantity"))
            if (!s.shown(f)) missing.add(f);
        for (String b : List.of("Save", "Back")) if (!s.hasButton(b)) missing.add(b);
        String labels = String.join(" | ", s.labels());
        if (!s.mandatory("Machine")) missing.add("Machine*");
        if (!s.mandatory("Store")) missing.add("Store*");
        for (String f : List.of("Machine", "Process Start By", "Process End By", "Store")) if (!s.selected(f).matches("-+\\s*Select\\s*-+")) missing.add(f + " shows '" + s.selected(f) + "'");
        if (!today.equals(s.value("Process Start Date")) || !today.equals(s.value("Process End Date"))) missing.add("dates should default to today");
        if (!s.schedule().isEmpty()) missing.add("Current Schedule should be empty");
        check("Verify the entry form fields and defaults", "Look at the fields, mandatory markers and defaults", "All fields, Save and Back; dates today; selects -Select-; schedule empty",
                missing.isEmpty(), missing.isEmpty() ? labels : "Missing / wrong: " + missing);
        List<String> bad = new ArrayList<>();
        StringBuilder sizes = new StringBuilder();
        for (String f : List.of("Machine", "Process Start By", "Process End By", "Store")) {
            int n = s.options(f).size();
            sizes.append(f).append(' ').append(n - 1).append("; ");
            if (n < 2 && !f.equals("Machine")) bad.add(f);
        }
        if (!s.options("Process Start By").equals(s.options("Process End By"))) bad.add("Start By and End By lists differ");
        if (!s.options("Store").contains(store)) bad.add("Store '" + store + "' not listed");
        if (bad.isEmpty() && s.options("Machine").size() < 2)
            not("SKIPPED", "Verify the form dropdowns are populated", "Read the four drop-downs", "'-Select-' first and at least one entry", "no Linen Machine exists yet (" + sizes + ")");
        else check("Verify the form dropdowns are populated", "Read the four drop-downs", "'-Select-' first and at least one entry; Start By and End By list the same staff",
                bad.isEmpty(), sizes + (bad.isEmpty() ? "" : " problem: " + bad));
        List<String> machines = s.options("Machine"), staff = s.options("Process Start By");
        if (machines.size() < 2 || staff.size() < 2) not("SKIPPED", "Verify a dropdown selection is kept", "Choose Machine, Start By and Store", "Each shows the chosen entry", "Machine / staff lists are empty (add a Linen Machine)");
        else {
            s.choose("Machine", machines.get(1)); s.choose("Process Start By", staff.get(1)); s.choose("Store", store);
            check("Verify a dropdown selection is kept", "Choose the first Machine, Start By and Store '" + store + "'", "Each shows the chosen entry",
                    machines.get(1).equals(s.selected("Machine")) && staff.get(1).equals(s.selected("Process Start By")) && store.equals(s.selected("Store")),
                    s.selected("Machine") + " / " + s.selected("Process Start By") + " / " + s.selected("Store"));
        }
        s.openForm();
        String a = s.type("Process Start Date", "01/12/20261"), b = s.type("Process End Date", "08/12/20261");
        page.keyboard().press("Escape");
        check("Verify Process Start Date and Process End Date accept at most 10 characters", "Type 11 characters into both dates", "At most 10 characters are kept",
                !a.isEmpty() && a.length() <= 10 && b.length() <= 10, "'" + a + "' / '" + b + "'");

        s.openForm();
        int[] l = s.lookup("Item Code", "LIN", 60000);
        check("Verify the item lookup returns nothing until a store is chosen", "Store -Select-; type 'LIN' into Item Code", "No item is suggested",
                l[1] == 0, (l[0] == 0 ? "no lookup call" : "HTTP " + l[0]) + ", " + l[1] + " suggestion(s)");
        page.keyboard().press("Escape");
        s.openForm();
        s.choose("Store", store);
        l = s.lookup("Item Name", "a", 120000);
        if (l[1] == 0) not("SKIPPED", "Verify the item lookup lists items for the chosen store and a pick fills the item", "Choose Store, type 'a', pick", "Item Code and Name are filled", "no item was offered for store '" + store + "'");
        else {
            s.pickFirstSuggestion();
            check("Verify the item lookup lists items for the chosen store and a pick fills the item", "Choose Store '" + store + "', type 'a', pick the first suggestion",
                    "Item Code and Item Name are filled", !s.value("Item Code").isEmpty() && s.value("Item Name").length() > 1,
                    l[1] + " suggestion(s); code '" + s.value("Item Code") + "', name '" + s.value("Item Name") + "'");
        }

        s.openForm();
        String msg = s.addItem("LWP-TEST", "Read-only test item", "2");
        List<String> rows = s.schedule();
        check("Verify Enter in Quantity adds the item to Current Schedule", "Enter LWP-TEST / Read-only test item / 2, press Enter", "One row; entry boxes cleared; nothing sent",
                rows.equals(List.of("LWP-TEST | Read-only test item | 2")) && s.value("Item Code").isEmpty() && s.value("Quantity").isEmpty(), "rows " + rows + " " + msg);
        s.openForm();
        msg = s.enterInQuantity();
        check("Verify an entry with no item and no quantity is refused", "Leave the boxes empty, press Enter", "No row is added", s.schedule().isEmpty(), "rows " + s.schedule() + " " + msg);
        s.openForm();
        msg = s.addItem("LWP-TEST", "Read-only test item", "-5abc");
        rows = s.schedule();
        check("Verify a negative or non-numeric quantity is refused", "Type '-5abc' into Quantity, press Enter", "No row with '-5abc' is added",
                rows.stream().noneMatch(r -> r.endsWith("| -5abc")), "rows " + rows + " " + msg);
        s.openForm();
        s.addItem("LWP-TEST", "Read-only test item", "1");
        msg = s.addItem("LWP-TEST", "Read-only test item", "2");
        check("Verify the same item cannot be added twice", "Add LWP-TEST twice", "The second entry is refused; one row remains", s.schedule().size() == 1, "rows " + s.schedule() + " " + msg);
        s.openForm();
        s.addItem("LWP-A", "Item A", "1");
        s.addItem("LWP-B", "Item B", "2");
        if (s.schedule().size() != 2) check("Verify Delete removes a Current Schedule row", "Add two rows, delete the first", "Only LWP-B remains", false, "two rows could not be added: " + s.schedule());
        else {
            s.delete(0);
            check("Verify Delete removes a Current Schedule row", "Add two rows, delete the first", "Only LWP-B remains",
                    s.schedule().size() == 1 && s.schedule().get(0).startsWith("LWP-B"), "rows " + s.schedule());
        }
        why = s.back();
        check("Verify Back returns to the list without saving", "With a row added, click Back", "The list opens; no write request", why.isEmpty() && writes() == 0, why.isEmpty() ? "list shown" : why);
        why = s.openForm();
        check("Verify the form starts empty again after leaving it", "Click New again", "No Machine, empty schedule, today's dates",
                why.isEmpty() && s.selected("Machine").contains("Select") && s.schedule().isEmpty() && today.equals(s.value("Process Start Date")),
                why.isEmpty() ? "Machine '" + s.selected("Machine") + "', rows " + s.schedule().size() + ", date " + s.value("Process Start Date") : why);
        s.back();

        int beforeSave = writes();
        not("BLOCKED", "Verify an entry above the available stock is stopped", "Enter a quantity above the item's stock", "Blocked or warning per business rule",
                "the form shows no stock figure, so a quantity above stock cannot be chosen");

        // Save with invalid input: Save is clicked, but the call is aborted so a missing validation cannot leave a bad record
        s.openForm();
        String[] said = {""};
        int emptyMark = writes();
        blocked(() -> said[0] = s.save());
        check("Verify Save with mandatory fields empty", "Click Save without a Machine", "Message 'Please fill * mark fields'; nothing is saved",
                writes() == emptyMark && !said[0].isEmpty(), (said[0].isEmpty() ? "No message" : said[0]) + (writes() > emptyMark ? " | DEFECT: the page tried to save an empty form (call aborted)" : ""));

        String endName = "Verify Process End Date earlier than Process Start Date is refused on Save", createName = "Verify Save creates the washing record";
        List<String> list = s.openForm().isEmpty() ? s.options("Machine") : List.of();
        if (list.size() < 2) {
            not("SKIPPED", endName, "Set End before Start, Save", "Validation prevents saving", "no Linen Machine exists (run the Linen Machine test first)");
            not("SKIPPED", createName, "Fill the form and Save", "Saved message and the record in the list", "no Linen Machine exists (run the Linen Machine test first)");
        } else if (!fill(s, list.get(1), store)) {
            not("SKIPPED", endName, "Set End before Start, Save", "Validation prevents saving", "no item could be added for store '" + store + "'");
            not("SKIPPED", createName, "Fill the form and Save", "Saved message and the record in the list", "no item could be added for store '" + store + "'");
        } else {
            s.date("Process End Date", LocalDate.now().minusDays(2).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            int m2 = writes();
            blocked(() -> said[0] = s.save());
            check(endName, "Set Process End Date two days before Start Date, click Save", "Validation prevents saving", writes() == m2,
                    (said[0].isEmpty() ? "No message" : said[0]) + (writes() > m2 ? " | DEFECT: the page tried to save (call aborted)" : ""));
            if (!write) not("NOT RUN", createName, "Fill the form and Save", "Saved message and the record in the list", "Save creates a washing record");
            else {
                s.openForm();
                boolean filled = fill(s, list.get(1), store);
                int m3 = sent.size();
                String msg3 = filled ? s.save() : "the item could not be added again";
                boolean ok = filled && com.kpj.pages.AncillaryServices_page.Linen_page.LinenScreen.saved(msg3);
                beforeSave += sent.size() - m3;
                s.open();
                int found = ok ? s.search(today, today).rows : 0;
                check(createName, "Choose Machine, Store '" + store + "', add one item with quantity 1, click Save", "Saved message and the record in the Washing Header list",
                        ok && found > 0, "Message: '" + msg3 + "'; records listed for today: " + found);
            }
        }
        not("BLOCKED", "Verify grid export and print", "Click Copy, CSV, Excel, PDF or Print", "The rows are copied, downloaded or printed", "export / print are excluded");
        check("Verify No Console Errors or API Failures", "Review the console and API responses of this run", "No console errors and no failed API responses",
                serverErrors.isEmpty() && consoleErrors.isEmpty(), serverErrors.isEmpty() && consoleErrors.isEmpty() ? "None" : serverErrors + " " + consoleErrors);
        check("Confirm No Write Request Was Sent", "Review the write calls of this run, apart from the deliberate Save", "No other write request was made",
                writes() == beforeSave, writes() == beforeSave ? "None" : "attempted " + attempted + ", sent " + sent);
    }

    /** Machine, Store and one item with quantity 1 on the open form. */
    private static boolean fill(com.kpj.pages.AncillaryServices_page.Linen_page.LinenWashingProcessPage s, String machine, String store) {
        s.choose("Machine", machine);
        s.choose("Store", store);
        if (!s.pickItem("Item Name", "a", 120000)) return false;
        s.type("Quantity", "1");
        s.enterInQuantity();
        return !s.schedule().isEmpty();
    }
}
