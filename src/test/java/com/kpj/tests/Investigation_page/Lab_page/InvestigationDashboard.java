package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.SelectOption;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Investigation Dashboard</b> (/investigation/lab-order/dashboard).
 *
 * <ol>
 *   <li>From / To date (two months), Patient Type OPD, IPD and All, Search; the counts add up.</li>
 *   <li>Every count tile is clicked: the popup lists as many records as the tile shows.</li>
 *   <li>Result Entry Status: the numbers of Full Blood Count open popups with as many records.</li>
 *   <li>Sub Group filter, Copy / CSV / Excel / PDF / Print of the list and of a popup, To Date before From Date.</li>
 *   <li>Completed Order is compared with a completed order of Pathology Work Order.</li>
 * </ol>
 *
 * <p>The screen has nothing to save, so the run changes no record.</p>
 */
public class InvestigationDashboard extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab-order/dashboard";
    static final String ORDERS = "/investigation/lab-order/pathology-work-order";
    private static final String[] TILES = {"No of Order", "Completed Order", "Pending Order", "Collected", "Not Collected", "Accepted", "TAT/Panic exceed count"};
    private static final String LIMITS = "TAT/Panic exceed count", TEST = "Full Blood Count (FBC)", GROUP = "Lab-Haemotology";
    private static final int RESULTS = 0, TAT = 1;

    private InventorySteps s;
    private PurchaseUi ui;
    private String answer = "", title = "", problems = "";

    public InvestigationDashboard() { super("Investigation_Lab_InvestigationDashboard"); }

    public static void main(String[] args) {
        InvestigationDashboard t = new InvestigationDashboard();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Investigation - Lab - Investigation Dashboard", "Investigation > Lab > Investigation Dashboard (" + ROUTE + ")", "Searches and opens popups only; no record is changed.");
        s.start("Investigation Dashboard", ROUTE);
        String today = InventorySteps.today().format(InventorySteps.DAY);

        // today
        Map<String, Integer> opd = search("OPD"), ipd = search("IPD"), all = search("All");
        String told = "OPD " + opd + "; IPD " + ipd + "; All " + all + (problems.isEmpty() ? "" : "; " + problems);
        if (sum(opd, ipd).values().stream().allMatch(n -> n == 0)) s.skipped("Today: All is OPD and IPD together", today + ", Search with OPD, IPD and All", "All = OPD + IPD", "No lab order exists today");
        else s.check("Today: All is OPD and IPD together", today + ", Search with OPD, IPD and All", "All = OPD + IPD", all.equals(sum(opd, ipd)), told);

        // two months
        s.dates("idFrom", "idTo", 2);
        opd = search("OPD");
        s.must("Click Search and verify the counts", "OPD, Search", "The orders are counted", answer.startsWith("200") && opd.get("No of Order") > 0, opd + "; " + answer);
        s.check("No of Order is Completed and Pending together", "Compare the tiles", "No of Order = Completed Order + Pending Order", opd.get("No of Order") == opd.get("Completed Order") + opd.get("Pending Order"), opd.toString());
        int completed = opd.get("Completed Order");
        Map<String, String> compared = new LinkedHashMap<>();
        Map<String, Boolean> same = new LinkedHashMap<>();
        String limitsTitle = openTiles("OPD", opd, compared, same);
        ipd = search("IPD");
        String title2 = openTiles("IPD", ipd, compared, same);
        if (limitsTitle.isEmpty()) limitsTitle = title2;
        for (String tile : TILES) {
            String name = "Click " + tile, action = "Click the " + tile + " tile with OPD and with IPD", expected = "The popup lists as many records as the tile shows";
            if (compared.containsKey(tile)) s.check(name, action, expected, same.get(tile), compared.get(tile));
            else s.skipped(name, action, expected, "The tile shows 0 for OPD and IPD, so it opens no popup");
        }
        if (!limitsTitle.isEmpty())
            s.check(LIMITS + " shows TAT / Panic tests", "Click the " + LIMITS + " tile", "The popup lists tests over their TAT or panic limit", limitsTitle.matches("(?i).*(TAT|Panic).*"), "The popup is \"" + limitsTitle + "\"; the TAT / Panic list has " + total(grid(TAT)) + " test(s)");
        all = search("All");
        s.check("All is OPD and IPD together", "Two months, Search with OPD, IPD and All", "All = OPD + IPD", all.equals(sum(opd, ipd)), "OPD " + opd + "; IPD " + ipd + "; All " + all + (problems.isEmpty() ? "" : "; " + problems));
        s.radio("OPD").click();
        ui.pause(800);
        s.check("Changing Patient Type clears the counts", "Click OPD after a search with All", "All counts are 0 until the next Search", tiles().values().stream().allMatch(n -> n == 0), tiles().toString());

        // Sub Group
        page.locator("#idSg").selectOption(new SelectOption().setLabel(GROUP));
        Map<String, Integer> group = search("OPD");
        s.must("Select the Sub Group and click Search", "OPD, Sub Group " + GROUP + ", Search", "Only orders of the Sub Group are counted", group.get("No of Order") > 0 && group.get("No of Order") < opd.get("No of Order"), "No of Order " + group.get("No of Order") + ", without Sub Group " + opd.get("No of Order") + "; " + answer);
        int listed = drill(tile("No of Order"));
        s.check("The popup keeps the Sub Group", "Click No of Order with Sub Group " + GROUP, "The popup lists the orders of the Sub Group", listed == group.get("No of Order"), "Tile " + group.get("No of Order") + ", popup " + listed);
        closePopup();

        // Result Entry Status
        s.must("Result Entry Status lists the tests", "Read the list", "Tests are listed, " + TEST + " too", findTest(), total(grid(RESULTS)) + " test(s); " + (testRow().count() == 0 ? TEST + " is not listed" : PurchaseUi.clean(String.join(" ", testRow().locator(".ag-cell").allInnerTexts()))));
        number("Completed", "completedtest");
        number("Authenticated", "authenticated");
        number("Delivered", "delivered");
        number("Not Delivered", "notdelivered");
        exports("Result Entry Status", ui::button, total(grid(RESULTS)), TEST);
        popupExports();
        tatList();

        // dates the wrong way round
        String tomorrow = InventorySteps.today().plusDays(1).format(InventorySteps.DAY);
        String from = ui.pickDate("idFrom", tomorrow), to = page.locator("#idTo").inputValue();
        ui.button("Search").click();
        String toast = "";
        for (int i = 0; i < 20 && toast.isEmpty(); i++) { ui.pause(250); toast = ui.toastNow(); }
        s.check("To Date before From Date is refused", "From " + from + ", To " + to + ", Search", "A message asks for a To Date on or after From Date", toast.toLowerCase().contains("to date"), toast.isEmpty() ? "No message" : toast);

        completedOrder(completed);
        addSummary("Counts", "OPD " + opd + "; IPD " + ipd);
    }

    // ---- counts --------------------------------------------------------------------------------------------------

    /** Chooses the Patient Type, clicks Search and returns the counts of the tiles. */
    private Map<String, Integer> search(String type) {
        s.radio(type).click();
        ui.pause(400);
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/dashboard/search"), new Page.WaitForResponseOptions().setTimeout(40000), () -> ui.button("Search").click());
            answer = r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "");
        } catch (Exception e) { answer = "no answer: " + PurchaseUi.firstLine(e); }
        ui.pause(1500);
        if (!answer.startsWith("200")) problems += (problems.isEmpty() ? "" : "; ") + type + " search: " + answer + " " + ui.toastNow();
        return tiles();
    }

    private Locator tile(String caption) {
        return page.locator("main button.tile").filter(new Locator.FilterOptions().setHas(page.locator("span").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + caption + "\\s*$"))))).first();
    }

    private Map<String, Integer> tiles() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String t : TILES) out.put(t, Integer.parseInt(tile(t).locator("b").innerText().replaceAll("\\D", "")));
        return out;
    }

    private static Map<String, Integer> sum(Map<String, Integer> a, Map<String, Integer> b) {
        Map<String, Integer> out = new LinkedHashMap<>();
        a.forEach((k, v) -> out.put(k, v + b.get(k)));
        return out;
    }

    /** Opens the popup of every tile that counts something; returns the popup title of the TAT/Panic tile. */
    private String openTiles(String type, Map<String, Integer> counts, Map<String, String> compared, Map<String, Boolean> same) {
        String limits = "";
        for (String t : TILES) {
            if (counts.get(t) == 0) continue;
            int listed = drill(tile(t));
            if (t.equals(LIMITS)) limits = title;
            compared.merge(t, type + ": tile " + counts.get(t) + ", popup " + listed + " (" + title + ")", (x, y) -> x + "; " + y);
            same.merge(t, listed == counts.get(t), Boolean::logicalAnd);
            closePopup();
        }
        return limits;
    }

    // ---- popup and lists -----------------------------------------------------------------------------------------

    /** Clicks a count and returns how many records its popup lists (-1 when no popup opens). */
    private int drill(Locator count) {
        title = "";
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/dashboard/drill"), new Page.WaitForResponseOptions().setTimeout(30000), count::click);
            if (r.status() != 200) { ui.pause(500); title = "server answered " + r.status() + " " + ui.toastNow(); return -1; }
        } catch (Exception e) { title = "no answer: " + PurchaseUi.firstLine(e); return -1; }
        for (int i = 0; i < 20 && !s.dialogOpen(); i++) ui.pause(250);
        ui.pause(1000);
        if (!s.dialogOpen()) return -1;
        title = PurchaseUi.clean(s.dialog().locator(".p-dialog-title").first().innerText());
        Locator list = s.dialog().locator("ag-grid-angular").first();
        for (int i = 0; i < 24 && total(list) == 0; i++) ui.pause(500);   // the records are drawn a little after the server's answer
        return total(list);
    }

    private void closePopup() {
        for (int i = 0; i < 3 && s.dialogOpen(); i++) { page.keyboard().press("Escape"); ui.pause(700); }
    }

    private Locator grid(int index) { return page.locator("main ag-grid-angular").nth(index); }

    /** The number of records of a list, from its "1 to 10 of 158". */
    private int total(Locator grid) {
        Matcher m = Pattern.compile("of\\s+([\\d,]+)").matcher(PurchaseUi.clean(grid.locator(".ag-paging-row-summary-panel").first().innerText()));
        return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : 0;
    }

    private Locator testRow() {
        return grid(RESULTS).locator(".ag-row").filter(new Locator.FilterOptions().setHas(page.locator(".ag-cell[col-id='testname']").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + TEST.replace("(", "\\(").replace(")", "\\)") + "\\s*$"))))).first();
    }

    /** Pages through Result Entry Status until the test is shown. */
    private boolean findTest() {
        for (int i = 0; i < 30 && testRow().count() == 0; i++) {
            Locator next = grid(RESULTS).locator(".ag-paging-button[aria-label='Next Page']");
            if (next.count() == 0 || String.valueOf(next.first().getAttribute("class")).contains("ag-disabled")) break;
            next.first().click();
            ui.pause(700);
        }
        return testRow().count() > 0;
    }

    /** Clicks one number of the test's row and compares it with its popup. */
    private void number(String head, String column) {
        String name = "Result Entry Status: click " + head, action = "Click the " + head + " number of " + TEST, expected = "The popup lists as many records as the number";
        Locator cell = testRow().locator(".ag-cell[col-id='" + column + "']");
        int shown = Integer.parseInt("0" + cell.innerText().replaceAll("\\D", ""));
        if (shown == 0) { s.skipped(name, action, expected, head + " is 0, so it opens no popup"); return; }
        int listed = drill(cell.locator(".link"));
        s.check(name, action, expected, listed == shown, "List " + shown + ", popup " + listed + " (" + title + ")");
        closePopup();
    }

    /** Copy, CSV, Excel, PDF and Print of the popup that a number opens. */
    private void popupExports() {
        Locator link = testRow().locator(".ag-cell[col-id='notdelivered'] .link");
        int listed = link.count() == 0 ? -1 : drill(link);
        Matcher order = Pattern.compile("\\b(40|LB)\\d{8,}\\b").matcher(listed < 1 ? "" : s.dialog().locator("ag-grid-angular").first().innerText());
        if (!order.find()) { s.skipped("Popup: Copy, CSV, Excel, PDF and Print", "Click Not Delivered of " + TEST, "The popup can be copied, exported and printed", "The popup lists no order"); return; }
        exports("Popup", s::dialogButton, listed, order.group());
        closePopup();
    }

    /** Clicks the five buttons above a list and reads what each one makes: it must hold every record of the list. */
    private void exports(String where, java.util.function.Function<String, Locator> button, int records, String wanted) {
        quiet();
        button.apply("Copy").click();
        String toast = "";
        for (int i = 0; i < 20 && toast.isEmpty(); i++) { ui.pause(250); toast = ui.toastNow(); }
        s.check(where + ": click Copy", "Click Copy", "A message says " + records + " rows are copied", toast.toLowerCase().contains("cop") && toast.contains(String.valueOf(records)), toast.isEmpty() ? "No message" : toast);
        for (String kind : new String[]{"CSV", "Excel", "PDF", "Print"}) {
            quiet();
            String made = made(button.apply(kind));
            int rows = made.isEmpty() ? 0 : Integer.parseInt(made.substring(0, made.indexOf(' ')));
            String text = made.substring(made.indexOf('\n') + 1);
            // a real PDF file packs its text, so only its size tells that it was made
            int headings = kind.equals("CSV") ? 4 : kind.equals("Excel") ? 5 : 1;   // the title rows above the records
            boolean ok = text.startsWith("%PDF") ? text.length() > 1000 : rows >= records + headings && text.contains(wanted);
            s.check(where + ": click " + kind, "Click " + kind, "It holds the " + records + " records of the list", ok, made.isEmpty() ? "No file and no print view " + ui.toastNow() : made.lines().findFirst().orElse("") + "; " + wanted + (text.contains(wanted) ? " is in it" : " is not found in it"));
        }
    }

    /** Waits until the last message has gone, so that the next one is not mistaken for it. */
    private void quiet() { for (int i = 0; i < 25 && !ui.toastNow().isEmpty(); i++) ui.pause(400); }

    /** Clicks an export button; returns "rows what-was-made", a line break and its text ("" when nothing was made). The print dialog is kept closed. */
    private String made(Locator button) {
        page.evaluate("() => { window.__view = null; window.__text = null; const read = w => w.document.querySelectorAll('tr').length + ' row(s) in the print view\\n' + w.document.body.innerText;"
                + " window.print = () => { window.__text = read(window); };"
                + " const open = window.__open || (window.__open = window.open.bind(window));"
                + " window.open = (...a) => { const w = open(...a); if (w) { window.__view = w; w.print = () => { window.__text = read(w); }; } return w; };"
                + " const d = window.__frame || (window.__frame = Object.getOwnPropertyDescriptor(HTMLIFrameElement.prototype, 'contentWindow'));"
                + " Object.defineProperty(HTMLIFrameElement.prototype, 'contentWindow', { configurable: true, get() { const w = d.get.call(this); try { if (w) w.print = () => { window.__text = read(w); }; } catch (e) { } return w; } }); }");
        java.util.List<com.microsoft.playwright.Download> files = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Download> keep = files::add;
        page.onDownload(keep);
        String view = "";
        try {
            button.click();
            for (int i = 0; i < 40 && files.isEmpty() && view.isEmpty(); i++) { ui.pause(300); view = String.valueOf(page.evaluate("() => window.__text || ''")); }
            if (files.isEmpty()) return view;
            byte[] file = java.nio.file.Files.readAllBytes(files.get(0).path());
            String text = text(file);
            int rows = text.contains("<row") ? text.split("<row[ >]").length - 1 : text.contains("<tr") ? text.split("<tr[ >]").length - 1 : (int) text.lines().filter(l -> !l.isBlank()).count();
            return rows + " row(s) in the file " + files.get(0).suggestedFilename() + ", " + file.length + " bytes\n" + text;
        } catch (Exception e) { return ""; }
        finally { page.offDownload(keep); ui.closeOtherTabs(); }
    }

    /** The text of a downloaded file; an .xlsx is a zip, so its sheets are unpacked. */
    private static String text(byte[] file) throws java.io.IOException {
        if (file.length < 2 || file[0] != 'P' || file[1] != 'K') return new String(file, java.nio.charset.StandardCharsets.UTF_8);
        StringBuilder out = new StringBuilder();
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(file))) {
            for (java.util.zip.ZipEntry e; (e = zip.getNextEntry()) != null; )
                if (e.getName().matches("xl/(sharedStrings|worksheets/.*)\\.xml")) out.append(new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
        return out.toString();
    }

    private void tatList() {
        String name = "TAT / Panic: click a number", expected = "The popup lists as many records as the number";
        Locator link = grid(TAT).locator(".ag-row .link").first();
        if (total(grid(TAT)) == 0 || link.count() == 0) { s.skipped(name, "Click a TAT Exceed or Panic Exceed number", expected, "The TAT / Panic list is empty for these two months"); return; }
        int shown = Integer.parseInt(link.innerText().replaceAll("\\D", "")), listed = drill(link);
        s.check(name, "Click the first number", expected, listed == shown, "List " + shown + ", popup " + listed + " (" + title + ")");
        closePopup();
    }

    // ---- Pathology Work Order ------------------------------------------------------------------------------------

    /** Looks in Pathology Work Order for orders with completed tests and none pending: the dashboard must count them. */
    private void completedOrder(int counted) {
        String name = "Completed Order counts the completed orders", action = "Pathology Work Order: OPD, two months, Sub Group " + GROUP + ", Order Status Completed; then Pending for the same order in every Sub Group", expected = "An order whose tests are all completed is counted in Completed Order";
        s.must("Open Pathology Work Order", "Open " + ORDERS, "The screen is shown", s.open(ORDERS), page.url());
        s.dates("pwFrom", "pwTo", 2);
        s.radio("OPD").click();
        status("Completed");
        subGroup(GROUP);   // the screen lists nothing without a Sub Group
        s.clickSearch();
        Set<String> done = orders(), finished = new LinkedHashSet<>();
        for (String order : done) if (finished.isEmpty() && nothingPending(order)) finished.add(order);   // one is enough
        if (finished.isEmpty()) s.skipped(name, action, expected, "No fully completed order in these two months; orders with a completed test: " + done);
        else s.check(name, action, expected, counted >= finished.size(), "Completed Order shows " + counted + "; order " + finished + " is completed");
    }

    /** True when no Sub Group lists a pending test of the order. */
    private boolean nothingPending(String order) {
        ui.fill(page.locator("#pwOn"), order);
        status("Pending");
        for (String group : page.locator("#pwSg option").allInnerTexts()) {
            if (group.isBlank() || group.contains("Select")) continue;
            subGroup(group.trim());
            s.clickSearch();
            if (!s.lastSearch.startsWith("200") || !orders().isEmpty()) return false;
        }
        return true;
    }

    private void subGroup(String wanted) { page.locator("#pwSg").selectOption(new SelectOption().setLabel(wanted)); }

    private void status(String wanted) { page.locator("#pwCo").selectOption(new SelectOption().setLabel(wanted)); }

    /** The order numbers of the listed tests. */
    private Set<String> orders() {
        Object ids = page.locator("main ag-grid-angular").first().evaluate("g => { const h = [...g.querySelectorAll('.ag-header-cell')].find(c => /^\\s*order\\s*(no|number)/i.test(c.innerText)); return h ? [...g.querySelectorAll(\".ag-row .ag-cell[col-id='\" + h.getAttribute('col-id') + \"']\")].map(c => c.innerText.trim()).filter(Boolean).join(' ') : ''; }");
        Set<String> out = new LinkedHashSet<>();
        for (String id : String.valueOf(ids).split("\\s+")) if (!id.isBlank()) out.add(id);
        return out;
    }
}
