package com.kpj.pages;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.google.gson.JsonObject;
import com.microsoft.playwright.CDPSession;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

/** A screen of the redesigned nHIS UI outside Application Configuration: opened from the sidebar as module, group, screen. */
public class ModuleScreen extends MasterScreen {

    public final String module, group, name;
    private final String path;

    /** @param group the group inside the module, or "" when the screen is directly under the module */
    public ModuleScreen(Page page, String module, String group, String name, String path) {
        super(page, name, path);
        this.module = module;
        this.group = group;
        this.name = name;
        this.path = path;
    }

    /** "Ancillary Services -> MRD -> ICD Entry" */
    public String menuPath() { return module + (group.isEmpty() ? "" : " -> " + group) + " -> " + name; }

    @Override
    public boolean navigateViaMenu() {
        problems.clear();
        try {
            SidebarMenu.open(page, module, group, path);
        } catch (Exception e) {
            System.out.println("ModuleScreen.navigateViaMenu: " + e.getMessage());
            problems.add("\"" + name + "\" is not listed under " + menuPath().replaceAll(" -> [^>]*$", "") + " for this login");
            return false;
        }
        for (int i = 0; i < 60 && !onScreen() && !accessDenied(); i++) page.waitForTimeout(250);
        page.waitForTimeout(1500);
        return onScreen();
    }

    /** The heading of the screen that is open now. */
    public String heading() {
        try { return page.locator("main h1").first().innerText(new Locator.InnerTextOptions().setTimeout(5000)).replaceAll("\\s+", " ").trim(); }
        catch (Exception e) { return ""; }
    }

    /** The button with this text or, for the icon buttons, this tooltip. */
    protected Locator press(String text) {
        return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$")))
                .or(page.locator("main button[title='" + text + "']:visible, main button[aria-label='" + text + "']:visible"));
    }

    protected Locator dialog() { return page.locator("[role=dialog]:visible").last(); }

    protected Locator dialogButton(String text) {
        return dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$"))).first();
    }

    protected boolean click(Locator button, String what) {
        try { button.click(new Locator.ClickOptions().setTimeout(10000)); return true; }
        catch (Exception e) { problems.add("the " + what + " button could not be clicked"); return false; }
    }

    /** Forgets the problems and the message of the step before, so an earlier success is never read as this one's. */
    protected void begin() { problems.clear(); lastToast = ""; toastPng = null; }

    /** Clicks a button that saves and reads the message shown; a message left from an earlier save is waited out first. */
    protected String save(Locator button, String what) {
        begin();
        for (int i = 0; i < 40 && page.locator(".toast:visible").count() > 0; i++) page.waitForTimeout(250);
        if (!click(button, what)) return "";
        try {
            message().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            lastToast = message().innerText().replaceAll("\\s+", " ").trim();
            toastPng = page.screenshot();
        } catch (Exception e) { problems.add("no message appeared after clicking " + what); }
        return lastToast;
    }

    /** Today as the browser shows it. */
    protected LocalDate today() {
        return LocalDate.parse(String.valueOf(page.evaluate("() => { const d = new Date(), p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()); }")));
    }

    /**
     * Gives the browser the hospital's own time. Records are stored with the date in Malaysia, which is already tomorrow late in
     * the evening here, and a search that ends today would then miss a record saved a moment ago.
     */
    public void useHospitalTime() {
        JsonObject zone = new JsonObject();
        zone.addProperty("timezoneId", "Asia/Kuala_Lumpur");
        page.context().newCDPSession(page).send("Emulation.setTimezoneOverride", zone);
    }

    /** Every date filter is searched with the last 1 year. */
    protected String enterLastYear(String fromId, String toId) {
        LocalDate to = today();
        String f = pickDate(fromId, to.minusYears(1), "From Date"), t = pickDate(toId, to, "To Date");
        return "From Date " + f + ", To Date " + t;
    }

    /** Selects the "Select Date" box that opens the From and To Date of a filter. */
    protected void selectDate(Locator box) {
        try { box.check(new Locator.CheckOptions().setTimeout(8000)); page.waitForTimeout(500); }
        catch (Exception e) { problems.add("Select Date could not be selected"); }
    }

    /** The picture for the report; null takes the normal one. A tall picture shows the filter and the records together. */
    public byte[] picture() { return null; }

    protected byte[] tallPicture() {
        // the browser runs maximised, so the height is changed for this picture only
        CDPSession cdp = page.context().newCDPSession(page);
        try {
            JsonObject size = new JsonObject();
            size.addProperty("width", ((Number) page.evaluate("() => window.innerWidth")).intValue());
            size.addProperty("height", 1600);
            size.addProperty("deviceScaleFactor", 1);
            size.addProperty("mobile", false);
            cdp.send("Emulation.setDeviceMetricsOverride", size);
            page.evaluate("() => { document.querySelectorAll('main, main *').forEach(e => { if (e.scrollTop) e.scrollTop = 0; }); window.scrollTo(0, 0); for (let e = document.querySelector('main'); e; e = e.parentElement) e.scrollTop = 0; }");
            page.waitForTimeout(700);
            return Base64.getDecoder().decode(cdp.send("Page.captureScreenshot").get("data").getAsString());
        } catch (Exception e) {
            System.out.println("ModuleScreen.tallPicture: " + e.getMessage());
            return null;
        } finally {
            try { cdp.send("Emulation.clearDeviceMetricsOverride"); cdp.detach(); } catch (Exception e) { System.out.println("ModuleScreen.tallPicture reset: " + e.getMessage()); }
            page.waitForTimeout(300);
        }
    }

    /** Waits until the table lists records; empty when none arrived. */
    public List<String> awaitRows(int waitMs) {
        for (int t = 0; ; t += 500) {
            List<String> rows = tableRows();
            if (!rows.isEmpty() || t >= waitMs) return rows;
            page.waitForTimeout(500);
        }
    }

    /** One text per record: a table with fixed columns draws each record in several parts, which are put together here. */
    @Override
    protected List<String> tableRows() {
        List<String> out = new ArrayList<>();
        Object rows = page.evaluate("() => { const n = c => c.textContent.replace(/\\s+/g,' ').trim(), by = new Map();"
                + " [...document.querySelectorAll('main .ag-row')].forEach(r => { const k = r.getAttribute('row-index'); by.set(k, (by.get(k) || []).concat([...r.querySelectorAll('.ag-cell')].map(n).filter(Boolean))); });"
                + " [...document.querySelectorAll('main tbody tr')].filter(r => r.querySelectorAll('td').length > 1).forEach((r, i) => by.set('t' + i, [...r.querySelectorAll('td')].map(n).filter(Boolean)));"
                + " return [...by.values()].map(c => c.join(' | ')).filter(Boolean); }");
        for (Object r : (List<?>) rows) out.add(String.valueOf(r));
        return out;
    }

    /** The values of the column with this heading, one per record on screen. */
    public List<String> column(String heading) {
        List<String> out = new ArrayList<>();
        Object cells = page.evaluate("h => { const n = c => c.textContent.replace(/\\s+/g,' ').trim();"
                + " const head = [...document.querySelectorAll('main .ag-header-cell')].find(c => n(c).toLowerCase() === h.toLowerCase());"
                + " return head ? [...document.querySelectorAll('main .ag-row .ag-cell[col-id=\"' + head.getAttribute('col-id') + '\"]')].map(n) : []; }", heading);
        for (Object c : (List<?>) cells) out.add(String.valueOf(c));
        return out;
    }

    /** "1-10 of 1307" or "Page 1 of 4", when the table shows it. */
    public String pager() {
        Object text = page.evaluate("() => { const t = (document.querySelector('main') || document.body).innerText.replace(/\\s+/g,' ');"
                + " const m = t.match(/\\d+\\s*[–-]\\s*\\d+ of [\\d,]+/) || t.match(/Page \\d+ of [\\d,]+/); return m ? m[0] : ''; }");
        return String.valueOf(text);
    }
}
