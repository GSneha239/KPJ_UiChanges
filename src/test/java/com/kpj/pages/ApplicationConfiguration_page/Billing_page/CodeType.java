package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Code Type</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Code Type"
 * ({@code /billing/masters/code-type}). This screen is the shared "Billing Common Master" component — the
 * same one behind Bill Status and Cancellation Reason — with a mandatory <b>Form Name</b> PrimeNG
 * {@code p-select} that must be set to <b>Code Type</b>, plus <b>Code</b> ({@code #bcm-code}) and
 * <b>Description</b> ({@code #bcm-desc}) on the list page itself — there is no separate Add form. The list
 * renders as an <b>ag-Grid</b> (not {@code table.tbl}), columns Action, Code, Description, Status (3
 * existing rows confirmed live: THIRTEEN, HL7, MMA). Submit shows the toast "Master Saved Successfully"
 * (confirmed with a real save on the sibling Bill Status screen).</p>
 */
public class CodeType extends BasePage {

    public CodeType(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDescription = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] DESCRIPTIONS = {
            "FHIR Resource Code", "ICD-11 Classification", "Local Lab Code", "DRG Grouper Code",
            "Pharmacy NDC Code", "Internal Billing Code"
    };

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/masters/code-type']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Code Type");
        if (href.isEmpty()) { problems.add("menu search for \"Code Type\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Code Type menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().contains("/billing/masters/code-type") && page.locator("#bcm-code").count() > 0; }

    public String currentScreen() { return page.url(); }

    /** No rows-per-page control was found on this ag-Grid list; kept as a no-op for parity with other screens. */
    public void setRowsPerPageMax() { }

    // ---- the list (ag-Grid) --------------------------------------------------------------------------------

    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own "Filter Code" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Code']}) and returns the matching rows — more reliable than scanning
     *  every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Code']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }

    public List<String[]> awaitExisting() {
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 80 && rows.isEmpty(); i++) { rows = existing(); if (rows.isEmpty()) page.waitForTimeout(250); }
        return rows;
    }

    private static boolean taken(List<String[]> rows, String code, String desc) {
        for (String[] r : rows) {
            if (!code.isEmpty() && r[0].trim().equalsIgnoreCase(code.trim())) return true;
            if (!desc.isEmpty() && r[1].trim().equalsIgnoreCase(desc.trim())) return true;
        }
        return false;
    }

    // ---- fill + submit -----------------------------------------------------------------------------------------

    /** Open the Form Name dropdown and pick "Code Type". Must be done before Code/Description are typed. */
    public boolean selectFormName() {
        try {
            Locator trigger = page.locator("main .p-select-dropdown").first();
            trigger.click(new Locator.ClickOptions().setTimeout(6000));
            Locator options = page.locator("li[role=option]");
            int count = 0;
            for (int i = 0; i < 20 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
            if (count == 0) { problems.add("the Form Name dropdown opened with no options"); return false; }
            Locator chosen = null;
            for (int i = 0; i < count; i++) {
                String t = options.nth(i).textContent();
                if (t != null && t.trim().equalsIgnoreCase("Code Type")) { chosen = options.nth(i); break; }
            }
            if (chosen == null) { problems.add("the Form Name dropdown has no \"Code Type\" option"); return false; }
            chosen.click(new Locator.ClickOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("the Form Name dropdown could not be used"); return false; }
        page.waitForTimeout(400);
        return true;
    }

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        try {
            in.scrollIntoViewIfNeeded();
            in.click(new Locator.ClickOptions().setTimeout(5000));
            in.fill("", new Locator.FillOptions().setTimeout(5000));
            in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(30));
        } catch (Exception e) { problems.add("the " + what + " could not be typed"); return false; }
        page.waitForTimeout(300);
        return ok();
    }

    /** Fill a unique Code + Description, retrying against {@code attempt} so a retry after "already exists" differs. */
    public String fillCodeAndDescription(List<String[]> rows, int attempt) {
        problems.clear();
        String desc = "";
        int seen = 0;
        for (int round = 0; round < 50 && desc.isEmpty(); round++) {
            for (String base : DESCRIPTIONS) {
                String cand = round == 0 ? base : base + " (" + (round + 1) + ")";
                if (taken(rows, "", cand)) continue;
                if (seen++ < attempt) continue;
                desc = cand;
                break;
            }
        }
        String code = "";
        long ts = System.currentTimeMillis() % 1000000;
        for (int n = 0; n < 50 && code.isEmpty(); n++) {
            String cand = "CT" + String.format("%06d", (ts + n) % 1000000);
            if (!taken(rows, cand, "")) code = cand;
        }
        lastCode = code;
        lastDescription = desc;
        boolean okCode = type("bcm-code", code, "Code");
        boolean okDesc = type("bcm-desc", desc, "Description");
        return "Code=" + (okCode ? code : "(failed)") + " | Description=" + (okDesc ? desc : "(failed)");
    }

    public String submitAndGetToast() {
        problems.clear();
        lastToast = "";
        try {
            page.locator("button[type=submit]:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Submit button could not be clicked"); return ""; }
        for (int i = 0; i < 60 && lastToast.isEmpty(); i++) {
            lastToast = readToast();
            if (lastToast.isEmpty()) page.waitForTimeout(250);
        }
        return lastToast;
    }

    private String readToast() {
        Object r = page.evaluate("() => {" + JS + " const t=[...document.querySelectorAll('.toast')].filter(vis)[0]; return t? norm(t.textContent) : ''; }");
        return r == null ? "" : r.toString();
    }

    public boolean rejectedAsDuplicate() {
        String t = lastToast.toLowerCase();
        return t.contains("already") || t.contains("exist") || t.contains("duplicate");
    }

    public boolean saveSucceeded() {
        String t = lastToast.toLowerCase();
        return (t.contains("success") || t.contains("saved")) && !rejectedAsDuplicate();
    }
}
