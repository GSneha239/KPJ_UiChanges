package com.kpj.pages.AncillaryServices_page.BloodBank_page;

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; <b>Blood Bank</b> - one Page Object for all ten screens of the redesigned nHIS UI, driven by a {@link Screen} description
 * (checked live on 22 Dec 2026). Every screen lives at {@code /ancillary/blood-bank/<name>}; the Add / New form at {@code .../<name>/new}.
 * All ten share the same shape: heading, filter boxes (ids such as {@code osFrom}), Search, tiles, export buttons, a grid and (for eight of them) an
 * Add / New button that opens a form with a Save and a Back button.
 *
 * <p>Replaces the old per-screen AngularJS page objects for the checks done here. Write safety: {@link #blockWrites()} aborts every non-GET call
 * to {@code /api/ancillary/**}, so clicking Save on an empty form cannot create anything. The session lives in memory, so screens are
 * reached through the side menu only.</p>
 */
public class BloodBankPage extends BasePage {

    public BloodBankPage(Page page) { super(page); }

    public static final String BASE_ROUTE = "/ancillary/blood-bank/";

    /** Description of one screen as seen live. */
    public static final class Screen {
        public final String slug, menuLabel, heading, addButton;
        public final String[] filterIds, tiles, columns, formIds, requiredLabels, extraButtons;
        public Screen(String slug, String menuLabel, String heading, String addButton, String[] filterIds, String[] tiles, String[] columns,
                      String[] formIds, String[] requiredLabels, String[] extraButtons) {
            this.slug = slug; this.menuLabel = menuLabel; this.heading = heading; this.addButton = addButton; this.filterIds = filterIds;
            this.tiles = tiles; this.columns = columns; this.formIds = formIds; this.requiredLabels = requiredLabels; this.extraButtons = extraButtons;
        }
        public String route() { return BASE_ROUTE + slug; }
    }

    private final List<String> writeCalls = new CopyOnWriteArrayList<>();
    private final List<String> blockedCalls = new CopyOnWriteArrayList<>();
    private final List<String> listCalls = new CopyOnWriteArrayList<>();
    private final List<String> consoleErrors = new CopyOnWriteArrayList<>();
    private final List<String> apiFailures = new CopyOnWriteArrayList<>();
    private volatile boolean blocking = false;

    private Locator main() { return page.locator("main").first(); }
    private static boolean visible(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }
    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }

    // ---- evidence -------------------------------------------------------------------

    public void watch() {
        page.onResponse((Response r) -> {
            Request q = r.request();
            String url = r.url();
            if (!url.toLowerCase(Locale.ROOT).contains("/api/") || url.contains("/notifications/")) return;
            String path = url.replaceAll("^https?://[^/]+", "");
            String line = q.method() + " " + r.status() + " " + path;
            if ("GET".equalsIgnoreCase(q.method())) {
                if (url.contains("/api/ancillary/")) listCalls.add(line);
                if (r.status() >= 400) apiFailures.add(line);
            } else if (!"OPTIONS".equalsIgnoreCase(q.method())) writeCalls.add(line);
        });
        page.onRequestFailed((Request q) -> {
            String url = q.url();
            if ("GET".equalsIgnoreCase(q.method()) && url.toLowerCase(Locale.ROOT).contains("/api/") && !url.contains("/notifications/"))
                apiFailures.add("GET FAILED " + url.replaceAll("^https?://[^/]+", "") + " (" + q.failure() + ")");
        });
        page.onConsoleMessage(m -> {
            if (!"error".equals(m.type())) return;
            String t = m.text() == null ? "" : m.text().replaceAll("\\s+", " ");
            if (t.toLowerCase(Locale.ROOT).contains("favicon")) return;
            consoleErrors.add((t.length() > 220 ? t.substring(0, 220) + "..." : t));
        });
        page.onPageError(e -> consoleErrors.add("Uncaught error: " + (e == null ? "" : e.replaceAll("\\s+", " ").substring(0, Math.min(220, e.replaceAll("\\s+", " ").length())))));
    }

    /** Position in the evidence lists: {console errors, failed requests}. */
    public int[] evidenceMark() { return new int[]{consoleErrors.size(), apiFailures.size()}; }
    public List<String> consoleSince(int[] m) { return new ArrayList<>(consoleErrors.subList(Math.min(m[0], consoleErrors.size()), consoleErrors.size())); }
    public List<String> apiSince(int[] m) { return new ArrayList<>(apiFailures.subList(Math.min(m[1], apiFailures.size()), apiFailures.size())); }

    public void blockWrites() {
        if (blocking) return;
        blocking = true;
        page.route("**/api/ancillary/**", route -> {
            if ("GET".equalsIgnoreCase(route.request().method())) route.resume();
            else { blockedCalls.add(route.request().method() + " " + route.request().url().replaceAll("^https?://[^/]+", "")); route.abort(); }
        });
    }

    public void allowWrites() {
        if (!blocking) return;
        blocking = false;
        try { page.unroute("**/api/ancillary/**"); } catch (Exception ignore) { }
    }

    public int mark() { return writeCalls.size() * 10000 + listCalls.size(); }
    public String writesSince(int m) { List<String> s = new ArrayList<>(writeCalls.subList(Math.min(m / 10000, writeCalls.size()), writeCalls.size())); return s.isEmpty() ? "none" : String.join("; ", s.subList(0, Math.min(4, s.size()))); }
    public int blockedCount() { return blockedCalls.size(); }
    public int listCallCount() { return listCalls.size(); }

    // ---- navigation -------------------------------------------------------------------

    private boolean urlIs(String route) { return page.url().replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith(route); }
    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", ""); }

    /** What happened while opening one screen through the menu. {@code problem} is empty when the screen opened as expected. */
    public static final class NavResult {
        public boolean ancillaryOpen = false, bloodBankOpen = false, selected = false, loaded = false;
        public String problem = "", kind = "", actualUrl = "", actualHeading = "", clickNote = "";
        public List<String> consoleErrors = new ArrayList<>(), apiFailures = new ArrayList<>();
        public boolean ok() { return problem.isEmpty() && loaded; }
    }

    /** Result of looking at a screen after it opened. */
    public static final class Health {
        public boolean blank, gridMissing, loadingStuck;
        public String denied = "", heading = "";
        public List<String> consoleErrors = new ArrayList<>(), apiFailures = new ArrayList<>();
        /** A problem that stops the screen being usable (as opposed to something worth a look). */
        public boolean blocking() { return blank || gridMissing || !denied.isEmpty(); }
        public boolean clean() { return !blank && !gridMissing && !loadingStuck && denied.isEmpty() && consoleErrors.isEmpty() && apiFailures.isEmpty(); }
    }

    private static final Pattern ANCILLARY = Pattern.compile("^\\s*Ancillary Services\\s*\\d*\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern BLOOD_BANK = Pattern.compile("^\\s*Blood Bank\\s*\\d*\\s*$", Pattern.CASE_INSENSITIVE);
    private static final String LOADING_JS = "() => [...document.querySelectorAll('[role=progressbar],[aria-busy=true],[class*=spinner],[class*=loader]')].some(e=>{const r=e.getBoundingClientRect(); const s=getComputedStyle(e); return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none'&&s.opacity!=='0';})";
    private static final String DENIED_RE = "access denied|not authori[sz]ed|forbidden|you do not have (permission|access)|something went wrong|unexpected error|page not found|internal server error";

    private Locator aside() { return page.locator("aside").first(); }

    private Locator group(Pattern label) { return aside().locator("button[aria-expanded]").filter(new Locator.FilterOptions().setHasText(label)).first(); }

    /**
     * The side menu has two states on a wide window: a 64 px icon rail ("shell-nav mini", group icons only, no sub-menu) and the full drawer ("shell-nav open",
     * about 250 px, with the tree). The first click on a group in the rail switches it to the full drawer and re-draws the whole menu, so the rail must never be
     * mistaken for an open drawer. Open means: class "open" and a wide aside.
     */
    private boolean drawerOpen() {
        try {
            Object r = page.evaluate("() => { const a=document.querySelector('aside'); if(!a) return false; const b=a.getBoundingClientRect(); return a.classList.contains('open') && !a.classList.contains('mini') && b.width>=200 && b.right>8 && b.left<window.innerWidth; }");
            return Boolean.TRUE.equals(r);
        } catch (Exception e) { return false; }
    }

    /** Waits until the menu has stopped moving: the drawer width and the height of the scrolling menu body are the same for several samples in a row. */
    private boolean settleMenu(int timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        String last = "";
        int same = 0;
        while (System.currentTimeMillis() < end) {
            String now;
            try { now = String.valueOf(page.evaluate("() => { const a=document.querySelector('aside'); if(!a) return 'none'; const b=a.querySelector('.np-body')||a; return Math.round(a.getBoundingClientRect().width)+'/'+b.scrollHeight+'/'+a.querySelectorAll('a').length+'/'+a.className; }")); }
            catch (Exception e) { now = "err"; }
            same = now.equals(last) ? same + 1 : 0;
            last = now;
            if (same >= 3) return true;
            page.waitForTimeout(150);
        }
        return false;
    }

    /** Opens the full drawer only when it is not already open (Toggle menu flips between the rail and the drawer), then waits for the animation to end. */
    private boolean ensureDrawerOpen() {
        for (int i = 0; i < 2 && !drawerOpen(); i++) {
            try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception e) { System.out.println("BloodBankPage: Toggle menu: " + firstLine(e)); }
            for (int w = 0; w < 24 && !drawerOpen(); w++) page.waitForTimeout(250);
        }
        settleMenu(4000);
        return drawerOpen();
    }

    /** Leftover text in the menu search box would filter the tree; clear it (housekeeping only: the search is never used to reach a screen). */
    private void clearStaleMenuSearch() {
        try {
            Locator q = aside().locator("input[placeholder='Search menu']").first();
            if (q.count() > 0 && !q.inputValue().isBlank()) {
                aside().locator("button[aria-label='Clear menu search']").first().click(new Locator.ClickOptions().setTimeout(4000));
                page.waitForTimeout(500);
            }
        } catch (Exception ignore) { }
    }

    /** Expands one menu group only if it is collapsed. Returns "" when open, otherwise the reason it is not ("missing" or "no-expand"). */
    private String expand(Pattern label) {
        Locator g = group(label);
        try { g.waitFor(new Locator.WaitForOptions().setTimeout(6000)); } catch (Exception e) { return "missing"; }
        try { g.scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(3000)); } catch (Exception ignore) { }
        if ("true".equals(g.getAttribute("aria-expanded"))) { settleMenu(3000); return ""; }
        try { g.click(new Locator.ClickOptions().setTimeout(5000)); } catch (Exception e) { return "no-expand"; }
        for (int i = 0; i < 20; i++) { if ("true".equals(group(label).getAttribute("aria-expanded"))) { settleMenu(3000); return ""; } page.waitForTimeout(250); }
        return "no-expand";
    }

    private static String compact(Exception e) {
        String m = String.valueOf(e.getMessage()).replaceAll("\\s+", " ").replace("Error {", "").trim();
        return m.length() > 1500 ? m.substring(0, 1500) + "..." : m;
    }

    /**
     * The visible menu link for a screen: the link (the clickable anchor, not its label span) inside the menu whose accessible name is exactly the label.
     * getByRole only returns elements that are really shown. NOTE: Java's Pattern.quote() must never be used for Playwright patterns - it produces \\Q..\\E,
     * which the browser's regex engine reads as the letters Q and E, so such a pattern matches nothing.
     */
    private Locator menuLink(Screen s) {
        Locator all = aside().getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(s.menuLabel).setExact(true));
        int n = all.count();
        if (n > 1) {
            for (int i = 0; i < n; i++) {
                String h = all.nth(i).getAttribute("href");
                if (h != null && h.replaceAll("/+$", "").endsWith(s.route())) return all.nth(i);
            }
        }
        if (n == 0) {   // fallback without regex: match the anchors by their exact visible text
            Locator anchors = aside().locator("a:visible");
            List<String> texts = anchors.allInnerTexts();
            for (int i = 0; i < texts.size(); i++) if (texts.get(i).replaceAll("\\s+", " ").trim().equalsIgnoreCase(s.menuLabel)) return anchors.nth(i);
        }
        return all.first();
    }

    /** True when the address (without query or #) ends with the route. Used instead of regex patterns for waiting on the address. */
    private static boolean atRoute(String url, String route) { return url.replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith(route); }

    /**
     * Makes the link ready for a normal click and checks it is ready: scrolls the menu's own scroll area so the item is in the middle of it, waits for the
     * menu to stop moving, then checks the item is inside the visible part of that area, is enabled, and is the element that receives a click at its centre.
     * Returns "" when ready, otherwise what is wrong.
     */
    private String prepare(Locator link) {
        String why = "no check ran";
        for (int i = 0; i < 6; i++) {
            settleMenu(2000);
            try {
                Object r = link.evaluate("e => { let sc=e.parentElement; while(sc && !/(auto|scroll)/.test(getComputedStyle(sc).overflowY)) sc=sc.parentElement;"
                        + " if(sc){ const c=sc.getBoundingClientRect(), b=e.getBoundingClientRect(); sc.scrollTop += (b.top+b.height/2) - (c.top+c.height/2); } "
                        + " return ''; }");
                page.waitForTimeout(250);
                Object v = link.evaluate("e => { const b=e.getBoundingClientRect(); let sc=e.parentElement; while(sc && !/(auto|scroll)/.test(getComputedStyle(sc).overflowY)) sc=sc.parentElement;"
                        + " const c=sc?sc.getBoundingClientRect():{top:0,bottom:innerHeight,left:0,right:innerWidth};"
                        + " const cx=b.left+b.width/2, cy=b.top+b.height/2; const t=document.elementFromPoint(cx,cy); const st=getComputedStyle(e);"
                        + " const problems=[]; if(b.width<=0||b.height<=0) problems.push('the item has no size');"
                        + " if(b.top<Math.max(c.top,0)-1||b.bottom>Math.min(c.bottom,innerHeight)+1) problems.push('the item is not fully inside the visible menu area (item '+Math.round(b.top)+'-'+Math.round(b.bottom)+', menu area '+Math.round(c.top)+'-'+Math.round(c.bottom)+', window height '+innerHeight+')');"
                        + " if(st.pointerEvents==='none'||e.getAttribute('aria-disabled')==='true') problems.push('the item is disabled (pointer-events '+st.pointerEvents+', aria-disabled '+e.getAttribute('aria-disabled')+')');"
                        + " if(!t) problems.push('nothing is at the centre of the item (outside the window)'); else if(t!==e && !e.contains(t)) problems.push('another element covers the item: '+t.tagName+'.'+String(t.className).slice(0,40)+' \\''+(t.textContent||'').trim().slice(0,30)+'\\'');"
                        + " return problems.join('; '); }");
                why = v == null ? "" : v.toString();
                if (why.isEmpty()) return "";
            } catch (Exception e) { why = "the item changed while it was being checked: " + compact(e); }
            page.waitForTimeout(400);
        }
        return why;
    }

    /** What the menu looks like when a click fails: drawer state and size, item position, expanded groups. */
    private String diagnose(Locator link) {
        try {
            Object r = page.evaluate("() => { const a=document.querySelector('aside'); if(!a) return 'no menu'; const b=a.getBoundingClientRect(); const body=a.querySelector('.np-body');"
                    + " return 'menu class ['+a.className+'] width '+Math.round(b.width)+', window '+innerWidth+'x'+innerHeight+', menu scroll '+(body?Math.round(body.scrollTop)+'/'+body.clientHeight+'/'+body.scrollHeight:'n/a')"
                    + " +', expanded groups: '+[...a.querySelectorAll('button[aria-expanded=true]')].map(x=>x.textContent.trim().replace(/\\d+$/,'')).join(' > '); }");
            return String.valueOf(r);
        } catch (Exception ex) { return "no diagnosis: " + compact(ex); }
    }

    /**
     * A normal Playwright click, after the item has been made ready and checked (see {@link #prepare}). No script click and no forced click is ever used:
     * when the click does not work the complete error and the diagnosis are returned. Returns null when clicked.
     */
    private String clickMenuItem(Locator link) {
        String notReady = prepare(link);
        if (!notReady.isEmpty()) return "The item was not ready to click: " + notReady + ". " + diagnose(link);
        try { link.click(new Locator.ClickOptions().setTimeout(8000)); return null; }
        catch (Exception e) { return "Click error: " + compact(e) + " | " + diagnose(link); }
    }

    private String pageHeading() {
        try { Object r = page.evaluate("() => { const h=document.querySelector('main h1, main h2'); return h? h.innerText.trim() : ''; }"); return r == null ? "" : r.toString(); }
        catch (Exception e) { return ""; }
    }

    private static int loadTimeoutMs() {
        try { return Integer.parseInt(System.getProperty("bloodbank.loadTimeout", "20000")); } catch (Exception e) { return 20000; }
    }

    /**
     * Real menu navigation: side drawer (opened if closed) -&gt; Ancillary Services (expanded if collapsed) -&gt; Blood Bank (expanded if collapsed) -&gt;
     * the screen's link, picked by its visible label. Menu search and typed addresses are not used. Afterwards the address and the heading are checked, and every
     * way the opening can go wrong is named in {@code problem}, with the console errors and failed requests seen meanwhile.
     */
    public NavResult navigate(Screen s) {
        NavResult n = new NavResult();
        int[] ev = evidenceMark();
        String before = currentScreen();
        try {
            if (!ensureDrawerOpen()) { n.problem = "The side menu could not be opened"; n.kind = "Side menu"; return finish(n, ev); }
            clearStaleMenuSearch();
            String a = expand(ANCILLARY);
            if (!a.isEmpty()) { n.problem = "missing".equals(a) ? "The Ancillary Services menu is not shown" : "The Ancillary Services menu did not expand when clicked"; n.kind = "Ancillary Services menu"; return finish(n, ev); }
            n.ancillaryOpen = true;
            String b = expand(BLOOD_BANK);
            if (!b.isEmpty()) { n.problem = "missing".equals(b) ? "Blood Bank is not listed under Ancillary Services" : "The Blood Bank submenu did not expand when clicked"; n.kind = "Blood Bank submenu"; return finish(n, ev); }
            n.bloodBankOpen = true;
            Locator link = menuLink(s);
            try { link.waitFor(new Locator.WaitForOptions().setTimeout(6000)); }
            catch (Exception e) { n.problem = "The menu item '" + s.menuLabel + "' is missing from the Blood Bank submenu. Playwright error: " + compact(e) + " | " + diagnose(link); n.kind = "Menu item missing"; return finish(n, ev); }
            String href = link.getAttribute("href");
            String clickError = clickMenuItem(link);
            if (clickError == null) n.selected = true;
            else { n.problem = "The menu item '" + s.menuLabel + "' could not be clicked. " + clickError; n.kind = "Menu item not clickable"; return finish(n, ev); }
            if (href != null && !href.replaceAll("/+$", "").endsWith(s.route())) n.problem = "The menu item opens " + href + " instead of the expected " + s.route();
            boolean urlOk = false;
            try { page.waitForURL(u -> atRoute(u, s.route()), new Page.WaitForURLOptions().setTimeout(loadTimeoutMs())); urlOk = true; } catch (Exception ignore) { }
            if (!urlOk) {
                n.kind = "Wrong screen";
                if (n.problem.isEmpty()) n.problem = currentScreen().equals(before) ? "The click did not open the screen; the page stayed on the previous screen" : "The click opened a different screen than expected";
                return finish(n, ev);
            }
            try { main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(s.heading)).first().waitFor(new Locator.WaitForOptions().setTimeout(loadTimeoutMs())); n.loaded = true; }
            catch (Exception e) {
                n.kind = "Wrong heading";
                String h = pageHeading();
                n.problem = h.isEmpty() ? "The address is right but no page heading appeared (blank or incomplete screen)" : "The page heading is '" + h + "' instead of '" + s.heading + "'";
                return finish(n, ev);
            }
            waitForAngular(700);
            if (!n.problem.isEmpty()) n.kind = "Menu link";
            return finish(n, ev);
        } catch (Exception e) {
            n.problem = "Unexpected error while opening the screen: " + firstLine(e); n.kind = "Unexpected";
            return finish(n, ev);
        }
    }

    private NavResult finish(NavResult n, int[] ev) {
        n.actualUrl = currentScreen();
        n.actualHeading = pageHeading();
        n.consoleErrors = consoleSince(ev);
        n.apiFailures = apiSince(ev);
        return n;
    }

    /** Looks at a screen that has opened: blank, error/denied text, loading indicator that never goes, grid that did not render. Empty grids are fine. */
    public Health inspect(Screen s, int[] since) {
        Health h = new Health();
        h.heading = pageHeading();
        long end = System.currentTimeMillis() + loadTimeoutMs();
        boolean busy = true;
        while (busy && System.currentTimeMillis() < end) {
            try { busy = Boolean.TRUE.equals(page.evaluate(LOADING_JS)); } catch (Exception e) { busy = false; }
            if (busy) page.waitForTimeout(400);
        }
        h.loadingStuck = busy;
        String text = "";
        try { text = main().innerText().trim(); } catch (Exception ignore) { }
        h.blank = text.length() < 25;
        Matcher m = Pattern.compile(DENIED_RE, Pattern.CASE_INSENSITIVE).matcher(text);
        if (m.find()) h.denied = m.group();
        if (s.columns.length > 0) {
            long gEnd = System.currentTimeMillis() + 10000;
            while (columns().isEmpty() && System.currentTimeMillis() < gEnd) page.waitForTimeout(400);
            h.gridMissing = columns().isEmpty();
        }
        h.consoleErrors = consoleSince(since);
        h.apiFailures = apiSince(since);
        return h;
    }

    public boolean waitForList(Screen s, int timeoutMs) {
        try {
            page.waitForURL(u -> atRoute(u, s.route()), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(s.heading)).first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(700);
            return true;
        } catch (Exception e) { return false; }
    }

    public boolean onList(Screen s) { return urlIs(s.route()) && visible(main()); }
    public boolean onForm(Screen s) { return page.url().replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith(s.route() + "/new") && visible(main()); }

    // ---- reading the screen -----------------------------------------------------------------

    public String heading(String name) {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(name)).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    /** The line under the heading ("" when none). */
    public String description() {
        try { Object r = page.evaluate("() => { const m=document.querySelector('main'); const h=m.querySelector('h1,h2'); const n=h&&h.parentElement? [...h.parentElement.children].map(x=>x.innerText.trim()).filter(x=>x) : []; return n.length>1? n[1] : ''; }"); return r == null ? "" : r.toString(); }
        catch (Exception e) { return ""; }
    }

    public boolean buttonShown(String name) { return visible(main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true))); }
    public boolean tabShown(String name) { return visible(main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(name))); }
    public boolean fieldShown(String id) { return visible(page.locator("#" + id)); }

    public List<String> missingFields(String[] ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) if (page.locator("#" + id).count() == 0) out.add(id);
        return out;
    }

    public List<String> missingButtons(String[] names) {
        List<String> out = new ArrayList<>();
        for (String n : names) if (!buttonShown(n) && !tabShown(n)) out.add(n);
        return out;
    }

    public String tile(String label) {
        try { Matcher m = Pattern.compile(Pattern.quote(label) + "\\s*\\n\\s*([\\d.,]+)").matcher(main().innerText()); return m.find() ? m.group(1) : ""; } catch (Exception e) { return ""; }
    }

    public List<String> missingTiles(String[] labels) {
        List<String> out = new ArrayList<>();
        for (String l : labels) if (tile(l).isEmpty()) out.add(l);
        return out;
    }

    public List<String> columns() {
        List<String> out = new ArrayList<>();
        try { for (String t : main().locator("[role=columnheader]").allInnerTexts()) if (!t.isBlank()) out.add(t.trim()); } catch (Exception ignore) { }
        return out;
    }

    public int rowCount() {
        try { return ((Number) page.evaluate("() => [...document.querySelectorAll('main [role=row]')].filter(r=>r.querySelector('[role=gridcell]')).length")).intValue(); } catch (Exception e) { return -1; }
    }

    public boolean emptyMessageShown() { return visible(main().getByText("No Records Found!")); }

    public boolean setFilter(String id, String value) {
        try { Locator l = page.locator("#" + id); l.fill(value, new Locator.FillOptions().setTimeout(5000)); page.keyboard().press("Escape"); return true; } catch (Exception e) { return false; }
    }

    public String filterValue(String id) { try { return page.locator("#" + id).inputValue(); } catch (Exception e) { return ""; } }

    /** Click Search and return the first screen-specific list call it caused, "" if none within 10 s. */
    public String search() {
        int before = listCalls.size();
        try { main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { return ""; }
        for (int i = 0; i < 40 && listCalls.size() == before; i++) page.waitForTimeout(250);
        page.waitForTimeout(700);
        return listCalls.size() > before ? listCalls.get(listCalls.size() - 1) : "";
    }

    // ---- Add / New form ---------------------------------------------------------------------------

    public boolean openForm(Screen s) {
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(s.addButton).setExact(true)).first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForURL(u -> u.replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith("/new"), new Page.WaitForURLOptions().setTimeout(15000));
            waitForAngular(900);
        } catch (Exception e) { System.out.println("BloodBankPage.openForm(" + s.slug + "): " + firstLine(e)); }
        return onForm(s);
    }

    public boolean back(Screen s) {
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Back").setExact(true)).last().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForURL(u -> atRoute(u, s.route()), new Page.WaitForURLOptions().setTimeout(10000));
        } catch (Exception e) { System.out.println("BloodBankPage.back(" + s.slug + "): " + firstLine(e)); }
        return onList(s);
    }

    /** Labels on the form that end with a star (required fields), text without the star. */
    @SuppressWarnings("unchecked")
    public List<String> requiredLabels() {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main label')].map(l=>l.innerText.trim().replace(/\\s+/g,' ')).filter(t=>/\\*$/.test(t)).map(t=>t.replace(/\\s*\\*$/,''))");
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception ignore) { }
        return out;
    }

    /** Ids of dropdowns on the form that offer no real option (only the "Select" prompt, or nothing). */
    @SuppressWarnings("unchecked")
    public List<String> emptyDropdowns() {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main select')].filter(s=>[...s.options].filter(o=>o.text.trim() && !/^(select|-select-|--select--)$/i.test(o.text.trim())).length===0).map(s=>s.id||s.getAttribute('aria-label')||'(select)')");
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception ignore) { }
        return out;
    }

    /** Click Save with every write aborted. Returns {writeAttempted, stayedOnForm, message}. */
    public Object[] saveBlocked(Screen s) {
        blockWrites();
        int before = blockedCalls.size();
        try { main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Save").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { return new Object[]{false, onForm(s), "(Save not clickable: " + firstLine(e) + ")"}; }
        page.waitForTimeout(1200);
        String msg = toast(2500);
        String inline = "";
        try { Object r = page.evaluate("() => [...document.querySelectorAll('main [role=alert], main .error, main [class*=invalid], main [class*=error], main .text-danger')].map(x=>x.innerText.trim()).filter(x=>x).join(' | ')"); inline = r == null ? "" : r.toString(); } catch (Exception ignore) { }
        String all = (msg + (inline.isEmpty() ? "" : (msg.isEmpty() ? "" : " | ") + inline)).trim();
        return new Object[]{blockedCalls.size() > before, onForm(s), all};
    }

    private volatile String lastToastKind = "";

    /** Text of the message currently shown (error / success / info toast), waiting up to ms for one to appear. Also remembers its kind. */
    public String toast(int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                Object r = page.evaluate("() => { const e=[...document.querySelectorAll('[role=alert],[role=status],.toast,.p-toast')].filter(x=>x.innerText.trim()); if(!e.length) return ''; return e.map(x=>String(x.className)).join(' ').replace(/\\s+/g,' ') + '@@' + e.map(x=>x.innerText.trim().replace(/\\s+/g,' ')).join(' | '); }");
                if (r != null && !r.toString().isEmpty()) {
                    String[] kv = r.toString().split("@@", 2);
                    lastToastKind = kv[0].toLowerCase(Locale.ROOT).contains("success") ? "success" : (kv[0].toLowerCase(Locale.ROOT).contains("error") ? "error" : (kv[0].toLowerCase(Locale.ROOT).contains("info") ? "info" : kv[0]));
                    return kv.length > 1 ? kv[1] : "";
                }
            } catch (Exception ignore) { }
            page.waitForTimeout(250);
        }
        lastToastKind = "";
        return "";
    }

    public String toastKind() { return lastToastKind; }

    /** Waits for any message on screen to go away (so the next message read is the one the next click causes). */
    public void waitNoToast() {
        for (int i = 0; i < 30; i++) {
            try { if (!Boolean.TRUE.equals(page.evaluate("() => [...document.querySelectorAll('[role=alert],[role=status],.toast,.p-toast')].some(x=>x.innerText.trim())"))) return; } catch (Exception e) { return; }
            page.waitForTimeout(300);
        }
    }

    public void scrollToBottom() { try { page.evaluate("() => { const m=document.querySelector('main'); [m, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=e.scrollHeight; }); }"); page.waitForTimeout(400); } catch (Exception ignore) { } }
    public void scrollToTop() { try { page.evaluate("() => { const m=document.querySelector('main'); [m, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=0; }); }"); page.waitForTimeout(300); } catch (Exception ignore) { } }

    // ---- form helpers (functional tests) ---------------------------------------------------------------------------------

    /** Labels marked required on the open form. The app marks them with the CSS class "req" (a star drawn by CSS, so it is not in the label's text). */
    @SuppressWarnings("unchecked")
    public List<String> requiredFormLabels() {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main label.req')].map(l=>l.innerText.replace(/\\s+/g,' ').replace(/\\s*\\*$/,'').trim())");
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception ignore) { }
        return out;
    }

    /** The real options of a dropdown (not the "Select" prompt or blank rows). */
    @SuppressWarnings("unchecked")
    public List<String> realOptions(String id) {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("id => { const s=document.getElementById(id); if(!s) return []; return [...s.options].map(o=>o.text.trim()).filter(t=>t && !/^(select|-select-|--select--)$/i.test(t)); }", id);
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception ignore) { }
        return out;
    }

    public boolean fill(String id, String value) {
        try { page.locator("#" + id).fill(value, new Locator.FillOptions().setTimeout(6000)); return true; } catch (Exception e) { System.out.println("BloodBankPage.fill(" + id + "): " + firstLine(e)); return false; }
    }

    public boolean choose(String id, String optionText) {
        try { page.locator("#" + id).selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(optionText), new Locator.SelectOptionOptions().setTimeout(6000)); waitForAngular(300); return true; }
        catch (Exception e) { System.out.println("BloodBankPage.choose(" + id + "," + optionText + "): " + firstLine(e)); return false; }
    }

    /** Picks the first real option; returns its text or "" when the dropdown offers none. */
    public String chooseFirst(String id) {
        List<String> o = realOptions(id);
        if (o.isEmpty()) return "";
        return choose(id, o.get(0)) ? o.get(0) : "";
    }

    public String value(String id) {
        try { return page.locator("#" + id).inputValue(); } catch (Exception e) { return ""; }
    }

    /** Age in years box on Donor Registration: filling it sets the date of birth. */
    public boolean fillAgeYears(int years) {
        try { page.locator("input[aria-label='Age Years']").fill(String.valueOf(years), new Locator.FillOptions().setTimeout(6000)); page.keyboard().press("Tab"); waitForAngular(400); return true; } catch (Exception e) { return false; }
    }

    /** Date boxes are read-only calendar pickers: open the calendar and click today's date. */
    public boolean pickToday(String id) {
        try {
            page.locator("#" + id).click(new Locator.ClickOptions().setTimeout(5000));
            Locator today = page.locator(".p-datepicker-today > span:not(.p-disabled), td.p-datepicker-today span").first();
            today.waitFor(new Locator.WaitForOptions().setTimeout(5000));
            today.click(new Locator.ClickOptions().setTimeout(5000));
            return !value(id).isBlank();
        } catch (Exception e) { System.out.println("BloodBankPage.pickToday(" + id + "): " + firstLine(e)); return false; }
    }

    /** Presses a button (exact name) on the form or in an open dialog and returns the message the screen shows. */
    public String press(String button, int toastMs) {
        waitNoToast();
        try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(button).setExact(true)).last().click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { return "(button '" + button + "' could not be clicked: " + firstLine(e) + ")"; }
        return toast(toastMs);
    }

    public boolean dialogOpen() { return visible(page.locator("[role=dialog], .p-dialog")); }

    public void closeDialog() {
        try {
            Locator close = page.locator("[role=dialog] button, .p-dialog button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Close\\s*$", Pattern.CASE_INSENSITIVE)));
            if (close.count() > 0) { close.first().click(new Locator.ClickOptions().setTimeout(4000)); page.waitForTimeout(400); }
        } catch (Exception ignore) { }
    }

    // ---- grid helpers ----------------------------------------------------------------------------------------------------

    /** Text of every data row in the list grid. */
    @SuppressWarnings("unchecked")
    public List<String> gridRows() {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main [role=row]')].filter(r=>r.querySelector('[role=gridcell]')).map(r=>[...r.querySelectorAll('[role=gridcell]')].map(c=>c.innerText.trim()).join(' | '))");
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception ignore) { }
        return out;
    }

    /** Types into the list's own "Search the list" box (filters rows already loaded) and waits for the grid to settle. */
    public boolean filterList(String text) {
        try {
            Locator q = main().locator("input[type=search]").first();
            q.fill(text, new Locator.FillOptions().setTimeout(5000));
            page.waitForTimeout(800);
            return true;
        } catch (Exception e) { return false; }
    }

    /** Clicks the Edit action in the first row that contains the text. */
    public boolean editRow(String rowText) {
        try {
            Locator row = main().locator("[role=row]").filter(new Locator.FilterOptions().setHasText(rowText)).first();
            Locator edit = row.locator("button[aria-label*='Edit' i], button[title*='Edit' i], a[aria-label*='Edit' i], [role=gridcell] button").first();
            edit.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(1200);
            waitForAngular(600);
            return true;
        } catch (Exception e) { System.out.println("BloodBankPage.editRow: " + firstLine(e)); return false; }
    }
}
