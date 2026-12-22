package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Price Revision/ Applicability</b> — Page Object, rewritten
 * against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen is titled "Service Applicable List" and reached via the sidebar's
 * own "Search menu" box for "Applicable" ({@code /billing/service-applicable}). Its Add form is actually the
 * Pricing Policy entity's Add form ({@code /billing/pricing-policies/new}, header "Add pricing policy") with
 * {@code #pp-code} (Code*), {@code #pp-desc} (Description*), an optional Base Pricing Policy dropdown, and a
 * MANDATORY Location Details checkbox list (at least one location must be ticked, e.g.
 * {@code input[aria-label='Location KPJ DAMANSARA SPECIALIST HOSPITAL']}). The form's own "Submit" always
 * shows the toast "Tariff Details Saved Successfully" even with NO Discount/Mark-up Policy detail row — but
 * confirmed live, TWICE, that a save with Code+Description+Location only and no detail row does NOT
 * actually persist (the toast is a false positive; the row never appears in the list afterwards, by Code or
 * even a wider prefix search). Adding ONE Discount/Mark-up Policy detail row first (its own {@code #pf-payor}
 * Tariff/Payor text field, a Group {@code p-select}, a Type {@code p-select}, {@code #pf-pct}
 * Markup/Discount%, {@code #pf-hr} Hospital Rate, then the form's own (second) "Add" button) makes the save
 * persist reliably — confirmed live. A successful, PERSISTED save redirects to
 * {@code /billing/pricing-policies} ("Pricing Policy Master") — confirmed live to be the SAME underlying
 * list/data as "Service Applicable List", both using the identical filter box label
 * {@code input[aria-label='Code Filter Input']}.</p>
 */
public class PriceRevisionApplicability extends BasePage {

    public PriceRevisionApplicability(Page page) { super(page); }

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/service-applicable']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Applicable");
        if (href.isEmpty()) { problems.add("menu search for \"Applicable\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Service Applicable List menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/service-applicable/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/pricing-policies/new"); }

    public String currentScreen() { return page.url(); }

    // ---- the list ----------------------------------------------------------------------------------------------

    public void setRowsPerPageMax() { }

    /** Every row's full normalized text. Column order differs between /billing/service-applicable (Code,
     *  Description, Status, then Edit/Copy action text) and /billing/pricing-policies (Edit/Copy action text
     *  FIRST, then Code, Description, Status) — confirmed live — so callers should check with
     *  {@code String.contains(...)} rather than assume a column position. */
    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                + " return rows.map(row => norm(row.textContent)); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) out.add(String.valueOf(row));
        return out;
    }

    /** Types {@code code} into the list's own "Code Filter Input" column filter (confirmed live to exist on
     *  both /billing/service-applicable and the post-save /billing/pricing-policies landing page) and
     *  returns the matching rows' full text. */
    public List<String> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Code Filter Input']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1500);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Add pricing policy form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- form ------------------------------------------------------------------------------------------------

    /** Fills Code + Description, and ticks the first available Location checkbox (mandatory). Returns a
     *  summary string, or "" on failure. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "PP" + (100000 + (int) (Math.random() * 900000));
        String name = "Test Pricing Policy Automation " + (100000 + (int) (Math.random() * 900000)) + "-" + attempt;
        try {
            page.locator("#pp-code").fill(code, new Locator.FillOptions().setTimeout(5000));
            page.locator("#pp-desc").fill(name, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("Code / Description could not be filled"); return ""; }
        boolean ticked = false;
        try {
            Locator boxes = page.locator("main input[type=checkbox][aria-label^='Location ']");
            if (boxes.count() > 0) { boxes.first().click(new Locator.ClickOptions().setTimeout(5000)); ticked = true; }
        } catch (Exception e) { /* fall through */ }
        if (!ticked) { problems.add("no Location checkbox could be ticked"); return ""; }
        lastCode = code; lastName = name;
        page.waitForTimeout(300);
        return "Code=" + code + " | Description=" + name + " | Location ticked";
    }

    /** Fills and adds ONE Discount/Mark-up Policy detail row — confirmed live to be REQUIRED for the save to
     *  actually persist (see the class javadoc). Call AFTER {@link #fillDetails}, BEFORE
     *  {@link #submitAndGetToast}. Returns a summary string, or "" on failure. */
    public String addDiscountMarkupRow() {
        problems.clear();
        String group = "", type = "";
        try {
            // #pf-payor is rendered disabled (confirmed live) — its "Tariff/Payor" column is derived, not
            // user-entered — so it is intentionally left alone here.
            group = pickDropdown(1, 1, "Group");
            type = group.isEmpty() ? "" : pickDropdown(3, 1, "Type");
            if (!type.isEmpty()) {
                page.locator("#pf-pct").fill("5", new Locator.FillOptions().setTimeout(5000));
                page.locator("#pf-hr").fill("100", new Locator.FillOptions().setTimeout(5000));
            }
        } catch (Exception e) { problems.add("the Discount/Mark-up Policy detail fields could not be filled"); return ""; }
        if (type.isEmpty()) { problems.add("Group/Type could not be selected for the detail row"); return ""; }
        boolean added = false;
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
            added = true;
        } catch (Exception e) { problems.add("the detail row's own Add button could not be clicked"); }
        page.waitForTimeout(600);
        return added ? ("Group=" + group + " | Type=" + type + " | row added") : "";
    }

    /** Open the {@code index}-th {@code .p-select} (document order, among the ones on screen right now) and
     *  click its {@code ordinal}-th option (1-based, wrapping). */
    private String pickDropdown(int index, int ordinal, String what) {
        Locator trigger = page.locator("main .p-select").nth(index);
        try { trigger.click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no options were available for " + what); return ""; }
        int idx = ((ordinal - 1) % count + count) % count;
        Locator chosen = options.nth(idx);
        String text = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the " + what + " option could not be clicked"); return ""; }
        page.waitForTimeout(500);
        return text == null ? "" : text.trim();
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
