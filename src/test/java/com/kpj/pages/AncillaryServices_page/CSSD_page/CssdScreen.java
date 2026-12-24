package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.kpj.pages.Inventory_page.InventoryScreen;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.ConsoleMessage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What every CSSD screen of the redesigned (L2) application shares: the sidebar menu (a typed URL signs the session out), the dd/MM/yyyy
 * date boxes, the AG Grid lists (which draw only the rows in view) with their pager and column filters, console errors and the read-only guard.
 */
public abstract class CssdScreen extends InventoryScreen {

    protected static final String GRID = ".ag-root-wrapper";
    protected static final Pattern PAGER = Pattern.compile("(\\d+)\\s*to\\s*(\\d+)\\s*of\\s*(\\d+)");

    private final List<String> consoleErrors = Collections.synchronizedList(new ArrayList<>());
    private final List<String> pageErrors = Collections.synchronizedList(new ArrayList<>());

    protected CssdScreen(Page page) {
        super(page);
        page.onConsoleMessage((ConsoleMessage m) -> { if ("error".equals(m.type())) consoleErrors.add(route() + " " + oneLine(m.text())); });
        page.onPageError(e -> pageErrors.add(route() + " " + oneLine(e)));
    }

    // ================================================================ errors / overlays

    public int errorMark() { return consoleErrors.size() * 10000 + pageErrors.size(); }

    public List<String> errorsSince(int mark) {
        List<String> out = new ArrayList<>();
        List<String> c = new ArrayList<>(consoleErrors), p = new ArrayList<>(pageErrors);
        int c0 = Math.min(mark / 10000, c.size()), p0 = Math.min(mark % 10000, p.size());
        for (String s : c.subList(c0, c.size())) out.add("console: " + s);
        for (String s : p.subList(p0, p.size())) out.add("page error: " + s);
        return out;
    }

    /** The AngularJS / select2 clean-up of the base class does not apply to this UI: Escape closes a dialog, filter popup or calendar. */
    @Override
    public String closeOverlays() {
        Object open = page.evaluate("() => [...document.querySelectorAll('[role=dialog], .ag-popup .ag-filter')].filter(e=>e.getClientRects().length>0).length");
        if (intOf(open) <= 0) return "";
        page.keyboard().press("Escape");
        page.waitForTimeout(400);
        return "open popup closed with Escape;";
    }

    // ================================================================ navigation

    protected Locator menuButton(String name) {
        return page.getByRole(AriaRole.NAVIGATION, new Page.GetByRoleOptions().setName("Main menu"))
                .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }

    protected Locator button(Locator scope, String name) {
        return scope.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }

    protected Locator main() { return page.locator("main").first(); }

    protected static Locator.ClickOptions click() { return new Locator.ClickOptions().setTimeout(10000); }

    /** Ancillary Services &gt; CSSD &gt; this screen, through the sidebar. @return "" when the list is showing, otherwise why not */
    public String open() {
        Locator link = page.locator("a[href='" + routePath() + "']").first();
        Locator toggle = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu"));
        try { toggle.first().waitFor(new Locator.WaitForOptions().setTimeout(45000)); }
        catch (Exception e) { return "the application header did not appear (" + firstLine(e) + ")"; }
        String why = "";
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (onList()) return "";
            try {
                if (!link.isVisible()) {
                    if (!menuButton("Ancillary Services").isVisible()) { toggle.first().click(click()); page.waitForTimeout(600); }
                    if (!menuButton("CSSD").isVisible()) { menuButton("Ancillary Services").click(click()); page.waitForTimeout(600); }
                    if (!link.isVisible()) { menuButton("CSSD").click(click()); page.waitForTimeout(600); }
                }
                link.click(click());
            } catch (Exception e) { why = "the menu could not be used (" + firstLine(e) + ")"; continue; }
            if (waitForList(45000)) return "";
            why = "after the click the screen is " + page.url();
        }
        return why;
    }

    @Override
    public String route() {
        try { return page.url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", ""); } catch (Exception e) { return ""; }
    }

    public boolean onList() {
        return routePath().equals(route()) && listShown();
    }

    /** The menu address of this screen, e.g. /ancillary/cssd/sterilization. */
    protected abstract String routePath();

    /** Whether the screen's list is drawn (grid and Search button, unless a screen says otherwise). */
    protected boolean listShown() { return page.locator(GRID).first().isVisible() && button(main(), "Search").isVisible(); }

    protected boolean waitForList(int timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            if (onList()) { page.waitForTimeout(800); return true; }
            page.waitForTimeout(300);
        }
        return false;
    }

    public String title() { try { return page.title().trim(); } catch (Exception e) { return ""; } }

    protected Locator dateBox(String label) { return main().getByLabel(Pattern.compile("^\\s*" + label + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE)).first(); }

    // ================================================================ search

    public String dateValue(String label) { return dateBox(label).inputValue(); }

    protected String setDateBox(String label, String value) {
        Locator box = dateBox(label);
        box.click(click());
        box.press("Control+a");
        box.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(40));
        box.press("Tab");
        page.keyboard().press("Escape");   // the calendar stays open over the Search button otherwise
        page.waitForTimeout(400);
        return box.inputValue();
    }

    /** Sets From / To Date (dd/MM/yyyy). @return {fromHeld, toHeld} — what the boxes show afterwards */
    public String[] dates(String from, String to) {
        setDateBox("From Date", from);
        setDateBox("To Date", to);
        return new String[]{dateValue("From Date"), dateValue("To Date")};
    }

    /** A call of one of the screen's read APIs. */
    protected Call await(String pathRegex, Runnable action) {
        Call c = new Call();
        try {
            Response r = page.waitForResponse(x -> "GET".equals(x.request().method()) && x.url().replaceFirst("\\?.*$", "").matches(".*" + pathRegex),
                    new Page.WaitForResponseOptions().setTimeout(30000), action);
            c.status = r.status();
            c.url = r.url().replaceFirst("^https?://[^/]+", "");
            c.request = URLDecoder.decode(c.url, StandardCharsets.UTF_8);
            try { c.response = r.text(); } catch (Exception e) { c.response = ""; }
            c.rows = rowsIn(c.response);
        } catch (Exception e) {
            c.error = firstLine(e);
        }
        return c;
    }

    /** Number of records in a JSON response: the root array, or the first array found inside the root object; -1 when there is none. */
    private static int rowsIn(String json) {
        try { JsonArray a = firstArray(JsonParser.parseString(json), 0); return a == null ? -1 : a.size(); }
        catch (Exception e) { return -1; }
    }

    private static JsonArray firstArray(JsonElement e, int depth) {
        if (e.isJsonArray()) return e.getAsJsonArray();
        if (!e.isJsonObject() || depth > 2) return null;
        for (Map.Entry<String, JsonElement> m : e.getAsJsonObject().entrySet()) if (m.getValue().isJsonArray()) return m.getValue().getAsJsonArray();
        for (Map.Entry<String, JsonElement> m : e.getAsJsonObject().entrySet()) {
            JsonArray a = firstArray(m.getValue(), depth + 1);
            if (a != null) return a;
        }
        return null;
    }

    /** Whether a request URL carries the calendar day {@code ddMMyyyy}, in any usual notation (a UTC time stamp counts as its local day). */
    public static boolean carriesDate(String url, String ddMMyyyy) {
        LocalDate d = LocalDate.parse(ddMMyyyy, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        Matcher m = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T[\\d:.]+(Z|[+ ]\\d{2}:?\\d{2}|-\\d{2}:?\\d{2})").matcher(url);
        while (m.find()) {
            try {
                if (OffsetDateTime.parse(m.group().replace(' ', '+')).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate().equals(d)) return true;
            } catch (Exception ignore) { }
        }
        for (String p : new String[]{"dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy", "dd-MMM-yyyy", "yyyyMMdd"}) {
            String s = d.format(DateTimeFormatter.ofPattern(p, Locale.ENGLISH));
            if (Pattern.compile("=" + Pattern.quote(s) + "(?![\\d])(?!T[\\d:.]+[Z+-])").matcher(url).find()) return true;
        }
        return false;
    }

    // ================================================================ grid

    /** Column headings of the grid, in display order. */
    public List<String> gridHeaders() {
        return strings(page.evaluate("(g) => [...document.querySelector(g).querySelectorAll('.ag-header-cell[col-id]')]"
                + ".sort((a,b)=>a.getBoundingClientRect().left-b.getBoundingClientRect().left)"
                + ".map(h=>h.textContent.replace(/\\s+/g,' ').trim()).filter(Boolean)", GRID));
    }

    /** The rows drawn right now, by row-index: heading -> cell text. */
    private Map<Integer, Map<String, String>> drawnRows() {
        Object r = page.evaluate("(g) => { const root=document.querySelector(g); if(!root) return []; const names={};"
                + " root.querySelectorAll('.ag-header-cell[col-id]').forEach(h=>names[h.getAttribute('col-id')]=h.textContent.replace(/\\s+/g,' ').trim());"
                + " const out={}; root.querySelectorAll('.ag-row[row-index]').forEach(r=>{ const o=out[r.getAttribute('row-index')]||(out[r.getAttribute('row-index')]={});"
                + "  r.querySelectorAll('.ag-cell[col-id]').forEach(c=>o[names[c.getAttribute('col-id')]||c.getAttribute('col-id')]=c.textContent.replace(/\\s+/g,' ').trim()); });"
                + " return Object.entries(out); }", GRID);
        Map<Integer, Map<String, String>> rows = new TreeMap<>();
        if (r instanceof List) for (Object o : (List<?>) r) {
            List<?> p = (List<?>) o;
            Map<String, String> cells = new LinkedHashMap<>();
            ((Map<?, ?>) p.get(1)).forEach((k, v) -> cells.put(String.valueOf(k), String.valueOf(v)));
            if (cells.values().stream().anyMatch(v -> !v.isEmpty())) rows.put(Integer.parseInt(String.valueOf(p.get(0))), cells);
        }
        return rows;
    }

    /** Brings the drawn row {@code index} into view, which makes the grid draw its neighbours. */
    private void reveal(int index, String block) {
        page.locator(GRID + " .ag-row[row-index='" + index + "']").first()
                .evaluate("(e, b) => e.scrollIntoView({block: b, inline: 'nearest'})", block);
        page.waitForTimeout(250);
    }

    private void gridTop() {
        int last = Integer.MAX_VALUE;
        for (int step = 0; step < 40; step++) {
            Map<Integer, Map<String, String>> d = drawnRows();
            if (d.isEmpty()) return;
            int first = Collections.min(d.keySet());
            if (first >= last) return;
            last = first;
            reveal(first, "end");
        }
    }

    /** Every row of the grid's current page, in order. */
    public List<Map<String, String>> gridRows() {
        gridTop();
        Map<Integer, Map<String, String>> all = new TreeMap<>();
        for (int step = 0; step < 80; step++) {
            Map<Integer, Map<String, String>> d = drawnRows();
            if (d.isEmpty()) break;
            int before = all.size();
            all.putAll(d);
            if (all.size() == before) break;
            reveal(Collections.max(d.keySet()), "start");
        }
        gridTop();
        List<Map<String, String>> out = new ArrayList<>();
        all.forEach((index, cells) -> { cells.put("#", String.valueOf(index)); out.add(cells); });
        return out;
    }

    /** The row with grid index {@code index} on the current page, drawn and ready to click. */
    protected Locator gridRow(int index) {
        Locator row = page.locator(GRID + " .ag-row[row-index='" + index + "']");
        if (row.count() == 0) {
            gridTop();
            for (int step = 0; step < 80 && row.count() == 0; step++) {
                Map<Integer, Map<String, String>> d = drawnRows();
                if (d.isEmpty()) break;
                reveal(Collections.max(d.keySet()), "start");
            }
        }
        return row;
    }

    protected Locator pagerButton(String name) { return button(main(), name).first(); }

    public void firstPage() {
        Locator f = pagerButton("First Page");
        if (f.isVisible() && f.isEnabled()) { f.click(click()); page.waitForTimeout(500); }
    }

    public String pagerText() {
        Object r = page.evaluate("() => (document.querySelector('main')||document.body).innerText.replace(/\\s+/g,' ')");
        Matcher m = PAGER.matcher(String.valueOf(r));
        return m.find() ? m.group() : "";
    }

    /** Total item count the pager reports ("... of N"), or -1. */
    public int pagerTotal() {
        Matcher m = PAGER.matcher(pagerText());
        return m.find() ? Integer.parseInt(m.group(3)) : -1;
    }

    protected String colId(String heading) {
        Object r = page.evaluate("([g, t]) => { const h=[...document.querySelector(g).querySelectorAll('.ag-header-cell[col-id]')]"
                + ".find(x=>x.textContent.replace(/\\s+/g,' ').trim()===t); return h ? h.getAttribute('col-id') : ''; }", Arrays.asList(GRID, heading));
        return String.valueOf(r);
    }

    // ================================================================ column filter

    /** Types {@code text} into a column's filter popup ("" clears it). @return false when the column has no filter */
    public boolean filterColumn(String heading, String text) {
        Locator header = page.locator(GRID + " .ag-header-cell[col-id='" + colId(heading) + "']").first();
        Locator icon = header.locator(".ag-header-cell-filter-button, .ag-header-cell-menu-button").first();
        Locator box = page.locator(".ag-popup").getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("Filter Value").setExact(true)).first();
        try {
            if (icon.count() > 0) icon.click(click()); else { header.click(click()); header.press("Control+Enter"); }
            box.waitFor(new Locator.WaitForOptions().setTimeout(8000));
        } catch (Exception e) { return false; }
        box.fill(text);
        page.waitForTimeout(1500);   // the grid debounces filter input
        page.keyboard().press("Escape");
        page.waitForTimeout(400);
        return true;
    }

    // ================================================================ column heading

    /** For the grid heading {@code label}: {scrollWidth, clientWidth} of its text box, or null when there is no such heading. */
    public int[] headingFit(String label) {
        Object r = page.evaluate("([g, l]) => { const h=[...document.querySelector(g).querySelectorAll('.ag-header-cell[col-id]')]"
                + ".find(x=>x.textContent.replace(/\\s+/g,' ').trim()===l); if(!h) return null; const t=h.querySelector('.ag-header-cell-text')||h;"
                + " return [t.scrollWidth, t.clientWidth]; }", Arrays.asList(GRID, label));
        if (!(r instanceof List)) return null;
        List<?> l = (List<?>) r;
        return new int[]{intOf(l.get(0)), intOf(l.get(1))};
    }

    public String viewport() { return String.valueOf(page.evaluate("() => innerWidth+'x'+innerHeight")); }

    /** JS: the form control that belongs to the field label {@code name} (ignoring the required "*"). */
    protected static final String FIELD_JS = "const field=name=>{ const l=[...document.querySelectorAll('main label')].find(x=>x.textContent.replace(/[*\\s]+/g,' ').trim()===name);"
            + " if(!l) return null; if(l.control) return l.control; let p=l.parentElement; for(let i=0;i<3&&p;i++,p=p.parentElement){ const c=p.querySelector('select,input,textarea'); if(c) return c; } return null; };"
            + " const editable=e=>!(e.matches(':disabled') || e.readOnly || e.getAttribute('aria-disabled')==='true' || getComputedStyle(e).pointerEvents==='none');"
            + " const shownOf=e=>e.tagName==='SELECT' ? (e.selectedIndex>=0 ? e.options[e.selectedIndex].textContent.trim() : '') : (e.type==='checkbox'||e.type==='radio') ? (e.checked?'ticked':'not ticked') : (e.value||'').trim();";

    // ================================================================ read-only guard

    /** Lookups the redesigned screens send as POST while a form is filled (which items are frozen; are urgent indents waiting). */
    private static final List<String> LOOKUP_POSTS = List.of("/api/inventory/partial-freeze/items", "/api/inventory/issue-to-store/urgent-alert");

    /**
     * Aborts every API call that could change data: anything but GET / HEAD / OPTIONS, except the sign-in calls. The application's own
     * background notification refresh is aborted too, but is not recorded as an attempted write.
     */
    public static void installReadOnlyGuard(BrowserContext ctx, Consumer<String> onAttempt) {
        ctx.route(Pattern.compile(".*/api/.*"), r -> {
            String method = r.request().method(), path = r.request().url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", "");
            if (List.of("GET", "HEAD", "OPTIONS").contains(method) || path.startsWith("/api/identity/") || LOOKUP_POSTS.contains(path)) { r.fallback(); return; }
            if (!path.startsWith("/api/config/notifications/")) onAttempt.accept(method + " " + path);
            r.abort("blockedbyclient");
        });
    }

    // ================================================================ searchable drop-downs

    private Locator dropdown(Locator scope, String label) {
        return scope.locator("label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + label + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE)))
                .first().locator("xpath=..").locator("[role=combobox]").first();
    }

    private Locator optionList() { return page.getByRole(AriaRole.LISTBOX).last(); }

    public List<String> dropdownOptions(String label) {
        dropdown(main(), label).click(click());
        optionList().waitFor(new Locator.WaitForOptions().setTimeout(8000));
        List<String> out = new ArrayList<>();
        for (String s : optionList().getByRole(AriaRole.OPTION).allTextContents()) {
            String n = s.replaceAll("\\s+", " ").trim();
            if (!n.isEmpty() && !n.matches("(?i)-+\\s*select\\s*-+")) out.add(n);
        }
        page.keyboard().press("Escape");
        page.waitForTimeout(300);
        return out;
    }

    /** Chooses {@code name}, or clears the filter when {@code name} is empty. @return "" or why it could not be done */
    public String pick(String label, String name) { return pick(main(), label, name); }

    /** The text a drop-down shows. */
    public String chosen(Locator scope, String label) {
        Locator box = dropdown(scope, label);
        String text = box.innerText().trim();
        if (text.isEmpty()) text = String.valueOf(box.getAttribute("aria-label"));
        return text.trim();
    }

    public String pick(Locator scope, String label, String name) {
        try {
            if (name == null || name.isEmpty()) {
                Locator box = dropdown(scope, label);
                if (chosen(scope, label).matches("(?s).*Select.*")) return "";
                Locator clear = box.locator("xpath=..").locator("[data-pc-section=clearicon], .p-select-clear-icon, .p-dropdown-clear-icon").first();
                if (clear.count() > 0) { clear.click(click()); page.waitForTimeout(300); return ""; }
                box.click(click());
                optionList().getByRole(AriaRole.OPTION).filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*-+\\s*Select"))).first().click(click());
                return "";
            }
            dropdown(scope, label).click(click());
            optionList().waitFor(new Locator.WaitForOptions().setTimeout(8000));
            optionList().getByRole(AriaRole.OPTION, new Locator.GetByRoleOptions().setName(name).setExact(true)).first().click(click());
            page.waitForTimeout(300);
            return "";
        } catch (Exception e) {
            page.keyboard().press("Escape");
            return firstLine(e);
        }
    }

    // ================================================================ plain tables

    /**
     * Rows of a table as heading-key -> value (a drop-down gives its chosen option, a box its content). "name" is the item named on the row's
     * checkbox or quantity box, "boxdisabled" is "true" when the row's quantity box cannot be typed into. Message rows are left out.
     */
    protected List<Map<String, String>> readRows(Locator table) {
        Object r = table.evaluate("t => { const k=s=>(s||'').toLowerCase().replace(/[^a-z0-9]/g,''), n=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const heads=[...t.querySelectorAll('thead tr:first-child > *')].map(h=>k(h.textContent));"
                + " return [...t.querySelectorAll('tbody tr')].filter(tr=>tr.children.length>2).map(tr=>{"
                + "  const box=tr.querySelector('input[type=checkbox]'), qty=tr.querySelector('input[aria-label*=\\\"uantity of\\\"], input[aria-label*=\\\"qty of\\\"]');"
                + "  let name=box?(box.getAttribute('aria-label')||'').replace(/^(Select batch|Select|Use) /,''):'';"
                + "  if(!name && qty) name=qty.getAttribute('aria-label').replace(/^.*? of /,'');"
                + "  const out=[['name',name],['boxdisabled', String(!!qty && qty.disabled)]];"
                + "  [...tr.children].forEach((td,i)=>{ const s=td.querySelector('select'), x=td.querySelector('input:not([type=checkbox]):not([type=radio])');"
                + "   out.push([heads[i]||String(i), s ? n(s.options[s.selectedIndex]&&s.options[s.selectedIndex].text) : x ? n(x.value) : n(td.innerText)]); });"
                + "  return out; }); }");
        List<Map<String, String>> out = new ArrayList<>();
        for (Object row : (List<?>) r) {
            Map<String, String> m = new LinkedHashMap<>();
            for (Object cell : (List<?>) row) m.put(String.valueOf(((List<?>) cell).get(0)), String.valueOf(((List<?>) cell).get(1)));
            out.add(m);
        }
        return out;
    }

    /** The report opened after {@code tabsBefore}/{@code urlBefore} were noted: a new tab, or this tab itself. */
    public com.kpj.pages.PdfReport.Result report(int tabsBefore, String urlBefore, int waitMs) {
        com.kpj.pages.PdfReport.Result r = com.kpj.pages.PdfReport.capture(page, tabsBefore, waitMs);
        if (r.url.isEmpty()) r = com.kpj.pages.PdfReport.captureCurrentTab(page, urlBefore, 3000);
        return r;
    }

    /** True when the application has returned to its sign-in page. */
    public boolean signedOut() { return page.url().contains("/login"); }

    // ================================================================ messages

    private static final String NEW_TOASTS = "(() => { if (window.__cssdWatch) return; window.__cssdWatch = true;"
            + " setInterval(() => { document.querySelectorAll('.p-toast-message,[role=alert],[class*=toast-message],[class*=snackbar]')"
            + "  .forEach(e => { const t=(e.innerText||'').replace(/\\s+/g,' ').trim(); window.__msgs = window.__msgs || []; if (t && t.length<400 && !window.__msgs.includes(t)) window.__msgs.push(t); }); }, 100); })()";

    /** As the shared log, plus the message boxes of the redesigned application. */
    @Override
    public void clearMessages() {
        super.clearMessages();
        page.evaluate(NEW_TOASTS);
    }

    // ================================================================ write steps

    /**
     * Whether the steps that create or move data may run: only when the person running the test sets -Dcssd.allowWrites=true or
     * CSSD_ALLOW_WRITES=true. Otherwise those steps are reported NOT RUN and every non-read API call is aborted.
     */
    public static boolean writesApproved() {
        return "true".equalsIgnoreCase(System.getProperty("cssd.allowWrites", String.valueOf(System.getenv("CSSD_ALLOW_WRITES"))));
    }

    /** A drop-down (native select) by its field label. */
    protected Locator selectByLabel(String label) {
        return page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + label + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE)))
                .first().locator("xpath=..").locator("select").first();
    }

    /** Chooses an option by its text. @return the text then shown, or "" when it is not offered */
    protected String chooseOption(Locator select, String option) {
        try { select.selectOption(new SelectOption().setLabel(option), new Locator.SelectOptionOptions().setTimeout(8000)); }
        catch (Exception e) { return ""; }
        page.waitForTimeout(500);
        return String.valueOf(select.evaluate("s => s.selectedIndex<0 ? '' : s.options[s.selectedIndex].textContent.trim()"));
    }

    protected static String oneLine(String s) { s = String.valueOf(s).replaceAll("\\s+", " ").trim(); return s.length() > 300 ? s.substring(0, 300) + "…" : s; }
}
