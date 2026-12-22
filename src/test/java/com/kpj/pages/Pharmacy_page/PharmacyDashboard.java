package com.kpj.pages.Pharmacy_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Inventory &gt; <b>Pharmacy Dashboard</b> in the new nHIS UI — Page Object ({@code /inventory/pharmacy-dashboard}).
 * READ-ONLY: the only clicks are the menu link, each widget's Next/Previous page and its expand/collapse button.
 *
 * <p>Five widgets ({@code section.card.widget#pd-*}), each with a title and count, a paged table (50 rows a page) and
 * an Expand/Collapse button that widens the widget. One call feeds them all:
 * {@code GET /api/inventory/pharmacy-dashboard/widgets}.</p>
 */
public class PharmacyDashboard extends BasePage {

    public static final String ROUTE = "inventory/pharmacy-dashboard";
    public static final String API_FETCH = "/api/inventory/pharmacy-dashboard/widgets";

    /** The five widgets: DOM section id, on-screen title and its key in the API response. */
    public enum Widget {
        PENDING_REFILL("pd-refill", "Pending Refill Date", "refill"),
        PENDING_INDENTS("pd-indents", "Pending Indents", "indents"),
        REORDER_ITEMS("pd-reorder", "Re Order Items", "reorder"),
        NEAR_EXPIRY("pd-nearExpiry", "Near Expiry Items", "nearExpiry"),
        EXPIRED_ITEMS("pd-expired", "Expired Items", "expired");

        public final String id, title, apiKey;
        Widget(String id, String title, String apiKey) { this.id = id; this.title = title; this.apiKey = apiKey; }
    }

    private final NewUi ui;
    private Response widgetsResponse;
    private final Map<Widget, List<Map<String, Object>>> cache = new LinkedHashMap<>();

    public String lastMenuPath = "";
    /** Problems / timings met by the last navigateViaMenu() / waitForDashboard() — reported in the step. */
    public final List<String> navNotes = new ArrayList<>();

    public PharmacyDashboard(Page page) {
        super(page);
        this.ui = new NewUi(page);
        page.onResponse(r -> { if (r.url().contains(API_FETCH)) widgetsResponse = r; });
    }

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String ALL_IDS = "['pd-refill','pd-indents','pd-reorder','pd-nearExpiry','pd-expired']";

    // ---- navigation ------------------------------------------------------------------------------------------------

    public boolean navigateViaMenu() {
        navNotes.clear();
        cache.clear();
        long t0 = System.currentTimeMillis();
        ui.openMenu("Inventory", "/" + ROUTE);
        lastMenuPath = "Inventory > Pharmacy Dashboard";
        boolean ok = waitForDashboard();
        navNotes.add(0, "menu + load took " + (System.currentTimeMillis() - t0) / 1000.0 + " s");
        return ok;
    }

    /** Fallback when the menu fails: open the screen by its route. */
    public boolean openByRoute() {
        cache.clear();
        ui.go("/" + ROUTE);
        return waitForDashboard();
    }

    public boolean onRoute() { return page.url().toLowerCase().contains(ROUTE); }

    /** Route active, all five widgets rendered and their rows loaded. */
    public boolean waitForDashboard() {
        dismissReloadPrompt();
        try {
            page.waitForFunction("r => location.pathname.toLowerCase().includes(r)", ROUTE, new Page.WaitForFunctionOptions().setTimeout(20000));
        } catch (Exception e) {
            navNotes.add("route /" + ROUTE + " not reached within 20 s (now at " + page.url() + ")");
            return false;
        }
        try {
            page.waitForFunction("() => " + ALL_IDS + ".every(id=>{ const s=document.getElementById(id); return s && s.querySelector('tbody tr'); })",
                    null, new Page.WaitForFunctionOptions().setTimeout(45000));
        } catch (Exception e) {
            navNotes.add("route reached but the five widgets did not show their rows within 45 s");
            return false;
        }
        waitForAngular(1000);
        return true;
    }

    /** "Reload page — you will be logged out?" can appear on navigation: always No. */
    private void dismissReloadPrompt() {
        try {
            Locator no = page.locator("[role=alertdialog]:visible button:text-is('No'), [role=dialog]:visible button:text-is('No')");
            if (no.count() > 0) { no.first().click(); waitForAngular(700); }
        } catch (Exception ignore) { }
    }

    public boolean isOnScreen() {
        return onRoute() && Boolean.TRUE.equals(page.evaluate("() => {" + JS
                + " return " + ALL_IDS + ".every(id=>vis(document.getElementById(id))); }"));
    }

    // ---- page-level reads ------------------------------------------------------------------------------------------

    public String heading() {
        Object r = page.evaluate("() => {" + JS + " const h=document.querySelector('main h1'); return h?norm(h.textContent):''; }");
        return r == null ? "" : r.toString();
    }

    /** The near-expiry window in months the screen uses (from the widgets response), or -1. */
    public int nearExpiryMonths() {
        if (widgetsResponse == null) return -1;
        try {
            Object r = page.evaluate("t => Number(JSON.parse(t).nearExpiryMonths)||-1", widgetsResponse.text());
            return r instanceof Number ? ((Number) r).intValue() : -1;
        } catch (Exception e) { return -1; }
    }

    // ---- widget reads ----------------------------------------------------------------------------------------------

    public boolean isDisplayed(Widget w) {
        return Boolean.TRUE.equals(page.evaluate("(id) => {" + JS + " return vis(document.getElementById(id)); }", w.id));
    }

    public String title(Widget w) {
        Object r = page.evaluate("(id) => {" + JS + " const s=document.getElementById(id); if(!s) return '';"
                + " const h=s.querySelector('h2'); return h?norm(h.textContent):''; }", w.id);
        return r == null ? "" : r.toString();
    }

    @SuppressWarnings("unchecked")
    public List<String> headers(Widget w) {
        Object r = page.evaluate("(id) => {" + JS + " const s=document.getElementById(id); if(!s) return [];"
                + " const tr=s.querySelector('thead tr'); return tr?[...tr.children].map(c=>norm(c.textContent)):[]; }", w.id);
        return r instanceof List ? new ArrayList<>((List<String>) r) : new ArrayList<>();
    }

    /** Every row of every page of the widget: cell texts plus the row's styling. Read once, then cached. */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> allRows(Widget w) {
        if (cache.containsKey(w)) return cache.get(w);
        List<Map<String, Object>> out = new ArrayList<>();
        Locator section = page.locator("#" + w.id);
        Locator prev = section.locator("button[aria-label='Previous page']"), next = section.locator("button[aria-label='Next page']");
        for (int i = 0; i < 100 && prev.count() > 0 && prev.isEnabled(); i++) { prev.click(); waitForAngular(300); }
        for (int i = 0; i < 100; i++) {
            Object r = page.evaluate("(id) => {" + JS + " const s=document.getElementById(id); if(!s) return [];"
                    + " return [...s.querySelectorAll('tbody tr')].filter(tr=>tr.children.length>1).map(tr=>{ const cs=getComputedStyle(tr);"
                    + "  return {cells:[...tr.children].map(c=>norm(c.textContent)), style:tr.getAttribute('style')||'', cls:tr.className||'',"
                    + "          color:cs.color, bg:cs.backgroundColor}; }); }", w.id);
            if (r instanceof List) for (Object o : (List<Object>) r) out.add((Map<String, Object>) o);
            if (next.count() == 0 || !next.isEnabled()) break;
            next.click();
            waitForAngular(500);
        }
        for (int i = 0; i < 100 && prev.count() > 0 && prev.isEnabled(); i++) { prev.click(); waitForAngular(300); }
        cache.put(w, out);
        return out;
    }

    /** Body rows as cell texts (all pages). */
    @SuppressWarnings("unchecked")
    public List<List<String>> rows(Widget w) {
        List<List<String>> out = new ArrayList<>();
        for (Map<String, Object> m : allRows(w)) out.add(new ArrayList<>((List<String>) m.get("cells")));
        return out;
    }

    /** Per body row: inline style, class list and computed text/background colour — used to see whether a row is highlighted. */
    public List<Map<String, Object>> rowStyles(Widget w) { return allRows(w); }

    private static final Map<String, String> FIELD_HEADERS = Map.of("itemcode", "Item Code", "identno", "Indent No",
            "date", "Date", "duedate", "Due Date", "fromstore", "From Store", "tostore", "To Store",
            "pendingquantity", "Pending Quantity", "pendingquantitystatus", "Status");

    /** The widget's rows as named fields, taken from the columns under the matching headers. */
    public List<Map<String, Object>> scopeData(Widget w, String... fields) {
        List<String> heads = headers(w);
        List<Map<String, Object>> out = new ArrayList<>();
        for (List<String> r : rows(w)) {
            Map<String, Object> o = new LinkedHashMap<>();
            for (String f : fields) {
                int i = heads.indexOf(FIELD_HEADERS.getOrDefault(f, f));
                o.put(f, i >= 0 && i < r.size() ? r.get(i) : null);
            }
            out.add(o);
        }
        return out;
    }

    /** Search box / filter control / paging control inside the widget (each true when present). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> listControls(Widget w) {
        Object r = page.evaluate("(id) => {" + JS + " const s=document.getElementById(id); if(!s) return {};"
                + " const inputs=[...s.querySelectorAll('input,select,textarea,p-select')].filter(vis);"
                + " return { search: inputs.some(i=>/search|filter|find/i.test((i.placeholder||'')+' '+(i.getAttribute('aria-label')||'')+' '+(i.type||''))),"
                + "  filter: inputs.some(i=>i.tagName==='SELECT'||i.tagName==='P-SELECT') || !!s.querySelector('[aria-label^=Filter]'),"
                + "  pagination: !!s.querySelector('button[aria-label=\"Next page\"]'),"
                + "  controls: inputs.length }; }", w.id);
        return r instanceof Map ? (Map<String, Object>) r : new LinkedHashMap<>();
    }

    /** Column headers that offer sorting, empty when none do. */
    @SuppressWarnings("unchecked")
    public List<String> sortableHeaders(Widget w) {
        Object r = page.evaluate("(id) => {" + JS + " const s=document.getElementById(id); if(!s) return [];"
                + " return [...s.querySelectorAll('thead th')].filter(th=>th.getAttribute('aria-sort')||/sort/i.test(th.className||'')||th.querySelector('button,[class*=sort]'))"
                + "  .map(th=>norm(th.textContent)); }", w.id);
        return r instanceof List ? new ArrayList<>((List<String>) r) : new ArrayList<>();
    }

    public void scrollTo(Widget w) {
        page.evaluate("(id) => { const s=document.getElementById(id); if(s) s.scrollIntoView({block:'start'}); }", w.id);
        waitForAngular(250);
    }

    public void scrollTop() {
        page.evaluate("() => { const m=document.querySelector('main'); if(m) m.scrollTop=0; window.scrollTo(0,0); }");
        waitForAngular(200);
    }

    // ---- expand / collapse -----------------------------------------------------------------------------------------

    private Locator expandButton(Widget w) {
        return page.locator("#" + w.id + " button[aria-label^='Expand '], #" + w.id + " button[aria-label^='Collapse ']").first();
    }

    /** The expand button's labelling: visible text, title, aria-label and its state. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> expandButtonInfo(Widget w) {
        Object r = page.evaluate("(id) => {" + JS + " const b=[...document.querySelectorAll('#'+id+' button')].find(x=>/^(Expand|Collapse) /.test(x.getAttribute('aria-label')||''));"
                + " if(!b) return {exists:false};"
                + " return {exists:true, visible:vis(b), text:norm(b.innerText), title:b.getAttribute('title')||'',"
                + "  aria:b.getAttribute('aria-label')||'', icon:b.getAttribute('aria-expanded')==='true'?'collapse':'expand', iconTitle:''}; }", w.id);
        return r instanceof Map ? (Map<String, Object>) r : new LinkedHashMap<>();
    }

    /** Real click on the widget's expand/collapse button, then wait for its label to flip. */
    public boolean clickExpand(Widget w) {
        String before = String.valueOf(expandButtonInfo(w).get("aria"));
        try {
            expandButton(w).scrollIntoViewIfNeeded();
            expandButton(w).click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) {
            System.out.println("PharmacyDashboard.clickExpand(" + w + "): " + e.getMessage());
            return false;
        }
        for (int i = 0; i < 20 && before.equals(String.valueOf(expandButtonInfo(w).get("aria"))); i++) waitForAngular(250);
        waitForAngular(600);
        return true;
    }

    /** Where every widget is now: wide or normal, the button state and its box inside the widget grid. */
    @SuppressWarnings("unchecked")
    public Map<Widget, Map<String, Object>> layout() {
        Object r = page.evaluate("() => { const out={}; const all=[...document.querySelectorAll('main section.widget')];"
                + " for(const id of " + ALL_IDS + "){ const s=document.getElementById(id); if(!s){out[id]=null;continue;}"
                + " const g=s.parentElement.getBoundingClientRect(), rc=s.getBoundingClientRect();"
                + " const b=[...s.querySelectorAll('button')].find(x=>/^(Expand|Collapse) /.test(x.getAttribute('aria-label')||''));"
                + " out[id]={ container:s.classList.contains('wide')?'wide':'normal',"
                + "  icon:b&&b.getAttribute('aria-expanded')==='true'?'collapse':'expand',"
                + "  x:Math.round(rc.left-g.left), y:Math.round(rc.top-g.top), w:Math.round(rc.width), h:Math.round(rc.height), order:all.indexOf(s) }; }"
                + " return out; }");
        Map<Widget, Map<String, Object>> out = new LinkedHashMap<>();
        if (r instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) r;
            for (Widget w : Widget.values()) out.put(w, m.get(w.id) instanceof Map ? (Map<String, Object>) m.get(w.id) : new LinkedHashMap<>());
        }
        return out;
    }

    // ---- responsive / header ---------------------------------------------------------------------------------------

    /**
     * Header overlap probe at the current viewport: the app toolbar's bottom edge, where the content area starts, and
     * every widget title / header row that is not visible, or covered by the toolbar.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> headerOverlap() {
        Object r = page.evaluate("() => {" + JS
                + " const nav=document.querySelector('header'); const main=document.querySelector('main');"
                + " const navBottom=nav?Math.round(nav.getBoundingClientRect().bottom):0;"
                + " const pad=main?Math.round(main.getBoundingClientRect().top):0;"
                + " const covered=[], coveredOnJump=[], hidden=[];"
                + " const probe=(el,label,list)=>{ if(!vis(el)){ hidden.push(label); return; } const rc=el.getBoundingClientRect();"
                + "   if(rc.bottom<=0 || rc.top>=window.innerHeight) return;"
                + "   const x=Math.min(window.innerWidth-2, Math.max(1, rc.left+Math.min(rc.width/2, 40))); const y=Math.max(1, rc.top+Math.min(rc.height/2,10));"
                + "   const top=document.elementFromPoint(x,y); if(nav && top && nav.contains(top)) list.push(label+' (top '+Math.round(rc.top)+'px < header '+navBottom+'px)'); };"
                + " if(main) main.scrollTop=0;"
                + " const all=[...document.querySelectorAll('main section.widget')];"
                + " const name=s=>norm((s.querySelector('h2')||{}).textContent)||s.id;"
                + " for(const s of all){ probe(s.querySelector('h2'), name(s)+' title @top', covered); probe(s.querySelector('thead tr'), name(s)+' headers @top', covered); }"
                + " for(const s of all){ s.scrollIntoView({block:'start'}); probe(s.querySelector('h2'), name(s)+' title (scrolled to widget)', coveredOnJump); }"
                + " if(main) main.scrollTop=0;"
                + " return {navBottom, contentPaddingTop:pad, viewport:window.innerWidth+'x'+window.innerHeight, covered, coveredOnJump, hidden}; }");
        return r instanceof Map ? (Map<String, Object>) r : new LinkedHashMap<>();
    }

    /** Titles and header cells of every widget that are not visible. */
    @SuppressWarnings("unchecked")
    public List<String> clippedTitlesAndHeaders() {
        Object r = page.evaluate("() => {" + JS + " const out=[];"
                + " document.querySelectorAll('main section.widget').forEach(s=>{ const t=s.querySelector('h2'); const name=t?norm(t.textContent):s.id;"
                + "  if(!vis(t)) out.push(name+': title not visible');"
                + "  s.querySelectorAll('thead th').forEach(th=>{ if(!vis(th)) out.push(name+': header \"'+norm(th.textContent)+'\" not visible'); }); });"
                + " return out; }");
        return r instanceof List ? new ArrayList<>((List<String>) r) : new ArrayList<>();
    }
}
