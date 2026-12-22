package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Configuration Health</b> ({@code /config/health}; the menu calls it "Configuration Health",
 * the screen heading is the same) - Page Object for the redesigned nHIS UI.
 *
 * <p>Built from the live screen. It is a <b>read-only report</b>: it has no text boxes, dropdowns, tick boxes, grid or Save.
 * What it holds:</p>
 * <ul>
 *   <li>Heading "Configuration Health", a one-line description and a <b>Re-check</b> button (runs the checks again).</li>
 *   <li>Four summary tiles: <i>Errors</i>, <i>Warnings</i>, <i>Passed</i>, <i>Checked on screen</i>.</li>
 *   <li>A "Group by" pair of buttons: <b>By area</b> (default) and <b>By affected screen</b>, and the switch
 *       <b>Show passed and screen-only checks</b> (off by default: only errors and warnings are listed).</li>
 *   <li>Groups (one card each: an area or a screen name, with a badge such as "1 error" / "2 warnings"). Each finding shows an
 *       icon (Error / Warning / passed), a message, an explanation (errors and warnings only), "Fix in: ...", "Affects: ..." (by
 *       area) or "Area: ..." (by screen), "Rule NNNN" and a <b>How to fix</b> link to the knowledge base (opens another site).</li>
 * </ul>
 * <p>The session lives in memory, so the page is never reloaded or opened by a typed address: it is reached through the side menu.</p>
 */
public class HealthConfigurationPage extends BasePage {

    public HealthConfigurationPage(Page page) { super(page); }

    public static final String ROUTE = "/config/health";
    public static final String HEADING = "Configuration Health";
    public static final String BY_AREA = "By area";
    public static final String BY_SCREEN = "By affected screen";
    public static final String SWITCH = "Show passed and screen-only checks";

    /** One finding: group, status (Error / Warning / passed), message, explanation, fix-in, affects-or-area, rule, link. */
    public static final class Finding {
        public String group = "", status = "", message = "", detail = "", fixIn = "", context = "", rule = "", link = "", linkTarget = "";
        public boolean isError() { return status.toLowerCase(Locale.ROOT).startsWith("error"); }
        public boolean isWarning() { return status.toLowerCase(Locale.ROOT).startsWith("warn"); }
        public boolean isPassed() { return !isError() && !isWarning(); }
    }

    private final List<String> writeCalls = new CopyOnWriteArrayList<>();
    private final List<String> readCalls = new CopyOnWriteArrayList<>();

    private Locator main() { return page.locator("main").first(); }

    private static boolean visible(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }
    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }

    // ---- evidence -------------------------------------------------------------

    /** Record every API request the screen sends: writes (not GET) and reads, with the status the server answered. */
    public void watch() {
        page.onResponse((Response r) -> {
            Request q = r.request();
            if (!r.url().toLowerCase(Locale.ROOT).contains("/api/")) return;
            String line = q.method() + " " + r.status() + " " + r.url().replaceAll("^https?://[^/]+", "").replaceAll("\\?.*$", "");
            if ("GET".equalsIgnoreCase(q.method())) readCalls.add(line);
            else if (!"OPTIONS".equalsIgnoreCase(q.method())) writeCalls.add(line);
        });
    }

    public int mark() { return writeCalls.size() * 10000 + readCalls.size(); }
    public String writesSince(int mark) { return slice(writeCalls, mark / 10000); }
    public String readsSince(int mark) { return slice(readCalls, mark % 10000); }

    private static String slice(List<String> l, int from) {
        List<String> s = new ArrayList<>(l.subList(Math.min(from, l.size()), l.size()));
        return s.isEmpty() ? "none" : String.join("; ", s.subList(0, Math.min(5, s.size())));
    }

    // ---- navigation -------------------------------------------------------------

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Configuration Health. */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onScreen(); attempt++) {
            Locator link = page.locator("a[href='" + ROUTE + "']");
            if (!visible(link)) {
                Locator group = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("System Configuration").setExact(true));
                if (!visible(group)) {
                    try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); }
                    catch (Exception ignore) { }
                    waitForAngular(600);
                }
                try { group.first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                waitForAngular(600);
            }
            try { link.first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception e) { System.out.println("HealthConfigurationPage.navigateViaMenu: " + firstLine(e)); }
            waitForLoaded(30000);
        }
        return onScreen();
    }

    /** Wait for the heading, the Re-check button and the summary tiles to be filled in. */
    public boolean waitForLoaded(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/health/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            recheckButton().first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            page.waitForFunction("() => /\\d+\\s*Errors/i.test(document.querySelector('main')?.innerText || '')", null, new Page.WaitForFunctionOptions().setTimeout(timeoutMs));
            waitForAngular(500);
            return true;
        } catch (Exception e) { System.out.println("HealthConfigurationPage.waitForLoaded: " + firstLine(e)); return false; }
    }

    public boolean onScreen() { return page.url().matches(".*/config/health/?(\\?.*)?(#.*)?$") && visible(main()); }
    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", ""); }

    // ---- header -------------------------------------------------------------------

    public String heading() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public String description() {
        try { return main().getByText(Pattern.compile("^\\s*Setup checks for this hospital.*")).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    private Locator recheckButton() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Re-check")); }
    public boolean recheckShown() { return visible(recheckButton()); }
    public boolean recheckEnabled() { try { return recheckButton().first().isEnabled(); } catch (Exception e) { return false; } }

    /** Click Re-check and wait until the screen has settled again. Returns false if it could not be clicked. */
    public boolean recheck() {
        try {
            recheckButton().first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(600);
            for (int i = 0; i < 40 && !recheckEnabled(); i++) page.waitForTimeout(300);
            waitForLoaded(30000);
            return true;
        } catch (Exception e) { System.out.println("HealthConfigurationPage.recheck: " + firstLine(e)); return false; }
    }

    // ---- summary tiles --------------------------------------------------------------

    /** Tile values by label ("Errors", "Warnings", "Passed", "Checked on screen"); -1 if a tile is missing. */
    public Map<String, Integer> tiles() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String l : new String[]{"Errors", "Warnings", "Passed", "Checked on screen"}) out.put(l, -1);
        try {
            String t = main().innerText();
            for (String l : out.keySet()) {
                Matcher m = Pattern.compile("(\\d+)\\s*\\n?\\s*" + Pattern.quote(l)).matcher(t);
                if (m.find()) out.put(l, Integer.parseInt(m.group(1)));
            }
        } catch (Exception ignore) { }
        return out;
    }

    // ---- group by + switch -------------------------------------------------------------

    private Locator groupButton(String name) {
        return main().getByRole(AriaRole.GROUP, new Locator.GetByRoleOptions().setName("Group by")).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name));
    }

    public boolean groupButtonShown(String name) { return visible(groupButton(name)); }

    /** Which grouping is active: the selected button is the white one (aria state is used when the page sets it). */
    public String activeGrouping() {
        for (String n : new String[]{BY_AREA, BY_SCREEN}) {
            try {
                Locator b = groupButton(n).first();
                String p = b.getAttribute("aria-pressed"), s = b.getAttribute("aria-selected"), c = b.getAttribute("aria-current");
                if ("true".equals(p) || "true".equals(s) || (c != null && !c.equals("false"))) return n;
            } catch (Exception ignore) { }
        }
        try {
            Object r = page.evaluate("(names) => { const g=[...document.querySelectorAll('main [role=group]')].find(x=>(x.getAttribute('aria-label')||'')==='Group by');"
                    + " if(!g) return ''; const bs=[...g.querySelectorAll('button')]; const w=bs.find(b=>{const c=getComputedStyle(b).backgroundColor; return c==='rgb(255, 255, 255)';});"
                    + " return w ? w.innerText.trim() : ''; }", new String[]{BY_AREA, BY_SCREEN});
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    public boolean chooseGrouping(String name) {
        try {
            groupButton(name).first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(500);
            waitForAngular(400);
            return true;
        } catch (Exception e) { System.out.println("HealthConfigurationPage.chooseGrouping: " + firstLine(e)); return false; }
    }

    private Locator passedSwitch() { return main().getByLabel(SWITCH).first(); }
    public boolean switchShown() { return visible(main().getByText(SWITCH, new Locator.GetByTextOptions().setExact(true))); }
    public boolean switchOn() { try { return passedSwitch().isChecked(); } catch (Exception e) { return false; } }

    public boolean setSwitch(boolean on) {
        try {
            if (switchOn() != on) {
                try { passedSwitch().setChecked(on, new Locator.SetCheckedOptions().setTimeout(4000)); }
                catch (Exception e) { main().getByText(SWITCH, new Locator.GetByTextOptions().setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000)); }
                page.waitForTimeout(500);
                waitForAngular(400);
            }
            return switchOn() == on;
        } catch (Exception e) { System.out.println("HealthConfigurationPage.setSwitch: " + firstLine(e)); return false; }
    }

    // ---- findings ---------------------------------------------------------------------------

    private static final String FINDINGS_JS = "() => { const out=[];"
            + " document.querySelectorAll('main li').forEach(li=>{"
            + "  const t=li.innerText||''; const m=t.match(/Rule\\s+(\\d+)/); if(!m) return;"
            + "  const lines=t.split('\\n').map(s=>s.trim()).filter(Boolean);"
            + "  const ic=li.querySelector('[role=img],img'); let st=ic?(ic.getAttribute('aria-label')||ic.getAttribute('alt')||ic.getAttribute('title')||''):'';"
            + "  if(!st){ const s=li.querySelector('svg'); st=s?(s.getAttribute('aria-label')||''):''; }"
            + "  let c=li.closest('ul'); c=c?c.parentElement:null; let h=null; while(c && !h){ h=c.querySelector('h1,h2,h3,h4,h5,h6,[role=heading]'); c=c.parentElement; }"
            + "  const f=lines.find(s=>/^Fix in:/i.test(s))||''; const ctx=lines.find(s=>/^(Affects|Area):/i.test(s))||'';"
            + "  const detail=lines.slice(1).filter(s=>!/^(Fix in:|Affects:|Area:|Rule\\s+\\d+|How to fix)/i.test(s)).join(' ');"
            + "  const a=li.querySelector('a'); "
            + "  out.push([h?h.innerText.trim():'', st, lines[0]||'', detail, f.replace(/^Fix in:\\s*/i,''), ctx, m[1], a?a.href:'', a?(a.getAttribute('target')||''):''].join('\\t')); });"
            + " return out.join('\\n'); }";

    /** Every finding shown now, in page order (what is shown depends on the grouping and on the switch). */
    public List<Finding> findings() {
        List<Finding> out = new ArrayList<>();
        try {
            Object r = page.evaluate(FINDINGS_JS);
            if (r == null || r.toString().isEmpty()) return out;
            for (String l : r.toString().split("\\n")) {
                String[] p = l.split("\\t", -1);
                if (p.length < 9) continue;
                Finding f = new Finding();
                f.group = p[0]; f.status = p[1]; f.message = p[2]; f.detail = p[3]; f.fixIn = p[4]; f.context = p[5]; f.rule = p[6]; f.link = p[7]; f.linkTarget = p[8];
                out.add(f);
            }
        } catch (Exception e) { System.out.println("HealthConfigurationPage.findings: " + firstLine(e)); }
        return out;
    }

    /** Group headings with the badge next to them, e.g. {"Blood Bank Configuration" = "1 error"}. */
    public Map<String, String> groupBadges() {
        Map<String, String> out = new LinkedHashMap<>();
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main h1,main h2,main h3,main h4,main h5,main h6,main [role=heading]')]"
                    + ".filter(h=>h.innerText.trim()!=='Configuration Health').map(h=>{ const p=h.parentElement; const b=[...p.children].filter(x=>x!==h).map(x=>x.innerText.trim()).join(' ');"
                    + " return h.innerText.trim()+'\\t'+b; }).join('\\n')");
            if (r != null && !r.toString().isEmpty()) for (String l : r.toString().split("\\n")) {
                String[] p = l.split("\\t", -1);
                out.put(p[0], p.length > 1 ? p[1].trim() : "");
            }
        } catch (Exception ignore) { }
        return out;
    }

    public static Set<String> distinctRules(List<Finding> l, String kind) {
        Set<String> s = new LinkedHashSet<>();
        for (Finding f : l) {
            boolean match = "error".equals(kind) ? f.isError() : "warning".equals(kind) ? f.isWarning() : "passed".equals(kind) ? f.isPassed() : true;
            if (match) s.add(f.rule);
        }
        return s;
    }

    // ---- other controls (evidence that the screen has no data entry) -------------------------------

    public int dataEntryControlCount() {
        try { return main().locator("input:not([type=checkbox]):not([type=hidden]), select, textarea, [role=combobox], [role=textbox]").count(); }
        catch (Exception e) { return -1; }
    }

    public String buttonNames() {
        List<String> n = new ArrayList<>();
        try {
            Locator b = main().getByRole(AriaRole.BUTTON);
            for (int i = 0; i < b.count(); i++) {
                String t = b.nth(i).innerText().replaceAll("\\s+", " ").trim();
                if (t.isEmpty()) t = String.valueOf(b.nth(i).getAttribute("aria-label"));
                if (!n.contains(t)) n.add(t);
            }
        } catch (Exception ignore) { }
        return String.join(", ", n);
    }

    public int tableCount() { try { return main().locator("table, [role=grid], [role=table]").count(); } catch (Exception e) { return -1; } }

    public int linkCount() { try { return main().getByRole(AriaRole.LINK).count(); } catch (Exception e) { return -1; } }

    // ---- scrolling ---------------------------------------------------------------------------------------

    public void scrollToBottom() {
        try { page.evaluate("() => { const m=document.querySelector('main'); [m, m && m.parentElement, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=e.scrollHeight; }); window.scrollTo(0, document.body.scrollHeight); }"); page.waitForTimeout(400); }
        catch (Exception ignore) { }
    }

    public void scrollToTop() {
        try { page.evaluate("() => { const m=document.querySelector('main'); [m, m && m.parentElement, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=0; }); window.scrollTo(0,0); }"); page.waitForTimeout(400); }
        catch (Exception ignore) { }
    }

    /** Is the last finding on the page visible in the window (after scrolling to the bottom)? */
    public boolean lastFindingVisible() {
        try {
            Locator items = main().locator("li").filter(new Locator.FilterOptions().setHasText(Pattern.compile("Rule\\s+\\d+")));
            int n = items.count();
            return n > 0 && items.nth(n - 1).isVisible();
        } catch (Exception e) { return false; }
    }

    public boolean headingInView() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().isVisible(); } catch (Exception e) { return false; }
    }
}
