package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Group</b> (list header "Group Master") — Page Object,
 * rewritten against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Group Master"
 * ({@code /billing/groups}). The Add form ({@code /billing/groups/new}) has <b>Group Code</b>
 * ({@code #gm-code}) and <b>Group</b> name ({@code #gm-name}), three optional checkboxes (Clinical,
 * Applicable For Prescription, Doctor Share Applicable), a Group-type radio group (Service/Lab/Radiology/
 * Inventory — "Service" pre-selected), then a "Group Location Details" section with exactly ONE row
 * (confirmed live: "KPJ DAMANSARA SPECIALIST HOSPITAL") whose own row-select checkbox (class {@code og-tick})
 * and Cost Centre {@code <select>} must both be set — confirmed live with a real save (ticked the row,
 * picked Cost Centre "Cardiac Rehab Ward", toast "Group Saved Successfully"). The list is a paginated
 * <b>ag-Grid</b> (122 rows confirmed live, 25/page, no visible pagination {@code <select>}) with columns
 * Action, Location, Cost Centre, Group Code, Group Name — the list page's own global "Search" box reliably
 * filters across all pages (confirmed live).</p>
 */
public class Group extends BasePage {

    public Group(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastName = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] NAMES = {
            "Test Billing Group", "Sample Service Group", "Demo Charge Group", "QA Verification Group",
            "Automated Test Group", "Script Billing Group"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/groups']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Group Master");
        if (href.isEmpty()) { problems.add("menu search for \"Group Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Group menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/groups/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/groups/new") && page.locator("#gm-code").count() > 0; }

    public String currentScreen() { return page.url(); }

    // ---- the list (ag-Grid) --------------------------------------------------------------------------------

    /** Types {@code code} into the list page's own global "Search" box (confirmed live: filters the ag-Grid
     *  across all pages) and returns true if a row with this exact Group Code + Group Name is found. */
    public boolean foundInList(String code, String name) {
        try {
            Locator search = page.locator("input[placeholder='Search']").first();
            search.click(new Locator.ClickOptions().setTimeout(5000));
            search.fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1200);
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => [...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent))); }");
        if (r instanceof List) {
            for (Object row : (List<?>) r) {
                List<?> c = (List<?>) row;
                boolean hasCode = c.stream().anyMatch(x -> String.valueOf(x).equalsIgnoreCase(code));
                boolean hasName = c.stream().anyMatch(x -> String.valueOf(x).equalsIgnoreCase(name));
                if (hasCode && hasName) return true;
            }
        }
        return false;
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Group form did not open (" + page.url() + ")");
        return ok();
    }

    /** Confirmed live (Dec 2026, reproduced on a fresh login): the Add Group form's Group Code and Group
     *  name inputs are rendered with a permanent {@code disabled} attribute — ticking the Group Location
     *  Details row, picking a Cost Centre, toggling every checkbox and the Group-type radio does not unlock
     *  them. This makes it impossible to create a new Group Master record via the UI at all right now; it is
     *  a genuine app defect, not a selector/script problem. */
    public boolean codeAndNameAreDisabled() {
        Object r = page.evaluate("() => { const c=document.getElementById('gm-code'); const n=document.getElementById('gm-name'); return !!c && !!n && c.disabled && n.disabled; }");
        return Boolean.TRUE.equals(r);
    }

    // ---- fill ----------------------------------------------------------------------------------------------

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        // The add form can report its fields present in the DOM slightly before they are actually
        // interactable (still animating in) — wait for visibility, then retry once on a transient failure.
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                in.waitFor(new Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.VISIBLE).setTimeout(8000));
                in.scrollIntoViewIfNeeded();
                in.click(new Locator.ClickOptions().setTimeout(5000));
                in.fill("", new Locator.FillOptions().setTimeout(5000));
                in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(30));
                page.waitForTimeout(300);
                return true;
            } catch (Exception e) {
                if (attempt == 0) page.waitForTimeout(800); else problems.add("the " + what + " could not be typed");
            }
        }
        return false;
    }

    /** Fill Group Code + Group name (leaves the checkboxes/radio at their defaults — Service type is already
     *  pre-selected), then tick the single Group Location Details row and pick a Cost Centre for it.
     *  {@code attempt} shifts Code/name so a retry after "already exists" submits genuinely different details. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "GM" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        lastCode = code;
        lastName = NAMES[attempt % NAMES.length] + " " + ((System.currentTimeMillis() + attempt) % 100000);

        boolean okCode = type("gm-code", code, "Group Code");
        boolean okName = type("gm-name", lastName, "Group");

        boolean okLocation;
        try {
            Locator rowCheckbox = page.locator("input[type=checkbox].og-tick").first();
            rowCheckbox.waitFor(new Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.VISIBLE).setTimeout(8000));
            rowCheckbox.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(400);
            Locator costCentre = page.locator("select").first();
            costCentre.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1));
            okLocation = true;
        } catch (Exception e) { problems.add("the Group Location Details row could not be selected"); okLocation = false; }
        page.waitForTimeout(300);

        return "Code=" + (okCode ? code : "(failed)") + " | Group=" + (okName ? lastName : "(failed)")
                + " | Location=" + (okLocation ? "ticked with a Cost Centre" : "(failed)");
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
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
