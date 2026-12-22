package com.kpj.pages.ApplicationConfiguration_page.Ambulance_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Ambulance &gt; <b>Vehicle</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box ({@code /ancillary/config/vehicle}).
 * The Add form ({@code /ancillary/config/vehicle/new}) has <b>Vehicle Name</b> ({@code #vh-name}),
 * <b>Vehicle Make</b> ({@code #vh-make}), <b>Vehicle No.</b> ({@code #vh-no}), <b>Chassis No.</b>
 * ({@code #vh-ch}), an optional <b>Vehicle Location</b> ({@code #vh-loc}), a single <b>Vehicle Type</b>
 * PrimeNG {@code p-select} (confirmed live: only one real option, "Ambulance"), a Cash/Lease/Donated radio
 * group ({@code name=mode}) — under Cash, <b>Invoice No.</b> ({@code #vh-inv}) and <b>Purchase Amount</b>
 * ({@code #vh-amt}) are the active fields. Submit shows the toast "Vehicle added succesfully" (confirmed
 * with a real save) and returns to the list, whose columns are action, Vehicle Name, Vehicle Make, Vehicle
 * Type, Vehicle No., Status.</p>
 */
public class Vehicle extends BasePage {

    public Vehicle(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastVehicleNo = "", lastVehicleName = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    /** Realistic ambulance/vehicle names — a Name reads as data a person would type, not "Auto <thing> <CODE>". */
    private static final String[] NAMES = {
            "City Care Ambulance", "Rapid Response Unit", "Mercy Transport Van", "Community Ambulance Service",
            "Sunrise Medical Transport", "Regional Emergency Ambulance", "Coastal Patient Transport",
            "Riverside Ambulance Unit"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/ancillary/config/vehicle']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Vehicle");
        if (href.isEmpty()) { problems.add("menu search for \"Vehicle\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Vehicle menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        if (onScreen()) setRowsPerPageMax();
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/ancillary/config/vehicle/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ancillary/config/vehicle/new") && page.locator("#vh-name").count() > 0;
    }

    /** The list is paginated (25 rows by default); widen it so a just-saved row that sorts past page 1 is
     *  still visible to {@link #existing()}. */
    public void setRowsPerPageMax() {
        try {
            Locator sel = page.locator("select").filter(new Locator.FilterOptions().setHas(page.locator("option:text-is('100')")));
            if (sel.count() == 0) return;
            int before = page.locator("table.tbl tbody tr").count();
            sel.first().selectOption("100");
            for (int i = 0; i < 20; i++) {
                page.waitForTimeout(300);
                int now = page.locator("table.tbl tbody tr").count();
                if (now != before || now >= 26) break;
            }
        } catch (Exception ignore) { }
    }

    /** Every vehicle as {name, no}; the list's columns are action, Vehicle Name, Vehicle Make, Vehicle Type, Vehicle No., Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[4]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code name} into the list's own "Filter Vehicle Name" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Vehicle Name']} — this screen has no separate Code column) and returns
     *  the matching rows — more reliable than scanning every page for a just-saved row. */
    public List<String[]> searchByVehicleName(String name) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Vehicle Name']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(name, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1000);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Vehicle form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- fill ----------------------------------------------------------------------------------------------

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        try {
            in.scrollIntoViewIfNeeded();
            in.click(new Locator.ClickOptions().setTimeout(5000));
            in.fill("", new Locator.FillOptions().setTimeout(5000));
            in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(30));
        } catch (Exception e) { problems.add("the " + what + " could not be typed"); return false; }
        page.waitForTimeout(300);
        return true;
    }

    /** Pick the (only) Vehicle Type option, tick Cash, and fill all the text fields. {@code attempt} shifts
     *  the Vehicle No and Name so a retry after "already exists" submits genuinely different details. */
    public String fillDetails(int attempt) {
        problems.clear();
        String no = "VH" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        lastVehicleNo = no;
        lastVehicleName = NAMES[attempt % NAMES.length] + " " + ((System.currentTimeMillis() + attempt) % 100000);

        String type = "";
        try {
            Locator trigger = page.locator("main .p-select-dropdown").first();
            trigger.click(new Locator.ClickOptions().setTimeout(6000));
            Locator options = page.locator("li[role=option]");
            int count = 0;
            for (int i = 0; i < 20 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
            if (count > 0) { type = options.first().textContent(); options.first().click(new Locator.ClickOptions().setTimeout(5000)); }
        } catch (Exception e) { problems.add("the Vehicle Type dropdown could not be used"); }
        page.waitForTimeout(300);

        boolean okName = type("vh-name", lastVehicleName, "Vehicle Name");
        boolean okMake = type("vh-make", "Toyota", "Vehicle Make");
        boolean okNo = type("vh-no", no, "Vehicle No");
        boolean okCh = type("vh-ch", "CH" + no, "Chassis No");
        try {
            Locator cash = page.locator("input[type=radio][name=mode]").first();
            cash.click(new Locator.ClickOptions().setForce(true).setTimeout(5000));
        } catch (Exception e) { problems.add("the Cash payment radio could not be ticked"); }
        page.waitForTimeout(300);
        boolean okInv = type("vh-inv", "INV" + no, "Invoice No");
        boolean okAmt = type("vh-amt", "50000", "Purchase Amount");

        return "VehicleType=" + (type.isEmpty() ? "(none)" : type.trim()) + " | Name=" + (okName ? lastVehicleName : "(failed)")
                + " | Make=" + (okMake ? "Toyota" : "(failed)") + " | No=" + (okNo ? no : "(failed)")
                + " | Chassis=" + (okCh ? "CH" + no : "(failed)") + " | Invoice=" + (okInv ? "INV" + no : "(failed)")
                + " | Amount=" + (okAmt ? "50000" : "(failed)");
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
}
