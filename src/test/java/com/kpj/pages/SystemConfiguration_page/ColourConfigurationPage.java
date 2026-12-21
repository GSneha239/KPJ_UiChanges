package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Colour Configuration</b> ({@code /config/colours}) - Page Object for the redesigned nHIS UI.
 *
 * <p>Built from the live screen.</p>
 * <ul>
 *   <li><b>List</b> ({@code /config/colours}): heading, link "Add Colour Configuration" ({@code /config/colours/new}), filters
 *       <i>Scope</i> and <i>Screen</i> (searchable dropdowns, default "All"), a search box, a counter ("32 of 32") and a table
 *       (Scope, Applies to, Screen, Panel, Colours set, Modified by / on, Actions). Each row has an Edit link
 *       ({@code /config/colours/<id>}) and a Delete button - this page object never clicks Delete.</li>
 *   <li><b>Add / Edit form</b>: Scope (radio), Hospital (required dropdown), Apply to (Screen / Panel), Screen (required
 *       dropdown), then a "Colours" table in collapsible groups (Page, Panels, Grids / tables, Buttons, Fields and controls,
 *       Tabs, Popups, Status colours; "Expand all" / "Collapse all"). Every row has a native colour input
 *       ({@code input[type=color]}, so a colour is a #rrggbb value - there is no hex text box, RGB boxes or palette), the
 *       Standard swatch, "Effective now from" ("Standard" or "This setting") and a Reset link. Status rows have two colour
 *       inputs (text and background). The only save control is the <b>Save</b> button; Back leaves the form. There is no OK,
 *       Apply, Cancel or Discard button.</li>
 * </ul>
 * <p>The session lives in memory: the page is never reloaded or opened by a typed address. The screen is reached and
 * reopened through the side menu, and a record is opened from the list.</p>
 */
public class ColourConfigurationPage extends BasePage {

    public ColourConfigurationPage(Page page) { super(page); }

    public static final String ROUTE = "/config/colours";
    public static final String HEADING = "Colour Configuration";

    private final List<String> writeCalls = new CopyOnWriteArrayList<>();
    private final List<String> dialogs = new CopyOnWriteArrayList<>();
    /** Screenshot taken while the last message was on screen. */
    public byte[] messagePng;

    private Locator main() { return page.locator("main").first(); }

    private static boolean visible(Locator l) {
        try { return l.first().isVisible(); } catch (Exception e) { return false; }
    }

    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }

    // ---- evidence -------------------------------------------------------------

    /** Record every write request (not GET) the screen sends to the API, with the status the server answered; accept browser dialogs. */
    public void watch() {
        page.onResponse((Response r) -> {
            Request q = r.request();
            if (!"GET".equalsIgnoreCase(q.method()) && !"OPTIONS".equalsIgnoreCase(q.method())
                    && r.url().toLowerCase(Locale.ROOT).contains("/api/")) {
                writeCalls.add(q.method() + " " + r.status() + " " + r.url().replaceAll("^https?://[^/]+", "").replaceAll("\\?.*$", ""));
            }
        });
        page.onDialog(d -> { dialogs.add(d.type() + ": " + d.message()); try { d.accept(); } catch (Exception ignore) { } });
    }

    public int writeMark() { return writeCalls.size(); }

    /** Write requests since {@code mark}, e.g. "PUT 200 /api/colours/38". */
    public String writesSince(int mark) {
        List<String> l = new ArrayList<>(writeCalls.subList(Math.min(mark, writeCalls.size()), writeCalls.size()));
        return l.isEmpty() ? "none" : String.join("; ", l);
    }

    /** HTTP status of the last write since {@code mark}, or -1. */
    public int lastWriteStatus(int mark) {
        if (writeCalls.size() <= mark) return -1;
        try { return Integer.parseInt(writeCalls.get(writeCalls.size() - 1).split(" ")[1]); } catch (Exception e) { return -1; }
    }

    public int dialogMark() { return dialogs.size(); }

    public String dialogsSince(int mark) {
        List<String> l = new ArrayList<>(dialogs.subList(Math.min(mark, dialogs.size()), dialogs.size()));
        return l.isEmpty() ? "none" : String.join("; ", l);
    }

    // ---- navigation ---------------------------------------------------------------

    private void openMenuGroup() {
        Locator group = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("System Configuration").setExact(true));
        if (!visible(group)) {
            try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception ignore) { }
            waitForAngular(600);
        }
        try { group.first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
        waitForAngular(600);
    }

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Colour Configuration. */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onList(); attempt++) {
            Locator link = page.locator("a[href='" + ROUTE + "']");
            if (!visible(link)) openMenuGroup();
            try { link.first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception e) { System.out.println("ColourConfigurationPage.navigateViaMenu: " + firstLine(e)); }
            waitForList(30000);
        }
        return onList();
    }

    /** Leave through the menu (User Role) and come back, so the list and the record are read from the server again. */
    public boolean reopenViaMenu() {
        try {
            Locator other = page.locator("a[href='/config/roles']");
            if (!visible(other)) openMenuGroup();
            other.first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForURL(Pattern.compile(".*/config/roles.*"), new Page.WaitForURLOptions().setTimeout(15000));
        } catch (Exception e) { System.out.println("ColourConfigurationPage.reopenViaMenu(away): " + firstLine(e)); }
        return navigateViaMenu();
    }

    public boolean waitForList(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/colours/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            page.locator("a[href='/config/colours/new']").first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(600);
            return true;
        } catch (Exception e) { System.out.println("ColourConfigurationPage.waitForList: " + firstLine(e)); return false; }
    }

    public boolean onList() { return page.url().matches(".*/config/colours/?(\\?.*)?(#.*)?$") && visible(main()); }
    public boolean onForm() { return page.url().matches(".*/config/colours/(new|\\d+)/?(\\?.*)?$"); }

    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", ""); }

    // ---- list screen -------------------------------------------------------------------

    public String subtitle() {
        try { return main().getByText(Pattern.compile("^\\s*Screen and panel colours by .*", Pattern.CASE_INSENSITIVE)).first().innerText().trim(); }
        catch (Exception e) { return ""; }
    }

    public boolean addLinkShown() { return visible(page.locator("a[href='/config/colours/new']")); }

    public Locator searchBox() { return main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("Search colour settings")); }

    public boolean searchBoxShown() { return visible(searchBox()); }

    public String searchPlaceholder() {
        try { String p = searchBox().first().getAttribute("placeholder"); return p == null ? "" : p; } catch (Exception e) { return ""; }
    }

    /** "32 of 32" as (shown, total); {-1,-1} when not readable. */
    public int[] counter() {
        try {
            Matcher m = Pattern.compile("(\\d+)\\s+of\\s+(\\d+)").matcher(main().innerText());
            if (m.find()) return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
        } catch (Exception ignore) { }
        return new int[]{-1, -1};
    }

    public List<String> columnHeaders() {
        List<String> out = new ArrayList<>();
        try {
            Locator h = main().getByRole(AriaRole.COLUMNHEADER);
            for (int i = 0; i < h.count(); i++) out.add(h.nth(i).innerText().replaceAll("\\s+", " ").trim());
        } catch (Exception ignore) { }
        return out;
    }

    private Locator editLinks() { return main().locator("a[href^='/config/colours/']:not([href='/config/colours/new'])"); }

    public int rowCount() { try { return editLinks().count(); } catch (Exception e) { return -1; } }

    /** Delete buttons are counted as evidence only; the test never clicks one. */
    public int deleteButtonCount() {
        try { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Delete\\b"))).count(); }
        catch (Exception e) { return -1; }
    }

    private Locator editLink(String screen) {
        return main().getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Edit " + screen).setExact(true));
    }

    private Locator row(String screen) { return editLink(screen).first().locator("xpath=ancestor::*[self::tr or @role='row'][1]"); }

    public boolean rowShown(String screen) { return visible(editLink(screen)); }

    public String rowText(String screen) {
        try { return row(screen).innerText().replaceAll("\\s*\\n\\s*", " | ").trim(); } catch (Exception e) { return ""; }
    }

    /** The "Colours set" number of a row, or -1. */
    public int coloursSet(String screen) {
        try {
            for (String cell : row(screen).innerText().split("\\n|\\t")) if (cell.trim().matches("\\d+")) return Integer.parseInt(cell.trim());
        } catch (Exception ignore) { }
        return -1;
    }

    /** "Modified by / on" of a row, e.g. "Poovin · 21/12/2026 06:17:01 PM". */
    public String modifiedBy(String screen) {
        try {
            for (String cell : row(screen).innerText().split("\\n|\\t")) if (cell.contains("·")) return cell.trim();
        } catch (Exception ignore) { }
        return "";
    }

    public String firstRowScreen() {
        try { String n = editLinks().first().getAttribute("aria-label"); return n == null ? "" : n.replaceFirst("^Edit ", "").trim(); }
        catch (Exception e) { return ""; }
    }

    public String searchFor(String text) {
        try {
            Locator b = searchBox().first();
            b.click(new Locator.ClickOptions().setTimeout(6000));
            b.fill(text);
            page.waitForTimeout(900);
            waitForAngular(400);
            int[] c = counter();
            return c[0] + " of " + c[1];
        } catch (Exception e) { return "(search failed: " + firstLine(e) + ")"; }
    }

    public void clearSearch() {
        try { searchBox().first().fill(""); page.waitForTimeout(700); waitForAngular(300); } catch (Exception ignore) { }
    }

    public boolean noRowsMessageShown() {
        return visible(main().getByText(Pattern.compile("no (results|records|data|colour)", Pattern.CASE_INSENSITIVE)));
    }

    private Locator filterBox(String label) { return main().getByRole(AriaRole.COMBOBOX, new Locator.GetByRoleOptions().setName(label).setExact(true)); }

    public String filterValue(String label) {
        try {
            String v = filterBox(label).first().inputValue();
            if (v != null && !v.isBlank()) return v.trim();
        } catch (Exception ignore) { }
        try { return filterBox(label).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    /** Open a filter dropdown, read its options, and close it again without choosing. */
    public List<String> filterOptions(String label) {
        List<String> out = new ArrayList<>();
        try {
            Locator box = filterBox(label).first();
            box.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(500);
            Locator opts = page.getByRole(AriaRole.OPTION);
            for (int i = 0; i < Math.min(opts.count(), 60); i++) out.add(opts.nth(i).innerText().replaceAll("\\s+", " ").trim());
        } catch (Exception e) { System.out.println("ColourConfigurationPage.filterOptions: " + firstLine(e)); }
        finally { try { page.keyboard().press("Escape"); } catch (Exception ignore) { } }
        return out;
    }

    public boolean chooseFilter(String label, String option) {
        try {
            filterBox(label).first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(400);
            page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(option).setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(800);
            waitForAngular(400);
            return true;
        } catch (Exception e) { System.out.println("ColourConfigurationPage.chooseFilter: " + firstLine(e)); try { page.keyboard().press("Escape"); } catch (Exception ignore) { } return false; }
    }

    // ---- opening the form -----------------------------------------------------------------

    public boolean openEdit(String screen) {
        try {
            editLink(screen).first().click(new Locator.ClickOptions().setTimeout(8000));
            return waitForForm(20000);
        } catch (Exception e) { System.out.println("ColourConfigurationPage.openEdit: " + firstLine(e)); return false; }
    }

    public boolean openAdd() {
        try {
            page.locator("a[href='/config/colours/new']").first().click(new Locator.ClickOptions().setTimeout(8000));
            return waitForForm(20000);
        } catch (Exception e) { System.out.println("ColourConfigurationPage.openAdd: " + firstLine(e)); return false; }
    }

    public boolean waitForForm(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/colours/(new|\\d+)/?(\\?.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(Pattern.compile("^Colour Configuration\\s*-"))).first()
                    .waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            saveButton().first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(800);
            return true;
        } catch (Exception e) { System.out.println("ColourConfigurationPage.waitForForm: " + firstLine(e)); return false; }
    }

    public String formHeading() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(Pattern.compile("^Colour Configuration\\s*-"))).first().innerText().trim(); }
        catch (Exception e) { return ""; }
    }

    public boolean backShown() { return visible(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Back"))); }

    /** Click Back and wait for the list (or give up after a few seconds: a confirmation may be shown instead). */
    public boolean back() {
        try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Back")).first().click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { System.out.println("ColourConfigurationPage.back: " + firstLine(e)); return false; }
        for (int i = 0; i < 20 && !onList(); i++) page.waitForTimeout(300);
        return waitForList(8000);
    }

    public List<String> radioNames() {
        List<String> out = new ArrayList<>();
        try {
            Locator r = main().getByRole(AriaRole.RADIO);
            for (int i = 0; i < r.count(); i++) {
                String n = r.nth(i).getAttribute("aria-label");
                if (n == null || n.isBlank()) n = r.nth(i).locator("xpath=ancestor::label[1]").innerText();
                out.add(n.replaceAll("\\s+", " ").trim() + (r.nth(i).isChecked() ? " (selected)" : ""));
            }
        } catch (Exception ignore) { }
        return out;
    }

    public boolean chooseRadio(String name) {
        try { main().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true)).first().check(new Locator.CheckOptions().setTimeout(6000)); return true; }
        catch (Exception e) {
            try { main().getByText(name, new Locator.GetByTextOptions().setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000)); return true; }
            catch (Exception e2) { return false; }
        }
    }

    /** Shown text (or value) of each dropdown on the form, in order: Hospital, Screen (and Panel when shown). */
    public List<String> dropdownValues() {
        List<String> out = new ArrayList<>();
        try {
            Locator c = main().getByRole(AriaRole.COMBOBOX);
            for (int i = 0; i < c.count(); i++) {
                String v = "";
                try { v = c.nth(i).inputValue(); } catch (Exception ignore) { }
                if (v == null || v.isBlank()) { try { v = c.nth(i).innerText(); } catch (Exception ignore) { } }
                out.add(v == null || v.isBlank() ? "(empty)" : v.replaceAll("\\s+", " ").trim());
            }
        } catch (Exception ignore) { }
        return out;
    }

    /** The field labels that carry a required star, e.g. [Scope, Hospital, Screen]. */
    public List<String> requiredLabels() {
        List<String> out = new ArrayList<>();
        try {
            String t = main().innerText().replaceAll("\\s+", " ");
            Matcher m = Pattern.compile("(Scope|Hospital|Role|User|Screen|Panel)\\s*\\*").matcher(t);
            while (m.find()) if (!out.contains(m.group(1))) out.add(m.group(1));
        } catch (Exception ignore) { }
        return out;
    }

    public boolean saveShown() { return visible(saveButton()); }

    public Locator saveButton() { return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save").setExact(true)); }

    public boolean saveEnabled() { try { return saveButton().first().isEnabled(); } catch (Exception e) { return false; } }

    /** Buttons shown on the form (names), used to prove there is no OK / Apply / Cancel / Discard. */
    public String buttonNames() {
        List<String> n = new ArrayList<>();
        try {
            Locator b = page.getByRole(AriaRole.BUTTON);
            for (int i = 0; i < b.count(); i++) {
                String t = b.nth(i).innerText().replaceAll("\\s+", " ").trim();
                if (!t.isEmpty() && !t.equals("Reset") && !n.contains(t) && b.nth(i).isVisible()) n.add(t);
            }
        } catch (Exception ignore) { }
        return String.join(", ", n);
    }

    // ---- colour table ----------------------------------------------------------------------------

    /** Click "Expand all" (once) and wait until the colour inputs are in the page. */
    public boolean expandAll() {
        try {
            if (inputCount() == 0) {
                page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Expand all")).first().click(new Locator.ClickOptions().setTimeout(6000));
            }
            for (int i = 0; i < 20 && inputCount() == 0; i++) page.waitForTimeout(300);
            waitForAngular(400);
        } catch (Exception e) { System.out.println("ColourConfigurationPage.expandAll: " + firstLine(e)); }
        return inputCount() > 0;
    }

    public int inputCount() { try { return page.locator("input[type=color]").count(); } catch (Exception e) { return 0; } }

    public int resetCount() {
        try { return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Reset").setExact(true)).count(); } catch (Exception e) { return 0; }
    }

    /** Group names with their counts, e.g. {Page=1, Panels=4, ...}. */
    public Map<String, Integer> groups() {
        Map<String, Integer> out = new LinkedHashMap<>();
        try {
            String t = main().innerText().replaceAll("\\s+", " ");
            Matcher m = Pattern.compile("(Page|Panels|Grids / tables|Buttons|Fields and controls|Tabs|Popups|Status colours)\\s*\\((\\d+)\\)").matcher(t);
            while (m.find()) out.putIfAbsent(m.group(1), Integer.parseInt(m.group(2)));
        } catch (Exception ignore) { }
        return out;
    }

    private static final String SNAP_JS = "() => { const out=[];"
            + " document.querySelectorAll('input[type=color]').forEach(i=>{"
            + "  let row=i.parentElement; while(row && ![...row.querySelectorAll('button')].some(b=>b.textContent.trim()==='Reset')) row=row.parentElement;"
            + "  if(!row) return;"
            + "  const lines=row.innerText.split('\\n').map(s=>s.trim()).filter(Boolean).filter(s=>s!=='Reset'&&!/^#[0-9a-f]{6}$/i.test(s));"
            + "  const name=lines[0]||''; const rest=lines.slice(1).join(' / ');"
            + "  const inputs=[...row.querySelectorAll('input[type=color]')]; const idx=inputs.indexOf(i);"
            + "  const al=(i.getAttribute('aria-label')||'');"
            + "  const part=inputs.length>1?(idx===0?'text':'background'):(/ text$/i.test(al)?'text':'background');"
            + "  let src=rest; const tm=rest.match(/Text:\\s*([^/]+)/i), bm=rest.match(/Bg:\\s*(.+)$/i);"
            + "  if(inputs.length>1){ src=(part==='text'?(tm?tm[1]:rest):(bm?bm[1]:rest)).trim(); }"
            + "  const sm=row.textContent.match(new RegExp(part+'\\\\s*(#[0-9a-fA-F]{6})','i'));"
            + "  out.push([name+' ['+part+']', i.value.toLowerCase(), src||'(none)', sm?sm[1].toLowerCase():''].join('\\t')); });"
            + " return out.join('\\n'); }";

    /** Every colour input of the open form as lines "element [text|background] TAB value TAB effective-from TAB standard". */
    public String snapshot() {
        try { Object r = page.evaluate(SNAP_JS); return r == null ? "" : r.toString(); } catch (Exception e) { return ""; }
    }

    public static boolean snapshotUsable(String snap) { return snap != null && snap.split("\\n").length >= 50 && snap.matches("(?s).*#[0-9a-f]{6}.*"); }

    private static Map<String, String> parse(String snap) {
        Map<String, String> m = new LinkedHashMap<>();
        if (snap == null) return m;
        for (String l : snap.split("\\n")) {
            String[] p = l.split("\\t", -1);
            if (p.length >= 3) m.put(p[0], p[1] + " (" + p[2] + ")");
        }
        return m;
    }

    /** Number of elements whose colour or "effective now from" differs; -1 if either snapshot cannot be compared. */
    public static int diffCount(String a, String b) { List<String> d = differences(a, b); return d == null ? -1 : d.size(); }

    /** Names of the elements that differ, with "was -> now"; null if not comparable. */
    public static List<String> differences(String a, String b) {
        Map<String, String> x = parse(a), y = parse(b);
        if (x.size() < 50 || x.size() != y.size()) return null;
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : x.entrySet()) {
            String o = y.get(e.getKey());
            if (o == null) return null;
            if (!o.equals(e.getValue())) out.add(e.getKey() + ": " + e.getValue() + " -> " + o);
        }
        return out;
    }

    /** Readable form of a snapshot, one entry per element, for the report and the restore file. */
    public static String readable(String snap) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : parse(snap).entrySet()) out.add(e.getKey() + " = " + e.getValue());
        return String.join(" | ", out);
    }

    /** Elements saved for this record (effective now from "This setting"), as "element [part]". */
    public static List<String> setElements(String snap) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : parse(snap).entrySet()) if (e.getValue().contains("This setting")) out.add(e.getKey());
        return out;
    }

    /** Value (#rrggbb) of one element in a snapshot, or "". */
    public static String valueOf(String snap, String key) {
        String v = parse(snap).get(key);
        return v == null ? "" : v.substring(0, v.indexOf(' '));
    }

    public static String sourceOf(String snap, String key) {
        String v = parse(snap).get(key);
        return v == null ? "" : v.substring(v.indexOf('(') + 1, v.length() - 1);
    }

    /** Elements whose colour is not the Standard colour although they say "Standard" (colour, standard). */
    public static List<String> standardMismatches(String snap) {
        List<String> out = new ArrayList<>();
        if (snap == null) return out;
        for (String l : snap.split("\\n")) {
            String[] p = l.split("\\t", -1);
            if (p.length >= 4 && p[2].trim().equalsIgnoreCase("Standard") && p[3].matches("#[0-9a-f]{6}") && !p[1].equals(p[3]))
                out.add(p[0] + ": colour " + p[1] + ", standard " + p[3]);
        }
        return out;
    }

    // ---- one colour ---------------------------------------------------------------------------------

    /** The colour input of a single-colour row, e.g. ("Page background", "background"). */
    public Locator colourInput(String element, String part) {
        Locator byLabel = page.locator("input[type=color][aria-label='" + element + " " + part + "']");
        try { if (byLabel.count() > 0) return byLabel.first(); } catch (Exception ignore) { }
        return page.locator("xpath=(//*[normalize-space(text())='" + element + "']/following::input[@type='color'])[1]");
    }

    private Locator rowOf(Locator input) { return input.locator("xpath=ancestor::*[.//button[normalize-space()='Reset']][1]"); }

    public String colourValue(String element, String part) {
        try { return colourInput(element, part).inputValue().toLowerCase(Locale.ROOT); } catch (Exception e) { return ""; }
    }

    /** "Standard" or "This setting" (or whatever the row says in the Effective now from column). */
    public String effectiveFrom(String element, String part) {
        try {
            String t = rowOf(colourInput(element, part)).innerText();
            StringBuilder sb = new StringBuilder();
            for (String s : t.split("\\n")) {
                String x = s.trim();
                if (x.isEmpty() || x.equals("Reset") || x.equalsIgnoreCase(element) || x.matches("(?i)#[0-9a-f]{6}")) continue;
                if (sb.length() > 0) sb.append(" / ");
                sb.append(x);
            }
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    /** Pick a colour the way a user does with the native colour control: set its #rrggbb value (fires input + change). */
    public boolean setColour(String element, String part, String hex) {
        try {
            Locator in = colourInput(element, part);
            in.scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(6000));
            in.fill(hex, new Locator.FillOptions().setTimeout(6000));
            page.waitForTimeout(500);
            return colourValue(element, part).equalsIgnoreCase(hex);
        } catch (Exception e) { System.out.println("ColourConfigurationPage.setColour: " + firstLine(e)); return false; }
    }

    /** Try to type something that is not a colour. Returns what happened: "rejected: ..." or "accepted as <value>". */
    public String typeNonColour(String element, String part, String text) {
        try {
            colourInput(element, part).fill(text, new Locator.FillOptions().setTimeout(4000));
            return "accepted as " + colourValue(element, part);
        } catch (Exception e) { return "rejected: " + firstLine(e); }
    }

    /**
     * Set the underlying value to non-colour text WITHOUT firing change events (nothing in the form changes), and read what the
     * browser kept. The original value is put back straight away.
     */
    public String forceRawValue(String element, String part, String raw) {
        try {
            Object r = colourInput(element, part).evaluate("(el, v) => { const old = el.value; el.value = v; const kept = el.value; el.value = old; return kept; }", raw);
            return r == null ? "" : r.toString();
        } catch (Exception e) { return "(not readable: " + firstLine(e) + ")"; }
    }

    public boolean clickReset(String element, String part) {
        try {
            rowOf(colourInput(element, part)).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Reset").setExact(true))
                    .first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(500);
            return true;
        } catch (Exception e) { System.out.println("ColourConfigurationPage.clickReset: " + firstLine(e)); return false; }
    }

    /** Is a Standard swatch shown in the row of this element? */
    public boolean rowHasStandardSwatch(String element, String part) {
        try { return rowOf(colourInput(element, part)).locator("xpath=.//*[contains(@style,'background')]").count() > 0; } catch (Exception e) { return false; }
    }

    // ---- save + message -------------------------------------------------------------------------------

    /** Click Save and return the message the screen showed: "success|text", "error|text", "info|text" or "" if none appeared. */
    public String save() {
        armMessageCapture();
        try { saveButton().first().click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { return "(Save could not be clicked: " + firstLine(e) + ")"; }
        return readMessage();
    }

    private void armMessageCapture() {
        page.evaluate("() => { window.__clMsgs=[]; if(window.__clObs) window.__clObs.disconnect();"
                + " const grab=()=>document.querySelectorAll('[role=alert],[role=alertdialog],[role=status],[class*=toast i],[class*=snack i],[class*=notif i]').forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(!t || t.length>400) return;"
                + "   const cls=String(el.className||'')+' '+((el.firstElementChild&&el.firstElementChild.className)||'');"
                + "   const kind=/(error|danger|fail)/i.test(cls)||/failure|error|not allowed|invalid|required/i.test(t)?'error':(/(success)/i.test(cls)||/success|saved|updated/i.test(t)?'success':'info');"
                + "   const v=kind+'|'+t; if(!window.__clMsgs.includes(v)) window.__clMsgs.push(v); });"
                + " window.__clObs=new MutationObserver(grab); window.__clObs.observe(document.body,{childList:true,subtree:true,characterData:true}); grab(); }");
    }

    private String readMessage() {
        try { page.waitForFunction("() => (window.__clMsgs||[]).length>0", null, new Page.WaitForFunctionOptions().setTimeout(8000)); } catch (Exception ignore) { }
        try { messagePng = page.screenshot(new Page.ScreenshotOptions().setTimeout(6000)); } catch (Exception ignore) { messagePng = null; }
        Object r = page.evaluate("() => (window.__clMsgs||[]).join(' || ')");
        return r == null ? "" : r.toString();
    }

    // ---- other application areas ----------------------------------------------------------------------------

    /** Open a screen through the side menu by clicking each name in turn (groups first, the screen last). */
    public boolean openScreenViaMenu(String... path) {
        try {
            try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(4000)); } catch (Exception ignore) { }
            waitForAngular(500);
            for (int i = 0; i < path.length; i++) {
                Locator item = page.getByText(path[i], new Page.GetByTextOptions().setExact(true)).first();
                item.click(new Locator.ClickOptions().setTimeout(6000));
                waitForAngular(700);
            }
            waitForAngular(1500);
            return !onList();
        } catch (Exception e) { System.out.println("ColourConfigurationPage.openScreenViaMenu: " + firstLine(e)); return false; }
    }

    /** Does any element on the page currently have this background colour (hex)? */
    public boolean someElementHasBackground(String hex) {
        try {
            int r = Integer.parseInt(hex.substring(1, 3), 16), g = Integer.parseInt(hex.substring(3, 5), 16), b = Integer.parseInt(hex.substring(5, 7), 16);
            Object o = page.evaluate("(want) => [...document.querySelectorAll('*')].some(e => getComputedStyle(e).backgroundColor === want)", "rgb(" + r + ", " + g + ", " + b + ")");
            return Boolean.TRUE.equals(o);
        } catch (Exception e) { return false; }
    }
}
