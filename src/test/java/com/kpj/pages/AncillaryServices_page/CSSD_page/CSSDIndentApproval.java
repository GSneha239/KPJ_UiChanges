package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>CSSD Indent Approval</b> in the redesigned application: menu entry "Store Indent List 2",
 * {@code /inventory/store-indent/cssd-approval}. READ-ONLY: Approve, Print, Export to Excel, Modify and the row check boxes are never clicked.
 */
public class CSSDIndentApproval extends CssdIndentList {

    public static final String ROUTE = "/inventory/store-indent/cssd-approval";
    /** The name the original expected result requires for the screen. */
    public static final String MENU_TEXT = "CSSD INDENT APPROVAL";
    public static final int PAGE_SIZE = 5;
    public static final Map<String, String> STATUS = new LinkedHashMap<>();
    static {
        STATUS.put("Approved", "2");
        STATUS.put("Pending For Approval", "1");
        STATUS.put("Overdue", "9");
        STATUS.put("Cancelled", "6");
    }
    public static final List<String> LIST_HEADERS = List.of("Indent Date-Time", "Indent No.", "Indent Status", "Location", "Indent Type", "Requesting Store", "Issuing Store", "Indent By");
    public static final List<String> DETAIL_HEADERS = List.of("Sr.No.", "Item Code", "Item Name", "UOM", "Unit Qty", "Avl Qty", "Indent Qty", "Pending Qty", "Amount");

    private String listJson = "";

    public CSSDIndentApproval(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    // ---------------------------------------------------------------- open

    public static final class Load {
        public long readyMs = -1;
        public boolean stuckLoading;
        public String error = "not opened";
        public boolean ok() { return error.isEmpty(); }
        public static String fmt(long ms) { return ms < 0 ? "n/a" : ms + " ms (" + String.format(java.util.Locale.ROOT, "%.2f", ms / 1000.0) + " s)"; }
    }

    /** Opens the screen through the sidebar and times it until the filters and the list are drawn. */
    public Load open(int timeoutMs) {
        Load l = new Load();
        long t0 = System.nanoTime();
        l.error = open();
        if (l.ok()) {
            l.readyMs = Math.max(0, (System.nanoTime() - t0) / 1_000_000L - 800);   // open() settles for 800 ms after the list appears
            l.stuckLoading = loaderShowing();
        }
        return l;
    }

    public boolean loaderShowing() {
        return Boolean.TRUE.equals(page.evaluate("() => [...document.querySelectorAll('.p-progress-spinner,.p-datatable-loading-overlay,.spinner-border,[aria-busy=true]')]"
                + ".some(e=>e.getClientRects().length>0)"));
    }

    public boolean onScreen() { return onList(); }

    // ---------------------------------------------------------------- title + UI elements

    public String browserTitle() { return title(); }

    public String header() {
        Locator h = main().getByRole(AriaRole.HEADING).first();
        return h.count() == 0 ? "" : h.innerText().replaceAll("\\s+", " ").trim();
    }

    /** The four status radios: label -> Criteria value. */
    public Map<String, String> statusRadios() {
        Object r = page.evaluate("() => [...document.querySelectorAll('main input[type=radio]')].map(x=>[((x.labels&&x.labels[0]&&x.labels[0].textContent)||x.getAttribute('aria-label')||'').replace(/\\s+/g,' ').trim(), x.value])");
        Map<String, String> shown = new LinkedHashMap<>();
        for (Object o : (List<?>) r) {
            String label = String.valueOf(((List<?>) o).get(0));
            String known = STATUS.keySet().stream().filter(k -> k.equalsIgnoreCase(label)).findFirst().orElse(label);
            shown.put(known, String.valueOf(((List<?>) o).get(1)));
        }
        return shown;
    }

    private boolean labelled(String label) {
        return page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + label + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE))).first().isVisible();
    }

    private boolean heading(String start) {
        return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*" + start, Pattern.CASE_INSENSITIVE))).first().isVisible();
    }

    public Map<String, Boolean> elements() {
        Map<String, Boolean> m = new LinkedHashMap<>();
        for (String[] f : new String[][]{{"Requesting Store", "Requesting store"}, {"Issuing Store", "Issuing store"}, {"From Date", "From date"}, {"To Date", "To date"},
                {"Indent Category", "Indent category"}, {"Indent No.", "Indent number"}}) m.put(f[0], labelled(f[1]));
        m.put("Search", button(main(), "Search").isVisible());
        m.put("Total Indent", counters()[0] >= 0);
        m.put("<< (previous page)", pageButton("Previous page").isVisible());
        m.put(">> (next page)", pageButton("Next page").isVisible());
        m.put("Page No.", counters()[1] >= 0);
        m.put("Indent List panel", heading("Indent list"));
        m.put("Indent Details panel", heading("Indent details"));
        return m;
    }

    public Map<String, Boolean> buttonStates() {
        Object r = page.evaluate("() => [...document.querySelectorAll('main button')].filter(b=>b.getClientRects().length && !b.closest('table'))"
                + ".map(b=>[(b.textContent.trim()||b.getAttribute('aria-label')||'').replace(/\\s+/g,' '), b.disabled]).filter(x=>x[0])");
        Map<String, Boolean> out = new LinkedHashMap<>();
        for (Object o : (List<?>) r) out.putIfAbsent(String.valueOf(((List<?>) o).get(0)), Boolean.TRUE.equals(((List<?>) o).get(1)));
        return out;
    }

    public List<String> clippedTexts() {
        return strings(page.evaluate("() => [...document.querySelectorAll('main label,main h1,main h2,main h3,main button')].filter(e=>e.getClientRects().length && !e.closest('table')"
                + " && e.scrollWidth>e.clientWidth+1 && getComputedStyle(e).overflow!=='visible').map(e=>e.textContent.replace(/\\s+/g,' ').trim()).filter(t=>t)"));
    }

    // ---------------------------------------------------------------- filters, search, paging

    public String chooseStatus(String label) { return chooseRadio(label); }

    public boolean statusChecked(String label) { return radioChecked(label); }

    public String issuing(String name) { return pick("Issuing store", name); }

    public List<String> issuingOptions() { return dropdownOptions("Issuing store"); }

    @Override
    public Call search(int timeoutMs) {
        Call c = super.search(timeoutMs);
        if (c.response != null) listJson = c.response;
        return c;
    }

    public Call next(int timeoutMs) { return turn("Next page", timeoutMs); }

    public Call previous(int timeoutMs) { return turn("Previous page", timeoutMs); }

    /** A value of a request: the status filter ("Criteria"), the issuing store ("tostoreid") or the indent id in the path ("CommonID"). */
    public static String param(String url, String key) {
        if ("Criteria".equals(key)) return query(url, ".*(criteria|status).*");
        if ("tostoreid".equals(key)) return query(url, ".*(tostore|issu).*");
        Matcher m = Pattern.compile("/indents/(\\d+)/items").matcher(String.valueOf(url));
        return m.find() ? m.group(1) : "";
    }

    /** The messages shown, including the list's own "No records found". */
    @Override
    public List<String> messages(int settleMs) {
        List<String> out = new ArrayList<>(super.messages(settleMs));
        String empty = emptyText();
        if (!empty.isEmpty()) out.add(empty);
        return out;
    }

    // ---------------------------------------------------------------- rows and details

    public static final class Indent {
        public final int index; public final String date, number, status, location, type, requesting, issuing, by;
        public String siid = "?";
        Indent(int index, Map<String, String> c) {
            this.index = index;
            date = s(c, "indentdatetime"); number = s(c, "indentnumber"); status = s(c, "indentstatus"); location = s(c, "location");
            type = s(c, "indenttype"); requesting = s(c, "requestingstore"); issuing = s(c, "issuingstore"); by = s(c, "indentby");
        }
        private static String s(Map<String, String> m, String k) { return m.getOrDefault(k, ""); }
        @Override public String toString() { return number + " (" + status + ", " + requesting + " -> " + issuing + ", " + date + ")"; }
    }

    public List<Indent> rows() {
        List<Indent> out = new ArrayList<>();
        int i = 0;
        for (Map<String, String> m : tableRows("indentnumber")) out.add(new Indent(i++, m));
        return out;
    }

    /** {Next page disabled, Previous page disabled}. */
    public boolean[] pagerDisabled() { return new boolean[]{!pageButton("Next page").isEnabled(), !pageButton("Previous page").isEnabled()}; }

    public static final class Details {
        public Call call = new Call();
        public boolean highlighted;
        public String error = "";
        public final List<String> headers = new ArrayList<>();
        public final List<String> items = new ArrayList<>();
        public int modelItems = -1;
    }

    private List<String> rowClasses() {
        return strings(table("indentnumber").evaluate("t => [...t.querySelectorAll('tbody tr')].map(r=>' '+r.className+(r.getAttribute('aria-selected')==='true'?' aria-selected':''))"));
    }

    /** The numeric id fields of the record of the last list response that carries {@code number}. */
    private Set<String> idsOf(String number) {
        Set<String> ids = new HashSet<>();
        try { collect(JsonParser.parseString(listJson), number, ids); } catch (Exception ignore) { }
        return ids;
    }

    private static void collect(JsonElement e, String number, Set<String> ids) {
        if (e.isJsonArray()) { for (JsonElement x : e.getAsJsonArray()) collect(x, number, ids); return; }
        if (!e.isJsonObject()) return;
        Map<String, JsonElement> o = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> x : e.getAsJsonObject().entrySet()) o.put(x.getKey(), x.getValue());
        if (o.values().stream().anyMatch(v -> v.isJsonPrimitive() && v.getAsString().equals(number))) {
            o.forEach((k, v) -> { if (k.toLowerCase().endsWith("id") && v.isJsonPrimitive()) ids.add(v.getAsString()); });
        }
        o.values().forEach(v -> collect(v, number, ids));
    }

    /** Selects the indent by clicking its Indent number cell (never a check box or button of the row) and reads Indent details. */
    public Details select(Indent indent) {
        Details d = new Details();
        Locator cell = table("indentnumber").getByText(indent.number, new Locator.GetByTextOptions().setExact(true)).first();
        if (cell.count() == 0) { d.error = "the Indent number cell of " + indent + " is not on screen"; return d; }
        List<String> before = rowClasses();
        d.call = await("/inventory/store-indent/indents/\\d+/items", () -> cell.click(click()));
        page.waitForTimeout(1000);
        List<String> after = rowClasses();
        List<Integer> gained = new ArrayList<>();
        for (int i = 0; i < after.size() && i < before.size(); i++) {
            Set<String> had = new HashSet<>(List.of(before.get(i).trim().split("\\s+")));
            for (String cls : after.get(i).trim().split("\\s+")) if (!cls.isEmpty() && !had.contains(cls)) { gained.add(i); break; }
        }
        d.highlighted = gained.equals(List.of(indent.index));
        String id = param(d.call.request, "CommonID");
        if (idsOf(indent.number).contains(id)) indent.siid = id;
        d.headers.addAll(tableHeaders("itemcode"));
        for (Map<String, String> m : tableRows("itemcode")) d.items.add(String.join(" | ", m.values()));
        d.modelItems = d.items.size();
        return d;
    }

    /** Whether Approve is enabled now (read only - it is never clicked). */
    public boolean approveEnabled() { return button(main(), "Approve").isEnabled(); }
}
