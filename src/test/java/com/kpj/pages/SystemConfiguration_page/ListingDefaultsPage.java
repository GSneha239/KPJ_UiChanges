package com.kpj.pages.SystemConfiguration_page;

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
 * System Configuration &gt; <b>Listing Screen Defaults</b> ({@code /config/listing-defaults}; the menu and the heading both say
 * "Listing Screen Defaults") - Page Object for the redesigned nHIS UI.
 *
 * <p>Built from the live screen. Purpose: "Set the columns every user at a hospital sees on a listing screen." What it holds:</p>
 * <ul>
 *   <li>Card <b>Screen</b>: <b>Listing screen*</b> (required, searchable dropdown, options read "Module - Screen"),
 *       <b>Location*</b> (required dropdown, defaults to the logged-in hospital) and a <b>Layout</b> choice:
 *       <i>Old layout</i> (users see the screen as built, the default) or <i>New layout</i> (users see the columns chosen below).</li>
 *   <li>Card <b>Columns</b>: "N of N columns visible. Order top to bottom = left to right." and a grid with # / COLUMN / VISIBLE
 *       (header tick box "Show every column") / PIN / ORDER (Move up / Move down per column).</li>
 * </ul>
 * <p>When it was inspected (22 Dec 2026, user Poovin) the layout choice, the tick boxes and the order buttons were all switched
 * off and the screen has no Save, Cancel or Reset button, so nothing could be changed. The page object therefore only reads, and
 * exposes the controls so a test can tell when that changes. Reading the screen list and the columns also uses the screen's own
 * GET calls (never anything that writes). The session lives in memory: the page is reached through the side menu only.</p>
 */
public class ListingDefaultsPage extends BasePage {

    public ListingDefaultsPage(Page page) { super(page); }

    public static final String ROUTE = "/config/listing-defaults";
    public static final String HEADING = "Listing Screen Defaults";
    public static final String OLD_LAYOUT = "Old layout";
    public static final String NEW_LAYOUT = "New layout";

    /** One row of the Columns grid. */
    public static final class ColumnRow {
        public String number = "", name = "";
        public boolean visible, visibleEnabled, pinned, pinEnabled, moveUpEnabled, moveDownEnabled;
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

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Listing Screen Defaults. */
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
            catch (Exception e) { System.out.println("ListingDefaultsPage.navigateViaMenu: " + firstLine(e)); }
            waitForLoaded(30000);
        }
        return onScreen();
    }

    /** Wait for the heading and both dropdowns. */
    public boolean waitForLoaded(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/listing-defaults/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            combo(1).waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(500);
            return true;
        } catch (Exception e) { System.out.println("ListingDefaultsPage.waitForLoaded: " + firstLine(e)); return false; }
    }

    public boolean onScreen() { return page.url().matches(".*/config/listing-defaults/?(\\?.*)?(#.*)?$") && visible(main()); }
    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", ""); }

    // ---- header and labels ----------------------------------------------------------

    public String heading() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public String description() {
        try { return main().getByText(Pattern.compile("^\\s*Set the columns every user.*")).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public boolean cardShown(String title) {
        return visible(main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(title).setExact(true)));
    }

    /** Label text of the field, e.g. "Listing screen*" (the star marks a required field). */
    public String label(String startsWith) {
        try {
            return main().locator("label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + Pattern.quote(startsWith)))).first().innerText().trim();
        } catch (Exception e) { return ""; }
    }

    // ---- dropdowns ----------------------------------------------------------------------

    /** 0 = Listing screen, 1 = Location. */
    private Locator combo(int i) { return main().getByRole(AriaRole.COMBOBOX).nth(i); }
    private Locator trigger(int i) { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("dropdown trigger")).nth(i); }

    public String comboValue(int i) {
        try {
            String t = combo(i).innerText().trim();
            if (t.isEmpty()) t = String.valueOf(combo(i).getAttribute("aria-label"));
            return t == null ? "" : t.replace("null", "").trim();
        } catch (Exception e) { return ""; }
    }

    public String screenValue() { return comboValue(0); }
    public String locationValue() { return comboValue(1); }
    public boolean comboEnabled(int i) { try { return !"true".equals(combo(i).getAttribute("aria-disabled")) && !"true".equals(trigger(i).getAttribute("disabled")); } catch (Exception e) { return false; } }

    private Locator options() { return page.getByRole(AriaRole.OPTION); }

    /** Open dropdown i; true when options or a search box appeared. */
    public boolean openDropdown(int i) {
        try {
            trigger(i).click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(700);
            for (int k = 0; k < 10 && options().count() == 0; k++) page.waitForTimeout(300);
            return options().count() > 0 || visible(page.getByRole(AriaRole.SEARCHBOX));
        } catch (Exception e) { System.out.println("ListingDefaultsPage.openDropdown: " + firstLine(e)); return false; }
    }

    public void closeDropdown() {
        try { page.keyboard().press("Escape"); page.waitForTimeout(400); } catch (Exception ignore) { }
    }

    public boolean dropdownHasSearch() { return visible(page.getByRole(AriaRole.SEARCHBOX)); }

    /** Type into the open dropdown's own search box. */
    public boolean searchOptions(String text) {
        try {
            Locator s = page.getByRole(AriaRole.SEARCHBOX).last();
            s.fill(text, new Locator.FillOptions().setTimeout(6000));
            page.waitForTimeout(800);
            return true;
        } catch (Exception e) { System.out.println("ListingDefaultsPage.searchOptions: " + firstLine(e)); return false; }
    }

    /** Options currently drawn (the list is virtualised, so after a search this is the matching set). */
    public List<String> visibleOptions() {
        List<String> out = new ArrayList<>();
        try { for (String t : options().allInnerTexts()) if (!t.isBlank()) out.add(t.trim()); } catch (Exception ignore) { }
        return out;
    }

    public String emptyMessage() {
        try {
            Object r = page.evaluate("() => { const t=document.body.innerText; const m=t.match(/No (results|matches|options|items)[^\\n]*/i); return m? m[0] : ''; }");
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    /** Choose a listing screen by its full text, e.g. "Ancillary Services - Fleet Requisition". Selecting only fills the form. */
    public boolean selectScreen(String title) {
        try {
            if (!openDropdown(0)) return false;
            searchOptions(title.contains(" - ") ? title.substring(title.indexOf(" - ") + 3) : title);
            Locator o = options().filter(new Locator.FilterOptions().setHasText(title)).first();
            o.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(800);
            for (int i = 0; i < 20 && !columnsSummary().matches(".*\\d+ of \\d+.*"); i++) page.waitForTimeout(300);
            return screenValue().contains(title);
        } catch (Exception e) { System.out.println("ListingDefaultsPage.selectScreen: " + firstLine(e)); closeDropdown(); return false; }
    }

    // ---- layout ---------------------------------------------------------------------------

    private Locator layoutRadio(String name) {
        return main().getByRole(AriaRole.RADIOGROUP, new Locator.GetByRoleOptions().setName("Layout")).getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(Pattern.compile("^" + Pattern.quote(name), Pattern.CASE_INSENSITIVE)));
    }

    public boolean layoutShown(String name) { return visible(layoutRadio(name)); }
    public boolean layoutSelected(String name) { try { return layoutRadio(name).first().isChecked(); } catch (Exception e) { return false; } }
    public boolean layoutEnabled(String name) { try { return layoutRadio(name).first().isEnabled(); } catch (Exception e) { return false; } }

    public String layoutHelp(String name) {
        try {
            Object r = page.evaluate("(n) => { const l=[...document.querySelectorAll('main label')].find(x=>x.innerText.trim().startsWith(n)); return l? l.innerText.replace(/\\s*\\n+\\s*/g,' / ').trim() : ''; }", name);
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    // ---- columns ---------------------------------------------------------------------------

    /** "5 of 5 columns visible. Order top to bottom = left to right." or "" when not shown. */
    public String columnsSummary() {
        try {
            Matcher m = Pattern.compile("\\d+ of \\d+ columns visible[^\\n]*").matcher(main().innerText());
            return m.find() ? m.group().trim() : "";
        } catch (Exception e) { return ""; }
    }

    /** {visible, total} from the summary line, or {-1,-1}. */
    public int[] columnsCount() {
        Matcher m = Pattern.compile("(\\d+) of (\\d+) columns visible").matcher(columnsSummary());
        return m.find() ? new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))} : new int[]{-1, -1};
    }

    public List<String> columnHeaders() {
        List<String> out = new ArrayList<>();
        try { for (String t : main().locator("th").allInnerTexts()) out.add(t.trim()); } catch (Exception ignore) { }
        return out;
    }

    public List<ColumnRow> columnRows() {
        List<ColumnRow> out = new ArrayList<>();
        try {
            Locator rows = main().locator("tbody tr");
            int n = rows.count();
            for (int i = 0; i < n; i++) {
                Locator r = rows.nth(i);
                ColumnRow c = new ColumnRow();
                Locator cells = r.locator("td");
                c.number = cells.count() > 0 ? cells.nth(0).innerText().trim() : "";
                c.name = cells.count() > 1 ? cells.nth(1).innerText().trim() : "";
                Locator show = r.getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName(Pattern.compile("^Show ")));
                Locator pin = r.getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName(Pattern.compile("^Pin ")));
                if (show.count() > 0) { c.visible = show.first().isChecked(); c.visibleEnabled = show.first().isEnabled(); }
                if (pin.count() > 0) { c.pinned = pin.first().isChecked(); c.pinEnabled = pin.first().isEnabled(); }
                Locator up = r.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Move .* up$")));
                Locator down = r.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Move .* down$")));
                c.moveUpEnabled = up.count() > 0 && up.first().isEnabled();
                c.moveDownEnabled = down.count() > 0 && down.first().isEnabled();
                out.add(c);
            }
        } catch (Exception e) { System.out.println("ListingDefaultsPage.columnRows: " + firstLine(e)); }
        return out;
    }

    private Locator showEveryColumn() { return main().getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName("Show every column")); }
    public boolean showEveryColumnShown() { return visible(showEveryColumn()); }
    public boolean showEveryColumnChecked() { try { return showEveryColumn().first().isChecked(); } catch (Exception e) { return false; } }
    public boolean showEveryColumnEnabled() { try { return showEveryColumn().first().isEnabled(); } catch (Exception e) { return false; } }

    // ---- other controls --------------------------------------------------------------------

    /** Names of buttons inside the screen other than the dropdown triggers and the Move up/down buttons. */
    public List<String> otherButtons() {
        List<String> out = new ArrayList<>();
        try {
            Locator b = main().getByRole(AriaRole.BUTTON);
            for (int i = 0; i < b.count(); i++) {
                String n = String.valueOf(b.nth(i).getAttribute("aria-label")), t = b.nth(i).innerText().trim();
                String name = n == null || n.equals("null") || n.isBlank() ? t : n;
                if (name.equals("dropdown trigger") || name.matches("Move .* (up|down)")) continue;
                out.add(name.isBlank() ? "(unnamed)" : name);
            }
        } catch (Exception ignore) { }
        return out;
    }

    public boolean saveShown() {
        for (String n : new String[]{"Save", "Save changes", "Update", "Reset", "Cancel", "Discard"})
            if (visible(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(n).setExact(true)))) return true;
        return false;
    }

    public void scrollToBottom() {
        try { page.evaluate("() => { const m=document.querySelector('main'); [m, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=e.scrollHeight; }); }"); page.waitForTimeout(400); } catch (Exception ignore) { }
    }

    public void scrollToTop() {
        try { page.evaluate("() => { const m=document.querySelector('main'); [m, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=0; }); }"); page.waitForTimeout(300); } catch (Exception ignore) { }
    }

    // ---- the screen's own read calls (GET only) -----------------------------------------------

    /** Every listing screen the screen offers ("Module - Screen"), read with a GET. Empty if the call fails. */
    @SuppressWarnings("unchecked")
    public List<String> apiScreenTitles() {
        try {
            Object r = page.evaluate("async () => { const r=await fetch('/api/config/system/listing/screens',{credentials:'include'}); if(!r.ok) return []; const j=await r.json(); return j.map(x=>String(x.title)); }");
            List<String> out = new ArrayList<>();
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
            return out;
        } catch (Exception e) { System.out.println("ListingDefaultsPage.apiScreenTitles: " + firstLine(e)); return new ArrayList<>(); }
    }

    /** Column settings the server holds for a screen title, as "name|visible|pinned|order|saved" in display order. */
    @SuppressWarnings("unchecked")
    public List<String> apiColumns(String title) {
        try {
            Object r = page.evaluate("async (t) => { const s=await (await fetch('/api/config/system/listing/screens',{credentials:'include'})).json();"
                    + " const e=s.find(x=>x.title===t); if(!e) return []; const r=await fetch('/api/config/system/listing/'+encodeURIComponent(e.pageName)+'?locationId=1',{credentials:'include'});"
                    + " if(!r.ok) return []; const j=await r.json(); j.sort((a,b)=>a.displayOrder-b.displayOrder);"
                    + " return j.map(x=>x.name+'|'+x.visible+'|'+x.pinned+'|'+x.displayOrder+'|'+x.isSaved); }", title);
            List<String> out = new ArrayList<>();
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
            return out;
        } catch (Exception e) { System.out.println("ListingDefaultsPage.apiColumns: " + firstLine(e)); return new ArrayList<>(); }
    }
}
