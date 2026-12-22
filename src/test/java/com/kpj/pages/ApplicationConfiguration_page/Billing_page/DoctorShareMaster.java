package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Doctor Share</b> (list header "Doctor Share Master") —
 * Page Object, rewritten against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Doctor Share Master"
 * ({@code /billing/doctor-share-master}). This is a single-screen configuration tool (no separate Add form,
 * no list of saved rows) with SIX PrimeNG {@code p-select} dropdowns in document order: <b>Pricing
 * Policy</b>(0), <b>Group</b>(1), <b>Sub Group</b>(2) for the "List of Services" panel, then <b>Payable
 * Type</b>(3) and <b>Doctor Classification</b>(4) for the "List of Doctors" panel. Flow: pick Pricing Policy
 * + Group (Sub Group optional), click the FIRST "Search" button to list services (an ag-Grid, columns
 * Select/Service Code/Service Description — confirmed live the Code/Description column filter boxes
 * narrow this to one row); tick a service row's checkbox; pick Payable Type, click the SECOND "Search"
 * button to list doctors for that service (a second ag-Grid, columns Doctor Name/Is Selected(checkbox)/
 * Class Name/Service Rate/Share Percentage(editable text input)/Share Amount(auto-computed)); tick a doctor
 * row and type a Share Percentage; click <b>Save</b>.</p>
 *
 * <p>MANY Pricing-Policy/Group combinations return ZERO services for Doctor Share (confirmed live via
 * direct network inspection: 5 different combinations — including the Group "Bed" used successfully
 * elsewhere in this module — all returned an empty services array). The one combination confirmed live to
 * work is <b>Pricing Policy = "SELFPAY / CASH CUSTOMER"</b> (also the server's own default) with <b>Group =
 * "Doctor Procedure"</b> (no Sub Group needed) — 2,279 services, filtered live to exactly one row via the
 * Code filter box (e.g. "AB001"). A real save was confirmed end-to-end: toast "Doctor Share Saved
 * Successfully"; re-searching the SAME service + Payable Type afterwards showed the SAME doctor/class row's
 * Share Percentage {@code <input>} holding the saved value (read via the input's own {@code .value}, since
 * the grid renders an editable control there, not plain text) and an auto-computed Share Amount — confirming
 * the save genuinely persists. The whole form resets to blank after Save (no redirect), so verifying storage
 * means repeating the Pricing Policy/Group/Service-filter/Payable-Type search again.</p>
 */
public class DoctorShareMaster extends BasePage {

    public DoctorShareMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    /** Confirmed live to actually hold Doctor Share services (many other combinations return none). */
    public static final String PRICING_POLICY = "SELFPAY / CASH CUSTOMER";
    public static final String GROUP = "Doctor Procedure";
    public static final String PAYABLE_TYPE = "Consultant";
    /** A handful of real service codes under GROUP, confirmed live to exist — {@code attempt} cycles through
     *  these so a retry (if a particular service/doctor combination has no doctor rows) tries another. */
    private static final String[] SERVICE_CODES = { "AB001", "AB002", "AB003" };

    public String lastServiceCode = "", lastDoctorName = "", lastClassName = "", lastPercentage = "", lastToast = "";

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/doctor-share-master']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Doctor Share Master");
        if (href.isEmpty()) { problems.add("menu search for \"Doctor Share Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Doctor Share Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/doctor-share-master/?(\\?.*)?$"); }

    public String currentScreen() { return page.url(); }

    // ---- dropdowns ------------------------------------------------------------------------------------------

    private boolean pickDropdown(int index, String text, String what) {
        Locator dds = page.locator("main .p-select-dropdown");
        try { dds.nth(index).click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); return false; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        for (int i = 0; i < count; i++) {
            String t = options.nth(i).textContent();
            if (t != null && t.trim().equals(text)) {
                try { options.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); }
                catch (Exception e) { problems.add("the " + what + " option \"" + text + "\" could not be clicked"); return false; }
                page.waitForTimeout(600);
                return true;
            }
        }
        problems.add("the " + what + " option \"" + text + "\" was not found");
        return false;
    }

    public boolean selectPricingPolicyAndGroup() {
        return pickDropdown(0, PRICING_POLICY, "Pricing Policy") && pickDropdown(1, GROUP, "Group");
    }

    public boolean selectPayableType() { return pickDropdown(3, PAYABLE_TYPE, "Payable Type"); }

    private boolean clickSearch(int ordinal, String what) {
        Locator btns = page.locator("button:has-text('Search')");
        try { btns.nth(ordinal).click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " Search button could not be clicked"); return false; }
        page.waitForTimeout(1800);
        return true;
    }

    public boolean searchServices() { return clickSearch(0, "Services"); }

    public boolean searchDoctors() { return clickSearch(1, "Doctors"); }

    // ---- services grid --------------------------------------------------------------------------------------

    /** Types {@code code} into the services grid's own Code filter box, then ticks the (now unique) row's
     *  checkbox. Returns true if exactly the filtered row was ticked. */
    public boolean filterAndTickService(String code) {
        Locator wrappers = page.locator(".ag-root-wrapper");
        if (wrappers.count() < 1) { problems.add("the services grid was not found"); return false; }
        Locator svcGrid = wrappers.first();
        Locator filters = svcGrid.locator("input[type=text]");
        try {
            filters.first().click(new Locator.ClickOptions().setTimeout(5000));
            filters.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("the Service Code filter could not be used"); return false; }
        page.waitForTimeout(1200);
        Locator rows = svcGrid.locator(".ag-row");
        if (rows.count() == 0) { problems.add("no service matched code \"" + code + "\""); return false; }
        try { rows.first().locator("input[type=checkbox]").click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the service row checkbox could not be clicked"); return false; }
        page.waitForTimeout(500);
        lastServiceCode = code;
        return true;
    }

    // ---- doctors grid --------------------------------------------------------------------------------------

    /** Ticks the {@code ordinal}-th (0-based) doctor row and types {@code percentage} into its Share
     *  Percentage input. Returns the {doctorName, className} of the row it used, or {"",""} on failure.
     *
     *  <p>Confirmed live: ag-Grid re-renders this row's cells shortly after the checkbox is ticked (the old
     *  DOM node can briefly detach / its children can briefly disappear), so reusing the SAME {@code Locator}
     *  for the percentage input right after the click is unreliable. Instead, re-locate the row fresh by its
     *  captured Doctor Name + Class Name (not by position) before touching the percentage field.</p> */
    public String[] tickDoctorRowAndSetPercentage(int ordinal, String percentage) {
        Locator wrappers = page.locator(".ag-root-wrapper");
        if (wrappers.count() < 2) { problems.add("the doctors grid was not found"); return new String[]{"", ""}; }
        Locator docGrid = wrappers.nth(1);
        Locator rows = docGrid.locator(".ag-row");
        int count = rows.count();
        if (count == 0) { problems.add("no doctor rows were returned for this service/payable type"); return new String[]{"", ""}; }
        Locator row = rows.nth(ordinal % count);
        String name = "", cls = "";
        try {
            Locator cells = row.locator(".ag-cell");
            name = cells.nth(0).textContent();
            cls = cells.nth(2).textContent();
            row.locator("input[type=checkbox]").click(new Locator.ClickOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("the doctor row checkbox could not be clicked"); return new String[]{"", ""}; }

        String trimmedName = name == null ? "" : name.trim();
        String trimmedCls = cls == null ? "" : cls.trim();
        // A "live" locator (re-resolved on every action, never frozen to a position/snapshot) — ag-Grid
        // re-renders this row's cells shortly after the checkbox tick, so a one-time nth()-based reference
        // taken right after the click can go stale by the time the percentage field is actually touched.
        Locator freshRow = docGrid.locator(".ag-row").filter(new Locator.FilterOptions().setHasText(trimmedName)).filter(new Locator.FilterOptions().setHasText(trimmedCls));
        try {
            for (int i = 0; i < 20 && freshRow.count() == 0; i++) page.waitForTimeout(300);
            if (freshRow.count() == 0) { problems.add("the doctor row could not be re-located after ticking it"); return new String[]{"", ""}; }
            // Confirmed live: this Share Percentage <input> carries no "type" attribute at all (it only has
            // inputmode="decimal"), so an `input[type=text]` CSS selector never matches it.
            Locator pctInput = freshRow.first().locator("input:not([type=checkbox])").first();
            // This custom decimal input (no "type" attribute, a bespoke Angular control) does not reliably
            // accept Locator.fill()'s direct value assignment — select-all via a real triple-click, then
            // overwrite with real keystrokes instead.
            pctInput.click(new Locator.ClickOptions().setTimeout(8000).setClickCount(3));
            pctInput.pressSequentially(percentage, new Locator.PressSequentiallyOptions().setDelay(30));
            pctInput.evaluate("el => el.blur()");
        } catch (Exception e) { problems.add("the Share Percentage could not be typed (" + e.getMessage() + ")"); return new String[]{"", ""}; }
        page.waitForTimeout(400);
        lastDoctorName = name == null ? "" : name.trim();
        lastClassName = cls == null ? "" : cls.trim();
        lastPercentage = percentage;
        return new String[]{lastDoctorName, lastClassName};
    }

    /** Re-reads the Share Percentage {@code <input>.value} (NOT text content — the grid renders an editable
     *  control there) of the row matching {@code doctorName} + {@code className}, after a fresh search. */
    public String readPercentageFor(String doctorName, String className) {
        Locator wrappers = page.locator(".ag-root-wrapper");
        if (wrappers.count() < 2) return "";
        Locator docGrid = wrappers.nth(1);
        Locator rows = docGrid.locator(".ag-row");
        int count = rows.count();
        for (int i = 0; i < count; i++) {
            Locator row = rows.nth(i);
            Locator cells = row.locator(".ag-cell");
            String name = cells.nth(0).textContent();
            String cls = cells.nth(2).textContent();
            if (name != null && cls != null && name.trim().equals(doctorName) && cls.trim().equals(className)) {
                Locator pctInput = row.locator("input:not([type=checkbox])").first();
                try { return pctInput.inputValue(); } catch (Exception e) { return ""; }
            }
        }
        return "";
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("button:has-text('Save')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Save button could not be clicked"); return ""; }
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

    public boolean saveSucceeded() {
        String t = lastToast.toLowerCase();
        return t.contains("success") || t.contains("saved");
    }

    public static String serviceCodeForAttempt(int attempt) { return SERVICE_CODES[attempt % SERVICE_CODES.length]; }
}
