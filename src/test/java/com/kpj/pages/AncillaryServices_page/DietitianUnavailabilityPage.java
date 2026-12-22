package com.kpj.pages.AncillaryServices_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Page object for Ancillary Services &gt; Dietitian Unavailability on the redesigned nHIS UI (route {@code /ancillary/dietitian-unavailability}).
 *
 * <p>Seen live on 22 Dec 2026: the list ({@code duSched} Schedule Type, Add, tiles Records / Active, grid Location / Department / Employee / From Date Time /
 * To Date Time / Status / Edit, "Search the list", Copy/CSV/Excel/PDF/Print) and the form {@code .../new} and {@code .../<id>} ({@code duLoc, duDept} preset and
 * locked, {@code duDiet, duCov, duReason, duFrom, duTo} (read-only calendar pickers), {@code duFt, duTt} (time boxes); Add / Clear add a row to the on-page
 * "Unavailability Details" list; Submit saves; Back). The menu entry that opens this route is labelled "Kitchen Order Dispatch" (under Kitchen &amp; Menu), so
 * the screen is found by its route and the heading is checked.</p>
 *
 * <p>Menu navigation is by real clicks (drawer, Ancillary Services, Kitchen &amp; Menu, link). No script click, no forced click, no typed address. Java's
 * {@code Pattern.quote()} is never used for Playwright patterns. {@link #blockWrites()} aborts every non-GET call to the API, so a Submit can never save.</p>
 */
public class DietitianUnavailabilityPage extends BasePage {

    public static final String ROUTE = "/ancillary/dietitian-unavailability";
    public static final String MENU_GROUP_1 = "Ancillary Services";
    public static final String MENU_GROUP_2 = "Kitchen & Menu";
    public static final String MENU_LABEL_SEEN = "Kitchen Order Dispatch";
    public static final List<String> GRID_COLUMNS = List.of("Location", "Department", "Employee", "From Date Time", "To Date Time", "Status", "Edit");
    public static final List<String> DETAIL_COLUMNS = List.of("From Date", "To Date", "From Time", "To Time", "Unavailable Reason", "Status", "Modify", "Delete");
    public static final List<String> FORM_IDS = List.of("duLoc", "duDept", "duDiet", "duCov", "duReason", "duFrom", "duTo", "duFt", "duTt");

    private final List<String> writeCalls = new CopyOnWriteArrayList<>();
    private final List<String> blockedCalls = new CopyOnWriteArrayList<>();
    private final List<String> apiFailures = new CopyOnWriteArrayList<>();
    private final List<String> consoleErrors = new CopyOnWriteArrayList<>();
    private boolean blocking = false;
    private volatile String lastToastKind = "";

    public DietitianUnavailabilityPage(Page page) { super(page); }

    private Locator main() { return page.locator("main").first(); }
    private Locator aside() { return page.locator("aside").first(); }
    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }
    private static boolean visible(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }

    // ---- evidence and write safety -----------------------------------------------------------

    public void watch() {
        page.onResponse((Response r) -> {
            Request q = r.request(); String url = r.url();
            if (!url.toLowerCase(Locale.ROOT).contains("/api/") || url.contains("/notifications/")) return;
            String line = q.method() + " " + r.status() + " " + url.replaceAll("^https?://[^/]+", "");
            if ("GET".equalsIgnoreCase(q.method())) { if (r.status() >= 400) apiFailures.add(line); }
            else if (!"OPTIONS".equalsIgnoreCase(q.method())) writeCalls.add(line);
        });
        page.onConsoleMessage(m -> {
            if (!"error".equals(m.type())) return;
            String t = m.text() == null ? "" : m.text().replaceAll("\\s+", " ");
            if (!t.toLowerCase(Locale.ROOT).contains("favicon")) consoleErrors.add(t.length() > 220 ? t.substring(0, 220) + "..." : t);
        });
    }
    public int[] evidenceMark() { return new int[]{consoleErrors.size(), apiFailures.size()}; }
    public List<String> consoleSince(int[] m) { return new ArrayList<>(consoleErrors.subList(Math.min(m[0], consoleErrors.size()), consoleErrors.size())); }
    public List<String> apiSince(int[] m) { return new ArrayList<>(apiFailures.subList(Math.min(m[1], apiFailures.size()), apiFailures.size())); }

    public void blockWrites() {
        if (blocking) return;
        blocking = true;
        page.route("**/api/**", route -> {
            if ("GET".equalsIgnoreCase(route.request().method()) || "OPTIONS".equalsIgnoreCase(route.request().method())) route.resume();
            else { blockedCalls.add(route.request().method() + " " + route.request().url().replaceAll("^https?://[^/]+", "")); route.abort(); }
        });
    }
    public void allowWrites() { if (blocking) { blocking = false; try { page.unroute("**/api/**"); } catch (Exception ignore) { } } }
    public int blockedCount() { return blockedCalls.size(); }
    public int writesThrough() { return writeCalls.size(); }

    // ---- menu navigation -----------------------------------------------------------------------

    public static final class NavResult {
        public String problem = "", kind = "", actualUrl = "", actualHeading = "", menuLabel = "";
        public boolean loaded = false;
        public List<String> consoleErrors = new ArrayList<>(), apiFailures = new ArrayList<>();
        public boolean ok() { return problem.isEmpty() && loaded; }
    }

    private boolean drawerOpen() {
        try { return Boolean.TRUE.equals(page.evaluate("() => { const a=document.querySelector('aside'); if(!a) return false; const b=a.getBoundingClientRect(); return a.classList.contains('open') && !a.classList.contains('mini') && b.width>=200 && b.right>8; }")); }
        catch (Exception e) { return false; }
    }

    private void settleMenu(int ms) {
        long end = System.currentTimeMillis() + ms; String last = ""; int same = 0;
        while (System.currentTimeMillis() < end) {
            String now;
            try { now = String.valueOf(page.evaluate("() => { const a=document.querySelector('aside'); if(!a) return 'none'; const b=a.querySelector('.np-body')||a; return Math.round(a.getBoundingClientRect().width)+'/'+b.scrollHeight+'/'+a.querySelectorAll('a').length+'/'+a.className; }")); }
            catch (Exception e) { now = "err"; }
            same = now.equals(last) ? same + 1 : 0; last = now;
            if (same >= 3) return;
            page.waitForTimeout(150);
        }
    }

    private boolean ensureDrawerOpen() {
        for (int i = 0; i < 2 && !drawerOpen(); i++) {
            try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { System.out.println("DietitianUnavailabilityPage: Toggle menu: " + firstLine(e)); }
            for (int w = 0; w < 24 && !drawerOpen(); w++) page.waitForTimeout(250);
        }
        settleMenu(4000);
        return drawerOpen();
    }

    private Locator group(String name) {
        // group buttons carry a count badge in their text ("Ancillary Services18"), so match by the start of the text without a regex
        Locator all = aside().locator("button[aria-expanded]");
        List<String> texts = all.allInnerTexts();
        for (int i = 0; i < texts.size(); i++) if (texts.get(i).replaceAll("\\s+", " ").trim().replaceAll("\\d+$", "").trim().equalsIgnoreCase(name)) return all.nth(i);
        return all.filter(new Locator.FilterOptions().setHasText("\u0000none")).first();
    }

    private String expand(String name) {
        Locator g = group(name);
        try { g.waitFor(new Locator.WaitForOptions().setTimeout(6000)); } catch (Exception e) { return "missing"; }
        try { g.scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(3000)); } catch (Exception ignore) { }
        if ("true".equals(g.getAttribute("aria-expanded"))) { settleMenu(3000); return ""; }
        try { g.click(new Locator.ClickOptions().setTimeout(5000)); } catch (Exception e) { return "no-expand"; }
        for (int i = 0; i < 20; i++) { if ("true".equals(group(name).getAttribute("aria-expanded"))) { settleMenu(3000); return ""; } page.waitForTimeout(250); }
        return "no-expand";
    }

    private String prepare(Locator link) {
        String why = "no check ran";
        for (int i = 0; i < 6; i++) {
            settleMenu(2000);
            try {
                link.evaluate("e => { let sc=e.parentElement; while(sc && !/(auto|scroll)/.test(getComputedStyle(sc).overflowY)) sc=sc.parentElement; if(sc){ const c=sc.getBoundingClientRect(), b=e.getBoundingClientRect(); sc.scrollTop += (b.top+b.height/2) - (c.top+c.height/2); } return ''; }");
                page.waitForTimeout(250);
                Object v = link.evaluate("e => { const b=e.getBoundingClientRect(); const cx=b.left+b.width/2, cy=b.top+b.height/2; const t=document.elementFromPoint(cx,cy); const st=getComputedStyle(e); const p=[];"
                        + " if(b.width<=0||b.height<=0) p.push('the item has no size'); if(b.top<0||b.bottom>innerHeight) p.push('the item is outside the window'); if(st.pointerEvents==='none') p.push('the item is disabled');"
                        + " if(!t) p.push('nothing is at the centre of the item'); else if(t!==e && !e.contains(t)) p.push('another element covers the item: '+t.tagName); return p.join('; '); }");
                why = v == null ? "" : v.toString();
                if (why.isEmpty()) return "";
            } catch (Exception e) { why = "the item changed while it was being checked: " + firstLine(e); }
            page.waitForTimeout(400);
        }
        return why;
    }

    private Locator menuLink() {
        Locator byRoute = aside().locator("a[href$='" + ROUTE + "']");
        return byRoute.first();
    }

    private String pageHeading() {
        try { Object r = page.evaluate("() => { const h=document.querySelector('main h1, main h2'); return h? h.innerText.trim() : ''; }"); return r == null ? "" : r.toString(); } catch (Exception e) { return ""; }
    }

    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", ""); }
    private static boolean atRoute(String url, String route) { return url.replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith(route); }

    /** Drawer -> Ancillary Services -> Kitchen & Menu -> the link for this route (normal click only), then checks the address and the heading. */
    public NavResult navigate() {
        NavResult n = new NavResult();
        int[] ev = evidenceMark();
        try {
            if (!ensureDrawerOpen()) { n.problem = "The side menu could not be opened"; n.kind = "Side menu"; return finish(n, ev); }
            if (!expand(MENU_GROUP_1).isEmpty()) { n.problem = "'" + MENU_GROUP_1 + "' is missing from the menu or did not expand"; n.kind = "Ancillary Services menu"; return finish(n, ev); }
            if (!expand(MENU_GROUP_2).isEmpty()) { n.problem = "'" + MENU_GROUP_2 + "' is missing from the menu or did not expand"; n.kind = "Kitchen & Menu submenu"; return finish(n, ev); }
            Locator link = menuLink();
            try { link.waitFor(new Locator.WaitForOptions().setTimeout(6000)); } catch (Exception e) { n.problem = "No menu item leads to " + ROUTE; n.kind = "Menu item missing"; return finish(n, ev); }
            try { n.menuLabel = link.innerText().replaceAll("\\s+", " ").trim(); } catch (Exception ignore) { }
            String notReady = prepare(link);
            if (!notReady.isEmpty()) { n.problem = "The menu item was not ready to click: " + notReady; n.kind = "Menu item not clickable"; return finish(n, ev); }
            try { link.click(new Locator.ClickOptions().setTimeout(8000)); } catch (Exception e) { n.problem = "Click error: " + firstLine(e); n.kind = "Menu item not clickable"; return finish(n, ev); }
            try { page.waitForURL(u -> atRoute(u, ROUTE), new Page.WaitForURLOptions().setTimeout(15000)); } catch (Exception e) { /* checked below */ }
            n.actualUrl = currentScreen();
            if (!atRoute(n.actualUrl, ROUTE)) { n.problem = "The click ended on " + n.actualUrl + " instead of " + ROUTE; n.kind = "Wrong screen"; return finish(n, ev); }
            waitForList(20000);
            n.actualHeading = pageHeading();
            if (!n.actualHeading.toLowerCase(Locale.ROOT).contains("dietitian unavailability")) { n.problem = "Heading is '" + n.actualHeading + "'"; n.kind = "Wrong heading"; return finish(n, ev); }
            n.loaded = true;
        } catch (Exception e) { n.problem = "Unexpected error: " + firstLine(e); n.kind = "Automation error"; }
        return finish(n, ev);
    }

    private NavResult finish(NavResult n, int[] ev) {
        if (n.actualUrl.isEmpty()) n.actualUrl = currentScreen();
        if (n.actualHeading.isEmpty()) n.actualHeading = pageHeading();
        n.consoleErrors = consoleSince(ev); n.apiFailures = apiSince(ev);
        return n;
    }

    /** Waits until the list grid has its header and either rows or the empty message, and no loading indicator is showing. */
    public boolean waitForList(int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                Object r = page.evaluate("() => { if(!document.querySelector('main [role=columnheader]')) return false; const busy=[...document.querySelectorAll('[role=progressbar],[aria-busy=true],[class*=spinner],[class*=loader]')].some(e=>{const b=e.getBoundingClientRect();return b.width>0&&b.height>0;}); if(busy) return false; return document.querySelectorAll('main [role=row] [role=gridcell]').length>0 || /No Records Found/i.test(document.body.innerText); }");
                if (Boolean.TRUE.equals(r)) return true;
            } catch (Exception ignore) { }
            page.waitForTimeout(300);
        }
        return false;
    }

    // ---- list ----------------------------------------------------------------------------------------

    public boolean onList() { return atRoute(page.url(), ROUTE); }
    public boolean onForm() { return page.url().replaceAll("[?#].*$", "").contains(ROUTE + "/"); }
    public String heading() { return pageHeading(); }
    public String description() { try { Object r = page.evaluate("() => { const h=document.querySelector('main h1, main h2'); const p=h&&h.parentElement&&h.parentElement.querySelector('p'); return p?p.innerText.trim():''; }"); return r == null ? "" : r.toString(); } catch (Exception e) { return ""; } }
    public boolean buttonShown(String name) { return visible(main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true))); }
    public boolean buttonEnabled(String name) { try { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true)).first().isEnabled(); } catch (Exception e) { return false; } }
    public boolean fieldShown(String id) { return visible(page.locator("#" + id)); }

    public List<String> columns() { return texts("() => [...document.querySelectorAll('main [role=columnheader]')].map(c=>c.innerText.trim()).filter(x=>x)"); }
    public List<String> gridRows() { return texts("() => [...document.querySelectorAll('main [role=row]')].filter(r=>r.querySelector('[role=gridcell]')).map(r=>[...r.querySelectorAll('[role=gridcell]')].map(c=>c.innerText.trim()).join(' | '))"); }
    public int rowCount() { return gridRows().size(); }
    public boolean emptyMessageShown() { try { return Boolean.TRUE.equals(page.evaluate("() => /No Records Found/i.test(document.querySelector('main').innerText)")); } catch (Exception e) { return false; } }

    /** Value of a summary tile (for example "Records" or "Active"): the number next to its label in the page header area. */
    public int tile(String label) {
        try {
            Object r = page.evaluate("l => { const t=document.querySelector('main').innerText.replace(/\\s+/g,' '); const m=t.match(new RegExp(l+'\\\\s+(\\\\d+)')); return m? parseInt(m[1]) : -1; }", label);
            return r == null ? -1 : ((Number) r).intValue();
        } catch (Exception e) { return -1; }
    }

    public String pager() { try { Object r = page.evaluate("() => { const m=document.querySelector('main').innerText.replace(/\\s+/g,' ').match(/\\d+ to \\d+ of \\d+/); return m?m[0]:''; }"); return r == null ? "" : r.toString(); } catch (Exception e) { return ""; } }

    @SuppressWarnings("unchecked")
    private List<String> texts(String js) {
        List<String> out = new ArrayList<>();
        try { Object r = page.evaluate(js); if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o)); } catch (Exception ignore) { }
        return out;
    }

    public String selectedText(String id) { try { Object r = page.evaluate("id => { const s=document.getElementById(id); return s&&s.selectedOptions[0]?s.selectedOptions[0].text.trim():''; }", id); return r == null ? "" : r.toString(); } catch (Exception e) { return ""; } }
    public boolean isDisabled(String id) { try { return page.locator("#" + id).first().isDisabled(); } catch (Exception e) { return false; } }
    public String value(String id) { try { return page.locator("#" + id).inputValue(); } catch (Exception e) { return ""; } }

    /** Types into the list's "Search the list" box and waits for the grid to settle. */
    public boolean filterList(String text) {
        try { Locator q = main().locator("input[type=search], input[aria-label='Search the list']").first(); q.fill(text, new Locator.FillOptions().setTimeout(5000)); page.waitForTimeout(900); return true; }
        catch (Exception e) { System.out.println("DietitianUnavailabilityPage.filterList: " + firstLine(e)); return false; }
    }

    public boolean openAdd() { return openForm(main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add").setExact(true)).first(), ROUTE + "/new"); }

    /** Clicks Edit on the first row that contains the text (opens the form; nothing is changed). */
    public boolean openEdit(String rowText) {
        Locator row = main().locator("[role=row]").filter(new Locator.FilterOptions().setHasText(rowText)).first();
        return openForm(row.locator("button[title='Edit']").first(), ROUTE + "/");
    }

    private boolean openForm(Locator button, String urlPart) {
        try { button.click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { System.out.println("DietitianUnavailabilityPage.openForm: " + firstLine(e)); return false; }
        for (int i = 0; i < 30; i++) {
            if (page.url().replaceAll("[?#].*$", "").contains(urlPart) && visible(page.locator("#duDiet"))) { page.waitForTimeout(700); return true; }
            page.waitForTimeout(300);
        }
        return false;
    }

    public boolean back() {
        try { main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Back").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { return false; }
        for (int i = 0; i < 30; i++) { if (onList() && waitForList(1000)) return true; page.waitForTimeout(300); }
        return onList();
    }

    // ---- form ----------------------------------------------------------------------------------------

    /** Labels marked required: the app draws the star with CSS on label.req, so it is not part of the label's text. */
    public List<String> requiredLabels() { return texts("() => [...document.querySelectorAll('main label.req')].map(l=>l.innerText.replace(/\\s+/g,' ').replace(/\\s*\\*$/,'').trim())"); }

    @SuppressWarnings("unchecked")
    public List<String> realOptions(String id) {
        List<String> out = new ArrayList<>();
        try { Object r = page.evaluate("id => { const s=document.getElementById(id); if(!s) return []; return [...s.options].map(o=>o.text.trim()).filter(t=>t && !/^select$/i.test(t)); }", id); if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o)); } catch (Exception ignore) { }
        return out;
    }

    public boolean choose(String id, String optionText) {
        try { page.locator("#" + id).selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(optionText), new Locator.SelectOptionOptions().setTimeout(6000)); page.waitForTimeout(400); return true; }
        catch (Exception e) { System.out.println("DietitianUnavailabilityPage.choose(" + id + "): " + firstLine(e)); return false; }
    }

    public boolean setTime(String id, String hhmm) {
        try { page.locator("#" + id).fill(hhmm, new Locator.FillOptions().setTimeout(5000)); page.keyboard().press("Tab"); page.waitForTimeout(250); return true; }
        catch (Exception e) { System.out.println("DietitianUnavailabilityPage.setTime(" + id + "): " + firstLine(e)); return false; }
    }

    /** Days the open calendar offers (past days are disabled), as day numbers in the shown month. */
    public List<String> pickableDays(String id) {
        try { page.locator("#" + id).click(new Locator.ClickOptions().setTimeout(5000)); page.waitForTimeout(500); } catch (Exception e) { return new ArrayList<>(); }
        List<String> d = texts("() => [...document.querySelectorAll('.p-datepicker-calendar td:not(.p-datepicker-other-month) span.p-datepicker-day:not(.p-disabled)')].map(s=>s.innerText.trim())");
        page.keyboard().press("Escape"); page.waitForTimeout(300);
        return d;
    }

    /** Opens the calendar of a date box and clicks the day with this number (must be an enabled day of the shown month). */
    public boolean pickDay(String id, String day) {
        try {
            page.locator("#" + id).click(new Locator.ClickOptions().setTimeout(5000));
            Locator d = page.locator(".p-datepicker-calendar td:not(.p-datepicker-other-month) span.p-datepicker-day:not(.p-disabled)").filter(new Locator.FilterOptions().setHasText(day));
            int n = d.count();
            for (int i = 0; i < n; i++) if (d.nth(i).innerText().trim().equals(day)) { d.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); page.waitForTimeout(400); return !value(id).isBlank(); }
            return false;
        } catch (Exception e) { System.out.println("DietitianUnavailabilityPage.pickDay(" + id + "): " + firstLine(e)); return false; }
    }

    public List<String> detailRows() { return texts("() => [...document.querySelectorAll('main table tbody tr')].map(r=>r.innerText.replace(/\\s+/g,' ').trim()).filter(t=>t && !/No unavailability records/i.test(t))"); }
    public boolean noDetailsMessage() { try { return Boolean.TRUE.equals(page.evaluate("() => /No unavailability records added/i.test(document.querySelector('main').innerText)")); } catch (Exception e) { return false; } }

    /** Presses a button on the form by its exact name (or the icon button by its title) and returns the message shown, if any. */
    public String press(String name, int toastMs) {
        waitNoToast();
        try {
            Locator b = main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
            if (b.count() == 0) b = main().locator("button[title='" + name + "']");
            b.first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { return "(button '" + name + "' could not be clicked: " + firstLine(e) + ")"; }
        return toast(toastMs);
    }

    public String toastKind() { return lastToastKind; }

    public String toast(int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                Object r = page.evaluate("() => { const e=[...document.querySelectorAll('[role=alert],[role=status],.toast,.p-toast')].filter(x=>x.innerText.trim()); if(!e.length) return ''; return e.map(x=>String(x.className)).join(' ').replace(/\\s+/g,' ') + '@@' + e.map(x=>x.innerText.trim().replace(/\\s+/g,' ')).join(' | '); }");
                if (r != null && !r.toString().isEmpty()) {
                    String[] kv = r.toString().split("@@", 2); String c = kv[0].toLowerCase(Locale.ROOT);
                    lastToastKind = c.contains("success") ? "success" : c.contains("error") ? "error" : c.contains("info") ? "info" : c;
                    return kv.length > 1 ? kv[1] : "";
                }
            } catch (Exception ignore) { }
            page.waitForTimeout(250);
        }
        lastToastKind = "";
        return "";
    }

    public void waitNoToast() {
        for (int i = 0; i < 30; i++) {
            try { if (!Boolean.TRUE.equals(page.evaluate("() => [...document.querySelectorAll('[role=alert],[role=status],.toast,.p-toast')].some(x=>x.innerText.trim())"))) return; } catch (Exception e) { return; }
            page.waitForTimeout(300);
        }
    }
}
