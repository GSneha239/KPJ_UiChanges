package com.kpj.pages.Billing_page;

import com.kpj.pages.Inventory_page.ReadOnlyScreen;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Shared parts of the three Billing screens on the redesigned nHIS UI: side menu, search form, calendar, dropdowns,
 * messages, the AG Grid table and the export buttons.
 *
 * <p>Read-only: under {@code /api/billing/} only GET requests and the screen's own search are let through.</p>
 */
public abstract class BillingScreen extends ReadOnlyScreen {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Status of the last list request, 0 if none was seen. */
    public volatile int lastListStatus;
    public volatile int listRequests;

    protected final List<String> attempted = new ArrayList<>();
    protected volatile boolean lockdown;

    private final String route;
    private final String listApi;

    protected BillingScreen(Page page, String route, String listApi) {
        super(page);
        this.route = route;
        this.listApi = listApi;
    }

    /** Today on the hospital's clock (the browser runs on the same one). */
    public static LocalDate hospitalToday() {
        return LocalDate.now(ZoneId.of(System.getProperty("devhis.timezone", "Asia/Kuala_Lumpur")));
    }

    // ---- safety ---------------------------------------------------------------

    @Override
    public void installGuards() {
        super.installGuards();
        page.route(url -> url.toLowerCase().contains("/api/"), request -> {
            String url = request.request().url().toLowerCase();
            String method = request.request().method().toUpperCase();
            boolean read = "GET".equals(method) || "OPTIONS".equals(method) || url.replaceAll("\\?.*$", "").endsWith(listApi)
                    || url.endsWith("/online-payments/list") || url.endsWith("/terminal-payments/search");
            boolean change = url.contains("/api/billing/") && !read;
            if ((change || lockdown) && !url.contains("internalmsgcount")) {
                String record = method + " " + shortUrl(request.request().url());
                attempted.add(record);
                if (!lockdown) blockedWrites.add(record);
                request.abort();
            } else {
                request.fallback();
            }
        });
        page.onResponse(r -> {
            if (r.url().toLowerCase().contains(listApi)) { lastListStatus = r.status(); listRequests++; }
        });
    }

    // ---- navigation -------------------------------------------------------------

    /** Leave for another Billing screen and come back through the menu (a browser reload signs the user out). */
    public boolean reopen() {
        String other = route.endsWith("online-payments") ? "/billing/terminal-payments" : "/billing/online-payments";
        showBillingMenu();
        page.locator("aside nav a[href='" + other + "']").first().click();
        page.waitForTimeout(3000);
        return openFromMenu();
    }

    /** Billing &gt; screen through the side menu (a typed address signs the user out). */
    public boolean openFromMenu() {
        try {
            showBillingMenu();
            page.locator("aside nav a[href='" + route + "']").first().click();
            form().waitFor(new Locator.WaitForOptions().setTimeout(30000));
            page.waitForTimeout(3000);
        } catch (Exception e) {
            System.out.println("openFromMenu " + route + ": " + trim(String.valueOf(e.getMessage()), 300));
            return false;
        }
        return page.url().contains(route);
    }

    private void showBillingMenu() {
        for (int i = 0; i < 3 && !menuOpen(); i++) {
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click();
            page.waitForTimeout(800);
        }
        Locator billing = page.locator("aside nav button[aria-expanded]").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*Billing\\s*\\d*\\s*$"))).first();
        billing.waitFor(new Locator.WaitForOptions().setTimeout(20000));
        if (!"true".equals(billing.getAttribute("aria-expanded"))) billing.click();
    }

    private boolean menuOpen() {
        return Boolean.TRUE.equals(page.evaluate("() => { const a = document.querySelector('aside'); if (!a) return false;"
                + " const b = a.getBoundingClientRect(); return !a.classList.contains('mini') && b.width >= 200 && b.right > 8; }"));
    }

    public void pause(int millis) { page.waitForTimeout(millis); }

    // ---- controls ---------------------------------------------------------------

    protected Locator main() { return page.locator("main").first(); }
    protected Locator form() { return page.locator("main form").first(); }
    protected Locator field(String label) { return form().getByLabel(label, new Locator.GetByLabelOptions().setExact(true)).first(); }
    public Locator fromDate() { return field("From date"); }
    public Locator toDate() { return field("To date"); }

    public Locator button(String text) {
        return main().locator("button:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + literal(text) + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    public void press(Locator target) { target.click(new Locator.ClickOptions().setTimeout(10000)); }

    /** Escape for a pattern that runs in the browser; {@code Pattern.quote} is not understood there. */
    protected static String literal(String text) { return text.replaceAll("([\\\\^$.|?*+()\\[\\]{}])", "\\\\$1"); }

    // ---- dates: the boxes are filled from their calendar -------------------------

    private Locator calendars() { return page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Choose Date")); }

    /**
     * Close any calendar left open: two can be open at once, and an open one can cover the next control. Escape first,
     * then a click in the empty top-left corner; neither waits for an element, so closing can never time out.
     */
    public void closeCalendars() {
        for (int i = 0; i < 3 && calendars().count() > 0; i++) {
            page.keyboard().press("Escape");
            page.waitForTimeout(300);
            if (calendars().count() > 0) {
                page.mouse().click(2, 2);
                page.waitForTimeout(500);
            }
        }
    }

    public static boolean shows(Locator box, LocalDate date) { return box.inputValue().replace('-', '/').equals(date.format(DMY)); }

    /**
     * Pick a date in the box's calendar. False if the box does not show it afterwards (the day cannot be chosen).
     * A calendar that does not respond in time is closed and opened again, up to three times.
     */
    public boolean pickDate(Locator box, LocalDate date) {
        com.microsoft.playwright.TimeoutError problem = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (shows(box, date)) { closeCalendars(); return true; }
            try {
                return chooseInCalendar(box, date);
            } catch (com.microsoft.playwright.TimeoutError e) {
                problem = e;
                closeCalendars();
                page.waitForTimeout(800);
            }
        }
        throw problem;
    }

    private boolean chooseInCalendar(Locator box, LocalDate date) {
        String current = box.inputValue().replace('-', '/');
        closeCalendars();
        box.click(new Locator.ClickOptions().setTimeout(8000));
        Locator calendar = calendars().last();
        calendar.waitFor(new Locator.WaitForOptions().setTimeout(8000));
        YearMonth wanted = YearMonth.from(date);
        YearMonth expected = current.isEmpty() ? YearMonth.from(hospitalToday()) : YearMonth.from(LocalDate.parse(current, DMY));
        if (Math.abs(ChronoUnit.MONTHS.between(shownMonth(calendar, expected), wanted)) > 24) jumpTo(calendar, date);
        // follow the month the calendar says it is showing, so a missed click is made up for
        YearMonth shown = shownMonth(calendar, expected);
        for (int i = 0; i < 200 && !shown.equals(wanted); i++) {
            String arrow = shown.isAfter(wanted) ? "Previous Month" : "Next Month";
            calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(arrow))
                    .click(new Locator.ClickOptions().setTimeout(5000));
            page.waitForTimeout(150);
            shown = shownMonth(calendar, shown.plusMonths(arrow.startsWith("Next") ? 1 : -1));
        }
        Locator cells = calendar.locator("[role='grid'] td");
        List<String> days = new ArrayList<>();
        for (int i = 0; i < 20 && days.size() < 28; i++) {          // the day grid may still be drawing
            page.waitForTimeout(200);
            days = cells.allInnerTexts().stream().map(String::trim).collect(Collectors.toList());
        }
        // the grid starts with the end of the previous month, so this month begins at the first cell reading "1"
        cells.nth(days.indexOf("1") + date.getDayOfMonth() - 1).locator("span").first()
                .click(new Locator.ClickOptions().setForce(true).setTimeout(5000));
        for (int i = 0; i < 10 && !shows(box, date); i++) page.waitForTimeout(200);
        boolean picked = shows(box, date);
        closeCalendars();
        return picked;
    }

    /** The month named in the calendar's heading; {@code otherwise} if the heading cannot be read. */
    private YearMonth shownMonth(Locator calendar, YearMonth otherwise) {
        Locator month = calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Choose Month"));
        Locator year = calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Choose Year"));
        if (month.count() == 0 || year.count() == 0) return otherwise;
        String name = month.first().innerText().trim().toUpperCase();
        for (java.time.Month m : java.time.Month.values()) {
            if (name.length() >= 3 && m.name().startsWith(name)) {
                return YearMonth.of(Integer.parseInt(year.first().innerText().trim()), m);
            }
        }
        return otherwise;
    }

    /** Go straight to a distant month through the year and month lists. The arrows finish the job if this fails. */
    private void jumpTo(Locator calendar, LocalDate date) {
        try {
            calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Choose Year"))
                    .click(new Locator.ClickOptions().setTimeout(3000));
            calendar.getByText(String.valueOf(date.getYear()), new Locator.GetByTextOptions().setExact(true))
                    .click(new Locator.ClickOptions().setTimeout(3000));
            calendar.getByText(date.format(DateTimeFormatter.ofPattern("MMM", java.util.Locale.ENGLISH)),
                    new Locator.GetByTextOptions().setExact(true)).click(new Locator.ClickOptions().setTimeout(3000));
        } catch (com.microsoft.playwright.TimeoutError e) {
            System.out.println("year list not usable: " + trim(String.valueOf(e.getMessage()), 200));
        }
        page.waitForTimeout(300);
    }

    public void setDate(Locator box, LocalDate date) {
        if (!pickDate(box, date)) throw new IllegalStateException("could not pick " + date.format(DMY) + "; the box shows '" + box.inputValue() + "'");
    }

    /** True if the box is open for choosing a date: it is enabled and its calendar appears when clicked. */
    public boolean canPick(Locator box) {
        if (!box.isEnabled()) return false;
        closeCalendars();
        box.click();
        page.waitForTimeout(600);
        boolean open = calendars().count() > 0;
        closeCalendars();
        return open;
    }

    // ---- dropdowns ---------------------------------------------------------------

    /** The n-th dropdown of the search form (date boxes are comboboxes too, so they are left out). */
    protected Locator dropdown(int index) { return form().locator("[role='combobox']:not([placeholder='dd/mm/yyyy'])").nth(index); }

    public String selected(Locator list) { return String.valueOf(list.evaluate("e => (e.value || e.innerText || '').trim()")); }

    public void choose(Locator list, String text) {
        if (selected(list).equals(text)) return;
        closeCalendars();
        list.click();
        page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(text).setExact(true)).first()
                .click(new Locator.ClickOptions().setTimeout(10000));
        page.waitForTimeout(500);
    }

    public List<String> options(Locator list) {
        list.click();
        Locator all = page.getByRole(AriaRole.OPTION);
        all.first().waitFor(new Locator.WaitForOptions().setTimeout(8000));
        List<String> texts = all.allInnerTexts().stream().map(String::trim).collect(Collectors.toList());
        page.keyboard().press("Escape");
        all.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(5000));
        return texts;
    }

    // ---- messages ----------------------------------------------------------------

    /** Collect text that appears on the page from now on. Text inside the table is left out. */
    public void clearMessages() {
        try {
            page.waitForFunction("() => ![...document.querySelectorAll('body *')].some(e => !e.children.length && !e.closest('.ag-root-wrapper')"
                    + " && e.getClientRects().length && /^(no records found|please )/i.test((e.textContent || '').trim()))", null,
                    new Page.WaitForFunctionOptions().setTimeout(12000));
        } catch (Exception ignore) { }
        page.evaluate("() => { window.__qaMessages = []; if (window.__qaWatch) return;"
                + " const take = n => { const e = n.nodeType === 1 ? n : n.parentElement; if (!e || e.closest('.ag-root-wrapper')) return;"
                + "   const t = (e.textContent || '').replace(/\\s+/g, ' ').trim(); if (t && t.length < 200) window.__qaMessages.push(t); };"
                + " window.__qaWatch = new MutationObserver(all => all.forEach(m => { if (m.type === 'characterData') take(m.target); else m.addedNodes.forEach(take); }));"
                + " window.__qaWatch.observe(document.body, {childList: true, subtree: true, characterData: true}); }");
    }

    /** Messages shown since {@link #clearMessages()}. */
    public String messages() {
        return String.valueOf(page.evaluate("() => [...new Set(window.__qaMessages || [])]"
                + ".filter(t => /no records|please|cannot|greater|invalid|error|fail|copied/i.test(t)).slice(0, 3).join(' | ')"));
    }

    public boolean messageSeen(String fragment, int waitMs) {
        try {
            page.waitForFunction("f => (window.__qaMessages || []).some(t => t.toLowerCase().includes(f))", fragment.toLowerCase(),
                    new Page.WaitForFunctionOptions().setTimeout(waitMs));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---- search -------------------------------------------------------------------

    /** Press Search; returns the status of the list request it sends (0 = none sent). */
    public int sendSearch() {
        int before = listRequests;
        clearMessages();
        press(button("Search"));
        for (int i = 0; i < 40 && listRequests == before; i++) page.waitForTimeout(250);
        page.waitForTimeout(1500);
        return listRequests == before ? 0 : lastListStatus;
    }

    // ---- table (AG Grid) ----------------------------------------------------------

    /**
     * Reads the visible grid. The grid only draws what is in view, so every scrollable part of it is stepped across and
     * down. Returns {columns: [...], rows: [{column: value}]}.
     */
    private static final String READ_GRID = "async (needRows) => {"
            + " const grid = [...document.querySelectorAll('main .ag-root-wrapper')].find(g => g.getClientRects().length > 0);"
            + " if (!grid) throw new Error('table not found');"
            + " const clean = s => (s || '').replace(/\\s+/g, ' ').trim(); const names = new Map(), order = new Map(), rows = new Map();"
            + " const read = () => {"
            + "   grid.querySelectorAll('.ag-header-cell[col-id]').forEach(h => { const t = h.querySelector('.ag-header-cell-text');"
            + "     const id = h.getAttribute('col-id'); if (t && clean(t.textContent)) { names.set(id, clean(t.textContent));"
            + "     order.set(id, Number(h.getAttribute('aria-colindex') || order.size)); } });"
            + "   grid.querySelectorAll('.ag-row[row-index]').forEach(r => { const at = r.getAttribute('row-index');"
            + "     const row = rows.get(at) || {}; r.querySelectorAll('.ag-cell[col-id]').forEach(c => row[c.getAttribute('col-id')] = clean(c.innerText));"
            + "     rows.set(at, row); }); };"
            + " const scrolls = (e, x) => { const s = getComputedStyle(e); return /(auto|scroll)/.test(x ? s.overflowX : s.overflowY)"
            + "   && (x ? e.scrollWidth > e.clientWidth + 5 : e.scrollHeight > e.clientHeight + 5); };"
            + " const parts = [...grid.querySelectorAll('*')]; const across = parts.filter(e => scrolls(e, true)), down = parts.filter(e => scrolls(e, false));"
            + " const wait = () => new Promise(f => setTimeout(f, 120));"
            + " const width = Math.max(0, ...across.map(e => e.scrollWidth)), height = Math.max(0, ...down.map(e => e.scrollHeight));"
            + " for (let y = 0; ; y += 200) { down.forEach(e => e.scrollTop = y);"
            + "   for (let x = 0; ; x += 300) { across.forEach(e => e.scrollLeft = x); await wait(); read(); if (x >= width) break; }"
            + "   if (y >= height) break; }"
            + " across.forEach(e => e.scrollLeft = 0); down.forEach(e => e.scrollTop = 0); await wait();"
            + " const ids = [...names.keys()].sort((a, b) => order.get(a) - order.get(b));"
            // an unreadable table must show up as an automation problem, never as missing columns or an empty list
            + " if (!ids.length) throw new Error('table headings could not be read');"
            + " const data = [...rows.keys()].sort((a, b) => a - b)"
            + "   .map(k => Object.fromEntries(ids.map(i => [names.get(i), rows.get(k)[i] || ''])))"
            + "   .filter(r => Object.values(r).some(v => v));"
            + " if (needRows && !data.length && !/no (records|rows|matching)/i.test(grid.innerText)) throw new Error('table rows could not be read');"
            + " return { columns: ids.map(i => names.get(i)), rows: data }; }";

    @SuppressWarnings("unchecked")
    public List<String> columns() {
        return (List<String>) ((Map<String, Object>) page.evaluate(READ_GRID, false)).get("columns");
    }

    /** Rows of the current page after the column filters. */
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> rows() {
        return (List<Map<String, String>>) ((Map<String, Object>) page.evaluate(READ_GRID, true)).get("rows");
    }

    public void columnFilter(String column, String text) {
        main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName(column + " Filter Input").setExact(true))
                .first().fill(text);
        page.waitForTimeout(1200);
    }

    public Locator pageSize() { return page.getByRole(AriaRole.COMBOBOX, new Page.GetByRoleOptions().setName("Page Size")).first(); }

    // ---- records, sorting, paging, copy and print --------------------------------

    /** The "n record(s)" figure above the list, -1 if it is not shown. */
    public int recordCount() {
        java.util.regex.Matcher m = Pattern.compile("([\\d,]+) record\\(s\\)").matcher(main().innerText());
        return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : -1;
    }

    public List<String> buttonTexts() {
        return main().locator("button:visible:not([role='tab'])").allInnerTexts().stream().map(String::trim).filter(t -> !t.isEmpty())
                .distinct().collect(Collectors.toList());
    }

    /** The first table-library error the browser console reported, "" if none. */
    public String gridError() {
        return consoleErrors.stream().filter(t -> t.contains("AG Grid")).findFirst().map(t -> " Browser console: " + trim(t, 200)).orElse("");
    }

    public boolean hasButton(String text) { return button(text).count() > 0; }

    public void sortBy(String column) {
        main().locator(".ag-header-cell-text:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + literal(column) + "\\s*$", Pattern.CASE_INSENSITIVE))).first().click();
        page.waitForTimeout(1200);
    }

    public void pagerButton(String name) {
        main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true)).first().click();
        page.waitForTimeout(1200);
    }

    public boolean hasListSearch() { return main().locator("input[placeholder='Search in list']").count() > 0; }

    public void searchInList(String text) {
        main().locator("input[placeholder='Search in list']").first().fill(text);
        page.waitForTimeout(1200);
    }

    /** Press Copy and return what was put on the clipboard ("" if nothing could be seen). */
    public String copyList() {
        page.evaluate("() => { window.__qaCopied = ''; const keep = t => window.__qaCopied = String(t || '');"
                + " if (navigator.clipboard) { navigator.clipboard.writeText = async t => keep(t);"
                + "   navigator.clipboard.write = async items => { for (const i of items) if (i.types.includes('text/plain'))"
                + "     keep(await (await i.getType('text/plain')).text()); }; }"
                + " document.addEventListener('copy', e => setTimeout(() => keep((e.clipboardData && e.clipboardData.getData('text/plain'))"
                + "   || (document.activeElement && document.activeElement.value) || String(getSelection())), 0)); }");
        button("Copy").click();
        page.waitForTimeout(1500);
        return String.valueOf(page.evaluate("() => window.__qaCopied || ''"));
    }

    /** Press Print without opening the print dialog; returns the text that would have been printed ("" if none). */
    public String printList() {
        String stub = "window.print = () => { const top = window.opener || window.top; top.__qaPrinted = document.body.innerText; };";
        page.context().addInitScript(stub);      // for a print frame or window the screen creates
        page.evaluate("() => { window.__qaPrinted = ''; " + stub + " }");
        button("Print").click();
        page.waitForTimeout(3000);
        return String.valueOf(page.evaluate("() => window.__qaPrinted || ''"));
    }

    // ---- export -------------------------------------------------------------------

    /** Press an export button (CSV, Excel, PDF); returns the saved file, or null if no download started. */
    public Path export(String buttonText, Path folder) {
        Locator entry = button(buttonText);
        entry.waitFor(new Locator.WaitForOptions().setTimeout(8000));
        boolean[] clicked = {false};
        try {
            Download d = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(20000), () -> {
                entry.click();
                clicked[0] = true;
            });
            Files.createDirectories(folder);
            Path file = folder.resolve(d.suggestedFilename());
            d.saveAs(file);
            return file;
        } catch (com.microsoft.playwright.TimeoutError e) {
            if (!clicked[0]) throw e;          // the button could not be pressed: automation, not the application
            return null;
        } catch (java.io.IOException e) {
            throw new IllegalStateException("could not save the download: " + e.getMessage(), e);
        }
    }

    public static String textOf(Path file) throws java.io.IOException {
        byte[] bytes = Files.readAllBytes(file);
        boolean utf16 = bytes.length > 1 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xfe;
        return new String(bytes, utf16 ? StandardCharsets.UTF_16 : StandardCharsets.UTF_8);
    }

    /** Visible buttons, or links in table rows, whose text matches {@code action}. */
    protected List<String> actionsMatching(String action) {
        Pattern wanted = Pattern.compile("(?i)^\\s*(" + action + ")\\b.*");
        return main().locator("button:visible, .ag-row a:visible").allInnerTexts().stream()
                .filter(t -> wanted.matcher(t).matches()).map(String::trim).collect(Collectors.toList());
    }
}
