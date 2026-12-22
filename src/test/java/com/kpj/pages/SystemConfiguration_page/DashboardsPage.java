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
 * System Configuration &gt; <b>Configure Dashboard</b> ({@code /config/dashboards}; the menu and the heading say
 * "Configure Dashboard", the task name says Dashboards) - Page Object for the redesigned nHIS UI.
 *
 * <p>Built from the live screen. Purpose: "Choose up to four panels a user sees on their dashboard." It holds:</p>
 * <ul>
 *   <li>Card <b>User</b>: one required dropdown <b>User*</b> (placeholder "Select user", own search box, one entry per
 *       user of the hospital).</li>
 *   <li>Once a user is chosen, card <b>Dashboard panels</b> with "N of 4 chosen" and one toggle button per panel
 *       (17 when inspected). A chosen panel is pressed and shows its place number 1-4; the others show no number.</li>
 * </ul>
 * <p>There is no Save, Cancel, Reset, Add, Edit, Delete or search box for panels. Choosing a user only reads that user's panels
 * (GET). Whether clicking a panel saves at once is not known, and it would change a real person's dashboard, so this page
 * object has no method that clicks a panel. The session lives in memory: the page is reached through the side menu only.</p>
 */
public class DashboardsPage extends BasePage {

    public DashboardsPage(Page page) { super(page); }

    public static final String ROUTE = "/config/dashboards";
    public static final String HEADING = "Configure Dashboard";
    public static final String PANELS_HEADING = "Dashboard panels";

    /** One panel toggle: name, pressed (chosen), place number shown on it ("" when none). */
    public static final class Panel {
        public String name = "", place = "";
        public boolean chosen;
    }

    /** One panel as the server returns it for a user. */
    public static final class ApiPanel {
        public String id = "", name = "";
        public boolean selected, forDoctor;
    }

    private final List<String> writeCalls = new CopyOnWriteArrayList<>();
    private final List<String> readCalls = new CopyOnWriteArrayList<>();

    private Locator main() { return page.locator("main").first(); }
    private static boolean visible(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }
    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }

    // ---- evidence -------------------------------------------------------------

    public void watch() {
        page.onResponse((Response r) -> {
            Request q = r.request();
            if (!r.url().toLowerCase(Locale.ROOT).contains("/api/")) return;
            String line = q.method() + " " + r.status() + " " + r.url().replaceAll("^https?://[^/]+", "").replaceAll("\\?.*$", "");
            if ("GET".equalsIgnoreCase(q.method())) readCalls.add(line);
            else if (!"OPTIONS".equalsIgnoreCase(q.method()) && !line.contains("/notifications/")) writeCalls.add(line);
        });
    }

    public int mark() { return writeCalls.size() * 10000 + readCalls.size(); }
    public String writesSince(int mark) { return slice(writeCalls, mark / 10000); }

    private static String slice(List<String> l, int from) {
        List<String> s = new ArrayList<>(l.subList(Math.min(from, l.size()), l.size()));
        return s.isEmpty() ? "none" : String.join("; ", s.subList(0, Math.min(5, s.size())));
    }

    // ---- navigation -------------------------------------------------------------

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Configure Dashboard. */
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
            catch (Exception e) { System.out.println("DashboardsPage.navigateViaMenu: " + firstLine(e)); }
            waitForLoaded(30000);
        }
        return onScreen();
    }

    public boolean waitForLoaded(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/dashboards/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            userCombo().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(500);
            return true;
        } catch (Exception e) { System.out.println("DashboardsPage.waitForLoaded: " + firstLine(e)); return false; }
    }

    public boolean onScreen() { return page.url().matches(".*/config/dashboards/?(\\?.*)?(#.*)?$") && visible(main()); }
    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", ""); }

    // ---- header ---------------------------------------------------------------------

    public String heading() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public String description() {
        try { return main().getByText(Pattern.compile("^\\s*Choose up to four panels.*")).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public boolean cardShown(String title) {
        return visible(main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(title).setExact(true)));
    }

    public String userLabel() {
        try { return main().locator("label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*User"))).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    // ---- user dropdown -------------------------------------------------------------------

    private Locator userCombo() { return main().getByRole(AriaRole.COMBOBOX).first(); }
    private Locator trigger() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("dropdown trigger")).first(); }
    private Locator options() { return page.getByRole(AriaRole.OPTION); }

    /** Text shown in the User field: the chosen user, or the placeholder "Select user". */
    public String userValue() {
        try {
            String t = userCombo().innerText().trim();
            if (t.isEmpty()) t = String.valueOf(userCombo().getAttribute("aria-label"));
            return t.replace("null", "").trim();
        } catch (Exception e) { return ""; }
    }

    public boolean openUsers() {
        try {
            trigger().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(700);
            for (int k = 0; k < 10 && options().count() == 0; k++) page.waitForTimeout(300);
            return options().count() > 0 || visible(page.getByRole(AriaRole.SEARCHBOX));
        } catch (Exception e) { System.out.println("DashboardsPage.openUsers: " + firstLine(e)); return false; }
    }

    public void closeUsers() { try { page.keyboard().press("Escape"); page.waitForTimeout(400); } catch (Exception ignore) { } }
    public boolean userSearchShown() { return visible(page.getByRole(AriaRole.SEARCHBOX)); }

    public boolean searchUsers(String text) {
        try {
            page.getByRole(AriaRole.SEARCHBOX).last().fill(text, new Locator.FillOptions().setTimeout(6000));
            page.waitForTimeout(800);
            return true;
        } catch (Exception e) { System.out.println("DashboardsPage.searchUsers: " + firstLine(e)); return false; }
    }

    public List<String> visibleUsers() {
        List<String> out = new ArrayList<>();
        try { for (String t : options().allInnerTexts()) if (!t.isBlank()) out.add(t.trim()); } catch (Exception ignore) { }
        return out;
    }

    /** Choose a user by exact name. Choosing only loads that user's panels (a read). */
    public boolean selectUser(String name) {
        try {
            if (!openUsers()) return false;
            searchUsers(name);
            Locator o = options().filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + Pattern.quote(name) + "\\s*$"))).first();
            o.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(800);
            for (int i = 0; i < 25 && panelsSummary().isEmpty(); i++) page.waitForTimeout(300);
            return userValue().equals(name);
        } catch (Exception e) { System.out.println("DashboardsPage.selectUser: " + firstLine(e)); closeUsers(); return false; }
    }

    // ---- panels ---------------------------------------------------------------------------

    /** "4 of 4 chosen" or "" when the panels card is not shown. */
    public String panelsSummary() {
        try {
            Matcher m = Pattern.compile("\\d+ of \\d+ chosen").matcher(main().innerText());
            return m.find() ? m.group() : "";
        } catch (Exception e) { return ""; }
    }

    /** {chosen, limit} from the summary line, or {-1,-1}. */
    public int[] panelsCount() {
        Matcher m = Pattern.compile("(\\d+) of (\\d+) chosen").matcher(panelsSummary());
        return m.find() ? new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))} : new int[]{-1, -1};
    }

    public List<Panel> panels() {
        List<Panel> out = new ArrayList<>();
        try {
            Locator b = main().locator("button[aria-pressed]");
            for (int i = 0; i < b.count(); i++) {
                String[] lines = b.nth(i).innerText().trim().split("\\s*\\n\\s*");
                Panel p = new Panel();
                p.name = lines.length > 0 ? lines[0].trim() : "";
                p.place = lines.length > 1 ? lines[lines.length - 1].trim() : "";
                p.chosen = "true".equals(b.nth(i).getAttribute("aria-pressed"));
                out.add(p);
            }
        } catch (Exception e) { System.out.println("DashboardsPage.panels: " + firstLine(e)); }
        return out;
    }

    /** Buttons on the screen other than the dropdown trigger and the panel toggles. */
    public List<String> otherButtons() {
        List<String> out = new ArrayList<>();
        try {
            Locator b = main().getByRole(AriaRole.BUTTON);
            for (int i = 0; i < b.count(); i++) {
                Locator x = b.nth(i);
                if (x.getAttribute("aria-pressed") != null) continue;
                String n = x.getAttribute("aria-label");
                String name = n == null || n.isBlank() ? x.innerText().trim() : n;
                if (name.equals("dropdown trigger")) continue;
                out.add(name.isBlank() ? "(unnamed)" : name);
            }
        } catch (Exception ignore) { }
        return out;
    }

    public boolean saveShown() {
        for (String n : new String[]{"Save", "Save changes", "Update", "Reset", "Cancel", "Discard", "Add", "Delete", "Refresh"})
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

    /** Users offered by the dropdown as "id|name", read with a GET. */
    @SuppressWarnings("unchecked")
    public List<String> apiUsers() {
        try {
            Object r = page.evaluate("async () => { const r=await fetch('/api/masterdata/lookups/dashboardUsers?commonId=1',{credentials:'include'}); if(!r.ok) return []; const j=await r.json(); return j.map(x=>x.value+'|'+x.text); }");
            List<String> out = new ArrayList<>();
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
            return out;
        } catch (Exception e) { System.out.println("DashboardsPage.apiUsers: " + firstLine(e)); return new ArrayList<>(); }
    }

    /** Panels the server holds for one user id, in the order returned. */
    @SuppressWarnings("unchecked")
    public List<ApiPanel> apiPanels(String userId) {
        List<ApiPanel> out = new ArrayList<>();
        try {
            Object r = page.evaluate("async (id) => { const r=await fetch('/api/config/system/dashboards?userId='+encodeURIComponent(id),{credentials:'include'}); if(!r.ok) return []; const j=await r.json(); return j.map(x=>x.dashboardId+'|'+x.name+'|'+x.selected+'|'+x.forDoctor); }", userId);
            if (r instanceof List) for (Object o : (List<Object>) r) {
                String[] f = String.valueOf(o).split("\\|", -1);
                ApiPanel p = new ApiPanel();
                p.id = f[0]; p.name = f[1]; p.selected = "true".equals(f[2]); p.forDoctor = "true".equals(f[3]);
                out.add(p);
            }
        } catch (Exception e) { System.out.println("DashboardsPage.apiPanels: " + firstLine(e)); }
        return out;
    }

    /** Names of the chosen panels for many users at once: "userId|name|count" for the first {@code limit} users. */
    @SuppressWarnings("unchecked")
    public List<String> apiChosenCounts(int limit) {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("async (n) => { const u=await (await fetch('/api/masterdata/lookups/dashboardUsers?commonId=1',{credentials:'include'})).json(); const res=[];"
                    + " for (const x of u.slice(0,n)) { const d=await (await fetch('/api/config/system/dashboards?userId='+x.value,{credentials:'include'})).json(); res.push(x.value+'|'+x.text+'|'+d.filter(p=>p.selected).length); } return res; }", limit);
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception e) { System.out.println("DashboardsPage.apiChosenCounts: " + firstLine(e)); }
        return out;
    }
}
