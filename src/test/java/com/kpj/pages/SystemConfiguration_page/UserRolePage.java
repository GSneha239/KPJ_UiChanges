package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>User Role</b> - Page Object for the redesigned nHIS UI.
 *
 * <p>Observed live (nhistestl2.sancyberhad.com):</p>
 * <ul>
 *   <li>Routes: list {@code /config/roles}, add form {@code /config/roles/new}. The session is held in memory, so the
 *       screen is reached through the side menu: <b>System Configuration</b> -&gt; link <b>User Role</b>.</li>
 *   <li>The list has an <b>Add role</b> link.</li>
 *   <li>Add form: <b>Code</b> (auto, e.g. RES151), <b>Role *</b> (at least 2 letters), <b>Remark</b> (0/100), then a
 *       <b>Menu rights</b> tree: modules on the left, and per row <b>View / Add / Edit / Delete / Print</b> toggle
 *       buttons. A header counter reads "N of 1079 menus".</li>
 *   <li>There is no static Submit button. Editing the form raises a bar "You have unsaved changes. Do you want to
 *       save?" with <b>Discard</b> and <b>Save changes</b>; <b>Save changes</b> is this screen's Submit.</li>
 * </ul>
 * <p>No AngularJS selector and no native {@code <select>} is used.</p>
 */
public class UserRolePage extends BasePage {

    public UserRolePage(Page page) { super(page); }

    public static final String LIST_ROUTE = "/config/roles";
    public static final String ADD_ROUTE = "/config/roles/new";
    public String lastRole = "", lastRemark = "";
    /** Screenshot taken when Submit's result was read (the toast auto-dismisses). */
    public byte[] toastPng;

    private static final String[] ROLES = {"QA Billing Reviewer", "QA Ward Coordinator", "QA Lab Auditor", "QA Pharmacy Checker", "QA Records Clerk"};
    private static final String[] REMARKS = {"Automation test role - billing view", "Automation test role - ward view",
            "Automation test role - lab view", "Automation test role - pharmacy view", "Automation test role - records view"};
    private static final Pattern MENU_COUNT = Pattern.compile("(\\d+)\\s+of\\s+(\\d+)\\s+menus", Pattern.CASE_INSENSITIVE);

    // ---- small helpers ---------------------------------------------------

    private boolean visible(Locator l) {
        try { return l.first().isVisible(); } catch (Exception e) { return false; }
    }

    private boolean tryClick(Locator l, boolean force) {
        try { l.first().click(new Locator.ClickOptions().setTimeout(6000).setForce(force)); return true; }
        catch (Exception e) { System.out.println("UserRolePage click failed: " + e.getMessage()); return false; }
    }

    private Locator roleBox() { return page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Role")); }
    private Locator remarkBox() { return page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Remark")); }

    // ---- navigation ------------------------------------------------------

    /** Side menu: System Configuration -&gt; User Role ({@code /config/roles}). */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onScreen(); attempt++) {
            Locator link = page.locator("a[href='" + LIST_ROUTE + "']");
            if (!visible(link)) {
                Locator group = page.getByRole(AriaRole.BUTTON,
                        new Page.GetByRoleOptions().setName("System Configuration").setExact(true));
                if (!visible(group)) {
                    tryClick(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")), false);
                    waitForAngular(600);
                }
                tryClick(group, false);
                waitForAngular(600);
            }
            if (visible(link)) tryClick(link, false);
            try {
                page.waitForURL(Pattern.compile(".*/config/roles/?(\\?.*)?$"), new Page.WaitForURLOptions().setTimeout(8000));
                page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add role")).first()
                        .waitFor(new Locator.WaitForOptions().setTimeout(8000));
            } catch (Exception ignore) { }
        }
        return onScreen();
    }

    public String currentScreen() {
        Object o = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const h=document.querySelector('main h1,main h2,h1,h2'); return norm(h?h.textContent:'') + ' @ ' + location.pathname; }");
        return o == null ? "" : o.toString();
    }

    /** On the User Role list with its <b>Add role</b> link. */
    public boolean onScreen() {
        return page.url().matches(".*/config/roles/?(\\?.*)?$")
                && visible(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add role")));
    }

    /** Click <b>Add role</b> and wait for the entry form. */
    public boolean clickAdd() {
        if (onAddForm()) return true;
        tryClick(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add role")), false);
        try { roleBox().first().waitFor(new Locator.WaitForOptions().setTimeout(8000)); } catch (Exception ignore) { }
        return onAddForm();
    }

    public boolean onAddForm() { return page.url().contains(ADD_ROUTE) && visible(roleBox()); }

    /** Fields and buttons currently on screen - shown when Add fails to open the form. */
    public String describeForm() {
        Object r = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const f=[...document.querySelectorAll('input,textarea,[role=combobox]')].filter(e=>e.getClientRects().length>0)"
                + "   .map(e=>norm(e.getAttribute('aria-label')||e.getAttribute('placeholder')||e.name||e.type)).filter(Boolean).slice(0,12);"
                + " const b=[...document.querySelectorAll('button,a[href]')].filter(e=>e.getClientRects().length>0)"
                + "   .map(e=>norm(e.getAttribute('aria-label')||e.textContent)).filter(s=>s && s.length<60).slice(0,15);"
                + " return 'fields: '+f.join(' ; ')+' || buttons: '+b.join(' ; '); }");
        return r == null ? "" : r.toString();
    }

    // ---- form --------------------------------------------------------------

    /** Enter <b>Role*</b> (unique, letters only) and <b>Remark</b>. */
    public String fillDetails() {
        int i = (int) (Math.abs(System.nanoTime()) % ROLES.length);
        // Letters only: uniqueness comes from a letters-only suffix, not a number.
        lastRole = ROLES[i] + " " + randomLetters(4);
        lastRemark = REMARKS[i];
        String rl = setText(roleBox(), lastRole);
        String rm = setText(remarkBox(), lastRemark);
        waitForAngular(600);
        return "Role=" + rl + " | Remark=" + rm;
    }

    private String setText(Locator box, String value) {
        try {
            box.first().fill(value, new Locator.FillOptions().setTimeout(6000));
            return value;
        } catch (Exception e) { System.out.println("UserRolePage fill failed: " + e.getMessage()); return "(no field)"; }
    }

    private static String randomLetters(int n) {
        StringBuilder sb = new StringBuilder();
        long seed = Math.abs(System.nanoTime());
        for (int i = 0; i < n; i++) { sb.append((char) ('A' + (seed % 26))); seed /= 26; }
        return sb.toString();
    }

    private int menusWithAccess() {
        try {
            Matcher m = MENU_COUNT.matcher(page.locator("main").first().innerText());
            return m.find() ? Integer.parseInt(m.group(1)) : -1;
        } catch (Exception e) { return -1; }
    }

    /**
     * Tick ONE right in the menu tree: the <b>View</b> toggle of a LEAF menu row (its name does not end in
     * "and everything under it"). A parent toggle cascades to its whole branch, so it is never used.
     * Verified by the "N of M menus" counter rising by one.
     */
    public String tickOneRight() {
        int before = menusWithAccess();
        Object tagged = page.evaluate("() => { document.querySelectorAll('#__urRight').forEach(e=>e.removeAttribute('id'));"
                + " const b=[...document.querySelectorAll('main button[aria-label^=\"View:\"]')]"
                + "   .find(x=>x.getClientRects().length>0 && !/everything under it/i.test(x.getAttribute('aria-label')||'') && x.getAttribute('aria-pressed')!=='true');"
                + " if(!b) return ''; b.id='__urRight'; return b.getAttribute('aria-label'); }");
        String what = tagged == null ? "" : tagged.toString();
        if (what.isEmpty()) { System.out.println("tickOneRight: no un-ticked leaf right found"); return "(no right found)"; }
        tryClick(page.locator("#__urRight"), true);
        waitForAngular(800);
        int after = menusWithAccess();
        boolean ticked = before >= 0 && after == before + 1;
        page.evaluate("() => { const e=document.getElementById('__urRight'); if(e) e.removeAttribute('id'); }");
        return what + (ticked ? " (ticked" : " (NOT ticked") + ", menus with access " + before + " -> " + after + ")";
    }

    // ---- submit --------------------------------------------------------------

    /** Click <b>Save changes</b> (this screen's Submit) and return the toast text. */
    public String submitAndGetToast() {
        page.evaluate("() => { window.__urToasts=[]; if(window.__urObs) window.__urObs.disconnect();"
                + " const grab=()=>{ document.querySelectorAll('[role=alert],[role=alertdialog],[role=status],[role=dialog],[class*=toast i],[class*=snack i]').forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(t && t.length<400 && !window.__urToasts.includes(t)) window.__urToasts.push(t); }); };"
                + " window.__urObs=new MutationObserver(grab); window.__urObs.observe(document.body,{childList:true,subtree:true,characterData:true}); }");
        Locator save = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName(Pattern.compile("^\\s*(save changes|save|submit)\\s*$", Pattern.CASE_INSENSITIVE)));
        if (!visible(save)) { System.out.println("submitAndGetToast: Save changes / Submit button not found"); return ""; }
        System.out.println("UserRolePage submit => " + save.first().innerText().trim());
        tryClick(save, false);
        page.waitForTimeout(600);
        try {
            Locator yes = page.getByRole(AriaRole.DIALOG).getByRole(AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*(yes|ok|confirm|save|submit)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click(new Locator.ClickOptions().setTimeout(4000));
        } catch (Exception ignore) { }
        try {
            page.waitForFunction("() => (window.__urToasts||[]).some(a=>/saved|success|added|updated|please|required|exist|already|error|invalid|at least/i.test(a))"
                    + " || /\\/config\\/roles\\/?$/.test(location.pathname)",
                    null, new Page.WaitForFunctionOptions().setTimeout(20000));
        } catch (Exception ignore) { page.waitForTimeout(2000); }
        try { toastPng = page.screenshot(new Page.ScreenshotOptions().setTimeout(6000)); } catch (Exception ignore) { }
        Object r = page.evaluate("() => { const a=window.__urToasts||[]; return a.find(x=>/saved|added|success|updated/i.test(x)) || a.find(x=>x) || ''; }");
        waitForAngular(400);
        return r == null ? "" : r.toString().trim();
    }
}
