package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>SubTax Master</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Sub Tax"
 * ({@code /inventory/config/sub-tax}). The Add form ({@code /inventory/config/sub-tax/new}, header
 * "New sub tax") has {@code #st-code} (Code*), {@code #st-desc} (Description*), ONE PrimeNG
 * {@code p-select} for Base tax* (confirmed live with exactly one option, "Service Tax"), and
 * {@code #st-pct} (Percentage*). A successful save shows the toast "SubTax added successfully" and returns
 * to the list, an ag-Grid with columns Code, Description, Base tax, Status, Edit, and a global filter
 * {@code input[aria-label='Filter sub taxes']}.</p>
 */
public class SubTaxMaster extends BasePage {

    public SubTaxMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDescription = "";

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/inventory/config/sub-tax']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Sub Tax");
        if (href.isEmpty()) { problems.add("menu search for \"Sub Tax\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Sub Tax Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/inventory/config/sub-tax/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/inventory/config/sub-tax/new"); }

    public String currentScreen() { return page.url(); }

    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                + " return rows.map(row => norm(row.textContent)); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) out.add(String.valueOf(row));
        return out;
    }

    public List<String> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter sub taxes']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the New Sub Tax form did not open (" + page.url() + ")");
        return ok();
    }

    /** Fills Code/Description/Percentage and picks the first Base tax option. Returns a summary string, or
     *  "" on failure. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "ST" + (100000 + (int) (Math.random() * 900000));
        String name = "Test Sub Tax Automation " + (1000 + attempt);
        try {
            page.locator("#st-code").fill(code, new Locator.FillOptions().setTimeout(5000));
            page.locator("#st-desc").fill(name, new Locator.FillOptions().setTimeout(5000));
            page.locator("#st-pct").fill("2", new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("Code/Description/Percentage could not be filled"); return ""; }

        String baseTax = "";
        try {
            page.locator("main .p-select").first().click(new Locator.ClickOptions().setTimeout(6000));
            Locator options = page.locator("li[role=option]");
            int count = 0;
            for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
            if (count > 0) {
                baseTax = options.first().textContent();
                options.first().click(new Locator.ClickOptions().setTimeout(5000));
            }
        } catch (Exception e) { /* fall through */ }
        if (baseTax == null || baseTax.isEmpty()) { problems.add("no Base tax option could be selected"); return ""; }

        lastCode = code; lastDescription = name;
        page.waitForTimeout(300);
        return "Code=" + code + " | Description=" + name + " | Base tax=" + baseTax.trim() + " | Percentage=2";
    }

    public String submitAndGetToast() {
        String toast = "";
        try {
            page.locator("button:has-text('Save')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Save button could not be clicked"); return ""; }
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
