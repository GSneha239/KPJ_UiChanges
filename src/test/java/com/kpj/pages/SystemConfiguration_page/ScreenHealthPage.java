package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Screen Health Check</b> ({@code /config/screen-health}) - Page Object for the redesigned nHIS UI.
 *
 * <p>Built from the live screen. This is a different screen from Configuration Health ({@code /config/health}). It opens every
 * screen of the application "as a user would" and times it until its data is on screen; every screen should open within 2
 * seconds. What it holds:</p>
 * <ul>
 *   <li>Heading, description and the actions <b>Run all (N)</b> (it becomes <b>Run shown (N)</b> while a filter is active),
 *       <b>Excel</b>, <b>CSV</b> and <b>Clear results</b>.</li>
 *   <li>Six result tiles that also work as filters ("Show screens by result"): Screens, Under 1 s, 1 to 2 s, Over 2 s,
 *       Server errors, Not run yet.</li>
 *   <li>A <b>Module</b> dropdown (default "All modules") and a <b>Search screen</b> box.</li>
 *   <li>One record per screen: name, "Module / ... / Screen" path, Time, Change (against the previous run), API calls,
 *       Slowest call (path and ms), Status (Not run, or the band the time falls in) with the time of the run, and a
 *       <b>Check &lt;screen&gt;</b> (Run) button. "No screens match the filter." is the empty state.</li>
 * </ul>
 * <p>Running a check only opens that screen and times its data calls. The session lives in memory, so the page is never
 * reloaded or opened by a typed address; it is reached through the side menu.</p>
 */
public class ScreenHealthPage extends BasePage {

    public ScreenHealthPage(Page page) { super(page); }

    public static final String ROUTE = "/config/screen-health";
    public static final String HEADING = "Screen Health Check";
    public static final String EMPTY = "No screens match the filter.";
    public static final String[] TILES = {"Screens", "Under 1 s", "1 to 2 s", "Over 2 s", "Server errors", "Not run yet"};

    /** One screen record. */
    public static final class Record {
        public String name = "", path = "", time = "", change = "", apiCalls = "", slowest = "", status = "", stamp = "";
        public boolean notRun() { return status.toLowerCase(Locale.ROOT).startsWith("not run"); }
    }

    private Locator main() { return page.locator("main").first(); }
    private static boolean visible(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }
    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }

    // ---- navigation -------------------------------------------------------------

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Screen Health Check. */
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
            catch (Exception e) { System.out.println("ScreenHealthPage.navigateViaMenu: " + firstLine(e)); }
            waitForLoaded(30000);
        }
        return onScreen();
    }

    public boolean waitForLoaded(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/screen-health/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            checkButtons().first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(500);
            return true;
        } catch (Exception e) { System.out.println("ScreenHealthPage.waitForLoaded: " + firstLine(e)); return false; }
    }

    public boolean onScreen() { return page.url().matches(".*/config/screen-health/?(\\?.*)?(#.*)?$") && visible(main()); }
    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", ""); }

    // ---- header and actions --------------------------------------------------------

    public String heading() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public String description() {
        try { return main().getByText(Pattern.compile("^\\s*Opens each screen as a user would.*", Pattern.DOTALL)).first().innerText().replaceAll("\\s+", " ").trim(); }
        catch (Exception e) { return ""; }
    }

    private Locator runAllButton() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Run (all|shown) \\(\\d+\\)$"))); }
    public boolean runButtonShown() { return visible(runAllButton()); }
    public boolean runButtonEnabled() { try { return runAllButton().first().isEnabled(); } catch (Exception e) { return false; } }

    /** Text of the run button, e.g. "Run all (575)" or "Run shown (5)". */
    public String runButtonText() { try { return runAllButton().first().innerText().replaceAll("\\s+", " ").trim(); } catch (Exception e) { return ""; } }

    /** The number inside the run button, or -1. */
    public int runButtonCount() {
        Matcher m = Pattern.compile("\\((\\d+)\\)").matcher(runButtonText());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private Locator action(String name) { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true)); }
    public boolean actionShown(String name) { return visible(action(name)); }
    public boolean actionEnabled(String name) { try { return action(name).first().isEnabled(); } catch (Exception e) { return false; } }

    // ---- result tiles ------------------------------------------------------------------

    private Locator tileGroup() { return main().getByRole(AriaRole.GROUP, new Locator.GetByRoleOptions().setName("Show screens by result")); }

    private Locator tile(String label) {
        return tileGroup().getByRole(AriaRole.BUTTON).filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*\\d+\\s*" + Pattern.quote(label) + "\\s*$")));
    }

    public boolean tileShown(String label) { return visible(tile(label)); }

    /** Tile numbers by label; -1 when a tile is missing. */
    public Map<String, Integer> tiles() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String l : TILES) {
            int v = -1;
            try { Matcher m = Pattern.compile("(\\d+)").matcher(tile(l).first().innerText()); if (m.find()) v = Integer.parseInt(m.group(1)); } catch (Exception ignore) { }
            out.put(l, v);
        }
        return out;
    }

    public boolean clickTile(String label) {
        try { tile(label).first().click(new Locator.ClickOptions().setTimeout(6000)); page.waitForTimeout(500); waitForAngular(300); return true; }
        catch (Exception e) { System.out.println("ScreenHealthPage.clickTile: " + firstLine(e)); return false; }
    }

    // ---- module filter and search ----------------------------------------------------------

    private Locator moduleBox() { return main().getByRole(AriaRole.COMBOBOX, new Locator.GetByRoleOptions().setName("Module")); }
    private Locator searchBox() { return main().getByRole(AriaRole.SEARCHBOX, new Locator.GetByRoleOptions().setName("Search screen")); }

    public boolean moduleShown() { return visible(moduleBox()); }
    public boolean searchShown() { return visible(searchBox()) || visible(main().getByPlaceholder("Search screen")); }

    public String modulePlaceholder() {
        try { String p = main().locator("[placeholder='All modules']").first().getAttribute("placeholder"); return p == null ? "" : p; } catch (Exception e) { return ""; }
    }

    public String moduleValue() {
        try { String v = moduleBox().first().inputValue(); return v == null ? "" : v.trim(); } catch (Exception e) { return ""; }
    }

    /** Open the module list, read the options and close it again without choosing. */
    public List<String> moduleOptions() {
        List<String> out = new ArrayList<>();
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("dropdown trigger")).first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(500);
            Locator o = page.getByRole(AriaRole.OPTION);
            for (int i = 0; i < Math.min(o.count(), 60); i++) out.add(o.nth(i).innerText().replaceAll("\\s+", " ").trim());
        } catch (Exception e) { System.out.println("ScreenHealthPage.moduleOptions: " + firstLine(e)); }
        finally { try { page.keyboard().press("Escape"); } catch (Exception ignore) { } }
        return out;
    }

    public boolean chooseModule(String name) {
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("dropdown trigger")).first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(400);
            page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(name).setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(600);
            waitForAngular(300);
            return true;
        } catch (Exception e) { System.out.println("ScreenHealthPage.chooseModule: " + firstLine(e)); try { page.keyboard().press("Escape"); } catch (Exception ignore) { } return false; }
    }

    /** Back to "All modules": the clear (x) button beside the dropdown, or emptying the box. */
    public boolean clearModule() {
        try {
            Locator wrap = moduleBox().first().locator("xpath=ancestor::*[.//button[@aria-label='dropdown trigger' or normalize-space()='dropdown trigger']][1]");
            Locator clear = wrap.getByRole(AriaRole.BUTTON).filter(new Locator.FilterOptions().setHasNotText("dropdown trigger"));
            boolean clicked = false;
            for (int i = 0; i < clear.count() && !clicked; i++) {
                String n = String.valueOf(clear.nth(i).getAttribute("aria-label"));
                if (!n.toLowerCase(Locale.ROOT).contains("dropdown")) { clear.nth(i).click(new Locator.ClickOptions().setTimeout(4000)); clicked = true; }
            }
            if (!clicked) { moduleBox().first().fill(""); page.keyboard().press("Escape"); }
            page.waitForTimeout(600);
            waitForAngular(300);
        } catch (Exception e) { System.out.println("ScreenHealthPage.clearModule: " + firstLine(e)); }
        return moduleValue().isEmpty();
    }

    public boolean search(String text) {
        try {
            Locator b = visible(searchBox()) ? searchBox().first() : main().getByPlaceholder("Search screen").first();
            b.click(new Locator.ClickOptions().setTimeout(6000));
            b.fill(text);
            page.waitForTimeout(700);
            waitForAngular(300);
            return true;
        } catch (Exception e) { System.out.println("ScreenHealthPage.search: " + firstLine(e)); return false; }
    }

    public void clearSearch() { search(""); }

    public boolean emptyMessageShown() { return visible(main().getByText(EMPTY)); }

    // ---- records ------------------------------------------------------------------------------------

    private Locator checkButtons() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Check .+"))); }

    /** Number of screen records listed now. */
    public int recordCount() { try { return checkButtons().count(); } catch (Exception e) { return -1; } }

    private static final String RECORDS_JS = "() => { const out=[];"
            + " const labels=['Time','Change','API calls','Slowest call','Status'];"
            + " document.querySelectorAll('main button').forEach(b=>{"
            + "  const n=(b.getAttribute('aria-label')||b.getAttribute('title')||''); if(!/^Check /.test(n)) return;"
            + "  let r=b.parentElement; while(r && !/\\bStatus\\b/.test(r.innerText||'')) r=r.parentElement; if(!r) return;"
            + "  const L=r.innerText.split('\\n').map(s=>s.trim()).filter(Boolean);"
            + "  const after=(lab)=>{ const i=L.indexOf(lab); if(i<0) return []; const v=[]; for(let k=i+1;k<L.length && !labels.includes(L[k]);k++) v.push(L[k]); return v; };"
            + "  const st=after('Status'); const sl=after('Slowest call');"
            + "  const rec=[L[0]||'', L[1]||'', (after('Time')[0]||''), (after('Change')[0]||''), (after('API calls')[0]||''), sl.join(' '), (st[0]||''), (st.length>1 && st[1]!=='Run' ? st[1] : '')];"
            + "  out.push(rec.join('\\t')); });"
            + " return out.join('\\n'); }";

    /** Every record listed now, in page order. */
    public List<Record> records() {
        List<Record> out = new ArrayList<>();
        try {
            Object r = page.evaluate(RECORDS_JS);
            if (r == null || r.toString().isEmpty()) return out;
            for (String l : r.toString().split("\\n")) {
                String[] p = l.split("\\t", -1);
                if (p.length < 8) continue;
                Record x = new Record();
                x.name = p[0]; x.path = p[1]; x.time = p[2]; x.change = p[3]; x.apiCalls = p[4]; x.slowest = p[5]; x.status = p[6]; x.stamp = p[7];
                out.add(x);
            }
        } catch (Exception e) { System.out.println("ScreenHealthPage.records: " + firstLine(e)); }
        return out;
    }

    /** The record of one screen (by exact name), or null. Narrow the list with a search first when many screens share a name. */
    public Record record(String name) {
        for (Record r : records()) if (r.name.equals(name)) return r;
        return null;
    }

    private Locator checkButton(String name) {
        return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Check " + name).setExact(true));
    }

    public boolean checkButtonShown(String name) { return visible(checkButton(name)); }

    /**
     * Click Run on one screen and wait until its status is no longer "Not run" and the button is usable again.
     * Opens that screen and times it; nothing is saved by the screen. Returns false if it could not be clicked or timed out.
     */
    public boolean runOne(String name, int timeoutMs) {
        try {
            Record before = record(name);
            String stampBefore = before == null ? "" : before.stamp + "|" + before.time;
            checkButton(name).first().click(new Locator.ClickOptions().setTimeout(6000));
            long end = System.currentTimeMillis() + timeoutMs;
            while (System.currentTimeMillis() < end) {
                page.waitForTimeout(500);
                Record now = record(name);
                if (now != null && !now.notRun() && !now.status.isEmpty() && !(now.stamp + "|" + now.time).equals(stampBefore)) {
                    page.waitForTimeout(300);
                    return true;
                }
                if (now != null && !now.notRun() && stampBefore.isEmpty() && !now.time.equals("-") && !now.time.isEmpty()) return true;
            }
            return false;
        } catch (Exception e) { System.out.println("ScreenHealthPage.runOne: " + firstLine(e)); return false; }
    }

    // ---- helpers for comparing times -------------------------------------------------------------------

    /** "1.39 s" -> 1390, "820 ms" -> 820, "+103 ms" -> 103, "-0.2 s" -> -200; NaN if not a time. */
    public static double toMs(String t) {
        if (t == null) return Double.NaN;
        Matcher m = Pattern.compile("^\\s*([+-]?\\d+(?:\\.\\d+)?)\\s*(ms|s)\\s*$", Pattern.CASE_INSENSITIVE).matcher(t);
        if (!m.find()) return Double.NaN;
        double v = Double.parseDouble(m.group(1));
        return m.group(2).equalsIgnoreCase("s") ? v * 1000 : v;
    }

    /** The status band a time belongs to: "Under 1 s", "1 to 2 s" or "Over 2 s". */
    public static String bandOf(double ms) { return ms < 1000 ? "Under 1 s" : ms <= 2000 ? "1 to 2 s" : "Over 2 s"; }


    // ---- export (download only; nothing in the application is changed) -------------------------------

    /** Result of one export download: file name, size in bytes and the first bytes as text ("PK" for a zip / .xlsx). */
    public static final class Download {
        public String fileName = "", start = "", saved = "";
        public long size = -1;
    }

    /**
     * Click Excel or CSV and wait for the browser download. The file is saved under {@code dir}. Returns null if no download
     * started (button missing or disabled, or the file was not offered as a download within the time).
     */
    public Download export(String button, Path dir, int timeoutMs) {
        try {
            if (!actionShown(button) || !actionEnabled(button)) return null;
            Files.createDirectories(dir);
            com.microsoft.playwright.Download d = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(timeoutMs),
                    () -> action(button).first().click(new Locator.ClickOptions().setTimeout(6000)));
            Download out = new Download();
            out.fileName = d.suggestedFilename();
            Path target = dir.resolve(Paths.get(out.fileName).getFileName().toString());
            d.saveAs(target);
            out.saved = target.toString();
            out.size = Files.size(target);
            byte[] head = new byte[(int) Math.min(out.size, 300)];
            try (java.io.InputStream in = Files.newInputStream(target)) { int n = in.read(head); if (n < head.length) head = java.util.Arrays.copyOf(head, Math.max(n, 0)); }
            out.start = new String(head, java.nio.charset.StandardCharsets.UTF_8).replaceAll("[\\r\\n]+", " | ");
            return out;
        } catch (Exception e) { System.out.println("ScreenHealthPage.export(" + button + "): " + firstLine(e)); return null; }
    }

    // ---- other controls and scrolling ---------------------------------------------------------------------

    public boolean checkFrameExists() {
        try { return main().getByLabel("Screen check frame").count() > 0 || main().locator("[aria-label='Screen check frame'], iframe").count() > 0; } catch (Exception e) { return false; }
    }

    public void scrollToBottom() {
        try {
            page.evaluate("() => { const m=document.querySelector('main'); [m, m && m.parentElement, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=e.scrollHeight; }); window.scrollTo(0, document.body.scrollHeight); }");
            page.waitForTimeout(600);
        } catch (Exception ignore) { }
    }

    public void scrollToTop() {
        try {
            page.evaluate("() => { const m=document.querySelector('main'); [m, m && m.parentElement, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=0; }); window.scrollTo(0,0); }");
            page.waitForTimeout(600);
        } catch (Exception ignore) { }
    }

    public boolean lastRecordVisible() {
        try { int n = checkButtons().count(); return n > 0 && checkButtons().nth(n - 1).isVisible(); } catch (Exception e) { return false; }
    }

    public boolean headingInView() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().isVisible(); } catch (Exception e) { return false; }
    }
}
