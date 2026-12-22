package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Payor</b> — Page Object, rewritten against the redesigned
 * nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen is titled "Receivable Master" and reached via the sidebar's own
 * "Search menu" box for "Receivable Master" ({@code /billing/receivables}). The Add form
 * ({@code /billing/receivables/new}, header "Add payor") has fields {@code #rc-code} (Payable Code*),
 * {@code #rc-name} (Payor*), {@code #rc-phone} (Primary Phone No*), {@code #rc-person} (Primary Contact
 * Person*), {@code #rc-email} (Email*), plus 9 PrimeNG {@code p-select} dropdowns in document order: Payor
 * Type* (index 0), Country, State, City, Area, Payor Category, Parent Company, Payor Sub Category, Payor
 * Status* (index 8).</p>
 *
 * <p><b>Known app defect, not script-fixable</b>: the two REQUIRED dropdowns — Payor Type
 * ({@code #rc-type}) and Payor Status ({@code #rc-pstatus}) — are rendered permanently disabled
 * ({@code class="p-disabled"}) on the Add form, confirmed live on a completely fresh login (full logout +
 * re-login, not just a stale page state). Their option lists ARE populated server-side (confirmed via
 * {@code GET /api/billing/config-finance/receivables/lookups} returning 29 {@code receivableTypes}), so this
 * is not a missing-data issue — the controls themselves are locked. A new Payor cannot be saved via this UI
 * at all right now, the same class of defect as {@link Group}.</p>
 */
public class Payor extends BasePage {

    public Payor(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastName = "";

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/receivables']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Receivable Master");
        if (href.isEmpty()) { problems.add("menu search for \"Receivable Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Receivable Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/receivables/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/receivables/new"); }

    public String currentScreen() { return page.url(); }

    // ---- the list (ag-Grid) ----------------------------------------------------------------------------------

    public void setRowsPerPageMax() { }

    /** Every payor as {code, name}; columns are Action, Payor Code, Payor Name, Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own global filter box (confirmed live:
     *  {@code input[aria-label='Filter payors']}) and returns the matching rows. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter payors']");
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
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Receivable Master form did not open (" + page.url() + ")");
        return ok();
    }

    /** True when the two required dropdowns (Payor Type, Payor Status) are disabled — the known app defect. */
    public boolean typeAndStatusAreDisabled() {
        Object r = page.evaluate("() => {" + JS + " const t=document.getElementById('rc-type'), s=document.getElementById('rc-pstatus');"
                + " const dis=el=>{ if(!el) return false; const w=el.closest('.p-select'); return !!w && w.classList.contains('p-disabled'); };"
                + " return dis(t) && dis(s); }");
        return Boolean.TRUE.equals(r);
    }

    // ---- form ------------------------------------------------------------------------------------------------

    /** Fill the always-fillable required fields (Payable Code, Payor name, Primary Phone No, Primary Contact
     *  Person, Email) with a fresh value for this attempt. Does NOT touch Payor Type / Payor Status (see
     *  {@link #typeAndStatusAreDisabled()}). */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "PY" + (100000 + (int) (Math.random() * 900000));
        String name = "Test Payor Automation " + (1000 + attempt);
        try {
            page.locator("#rc-code").fill(code, new Locator.FillOptions().setTimeout(5000));
            page.locator("#rc-name").fill(name, new Locator.FillOptions().setTimeout(5000));
            page.locator("#rc-phone").fill("0123456789", new Locator.FillOptions().setTimeout(5000));
            page.locator("#rc-person").fill("Test Contact", new Locator.FillOptions().setTimeout(5000));
            page.locator("#rc-email").fill("test" + (1000 + attempt) + "@example.com", new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("a required text field could not be filled"); return ""; }
        lastCode = code; lastName = name;
        page.waitForTimeout(300);
        return "Code=" + code + " | Name=" + name;
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        String toast = "";
        try {
            page.locator("button[type=submit]:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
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
