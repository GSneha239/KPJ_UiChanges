package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Pricing Policy Service</b> — Page Object, rewritten
 * against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Pricing Policy Service"
 * ({@code /masters/pricing-services}, menu label "Pricing Policy Service Master"). This is a per-service,
 * per-policy price list ("Service prices per pricing policy and bed class. New rows come from Service
 * Master.") defaulted to "SELFPAY / CASH CUSTOMER", ~7900 rows, with an Edit button per row opening
 * {@code /masters/pricing-services/{id}}: a read-only Service/Pricing policy header, Rate rules (Min/Max),
 * and a "Class rates" table (one row per bed class: Out Patient, In Patient, Emergency, Day Patient,
 * DayCare, and several Deluxe Suite classes), each with a {@code #cr-N} Unit Selling Price input and
 * per-class Self Pay %/Amount/Effective Date fields. Editing any {@code cr-N} field raises a floating
 * "You have unsaved changes" bar with a "Save changes" button (NOT inline with the form).</p>
 *
 * <p><b>Known app/data defect, not script-fixable</b>: Save is blocked on essentially every row tried
 * (3 different records, 2 different Service groups), confirmed live, with one of two validation toasts:
 * (1) {@code "Minimum value must be less than class rate"} — every service's several unused "Deluxe Suite"
 * bed-class rates default to 0.00, which is below the record's own nonzero Rate-rules Minimum, and the
 * validation checks ALL class rates (not just the edited one), so it fails even when the edited field
 * itself is valid; or (2) {@code "An active MMA 13 schedule version must be configured in Service Master
 * before this pricing policy can be saved."} — a prerequisite configuration missing in Service Master.
 * Neither is caused by the edit itself.</p>
 */
public class PricingPolicyService extends BasePage {

    public PricingPolicyService(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/masters/pricing-services']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Pricing Policy Service");
        if (href.isEmpty()) { problems.add("menu search for \"Pricing Policy Service\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Pricing Policy Service Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/masters/pricing-services/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().matches(".*/masters/pricing-services/\\d+.*"); }

    public String currentScreen() { return page.url(); }

    public int rowCount() {
        Object r = page.evaluate("() => {" + JS + " return [...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis).length; }");
        return r instanceof Number ? ((Number) r).intValue() : 0;
    }

    /** Opens the Edit form of the row at the given index (0-based, after page load / filter). */
    public String openEdit(int rowIndex) {
        problems.clear();
        try {
            Object clicked = page.evaluate("(i) => {" + JS
                    + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                    + " const row=rows[i]; if (!row) return '';"
                    + " const btn=[...row.querySelectorAll('button,a')].find(b => (b.getAttribute('aria-label')||'').startsWith('Edit'));"
                    + " if (!btn) return ''; btn.click(); return 'ok'; }", rowIndex);
            if (!"ok".equals(clicked)) { problems.add("row " + rowIndex + " has no Edit button"); return ""; }
        } catch (Exception e) { problems.add("could not click Edit on row " + rowIndex); return ""; }
        for (int i = 0; i < 60 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) { problems.add("the Edit form did not open (" + page.url() + ")"); return ""; }
        Locator code = page.locator("#t-c");
        try {
            code.waitFor(new Locator.WaitForOptions().setTimeout(15000));
            for (int i = 0; i < 40 && code.inputValue().isBlank(); i++) page.waitForTimeout(250);
            if (code.inputValue().isBlank()) problems.add("the service details did not load");
            return code.inputValue().trim();
        } catch (Exception e) { problems.add("the service details did not load"); return ""; }
    }

    /** The "Out Patient" (first) class rate shown on the form, or -1 when it cannot be read. */
    public double outPatientRate() {
        try {
            Locator rate = page.locator("#cr-0");
            rate.waitFor(new Locator.WaitForOptions().setTimeout(15000));
            for (int i = 0; i < 20 && rate.inputValue().isBlank(); i++) page.waitForTimeout(250);
            return Double.parseDouble(rate.inputValue().replace(",", ""));
        } catch (Exception e) { problems.add("the Out Patient price could not be read"); return -1; }
    }

    public void setOutPatientRate(double value) {
        problems.clear();
        try {
            page.locator("#cr-0").fill(String.format("%.2f", value), new Locator.FillOptions().setTimeout(8000));
            page.locator("#t-sd").focus();
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add("the Out Patient price could not be entered"); return; }
        if (outPatientRate() != value) problems.add("the Out Patient price does not show the value entered");
    }

    /** Leaves the form, dropping any unsaved edit, and opens the service again so the stored price is shown. */
    public boolean reopen(String code) {
        problems.clear();
        Locator discard = page.locator("button:visible").filter(new Locator.FilterOptions().setHasText("Discard"));
        try {
            if (discard.count() > 0) discard.first().click(new Locator.ClickOptions().setTimeout(5000));
            page.waitForTimeout(500);
            if (!navigateViaMenu()) return false;
            page.locator("main input[aria-label='Filter Code']").fill(code, new Locator.FillOptions().setTimeout(8000));
            page.waitForTimeout(2000);
        } catch (Exception e) { problems.add("service " + code + " could not be searched"); return false; }
        Object row = page.evaluate("code => {" + JS + " return [...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis)"
                + ".findIndex(r => [...r.querySelectorAll('td, .ag-cell')].some(c => norm(c.textContent) === code)); }", code);
        int index = ((Number) row).intValue();
        if (index < 0) { problems.add("service " + code + " was not found in the table"); return false; }
        return code.equals(openEdit(index));
    }

    public String saveAndGetToast() {
        String toast = "";
        try {
            Object clicked = page.evaluate("() => {" + JS
                    + " const b=[...document.querySelectorAll('button')].filter(vis).find(x=>norm(x.textContent)==='Save changes');"
                    + " if (!b) return ''; b.click(); return 'ok'; }");
            if (!"ok".equals(clicked)) { problems.add("no \"Save changes\" bar appeared (the edit was not registered as dirty)"); return ""; }
        } catch (Exception e) { problems.add("the Save changes button could not be clicked"); return ""; }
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
