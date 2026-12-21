package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Alerts</b> (<b>Alerts Configuration</b>) - Page Object for the redesigned nHIS UI.
 *
 * <p>Observed live (nhistestl2.sancyberhad.com): route {@code /config/alerts}, reached through the side menu
 * <b>System Configuration</b> -&gt; <b>Alerts Configuration</b>. The screen has:</p>
 * <ul>
 *   <li><b>Location</b> - a searchable custom dropdown (combobox + "dropdown trigger", choices are role=option),
 *       pre-selected to the login hospital.</li>
 *   <li><b>Alerts and notifications</b> ("N events configured"): an <b>Event</b> dropdown ("Select event to add"), the
 *       entry-row channel checkboxes <b>SMS</b>, <b>E-mail</b>, <b>WhatsApp</b>, and an <b>Add</b> button.</li>
 *   <li>A grid of the already-configured events, each row with "SMS for ...", "E-mail for ...", "WhatsApp for ..."
 *       checkboxes and a "Remove ..." button.</li>
 * </ul>
 * <p>The save control is expected to be the "unsaved changes" bar's <b>Save changes</b> (as on User Role) or a
 * <b>Save</b> button - not confirmed live because nothing was changed; both names are accepted.</p>
 * <p>No AngularJS selector and no native {@code <select>} is used.</p>
 */
public class AlertsPage extends BasePage {

    public AlertsPage(Page page) { super(page); }

    public static final String ROUTE = "/config/alerts";
    public String lastLocation = "", lastEvent = "", lastChannel = "";
    /** Screenshot taken when the Save result was read (the toast auto-dismisses). */
    public byte[] toastPng;

    private static final Pattern PLACEHOLDER = Pattern.compile("^\\s*(-*\\s*select.*|)\\s*$", Pattern.CASE_INSENSITIVE);

    // ---- small helpers ---------------------------------------------------

    private boolean visible(Locator l) {
        try { return l.first().isVisible(); } catch (Exception e) { return false; }
    }

    private boolean tryClick(Locator l, boolean force) {
        try { l.first().click(new Locator.ClickOptions().setTimeout(6000).setForce(force)); return true; }
        catch (Exception e) { System.out.println("AlertsPage click failed: " + e.getMessage()); return false; }
    }

    // ---- navigation ------------------------------------------------------

    /** Side menu: System Configuration -&gt; Alerts Configuration ({@code /config/alerts}). */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onScreen(); attempt++) {
            Locator link = page.locator("a[href='" + ROUTE + "']");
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
                page.waitForURL(Pattern.compile(".*/config/alerts/?(\\?.*)?$"), new Page.WaitForURLOptions().setTimeout(8000));
                page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Alerts and notifications")).first()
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

    public boolean onScreen() {
        return page.url().matches(".*/config/alerts/?(\\?.*)?$")
                && visible(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Alerts and notifications")));
    }

    // ---- searchable custom dropdowns ----------------------------------------

    /** Tag the trigger (dropdown button, else combobox) that belongs to {@code label}. */
    private boolean tagTrigger(String label) {
        Object r = page.evaluate("(lbl) => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " document.querySelectorAll('#__alDd').forEach(e=>e.removeAttribute('id'));"
                + " const lab=[...document.querySelectorAll('label')].find(l=>l.getClientRects().length>0 && norm(l.textContent).replace(/\\s*\\*$/,'')===lbl);"
                + " if(!lab) return false; let t=null; let s=lab.nextElementSibling;"
                + " while(s && !t){ t = s.matches('button')? s : (s.querySelector('button[aria-label*=\"dropdown\" i]')||s.querySelector('[role=combobox]')); s=s.nextElementSibling; }"
                + " if(!t && lab.parentElement) t=lab.parentElement.querySelector('button[aria-label*=\"dropdown\" i]')||lab.parentElement.querySelector('[role=combobox]');"
                + " if(!t) return false; t.id='__alDd'; return true; }", label);
        return Boolean.TRUE.equals(r);
    }

    private void closeDropdown() {
        if (page.getByRole(AriaRole.OPTION).count() == 0) return;
        page.keyboard().press("Escape");
        for (int i = 0; i < 15 && page.getByRole(AriaRole.OPTION).count() > 0; i++) page.waitForTimeout(100);
    }

    /** The text the dropdown for {@code label} currently shows ("" while on its placeholder). */
    private String dropdownValue(String label) {
        if (!tagTrigger(label)) return "";
        Object r = page.evaluate("() => { const t=document.getElementById('__alDd'); if(!t) return '';"
                + " let n=t; for(let i=0;i<4&&n;i++){ const c=n.matches('[role=combobox]')?n:n.querySelector('[role=combobox]');"
                + "   if(c) return (c.value||c.getAttribute('aria-label')||c.textContent||'').replace(/\\s+/g,' ').trim(); n=n.parentElement; } return ''; }");
        String v = r == null ? "" : r.toString().trim();
        return PLACEHOLDER.matcher(v).matches() ? "" : v;
    }

    /** Choose the first real option of the dropdown for {@code label}; "" when there is none ("(no options)" case). */
    private String pickFirst(String label) {
        closeDropdown();
        if (!tagTrigger(label)) return "(no select)";
        if (!tryClick(page.locator("#__alDd"), false)) return "(no select)";
        Locator opts = page.getByRole(AriaRole.OPTION);
        try { opts.first().waitFor(new Locator.WaitForOptions().setTimeout(8000)); }
        catch (Exception e) { closeDropdown(); return "(no options)"; }
        page.waitForTimeout(300);
        try {
            for (int i = 0; i < opts.count(); i++) {
                String t = opts.nth(i).innerText().trim();
                if (t.isEmpty() || PLACEHOLDER.matcher(t).matches() || t.toLowerCase().contains("no results") || t.toLowerCase().contains("no data")) continue;
                opts.nth(i).click(new Locator.ClickOptions().setTimeout(6000));
                page.waitForTimeout(600);
                return t;
            }
        } catch (Exception e) { System.out.println("AlertsPage.pickFirst(" + label + "): " + e.getMessage()); }
        closeDropdown();
        return "(no options)";
    }

    /**
     * Make sure <b>Location</b> is set (it is normally pre-selected to the login hospital; the first option is chosen
     * if not), then select an <b>Event</b> to add. Result: {@code Location=.. | Event=..}.
     */
    public String selectLocationAndEvent() {
        String loc = dropdownValue("Location");
        if (loc.isEmpty()) {
            loc = pickFirst("Location");
            waitForAngular(2500);                    // choosing a Location reloads the events grid + Event list
        }
        String ev = pickFirst("Event");
        lastLocation = loc;
        lastEvent = ev;
        return "Location=" + loc + " | Event=" + ev;
    }

    // ---- channels / add / save -------------------------------------------------

    /**
     * Tick ONE channel on the ENTRY row (<b>SMS</b>, <b>E-mail</b>, <b>WhatsApp</b>) - NOT the grid's "SMS for ..." boxes,
     * which belong to already-configured events and would silently edit one of them.
     */
    public String tickChannel() {
        Object tagged = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " document.querySelectorAll('#__alCb').forEach(e=>e.removeAttribute('id'));"
                + " for (const want of ['SMS','E-mail','WhatsApp']) {"
                + "   const lab=[...document.querySelectorAll('label')].find(l=>l.getClientRects().length>0 && norm(l.textContent)===want);"
                + "   const c=lab && (lab.control || lab.querySelector('input[type=checkbox]'));"
                + "   if (c && !c.checked && !c.disabled) { c.id='__alCb'; return want; } }"
                + " return ''; }");
        String ch = tagged == null ? "" : tagged.toString();
        if (ch.isEmpty()) { System.out.println("tickChannel: no entry-row channel checkbox found"); return "(no channel checkbox found)"; }
        tryClick(page.locator("#__alCb"), true);
        boolean on = Boolean.TRUE.equals(page.evaluate("() => { const c=document.getElementById('__alCb'); const v=c?c.checked:false; if(c) c.removeAttribute('id'); return v; }"));
        lastChannel = ch;
        waitForAngular(500);
        return ch + (on ? " (ticked)" : " (NOT ticked)");
    }

    private int configuredRows() {
        Object n = page.evaluate("() => [...document.querySelectorAll('main button[aria-label^=\"Remove \"]')].filter(b=>b.getClientRects().length>0).length");
        return n instanceof Number ? ((Number) n).intValue() : -1;
    }

    /** Click <b>Add</b> to commit the entry row; reports the configured-event row count afterwards. */
    public String clickAdd() {
        Locator add = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add").setExact(true));
        if (!visible(add)) { System.out.println("clickAdd: Add button not found"); return "(Add not found)"; }
        int before = configuredRows();
        if (!tryClick(add, false)) return "(Add click failed)";
        waitForAngular(1500);
        int rows = configuredRows();
        return "Add clicked {Add} -> rows=" + rows + " (was " + before + ")";
    }

    /** Click <b>Save changes</b> / <b>Save</b> and return the toast text. */
    public String saveAndGetToast() {
        page.evaluate("() => { window.__alToasts=[]; if(window.__alObs) window.__alObs.disconnect();"
                + " const grab=()=>{ document.querySelectorAll('[role=alert],[role=alertdialog],[role=status],[role=dialog],[class*=toast i],[class*=snack i]').forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(t && t.length<400 && !window.__alToasts.includes(t)) window.__alToasts.push(t); }); };"
                + " window.__alObs=new MutationObserver(grab); window.__alObs.observe(document.body,{childList:true,subtree:true,characterData:true}); }");
        Locator save = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName(Pattern.compile("^\\s*(save changes|save|submit)\\s*$", Pattern.CASE_INSENSITIVE)));
        if (!visible(save)) { System.out.println("saveAndGetToast: Save button not found"); return ""; }
        System.out.println("AlertsPage save => " + save.first().innerText().trim());
        tryClick(save, false);
        page.waitForTimeout(600);
        try {
            Locator yes = page.getByRole(AriaRole.DIALOG).getByRole(AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*(yes|ok|confirm|save|submit)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click(new Locator.ClickOptions().setTimeout(4000));
        } catch (Exception ignore) { }
        try {
            page.waitForFunction("() => (window.__alToasts||[]).some(a=>/saved|success|added|updated|please|select|required|exist|already|error|invalid/i.test(a))",
                    null, new Page.WaitForFunctionOptions().setTimeout(20000));
        } catch (Exception ignore) { page.waitForTimeout(2000); }
        try { toastPng = page.screenshot(new Page.ScreenshotOptions().setTimeout(6000)); } catch (Exception ignore) { }
        Object r = page.evaluate("() => { const a=window.__alToasts||[]; return a.find(x=>/saved|added|success|updated/i.test(x)) || a.find(x=>x) || ''; }");
        waitForAngular(400);
        return r == null ? "" : r.toString().trim();
    }
}
