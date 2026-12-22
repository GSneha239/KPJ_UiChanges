package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Tax</b> — Page Object, rewritten against the redesigned
 * nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Tax Master"
 * ({@code /billing/taxes}). The Add form ({@code /billing/taxes/new}, header "Add tax") has
 * {@code #tx-code} (Code*), {@code #tx-desc} (Description*), {@code #tx-pct} (Percentage*),
 * {@code #tx-ledger} (Account Ledger Name* — a numeric GL code, e.g. the existing "Service Tax" row uses
 * ledger {@code 1530003}), and a PrimeNG date-picker Effective From Date* ({@code #tx-efrom}, read-only text
 * + calendar icon — opens a "Choose Date" dialog; the day-of-month cells render as plain numbered grid
 * cells, not a link/button role).</p>
 *
 * <p><b>Known app defect, not script-fixable</b>: {@code POST /api/billing/config-finance/taxes} returns
 * HTTP 500 for every submission — confirmed live TWICE with different, fully-valid, correctly-formatted
 * data (including a numeric ledger code matching the pattern of an existing real Tax row), both attempts
 * failing identically with the same generic {@code "An error occurred while processing your request."}
 * response. Same class of defect as {@code Ward}/{@code TherapyType}/{@code Bed} found elsewhere this
 * session.</p>
 */
public class TaxMaster extends BasePage {

    public TaxMaster(Page page) { super(page); }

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/taxes']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Tax Master");
        if (href.isEmpty()) { problems.add("menu search for \"Tax Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Tax Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/taxes/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/taxes/new"); }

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
            Locator filter = page.locator("input[aria-label='Filter taxes']");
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
        if (!onForm()) problems.add("the Add Tax form did not open (" + page.url() + ")");
        return ok();
    }

    /** Fills Code/Description/Percentage/Ledger and picks today's date via the calendar for Effective From
     *  Date. Returns a summary string, or "" on failure. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "TX" + (100000 + (int) (Math.random() * 900000));
        String name = "Test Tax Automation " + (1000 + attempt);
        try {
            page.locator("#tx-code").fill(code, new Locator.FillOptions().setTimeout(5000));
            page.locator("#tx-desc").fill(name, new Locator.FillOptions().setTimeout(5000));
            page.locator("#tx-pct").fill("2", new Locator.FillOptions().setTimeout(5000));
            page.locator("#tx-ledger").fill("1530003", new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("Code/Description/Percentage/Ledger could not be filled"); return ""; }

        boolean dated = false;
        try {
            page.locator("#tx-efrom").click(new Locator.ClickOptions().setTimeout(5000));
            page.waitForTimeout(500);
            page.locator("td.p-datepicker-today span").first().click(new Locator.ClickOptions().setTimeout(5000));
            dated = true;
        } catch (Exception e) { problems.add("the Effective From Date calendar could not be used"); }
        if (!dated) return "";

        lastCode = code; lastDescription = name;
        page.waitForTimeout(300);
        return "Code=" + code + " | Description=" + name + " | Percentage=2 | Ledger=1530003 | Effective From=today";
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
