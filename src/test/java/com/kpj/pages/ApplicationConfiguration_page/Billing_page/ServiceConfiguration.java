package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Service Configuration</b> — Page Object, rewritten against
 * the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen keeps the same title and is reached via the sidebar's own
 * "Search menu" box for "Service Configuration" ({@code /billing/service-configuration}). The Add form
 * ({@code /billing/service-configuration/new}, header "Service configuration - add") has ONE PrimeNG
 * {@code p-select} (Service), and one detail row per Registration Location — confirmed live with exactly
 * one location (KPJ DAMANSARA SPECIALIST HOSPITAL) — with its own {@code input[aria-label^='Select ']}
 * checkbox (must be ticked) and a native {@code <select>} for Processing Location (must be set to a real
 * location, not "Select"). A successful save shows the toast "Service Saved Successfully" and returns to
 * the list. The list has NO column filter box (confirmed live — only a per-row "Active" toggle and a
 * pager), so verification here searches the rendered rows' text directly rather than a filter input.</p>
 */
public class ServiceConfiguration extends BasePage {

    public ServiceConfiguration(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastService = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    // ---- navigation ------------------------------------------------------------------------------------------

    private String searchMenuFor(String query) {
        Locator search = page.locator("input[aria-label='Search menu'], input[placeholder='Search menu']");
        boolean searchVisible = Boolean.TRUE.equals(page.evaluate("() => {" + JS
                + " const e=[...document.querySelectorAll(\"input[aria-label='Search menu'], input[placeholder='Search menu']\")][0]; return !!e && vis(e); }"));
        if (!searchVisible) {
            try {
                Locator toggle = page.locator("button[aria-label='Toggle menu']");
                if (toggle.count() > 0) toggle.first().click(new Locator.ClickOptions().setTimeout(5000));
            } catch (Exception ignore) { }
            page.waitForTimeout(400);
        }
        try {
            search.first().click(new Locator.ClickOptions().setTimeout(5000));
            search.first().fill(query, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("the sidebar menu search box could not be used"); return ""; }
        page.waitForTimeout(600);
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/service-configuration']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Service Configuration");
        if (href.isEmpty()) { problems.add("menu search for \"Service Configuration\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Service Configuration menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/service-configuration/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/service-configuration/new"); }

    public String currentScreen() { return page.url(); }

    // ---- the list ----------------------------------------------------------------------------------------------

    public void setRowsPerPageMax() { }

    /** Every row's full normalized text — this list has no column filter box, so callers check with
     *  {@code String.contains(...)}. */
    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                + " return rows.map(row => norm(row.textContent)); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) out.add(String.valueOf(row));
        return out;
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Service Configuration form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- form ------------------------------------------------------------------------------------------------

    /** Picks a Service, ticks the Registration Location row's own Select checkbox, and sets its Processing
     *  Location to a real (non-"Select") option. Returns a summary string, or "" on failure. */
    public String fillDetails(int serviceOrdinal) {
        problems.clear();
        Locator serviceDd = page.locator("main .p-select").first();
        try { serviceDd.click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the Service dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no Service options were available"); return ""; }
        int idx = ((serviceOrdinal - 1) % count + count) % count;
        Locator chosen = options.nth(idx);
        String service = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Service option could not be clicked"); return ""; }
        service = service == null ? "" : service.trim();
        page.waitForTimeout(500);

        Locator rowCheckbox = page.locator("input[type=checkbox][aria-label^='Select ']").first();
        try { rowCheckbox.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Registration Location row's Select checkbox could not be ticked"); return ""; }

        Locator procSelect = page.locator("select").first();
        try {
            procSelect.selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(
                    procSelect.locator("option").nth(1).textContent().trim()));
        } catch (Exception e) { problems.add("the Processing Location select could not be set"); return ""; }
        page.waitForTimeout(300);

        lastService = service;
        return "Service=" + service + " | Registration Location row selected | Processing Location set";
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        String toast = "";
        try {
            page.locator("button:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Submit button could not be clicked"); return ""; }
        for (int i = 0; i < 60 && toast.isEmpty(); i++) {
            toast = readToast();
            if (toast.isEmpty()) page.waitForTimeout(250);
        }
        return toast;
    }

    private String readToast() {
        Object r = page.evaluate("() => {" + JS + " const t=[...document.querySelectorAll('.toast')].filter(vis)[0]; return t? norm(t.textContent) : ''; }");
        return r == null ? "" : r.toString();
    }
}
