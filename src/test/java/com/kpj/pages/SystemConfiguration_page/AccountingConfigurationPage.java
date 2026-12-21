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
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Accounting Configuration</b> ({@code /config/accounting}) - Page Object for the redesigned nHIS UI.
 *
 * <p>Built from the live screen. What it looks like: a heading, a required <b>Location</b> dropdown, and two sections
 * (<b>Billing</b>, <b>Inventory</b>; links {@code #billing} / {@code #inventory}) stacked on one page. Each section has
 * boxes ("OPD", "IPD", "General", "Doctor Bill", "Referring Doctor Bill"; "Purchase", "Sale", "General") made of three
 * kinds of control:</p>
 * <ul>
 *   <li><b>Switches</b> - a two-button group (role group, e.g. "Single Voucher/Day or Multiple Voucher/Day",
 *       "Single Ledger or Multiple Ledger", "Single or Multiple"); the selected button is the white one.</li>
 *   <li><b>Ledger boxes</b> - searchable text boxes (placeholder "Search ledger"). Their accessible name is the same for
 *       all of them, so each is found from its label ("Cash", "Income", ...) by position: the Nth label of that name on
 *       the page and the first box after it.</li>
 *   <li><b>Tick boxes</b> - inside their label ("Show Concession Ledger", "Separate Refund/Expense A/c",
 *       "Separate Ledger For Return").</li>
 * </ul>
 * <p>There is no Save / OK / Submit button on the page. Editing anything shows the bar
 * <i>"You have unsaved changes. Do you want to save?"</i> with <b>Discard</b> and <b>Save changes</b>; Save changes is the
 * save/submit. The session lives in memory, so the page is never reloaded or opened by typed address - the screen is
 * reopened through the side menu.</p>
 */
public class AccountingConfigurationPage extends BasePage {

    public AccountingConfigurationPage(Page page) { super(page); }

    public static final String ROUTE = "/config/accounting";
    public static final String HEADING = "Accounting Configuration";
    public static final String SAVE_API = "/api/config/system/accounting";

    public static final String VOUCHER = "Single Voucher/Day or Multiple Voucher/Day";
    public static final String LEDGER_MODE = "Single Ledger or Multiple Ledger";
    public static final String SINGLE_MULTI = "Single or Multiple";

    /** One control: {box, kind, label (or group name), occurrence of that label/group on the page, option or ""}. kinds: switch, ledger, tick. */
    public static String[] c(String box, String kind, String label, int occ, String option) {
        return new String[]{box, kind, label, String.valueOf(occ), option};
    }

    /** Section -> boxes, in screen order. */
    public static final List<String[]> BILLING = new ArrayList<>();
    public static final List<String[]> INVENTORY = new ArrayList<>();
    /** Box title -> its controls. Titles are unique here ("General" is split into "Billing General" / "Inventory General"). */
    public static final java.util.Map<String, List<String[]>> BOXES = new java.util.LinkedHashMap<>();

    static {
        for (String[] b : new String[][]{{"OPD", "0"}, {"IPD", "1"}}) {
            int i = Integer.parseInt(b[1]);
            List<String[]> l = new ArrayList<>();
            l.add(c(b[0], "switch", VOUCHER, i, "Single Voucher/Day"));
            l.add(c(b[0], "switch", LEDGER_MODE, i, "Single Ledger"));
            l.add(c(b[0], "ledger", "Income", i, ""));
            l.add(c(b[0], "tick", "Show Concession Ledger", i, ""));
            l.add(c(b[0], "ledger", "Discount", i, ""));
            l.add(c(b[0], "ledger", "Cr (Debtor)", i, ""));
            l.add(c(b[0], "ledger", "Cash", i, ""));
            l.add(c(b[0], "tick", "Separate Refund/Expense A/c", i, ""));
            l.add(c(b[0], "ledger", "Refund", i, ""));
            BOXES.put(b[0], l);
        }
        List<String[]> g = new ArrayList<>();
        g.add(c("Billing General", "ledger", "Deposit / Receipt", 0, ""));
        g.add(c("Billing General", "ledger", "TDS", 0, ""));
        BOXES.put("Billing General", g);
        List<String[]> d = new ArrayList<>();
        d.add(c("Doctor Bill", "switch", VOUCHER, 2, "Single Voucher/Day"));
        d.add(c("Doctor Bill", "ledger", "Payable", 0, ""));
        d.add(c("Doctor Bill", "switch", LEDGER_MODE, 2, "Single Ledger"));
        d.add(c("Doctor Bill", "ledger", "Income", 2, ""));
        BOXES.put("Doctor Bill", d);
        List<String[]> r = new ArrayList<>();
        r.add(c("Referring Doctor Bill", "switch", VOUCHER, 3, "Single Voucher/Day"));
        r.add(c("Referring Doctor Bill", "ledger", "Payable", 1, ""));
        r.add(c("Referring Doctor Bill", "switch", LEDGER_MODE, 3, "Single Ledger"));
        r.add(c("Referring Doctor Bill", "ledger", "Income", 3, ""));
        BOXES.put("Referring Doctor Bill", r);

        List<String[]> p = new ArrayList<>();
        p.add(c("Purchase", "switch", SINGLE_MULTI, 0, "Single"));
        p.add(c("Purchase", "ledger", "Expense", 0, ""));
        p.add(c("Purchase", "tick", "Separate Ledger For Return", 0, ""));
        p.add(c("Purchase", "ledger", "Supplier Return Note", 0, ""));
        p.add(c("Purchase", "switch", VOUCHER, 4, "Single Voucher/Day"));
        p.add(c("Purchase", "ledger", "Payable", 2, ""));
        p.add(c("Purchase", "ledger", "Discount", 2, ""));
        BOXES.put("Purchase", p);
        List<String[]> s = new ArrayList<>();
        s.add(c("Sale", "switch", SINGLE_MULTI, 1, "Single"));
        s.add(c("Sale", "ledger", "Income", 4, ""));
        s.add(c("Sale", "tick", "Separate Ledger For Return", 1, ""));
        s.add(c("Sale", "ledger", "Sale Return", 0, ""));
        s.add(c("Sale", "switch", VOUCHER, 5, "Single Voucher/Day"));
        s.add(c("Sale", "ledger", "Payable", 3, ""));
        s.add(c("Sale", "ledger", "Discount", 3, ""));
        BOXES.put("Sale", s);
        List<String[]> ig = new ArrayList<>();
        ig.add(c("Inventory General", "ledger", "Cash", 2, ""));
        ig.add(c("Inventory General", "ledger", "Write Off", 0, ""));
        BOXES.put("Inventory General", ig);
    }

    /** What each write to the accounting API did: "PUT 405 /api/config/system/accounting allow=GET, HEAD". */
    private final List<String> saveCalls = new CopyOnWriteArrayList<>();
    /** Every API call the screen made (method, status, path - no headers, no bodies, no tokens). */
    private final List<String> apiCalls = new CopyOnWriteArrayList<>();
    /** Set while a ledger search text is typed in the form: Save changes is refused until Discard. */
    private volatile boolean searchDirty = false;

    private Locator main() { return page.locator("main").first(); }

    private static boolean visible(Locator l) {
        try { return l.first().isVisible(); } catch (Exception e) { return false; }
    }

    // ---- network evidence (no blocking: this module saves for real) ----------

    /** Record every write request to the accounting API and the status the server answered. */
    public void watchSaveRequests() {
        page.onResponse((Response r) -> {
            Request q = r.request();
            String path = r.url().replaceAll("^https?://[^/]+", "");
            if (path.toLowerCase(Locale.ROOT).contains("/api/")) apiCalls.add(q.method() + " " + r.status() + " " + path.replaceAll("\\?.*$", ""));
            if (r.url().toLowerCase(Locale.ROOT).contains(SAVE_API) && !"GET".equalsIgnoreCase(q.method())) {
                String allow = "";
                try { String a = r.headers().get("allow"); allow = a == null ? "" : " allow=" + a; } catch (Exception ignore) { }
                saveCalls.add(q.method() + " " + r.status() + " " + path.replaceAll("\\?.*$", "") + allow);
            }
        });
    }

    /** Position in the API call list; pass it to {@link #apiSince(int)} to see what the screen called after this point. */
    public int apiMark() { return apiCalls.size(); }

    /** API calls made since {@code mark}, at most 4 (read calls such as a ledger search included). */
    public String apiSince(int mark) {
        List<String> l = new ArrayList<>(apiCalls.subList(Math.min(mark, apiCalls.size()), apiCalls.size()));
        if (l.isEmpty()) return "none";
        return String.join("; ", l.subList(0, Math.min(4, l.size())));
    }

    /** HTTP method of the last write to the accounting API ("" if none). */
    public String lastSaveMethod() { return saveCalls.isEmpty() ? "" : lastSaveCall().split(" ")[0]; }

    /**
     * Ask the server which methods the accounting endpoint allows (an OPTIONS request: it reads nothing and changes
     * nothing). Used only to explain a 405. Returns "status 200, allow=GET, PUT" or "(not answered)".
     */
    public String optionsProbe() {
        try {
            Object r = page.evaluate("async (u) => { try { const x=await fetch(u,{method:'OPTIONS'}); return 'status '+x.status+', allow='+(x.headers.get('allow')||'(none)'); } catch(e) { return '(not answered)'; } }", SAVE_API);
            return r == null ? "(not answered)" : r.toString();
        } catch (Exception e) { return "(not answered)"; }
    }

    public int saveCallCount() { return saveCalls.size(); }
    public String lastSaveCall() { return saveCalls.isEmpty() ? "" : saveCalls.get(saveCalls.size() - 1); }
    /** HTTP status of the last write to the accounting API, or -1. */
    public int lastSaveStatus() {
        try { return Integer.parseInt(lastSaveCall().split(" ")[1]); } catch (Exception e) { return -1; }
    }

    // ---- navigation ------------------------------------------------------

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Accounting Configuration. */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onScreen(); attempt++) {
            Locator link = page.locator("a[href='" + ROUTE + "']");
            if (!visible(link)) {
                Locator group = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("System Configuration").setExact(true));
                if (!visible(group)) {
                    try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu"))
                            .first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                    waitForAngular(600);
                }
                try { group.first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                waitForAngular(600);
            }
            try { link.first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) {
                System.out.println("AccountingConfigurationPage.navigateViaMenu: " + String.valueOf(e.getMessage()).split("\\n")[0]);
            }
            waitForLoaded(30000);
        }
        return onScreen();
    }

    /** Leave the screen through the menu (User Role) and come back, so the screen reads the saved values again. */
    public boolean reopenViaMenu() {
        try {
            Locator other = page.locator("a[href='/config/roles']");
            if (!visible(other)) {
                try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("System Configuration").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
            }
            other.first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForURL(Pattern.compile(".*/config/roles.*"), new Page.WaitForURLOptions().setTimeout(15000));
        } catch (Exception e) {
            System.out.println("AccountingConfigurationPage.reopenViaMenu(away): " + String.valueOf(e.getMessage()).split("\\n")[0]);
        }
        return navigateViaMenu();
    }

    public boolean waitForLoaded(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/accounting/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING)).first()
                    .waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            ledgerBox("Cash", 0).waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(600);
            return true;
        } catch (Exception e) {
            System.out.println("AccountingConfigurationPage.waitForLoaded: " + String.valueOf(e.getMessage()).split("\\n")[0]);
            return false;
        }
    }

    public boolean onScreen() {
        return page.url().matches(".*/config/accounting/?(\\?.*)?(#.*)?$") && visible(main());
    }

    public String currentScreen() {
        return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", "");
    }

    // ---- location + sections ------------------------------------------------

    private Locator location() {
        return main().getByRole(AriaRole.COMBOBOX, new Locator.GetByRoleOptions().setName(Pattern.compile("^(?!Search ledger).+$"))).first();
    }

    public boolean locationShown() { return visible(location()); }

    public boolean locationRequired() { return visible(main().getByText(Pattern.compile("^\\s*Location\\s*\\*\\s*$"))); }

    /** The hospital shown in the Location box (a hospital name, not a configuration value). */
    public String locationText() {
        try {
            String v = location().inputValue();
            if (v != null && !v.isBlank()) return v.trim();
        } catch (Exception ignore) { }
        try { return String.valueOf(location().getAttribute("aria-label")).trim(); } catch (Exception e) { return ""; }
    }

    /** Opens the Location list, reads the hospitals offered, and closes it again without choosing. */
    public List<String> locationOptions() {
        List<String> out = new ArrayList<>();
        try {
            Locator trigger = main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("dropdown trigger")).first();
            trigger.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(500);
            Locator opts = page.getByRole(AriaRole.OPTION);
            for (int i = 0; i < Math.min(opts.count(), 50); i++) out.add(opts.nth(i).innerText().replaceAll("\\s+", " ").trim());
        } catch (Exception e) {
            System.out.println("AccountingConfigurationPage.locationOptions: " + String.valueOf(e.getMessage()).split("\\n")[0]);
        } finally {
            try { page.keyboard().press("Escape"); } catch (Exception ignore) { }
        }
        return out;
    }

    public boolean sectionLinkShown(String section) {
        return visible(main().locator("a[href='#" + section.toLowerCase(Locale.ROOT) + "']"));
    }

    /** Click a section link ("Billing" / "Inventory") and report whether its heading is then on screen. */
    public boolean openSection(String section) {
        try {
            main().locator("a[href='#" + section.toLowerCase(Locale.ROOT) + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(600);
        } catch (Exception e) { return false; }
        return visible(main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(section).setExact(true)));
    }

    // ---- controls ----------------------------------------------------------

    private Locator labelNamed(String text, int occ) {
        return main().locator("label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + Pattern.quote(text) + "\\s*$"))).nth(occ);
    }

    /** The ledger search box that follows the {@code occ}-th label called {@code label}. */
    public Locator ledgerBox(String label, int occ) {
        return labelNamed(label, occ).locator("xpath=following::input[1]");
    }

    public Locator tickBox(String label, int occ) {
        return labelNamed(label, occ).locator("input[type=checkbox]");
    }

    public Locator switchGroup(String groupName, int occ) {
        return main().getByRole(AriaRole.GROUP, new Locator.GetByRoleOptions().setName(groupName).setExact(true)).nth(occ);
    }

    /** Is the control of this kind there? Used by the layout checks. */
    public boolean controlShown(String[] ctl) {
        try {
            switch (ctl[1]) {
                case "switch": {
                    Locator g = switchGroup(ctl[2], Integer.parseInt(ctl[3]));
                    return visible(g) && g.getByRole(AriaRole.BUTTON).count() == 2;
                }
                case "tick": return tickBox(ctl[2], Integer.parseInt(ctl[3])).count() > 0 && visible(labelNamed(ctl[2], Integer.parseInt(ctl[3])));
                default: {
                    Locator b = ledgerBox(ctl[2], Integer.parseInt(ctl[3]));
                    return b.count() > 0 && visible(b);
                }
            }
        } catch (Exception e) { return false; }
    }

    public boolean ledgerEditable(String label, int occ) {
        try { return ledgerBox(label, occ).isEditable(); } catch (Exception e) { return false; }
    }

    public boolean ledgerHasValue(String label, int occ) {
        try { String v = ledgerBox(label, occ).inputValue(); return v != null && !v.isBlank(); } catch (Exception e) { return false; }
    }

    /** Ledger names are accounting ledgers, not secrets; used to type the start of the current name into the search. */
    public String ledgerValue(String label, int occ) {
        try { return ledgerBox(label, occ).inputValue().trim(); } catch (Exception e) { return ""; }
    }

    public boolean tickChecked(String label, int occ) {
        try { return tickBox(label, occ).isChecked(); } catch (Exception e) { return false; }
    }

    public void setTick(String label, int occ, boolean on) {
        Locator t = tickBox(label, occ);
        try {
            t.scrollIntoViewIfNeeded();
            if (t.isChecked() != on) { if (on) t.check(new Locator.CheckOptions().setTimeout(6000)); else t.uncheck(new Locator.UncheckOptions().setTimeout(6000)); }
        } catch (Exception e) {
            System.out.println("AccountingConfigurationPage.setTick(" + label + "): " + String.valueOf(e.getMessage()).split("\\n")[0]);
        }
        waitForAngular(300);
    }

    private static final String NORM = "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();";

    /** Text of the selected button of a switch: attribute first, then class, then the white background of the selected pill. */
    private static final String SELECTED_FN = NORM
            + " const sel=g=>{ const bs=[...g.querySelectorAll('button')];"
            + " const attr=b=>{ for(const a of ['aria-pressed','aria-checked','aria-selected','data-state','data-active']){ const v=b.getAttribute(a); if(v!==null) return /^(true|on|active|checked)$/i.test(v); } return null; };"
            + " const at=bs.map(attr); if(at.length && at.every(x=>x!==null)){ const i=at.findIndex(x=>x); return i<0?'':norm(bs[i].textContent); }"
            + " const cls=bs.map(b=>/(^|[\\s_-])(active|selected|checked|is-on|on)([\\s_-]|$)/i.test(String(b.className)));"
            + " if(cls.filter(x=>x).length===1) return norm(bs[cls.indexOf(true)].textContent);"
            + " const sc=bs.map(b=>{ const cs=getComputedStyle(b); const bg=cs.backgroundColor; const t=(bg==='rgba(0, 0, 0, 0)'||bg==='transparent')?0:1; return t*10+(parseInt(cs.fontWeight)||400)/100; });"
            + " const max=Math.max(...sc); if(sc.filter(x=>x===max).length!==1) return ''; return norm(bs[sc.indexOf(max)].textContent); };";

    /** Which option of the switch is selected ("" if it cannot be told). */
    public String switchSelected(String groupName, int occ) {
        try {
            Object r = switchGroup(groupName, occ).evaluate("g => { " + SELECTED_FN + " return sel(g); }");
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    public void clickSwitch(String groupName, int occ, String option) {
        try {
            Locator b = switchGroup(groupName, occ).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(option).setExact(true));
            b.scrollIntoViewIfNeeded();
            b.click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) {
            System.out.println("AccountingConfigurationPage.clickSwitch(" + option + "): " + String.valueOf(e.getMessage()).split("\\n")[0]);
        }
        waitForAngular(300);
    }

    /** The other option of a two-button switch. */
    public String otherOption(String groupName, int occ) {
        try {
            Locator bs = switchGroup(groupName, occ).getByRole(AriaRole.BUTTON);
            String sel = switchSelected(groupName, occ);
            for (int i = 0; i < bs.count(); i++) {
                String t = bs.nth(i).innerText().replaceAll("\\s+", " ").trim();
                if (!t.equals(sel)) return t;
            }
        } catch (Exception ignore) { }
        return "";
    }

    /** Every stored value of the form in one string (switch choices, tick boxes, ledger names) - to prove a change, a restore, or no change. */
    public String snapshot() {
        try {
            Object r = page.evaluate("() => { " + SELECTED_FN + " const m=document.querySelector('main'); const out=[];"
                    + " m.querySelectorAll('[role=group]').forEach(g=>out.push('S:'+sel(g)));"
                    + " m.querySelectorAll('input').forEach(e=>out.push(e.type==='checkbox'?'C:'+e.checked:'T:'+e.value));"
                    + " return out.join('|'); }");
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    /** Every setting as "Box > control = value", for the report's record of the original values. */
    public String readableState() {
        List<String> out = new ArrayList<>();
        for (java.util.Map.Entry<String, List<String[]>> box : BOXES.entrySet()) {
            for (String[] ctl : box.getValue()) {
                int occ = Integer.parseInt(ctl[3]);
                String v;
                switch (ctl[1]) {
                    case "switch": v = switchSelected(ctl[2], occ); break;
                    case "tick": v = tickChecked(ctl[2], occ) ? "ticked" : "not ticked"; break;
                    default: v = ledgerValue(ctl[2], occ); if (v.isEmpty()) v = "(empty)";
                }
                out.add(box.getKey() + " > " + (ctl[1].equals("switch") ? "switch " + ctl[4].split("/")[0] : ctl[2]) + " = " + (v.isEmpty() ? "(unreadable)" : v));
            }
        }
        return String.join("; ", out);
    }

    /** True when every switch of the snapshot could be read (a blank switch means the page changed and writing is unsafe). */
    public static boolean snapshotUsable(String snap) {
        if (snap == null || snap.isBlank()) return false;
        for (String e : snap.split("\\|", -1)) if (e.equals("S:")) return false;
        return snap.contains("T:");
    }

    /** How many controls differ between two snapshots (-1 if they are not comparable). */
    public static int diffCount(String a, String b) {
        String[] x = a.split("\\|", -1), y = b.split("\\|", -1);
        if (x.length != y.length) return -1;
        int n = 0;
        for (int i = 0; i < x.length; i++) if (!x[i].equals(y[i])) n++;
        return n;
    }

    // ---- unsaved-changes bar + save ----------------------------------------------

    public boolean unsavedBarShown() { return visible(page.getByText("You have unsaved changes")); }

    private Locator saveChangesButton() { return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save changes")); }
    private Locator discardButton() { return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Discard")); }

    public boolean saveChangesShown() { return visible(saveChangesButton()); }
    public boolean discardShown() { return visible(discardButton()); }

    /** True if any button on the screen is called OK (the screen has none; kept as evidence). */
    public boolean okButtonShown() {
        return visible(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(Pattern.compile("^\\s*OK\\s*$", Pattern.CASE_INSENSITIVE))));
    }

    public void discard() {
        if (!discardShown()) { searchDirty = false; return; }
        try { discardButton().first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) {
            System.out.println("AccountingConfigurationPage.discard: " + String.valueOf(e.getMessage()).split("\\n")[0]);
        }
        for (int i = 0; i < 10 && unsavedBarShown(); i++) page.waitForTimeout(300);
        waitForAngular(300);
        if (!unsavedBarShown()) searchDirty = false;
    }

    /** Screenshot taken while the last message was on screen. */
    public byte[] messagePng;

    /** Click Save changes and return the message the screen showed: "error|text", "success|text" or "" if none appeared. */
    public String saveChanges() {
        if (searchDirty) return "(Save refused: a ledger search text is still in the form - Discard first)";
        armMessageCapture();
        try {
            saveChangesButton().first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) {
            return "(Save changes could not be clicked: " + String.valueOf(e.getMessage()).split("\\n")[0] + ")";
        }
        return readMessage();
    }

    private void armMessageCapture() {
        page.evaluate("() => { window.__acMsgs=[]; if(window.__acObs) window.__acObs.disconnect();"
                + " const grab=()=>document.querySelectorAll('[role=alert],[role=alertdialog],[role=status],[class*=toast i],[class*=snack i],[class*=notif i]').forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(!t || t.length>400) return;"
                + "   const cls=String(el.className||'')+' '+((el.firstElementChild&&el.firstElementChild.className)||'');"
                + "   const kind=/(error|danger|fail)/i.test(cls)||/failure|error|not allowed|invalid|required/i.test(t)?'error':(/(success)/i.test(cls)||/success|saved|updated/i.test(t)?'success':'info');"
                + "   const v=kind+'|'+t; if(!window.__acMsgs.includes(v)) window.__acMsgs.push(v); });"
                + " window.__acObs=new MutationObserver(grab); window.__acObs.observe(document.body,{childList:true,subtree:true,characterData:true}); grab(); }");
    }

    private String readMessage() {
        try {
            page.waitForFunction("() => (window.__acMsgs||[]).length>0", null, new Page.WaitForFunctionOptions().setTimeout(8000));
        } catch (Exception ignore) { }
        try { messagePng = page.screenshot(new Page.ScreenshotOptions().setTimeout(6000)); } catch (Exception ignore) { messagePng = null; }
        Object r = page.evaluate("() => (window.__acMsgs||[]).join(' || ')");
        return r == null ? "" : r.toString();
    }

    // ---- ledger search (typing in the form only; Discard afterwards) ------------------

    /**
     * Type {@code text} in a ledger box (replacing what is there) and return what the list shows: the option names, or
     * "No results found". The form is left changed - call {@link #discard()} afterwards.
     */
    public String searchLedger(String label, int occ, String text) {
        Locator b = ledgerBox(label, occ);
        searchDirty = true;
        try {
            b.scrollIntoViewIfNeeded();
            b.click(new Locator.ClickOptions().setTimeout(6000));
            b.fill("");
            b.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(60));
            page.waitForTimeout(1200);
            if (visible(page.getByText("No results found"))) return "No results found";
            Locator opts = page.getByRole(AriaRole.OPTION);
            List<String> names = new ArrayList<>();
            for (int i = 0; i < Math.min(opts.count(), 10); i++) names.add(opts.nth(i).innerText().replaceAll("\\s+", " ").trim());
            return names.isEmpty() ? "(no list shown)" : String.join(" / ", names);
        } catch (Exception e) {
            return "(search failed: " + String.valueOf(e.getMessage()).split("\\n")[0] + ")";
        }
    }

    public void closeList() { try { page.keyboard().press("Escape"); } catch (Exception ignore) { } }
}
