package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>User</b> - Page Object for the redesigned nHIS UI.
 *
 * <p>Observed live (nhistestl2.sancyberhad.com):</p>
 * <ul>
 *   <li>Routes: list {@code /config/users}, add form {@code /config/users/new}. The session is held in memory,
 *       so the screen is reached through the side menu, never by typing a URL.</li>
 *   <li>Menu: <b>System Configuration</b> group button -&gt; link <b>User</b> ({@code href=/config/users}).
 *       The drawer may be collapsed: <b>Toggle menu</b> opens it.</li>
 *   <li>The list has an <b>Add user</b> link.</li>
 *   <li>Add form: tablist "User sections" = <b>User Details</b>, <b>Inventory Details</b>,
 *       <b>Report Field Settings</b>, <b>Integration Access Control</b>. ONE <b>Submit</b> saves all four tabs
 *       ("New user: these settings are saved together with the User Details").</li>
 *   <li>Dropdowns (Payable Type, Payable, OPD Waiting Area, Sub Group) are searchable custom lists: a combobox +
 *       "dropdown trigger" button, the choices are {@code role=option}. Payable is a cascade off Payable Type.</li>
 *   <li>Report Field Settings tables are regions of "Visible: ..." checkboxes, most already ticked.</li>
 * </ul>
 *
 * <p>No AngularJS ({@code ng-model}/{@code ng-click}) selector and no native {@code <select>} is used. Controls are
 * found by role, accessible name and visible label text.</p>
 *
 * <p>This screen creates a LOGIN ACCOUNT. The password is a throwaway value for the QA environment only.</p>
 */
public class UserPage extends BasePage {

    public UserPage(Page page) { super(page); }

    public static final String LIST_ROUTE = "/config/users";
    public static final String ADD_ROUTE = "/config/users/new";
    /** Throwaway password for the QA account this flow creates. */
    public static final String TEST_PASSWORD = "Qa@Test12345";

    public String lastLoginId = "", lastPayableType = "", lastPayable = "",
            lastWaitingArea = "", lastDepositType = "(not asserted)", lastLocation = "", lastRight = "";
    /** Screenshot taken when Submit's result was read (the toast auto-dismisses). */
    public byte[] toastPng;
    /** Every toast / alert raised by the last Submit, joined. */
    public String lastToasts = "";

    private static final Pattern PAYABLE_PLACEHOLDER = Pattern.compile("^\\s*-*\\s*select\\s*-*\\s*$", Pattern.CASE_INSENSITIVE);

    /** JS helpers shared by every page.evaluate below. */
    private static final String JS = "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
            + "const vis=e=>!!e && e.getClientRects().length>0;"
            + "const regionName=r=>{ let n=r.getAttribute('aria-label');"
            + "  if(!n){ const id=r.getAttribute('aria-labelledby'); const t=id?document.getElementById(id.split(' ')[0]):null; n=t?t.textContent:''; }"
            + "  if(!n){ const h=r.querySelector('h1,h2,h3,h4,h5,h6'); n=h?h.textContent:''; }"
            + "  return norm(n).replace(/\\s*\\d+\\s*\\/\\s*\\d+\\s*$/,''); };";

    // ---- small helpers ---------------------------------------------------

    private boolean visible(Locator l) {
        try { return l.first().isVisible(); } catch (Exception e) { return false; }
    }

    private boolean tryClick(Locator l, boolean force) {
        try { l.first().click(new Locator.ClickOptions().setTimeout(6000).setForce(force)); return true; }
        catch (Exception e) { System.out.println("UserPage click failed: " + e.getMessage()); return false; }
    }

    private Locator loginIdBox() {
        return page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Login ID"));
    }

    private static int intOf(Object o) { return o instanceof Number ? ((Number) o).intValue() : 0; }

    // ---- navigation ------------------------------------------------------

    /** <b>System Configuration</b> -&gt; <b>User</b> through the side menu ({@code /config/users}). */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onScreen(); attempt++) {
            Locator userLink = page.locator("a[href='/config/users']");
            if (!visible(userLink)) {
                Locator group = page.getByRole(AriaRole.BUTTON,
                        new Page.GetByRoleOptions().setName("System Configuration").setExact(true));
                if (!visible(group)) {
                    // drawer collapsed (narrow viewport) - open it
                    tryClick(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")), false);
                    waitForAngular(600);
                }
                tryClick(group, false);
                waitForAngular(600);
            }
            if (visible(userLink)) tryClick(userLink, false);
            try {
                page.waitForURL(Pattern.compile(".*/config/users/?(\\?.*)?$"), new Page.WaitForURLOptions().setTimeout(8000));
                page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add user")).first()
                        .waitFor(new Locator.WaitForOptions().setTimeout(8000));
            } catch (Exception ignore) { }
        }
        return onScreen();
    }

    /** Page heading + path, for the "which screen did we land on" messages. */
    public String currentScreen() {
        Object o = page.evaluate("() => { " + JS + " const h=document.querySelector('main h1,main h2,h1,h2');"
                + " return norm(h?h.textContent:'') + ' @ ' + location.pathname; }");
        return o == null ? "" : o.toString();
    }

    /** On the User list (route {@code /config/users}) with its <b>Add user</b> link. */
    public boolean onScreen() {
        return page.url().matches(".*/config/users/?(\\?.*)?$")
                && visible(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add user")));
    }

    /** Click <b>Add user</b> and wait for the entry form ({@code /config/users/new}). */
    public boolean clickAdd() {
        if (onAddForm()) return true;
        tryClick(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add user")), false);
        try { loginIdBox().first().waitFor(new Locator.WaitForOptions().setTimeout(8000)); } catch (Exception ignore) { }
        return onAddForm();
    }

    public boolean onAddForm() {
        return page.url().contains(ADD_ROUTE) && visible(loginIdBox());
    }

    // ---- searchable custom dropdowns --------------------------------------

    /** Visible order of the dropdowns on the User Details tab - used only if the label walk finds nothing. */
    private static int dropdownOrder(String label) {
        switch (label) {
            case "Payable Type": return 0;
            case "Payable": return 1;
            case "OPD Waiting Area": return 2;
            case "Sub Group": return 3;
            default: return -1;
        }
    }

    /** Tag the trigger (dropdown button, else combobox) that belongs to {@code label}; false if not found. */
    private boolean tagTrigger(String label) {
        Object r = page.evaluate("([lbl,order]) => { " + JS
                + " document.querySelectorAll('#__ddTrig').forEach(e=>e.removeAttribute('id'));"
                + " const lab=[...document.querySelectorAll('label')].find(l=>vis(l) && norm(l.textContent).replace(/\\s*\\*$/,'')===lbl);"
                + " let t=null;"
                + " if(lab){ let s=lab.nextElementSibling;"
                + "   while(s && !t){ t = s.matches('button')? s : (s.querySelector('button[aria-label*=\"dropdown\" i]')||s.querySelector('[role=combobox]')); s=s.nextElementSibling; }"
                + "   if(!t && lab.parentElement) t=lab.parentElement.querySelector('button[aria-label*=\"dropdown\" i]')||lab.parentElement.querySelector('[role=combobox]'); }"
                + " if(!t && order>=0){ const p=document.querySelector('[role=tabpanel]')||document;"
                + "   const all=[...p.querySelectorAll('[role=combobox]')].filter(e=>vis(e) && e.tagName!=='SELECT'); t=all[order]||null; }"
                + " if(!t) return false; t.id='__ddTrig'; return true; }", new Object[]{label, dropdownOrder(label)});
        return Boolean.TRUE.equals(r);
    }

    /** Escape only if a list is still open, then wait for it to close. */
    private void closeDropdown() {
        if (page.getByRole(AriaRole.OPTION).count() == 0) return;
        page.keyboard().press("Escape");
        for (int i = 0; i < 15 && page.getByRole(AriaRole.OPTION).count() > 0; i++) page.waitForTimeout(100);
    }

    /** Open the dropdown for {@code label}; true once at least one {@code role=option} is showing. */
    private boolean openDropdown(String label) {
        closeDropdown();
        if (!tagTrigger(label)) return false;
        if (!tryClick(page.locator("#__ddTrig"), false)) return false;
        try { page.getByRole(AriaRole.OPTION).first().waitFor(new Locator.WaitForOptions().setTimeout(8000)); }
        catch (Exception e) { return false; }
        page.waitForTimeout(300);
        return true;
    }

    /** Every real option text of a dropdown (leaves it closed). */
    private List<String> optionTexts(String label) {
        List<String> out = new ArrayList<>();
        if (!openDropdown(label)) return out;
        for (String t : page.getByRole(AriaRole.OPTION).allInnerTexts()) {
            t = t.trim();
            if (!t.isEmpty() && !PAYABLE_PLACEHOLDER.matcher(t).matches()) out.add(t);
        }
        closeDropdown();
        return out;
    }

    /**
     * Choose {@code optionName} (exact, case-insensitive) in the dropdown for {@code label}, or the first real option
     * when {@code optionName} is null. Returns the chosen text, or "" when nothing could be chosen (empty list).
     */
    private String pickDropdown(String label, String optionName) {
        if (!openDropdown(label)) return "";
        try {
            Locator opts = page.getByRole(AriaRole.OPTION);
            for (int i = 0; i < opts.count(); i++) {
                String t = opts.nth(i).innerText().trim();
                if (t.isEmpty() || PAYABLE_PLACEHOLDER.matcher(t).matches()) continue;
                if (optionName != null && !t.equalsIgnoreCase(optionName)) continue;
                opts.nth(i).click(new Locator.ClickOptions().setTimeout(6000));
                page.waitForTimeout(500);
                return t;
            }
        } catch (Exception e) { System.out.println("pickDropdown(" + label + "): " + e.getMessage()); }
        closeDropdown();
        return "";
    }

    /** The text currently shown in the dropdown for {@code label} ("" while it still shows --Select--). */
    private String dropdownValue(String label) {
        if (!tagTrigger(label)) return "";
        Object r = page.evaluate("() => { const t=document.getElementById('__ddTrig'); if(!t) return '';"
                + " let n=t; for(let i=0;i<4&&n;i++){ const c=n.matches('[role=combobox]')?n:n.querySelector('[role=combobox]');"
                + "   if(c){ const v=(c.value||c.getAttribute('aria-label')||c.textContent||'').replace(/\\s+/g,' ').trim(); return v; } n=n.parentElement; } return ''; }");
        String v = r == null ? "" : r.toString().trim();
        return PAYABLE_PLACEHOLDER.matcher(v).matches() ? "" : v;
    }

    // ---- User Details tab --------------------------------------------------

    public String newLoginId() { return "QAUSER" + (System.currentTimeMillis() % 100000000L); }

    /**
     * Select <b>Payable Type</b> then <b>Payable</b> (cascade), enter <b>Login ID</b>, <b>Password</b>,
     * <b>Confirm Password</b>. Format: {@code PayableType=.. | Payable=.. | LoginID=.. | Password=set | ConfirmPassword=set}.
     */
    public String fillUserDetails() {
        lastPayableType = pickDropdown("Payable Type", "Doctor");
        if (lastPayableType.isEmpty()) lastPayableType = pickDropdown("Payable Type", null);
        waitForAngular(1200);                       // Payable loads after the type is chosen
        lastPayable = lastPayableType.isEmpty() ? "" : pickDropdown("Payable", null);

        lastLoginId = newLoginId();
        boolean idOk = setText(loginIdBox(), lastLoginId);
        boolean pwOk = setText(page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Password").setExact(true)), TEST_PASSWORD);
        boolean cpOk = setText(page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Confirm Password").setExact(true)), TEST_PASSWORD);

        return "PayableType=" + (lastPayableType.isEmpty() ? "(none)" : lastPayableType)
                + " | Payable=" + (lastPayable.isEmpty() ? "(none)" : lastPayable)
                + " | LoginID=" + (idOk ? lastLoginId : "(no field)")
                + " | Password=" + (pwOk ? "set" : "(no field)")
                + " | ConfirmPassword=" + (cpOk ? "set" : "(no field)");
    }

    private boolean setText(Locator box, String value) {
        try { box.first().fill(value, new Locator.FillOptions().setTimeout(6000)); return true; }
        catch (Exception e) { System.out.println("UserPage fill failed: " + e.getMessage()); return false; }
    }

    /**
     * Payable Types differ in how many Payables they carry (some have none on a given environment). When the first
     * pick left Payable empty, walk the Payable Types until one yields a Payable. Returns what was chosen.
     */
    public String ensurePayableSelected() {
        if (!lastPayableType.isEmpty() && !lastPayable.isEmpty()) return "already set: " + lastPayableType + " / " + lastPayable;
        List<String> types = optionTexts("Payable Type");
        int tried = 0;
        for (String type : types) {
            if (tried++ >= 15) break;
            if (pickDropdown("Payable Type", type).isEmpty()) continue;
            waitForAngular(1200);
            String p = pickDropdown("Payable", null);
            if (!p.isEmpty()) {
                lastPayableType = type; lastPayable = p;
                return "tried " + tried + " Payable Type(s) -> " + type + " / " + p;
            }
        }
        return "no Payable Type offered a Payable (" + types.size() + " types, " + tried + " tried)";
    }

    /** Tick a <b>Location Details</b> row, then pick an <b>OPD Waiting Area</b>. */
    public String fillLocationAndTypes() {
        Object loc = page.evaluate("() => { " + JS
                + " document.querySelectorAll('#__usrLoc').forEach(e=>e.removeAttribute('id'));"
                + " const h=[...document.querySelectorAll('h1,h2,h3,h4,h5,h6')].find(x=>vis(x) && /^location details$/i.test(norm(x.textContent)));"
                + " let t=h; while(t && !(t.querySelector && t.querySelector('table'))) t=t.nextElementSibling;"
                + " const tb=t? t.querySelector('table'):null; if(!tb) return '';"
                + " const c=[...tb.querySelectorAll('input[type=checkbox]')].find(x=>!/^(select every|default)/i.test(x.getAttribute('aria-label')||''));"
                + " if(!c) return ''; c.id='__usrLoc'; return (c.checked?'ALREADY|':'TICK|')+(c.getAttribute('aria-label')||''); }");
        String lv = loc == null ? "" : loc.toString();
        if (lv.startsWith("TICK")) tryClick(page.locator("#__usrLoc"), true);
        lastLocation = lv.isEmpty() ? "" : lv.substring(lv.indexOf('|') + 1);
        lastWaitingArea = pickDropdown("OPD Waiting Area", null);
        return "Location=" + (lastLocation.isEmpty() ? "(none)" : lastLocation)
                + "; OPDWaitingArea=" + (lastWaitingArea.isEmpty() ? "(not found)" : lastWaitingArea);
    }

    /** Kept for the existing report: Deposit/Receipt Type is not asserted (the field is now "Sub Group"). */
    public String ensureDepositReceiptType() { return lastDepositType; }

    /** Tick one not-yet-ticked checkbox in the "User rights" group. */
    public String tickUserRight() {
        Object r = page.evaluate("() => { document.querySelectorAll('#__usrRight').forEach(e=>e.removeAttribute('id'));"
                + " const g=document.querySelector('[role=group][aria-label=\"User rights\"]')||document.querySelector('[role=tabpanel]');"
                + " if(!g) return ''; const c=[...g.querySelectorAll('input[type=checkbox]')].find(x=>!x.checked && !x.disabled);"
                + " if(!c) return ''; c.id='__usrRight';"
                + " return c.getAttribute('aria-label')||((c.closest('label')||{}).textContent||'right').trim(); }");
        String name = r == null ? "" : r.toString().trim();
        if (name.isEmpty()) return "(no unticked right found)";
        tryClick(page.locator("#__usrRight"), true);
        boolean on = Boolean.TRUE.equals(page.evaluate("() => { const e=document.getElementById('__usrRight'); return !!(e&&e.checked); }"));
        lastRight = name;
        return name + (on ? " (ticked)" : " (click-failed)");
    }

    // ---- tabs --------------------------------------------------------------

    private String clickTab(String regex) {
        Locator tab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions()
                .setName(Pattern.compile(regex, Pattern.CASE_INSENSITIVE)));
        if (!visible(tab)) return "tab not found";
        if (!tryClick(tab, false)) return "click-failed";
        waitForAngular(700);
        return "clicked";
    }

    public String clickInventoryDetails1Tab() { return clickTab("^\\s*inventory details\\s*1?\\s*$"); }
    public String clickReportFieldSettingsTab() { return clickTab("^\\s*report field settings\\s*$"); }
    public String clickIntegrationAccessControlTab() { return clickTab("^\\s*integration access control\\s*$"); }

    /** The redesigned Inventory Details tab has no inner Add button (tables are inline) - a no-op the test accepts. */
    public String clickAddInInventoryTab() { return "no Add button (tables are inline in the redesigned UI)"; }

    /** Tab names currently on screen, for diagnostics. */
    public String describeTabs() {
        Object o = page.evaluate("() => [...document.querySelectorAll('[role=tab]')].map(t=>(t.textContent||'').trim()).join(' | ')");
        return o == null ? "" : o.toString();
    }

    // ---- checkboxes in the active tab ---------------------------------------

    /**
     * One data checkbox in each region (or, if the tab has no regions, each table) of the ACTIVE tab. The header
     * "Select every"/"Show every"/"Default:" boxes are skipped. A table with a box already ticked counts as satisfied.
     * Result: {@code tables=N; ticked=M [..]}.
     */
    public String tickCheckboxInEachTable() {
        int n = intOf(page.evaluate("() => { " + JS + " const p=document.querySelector('[role=tabpanel]')||document;"
                + " const r=[...p.querySelectorAll('[role=region],section[aria-label],section[aria-labelledby]')].filter(vis);"
                + " return r.length? r.length : [...p.querySelectorAll('table')].filter(vis).length; }"));
        int ok = 0; StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            String res = tickInContainer(i, null);
            sb.append(res).append("; ");
            if (res.contains(": ticked") || res.contains("already selected")) ok++;
        }
        return "tables=" + n + "; ticked=" + ok + " [" + sb.toString().trim() + "]";
    }

    /** One checkbox in each NAMED region of the active tab (Report Field Settings). */
    public String tickCheckboxInNamedTables(String[] names) {
        StringBuilder sb = new StringBuilder();
        for (String nm : names) sb.append(tickInContainer(-1, nm)).append("; ");
        return sb.toString().trim();
    }

    /** idx &gt;= 0: the idx-th visible region/table; otherwise the region called {@code name}. */
    private String tickInContainer(int idx, String name) {
        Object r = page.evaluate("([idx,name]) => { " + JS
                + " document.querySelectorAll('#__cbTick').forEach(e=>e.removeAttribute('id'));"
                + " const p=document.querySelector('[role=tabpanel]')||document;"
                + " let list=[...p.querySelectorAll('[role=region],section[aria-label],section[aria-labelledby]')].filter(vis);"
                + " if(!list.length) list=[...p.querySelectorAll('table')].filter(vis);"
                + " const c = name ? list.find(x=>regionName(x)===name) : list[idx];"
                + " const label = name || (c && regionName(c)) || ('table '+(idx+1));"
                + " if(!c) return label+': (table not found)';"
                + " const all=[...c.querySelectorAll('input[type=checkbox]')].filter(x=>{"
                + "   const al=x.getAttribute('aria-label')||'';"
                + "   if(/^(select every|show every|select all|default:)/i.test(al)) return false;"
                + "   if(x.closest('thead')) return false;"
                + "   const row=x.closest('tr,[role=row]'); if(row && /^\\s*(integrated system|approval amount)/i.test(norm(row.textContent))) return false;"
                + "   return !x.disabled; });"
                + " if(!all.length) return label+': (no data)';"
                + " const on=all.filter(x=>x.checked).length;"
                + " if(on>0) return label+': records already selected - skipped ('+on+'/'+all.length+')';"
                + " all[0].id='__cbTick'; return label+': TICK'; }", new Object[]{idx, name});
        String s = r == null ? "(no result)" : r.toString();
        if (!s.endsWith(": TICK")) return s;
        tryClick(page.locator("#__cbTick"), true);
        boolean on = Boolean.TRUE.equals(page.evaluate("() => { const e=document.getElementById('__cbTick'); return !!(e&&e.checked); }"));
        return s.replace(": TICK", on ? ": ticked" : ": click-failed");
    }

    // ---- validation / submit ------------------------------------------------

    /** Names of the starred (required) fields that are still empty - "Please fill * mark fields" never says which. */
    public String emptyStarredFields() {
        Object r = page.evaluate("() => { " + JS
                + " const out=[]; document.querySelectorAll('label').forEach(l=>{ const t=norm(l.textContent); if(!/\\*\\s*$/.test(t) || !vis(l)) return;"
                + "  let s=l.nextElementSibling; let e=null; while(s&&!e){ e=s.matches('input,textarea')?s:s.querySelector('input,textarea,[role=combobox]'); s=s.nextElementSibling; }"
                + "  if(!e){ const id=l.getAttribute('for'); e=id?document.getElementById(id):null; }"
                + "  if(!e) return; const v=norm(e.value||e.getAttribute('aria-label')||e.textContent); if(!v || /^-*\\s*select\\s*-*$/i.test(v)) out.push(t.replace(/\\s*\\*$/,'')); });"
                + " return out.join(', ') || '(none detected)'; }");
        return r == null ? "" : r.toString();
    }

    /**
     * Click the single <b>Submit</b> (it saves all four tabs) and return the toast text. A Login ID already taken by
     * an earlier run is replaced with a fresh one and Submit is tried again (up to 3 attempts).
     */
    public String submitAndGetToast() {
        if (lastPayableType.isEmpty() || lastPayable.isEmpty()) {
            clickTab("^\\s*user details\\s*$");          // the Payable dropdowns live on the User Details tab
            ensurePayableSelected();
        }
        String toast = "";
        for (int attempt = 0; attempt < 3; attempt++) {
            toast = clickSubmitAndReadToast();
            String all = lastToasts.isEmpty() ? toast : lastToasts;
            if (!Pattern.compile("already|exist|taken|duplicate", Pattern.CASE_INSENSITIVE).matcher(all).find()) return toast;
            String taken = lastLoginId;
            clickTab("^\\s*user details\\s*$");
            lastLoginId = newLoginId();
            if (!setText(loginIdBox(), lastLoginId)) return toast;
            System.out.println("submitAndGetToast: Login ID \"" + taken + "\" is taken; retrying as \"" + lastLoginId + "\"");
        }
        return toast;
    }

    private String clickSubmitAndReadToast() {
        page.evaluate("() => { window.__usrToasts=[]; if(window.__usrObs) window.__usrObs.disconnect();"
                + " const grab=()=>{ document.querySelectorAll('[role=alert],[role=alertdialog],[role=status],[role=dialog],[class*=toast i],[class*=snack i]').forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(t && t.length<400 && !window.__usrToasts.includes(t)) window.__usrToasts.push(t); }); };"
                + " window.__usrObs=new MutationObserver(grab); window.__usrObs.observe(document.body,{childList:true,subtree:true,characterData:true}); }");
        Locator submit = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Submit").setExact(true));
        if (!visible(submit)) { System.out.println("submitAndGetToast: Submit button not found"); return ""; }
        System.out.println("UserPage submit => Submit (single, all tabs)");
        tryClick(submit, false);
        // a confirm dialog may precede the save
        page.waitForTimeout(600);
        try {
            Locator yes = page.getByRole(AriaRole.DIALOG).getByRole(AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*(yes|ok|confirm|save|submit)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click(new Locator.ClickOptions().setTimeout(4000));
        } catch (Exception ignore) { }
        try {
            page.waitForFunction("() => (window.__usrToasts||[]).some(a=>/saved|success|added|updated|please|enter|select|required|exist|error|already|invalid|fail/i.test(a))"
                    + " || /\\/config\\/users\\/?$/.test(location.pathname)",
                    null, new Page.WaitForFunctionOptions().setTimeout(20000));
        } catch (Exception ignore) { page.waitForTimeout(2000); }
        try { toastPng = page.screenshot(new Page.ScreenshotOptions().setTimeout(6000)); } catch (Exception ignore) { }
        Object all = page.evaluate("() => (window.__usrToasts||[]).join(' | ')");
        lastToasts = all == null ? "" : all.toString();
        Object r = page.evaluate("() => { const a=window.__usrToasts||[]; return a.find(x=>/saved|added|success|updated/i.test(x)) || a.find(x=>x) || ''; }");
        String t = r == null ? "" : r.toString().trim();
        if (t.isEmpty() && page.url().matches(".*/config/users/?(\\?.*)?$")) {
            // Report it as what it is: the app went back to the list but no message text was captured.
            lastToasts = "(redirected to the User list after Submit; no toast text was captured)";
        }
        return t;
    }
}
