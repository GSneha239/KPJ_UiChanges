package com.kpj.pages.AncillaryServices_page.Ambulance_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; Ambulance &gt; <b>Ambulance Booking</b> - Page Object for the redesigned nHIS UI
 * ({@code /ancillary/ambulance-booking}; the Add form is {@code .../new}).
 *
 * <p>Rewritten for the new screens (checked live 22 Dec 2026). The old hash routes and ng-model fields no longer exist.
 * The list screen has From/To Date ({@code #arFrom}, {@code #arTo}), Vehicle Type ({@code #arVt}), Reg. Type radios,
 * Cancelled Bookings, Search and Add. The "New" form has, in order: Vehicle Type {@code #rqVt}; once "Ambulance" is picked an MRN
 * {@code #rqMrn} with OPD / IPD / External radios and the buttons <b>Find Patient</b> and <b>Search Patient</b> (a popup with
 * {@code #ps-mrn}, a Search button and a "Select &lt;MRN&gt;" button per row); {@code #rqName}, {@code #rqCn}, {@code #rqRel}, {@code #rqNo},
 * {@code #rqDate}, {@code #rqFt}, {@code #rqTt}, {@code #rqLf}, {@code #rqLt}, {@code #rqRef}, {@code #rqAddr}, {@code #rqRem}; and for a
 * booking the Booking Details block {@code #bkNo}, {@code #bkDate}, {@code #bkVeh}, {@code #bkD1}, {@code #bkD2}, {@code #bkKm},
 * {@code #bkCh}. Buttons: Save and Back. There is no Doctor field any more.</p>
 *
 * <p>The session lives in memory, so the page is reached through the side menu, never by a typed address.</p>
 * <p>&#9888; Save creates a real record.</p>
 */
public class AmbulanceBooking extends BasePage {

    public AmbulanceBooking(Page page) { super(page); }

    protected String listRoute()    { return "/ancillary/ambulance-booking"; }
    protected String menuLabel()    { return "Ambulance Booking"; }
    protected boolean hasBookingDetails() { return true; }
    protected String vtSel()   { return "#rqVt"; }
    protected String mrnSel()  { return "#rqMrn"; }
    protected String nameSel() { return "#rqName"; }

    public String lastControls = "";
    public String lastMrn = "", lastSearchResult = "", lastPatientName = "", lastPatientType = "";
    public String lastVehicleType = "", lastVehicle = "", lastDriver1 = "", lastDriver = "", lastDoctor = "";

    protected static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }
    protected Locator main() { return page.locator("main").first(); }
    protected boolean vis(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }

    // ---- navigation ------------------------------------------------------------------

    /** Side menu: Toggle menu -> search the menu for the screen name -> click it. */
    public boolean navigateViaMenu() { return openFromMenu(listRoute(), menuLabel()); }

    protected boolean openFromMenu(String route, String label) {
        for (int attempt = 0; attempt < 3 && !urlIs(route); attempt++) {
            Locator link = page.locator("a[href='" + route + "']");
            if (!vis(link)) {
                Locator search = page.getByPlaceholder("Search menu");
                if (!vis(search)) {
                    try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); }
                    catch (Exception ignore) { }
                    waitForAngular(600);
                }
                try { search.first().fill(label, new Locator.FillOptions().setTimeout(6000)); } catch (Exception ignore) { }
                waitForAngular(600);
            }
            try { link.first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception e) { System.out.println("Ambulance.openFromMenu: " + firstLine(e)); }
            try { page.waitForURL(Pattern.compile(".*" + Pattern.quote(route) + "/?$"), new Page.WaitForURLOptions().setTimeout(15000)); } catch (Exception ignore) { }
            waitForAngular(800);
        }
        return urlIs(route);
    }

    protected boolean urlIs(String route) { return page.url().replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith(route); }

    public boolean onListScreen() { return urlIs(listRoute()) && vis(main()); }
    public boolean onBookingForm() { return page.url().replaceAll("[?#].*$", "").endsWith(listRoute() + "/new") && vis(page.locator(vtSel())); }

    public boolean clickAdd() {
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForURL(Pattern.compile(".*/new/?$"), new Page.WaitForURLOptions().setTimeout(15000));
            waitForAngular(800);
        } catch (Exception e) { System.out.println("Ambulance.clickAdd: " + firstLine(e)); }
        return onBookingForm();
    }

    /** Diagnostics only: ids and values of the fields on screen. */
    public String describeControls() {
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main input,main select,main textarea')].filter(e=>e.type!=='radio').map(e=>e.id+'='+(e.value||'')).join('; ')");
            lastControls = String.valueOf(r);
        } catch (Exception e) { lastControls = "(could not read: " + firstLine(e) + ")"; }
        System.out.println("Ambulance form controls: " + lastControls);
        return lastControls;
    }

    // ---- request part ---------------------------------------------------------------------

    /** Choose Vehicle Type "Ambulance" (the only real option); the form then shows MRN + OPD/IPD/External. */
    public String selectVehicleType() {
        try {
            Locator vt = page.locator(vtSel());
            List<String> opts = new ArrayList<>();
            for (String t : vt.locator("option").allInnerTexts()) if (!t.isBlank() && !t.trim().startsWith("-")) opts.add(t.trim());
            if (opts.isEmpty()) return "(no Vehicle Type options)";
            vt.selectOption(new SelectOption().setLabel(opts.get(0)), new Locator.SelectOptionOptions().setTimeout(6000));
            waitForAngular(800);
            lastVehicleType = opts.get(0);
            return lastVehicleType;
        } catch (Exception e) { return "(error: " + firstLine(e) + ")"; }
    }

    private void tickRegType(String name) {
        try { main().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true)).first().check(new Locator.CheckOptions().setTimeout(4000)); } catch (Exception ignore) { }
    }

    /** Type the MRN in #rqMrn and click Find Patient (tries OPD, then IPD, then External). */
    public String searchByMrn(String mrn) {
        lastMrn = mrn;
        for (String type : new String[]{"OPD", "IPD", "External"}) {
            try {
                tickRegType(type);
                page.locator(mrnSel()).fill(mrn, new Locator.FillOptions().setTimeout(6000));
                page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Find Patient")).first().click(new Locator.ClickOptions().setTimeout(6000));
                for (int i = 0; i < 20 && !patientLoaded(); i++) page.waitForTimeout(250);
                if (patientLoaded()) { lastPatientType = type; lastSearchResult = "found under " + type; readPatient(); return lastSearchResult + ": " + lastPatientName; }
                lastSearchResult = toast(1500);
            } catch (Exception e) { lastSearchResult = "error: " + firstLine(e); }
        }
        return lastSearchResult.isEmpty() ? "no patient found" : lastSearchResult;
    }

    private void readPatient() { try { lastPatientName = page.locator(nameSel()).inputValue().trim(); } catch (Exception ignore) { } }

    public boolean patientLoaded() {
        try { return !page.locator(nameSel()).inputValue().trim().isEmpty(); } catch (Exception e) { return false; }
    }

    /** MRNs to fall back on: on the list screen, the MRN column of the grid; on the form, the Search Patient popup for the prefix "11". */
    public List<String> harvestMrnsFromList() {
        List<String> out = new ArrayList<>();
        try {
            if (onBookingForm()) {
                openPatientPopup();
                fillPopupMrn("11");
                Object r = page.evaluate("() => [...document.querySelectorAll('[role=dialog] tbody tr button[aria-label^=\"Select \"]')].map(b=>b.getAttribute('aria-label').replace('Select ','').trim())");
                if (r instanceof List) for (Object o : (List<?>) r) if (!out.contains(String.valueOf(o))) out.add(String.valueOf(o));
                page.keyboard().press("Escape");
                page.waitForTimeout(500);
            } else {
                Object r = page.evaluate("() => { const h=[...document.querySelectorAll('[role=columnheader]')].find(x=>/^\\s*MRN\\s*$/i.test(x.innerText)); if(!h) return [];"
                        + " const id=h.getAttribute('col-id'); return [...document.querySelectorAll('[role=gridcell][col-id=\"'+id+'\"]')].map(c=>c.innerText.trim()).filter(x=>/^\\d{6,}$/.test(x)); }");
                if (r instanceof List) for (Object o : (List<?>) r) if (!out.contains(String.valueOf(o))) out.add(String.valueOf(o));
            }
        } catch (Exception e) { System.out.println("Ambulance.harvestMrnsFromList: " + firstLine(e)); }
        return out;
    }

    private void openPatientPopup() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Search Patient")).first().click(new Locator.ClickOptions().setTimeout(6000));
        page.locator("[role=dialog] #ps-mrn").waitFor(new Locator.WaitForOptions().setTimeout(10000));
    }

    private void fillPopupMrn(String filter) {
        page.locator("[role=dialog] #ps-mrn").fill(filter);
        page.locator("[role=dialog]").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(6000));
        for (int i = 0; i < 20 && page.locator("[role=dialog] tbody tr button[aria-label^='Select ']").count() == 0; i++) page.waitForTimeout(400);
    }

    /** Search Patient popup: try each MRN prefix, pick the first row. Returns a short description. */
    public String searchByPopup(String... filters) {
        for (String f : filters) {
            try {
                openPatientPopup();
                fillPopupMrn(f);
                Locator pick = page.locator("[role=dialog] tbody tr button[aria-label^='Select ']").first();
                if (pick.count() == 0) { page.keyboard().press("Escape"); page.waitForTimeout(400); continue; }
                String label = String.valueOf(pick.getAttribute("aria-label"));
                pick.click(new Locator.ClickOptions().setTimeout(6000));
                page.waitForTimeout(1200);
                waitForAngular(500);
                lastMrn = label.replace("Select", "").trim();
                try { String v = page.locator(mrnSel()).inputValue().trim(); if (!v.isEmpty()) lastMrn = v; } catch (Exception ignore) { }
                readPatient();
                lastPatientType = "popup";
                if (patientLoaded()) return "popup filter '" + f + "' -> " + lastMrn + " " + lastPatientName;
            } catch (Exception e) { System.out.println("Ambulance.searchByPopup: " + firstLine(e)); try { page.keyboard().press("Escape"); } catch (Exception ignore) { } }
        }
        return "no patient found in the Search Patient popup";
    }

    // ---- booking details ----------------------------------------------------------------------

    private String pickFirstReal(String id) {
        try {
            Locator s = page.locator("#" + id);
            for (String t : s.locator("option").allInnerTexts()) {
                String x = t.trim();
                if (!x.isEmpty() && !x.startsWith("-")) { s.selectOption(new SelectOption().setLabel(x), new Locator.SelectOptionOptions().setTimeout(6000)); waitForAngular(300); return x; }
            }
        } catch (Exception e) { System.out.println("Ambulance.pickFirstReal(" + id + "): " + firstLine(e)); }
        return "";
    }

    /** Booking Details: Vehicle and Driver. (There is no Doctor field in the new form.) */
    public String fillBookingDetails() {
        lastVehicle = pickFirstReal("bkVeh");
        lastDriver1 = pickFirstReal("bkD1");
        lastDriver = lastDriver1;
        return "Vehicle=" + (lastVehicle.isEmpty() ? "(none)" : lastVehicle) + "; Driver=" + (lastDriver1.isEmpty() ? "(none)" : lastDriver1);
    }

    public boolean bookingDetailsComplete() { return !lastVehicle.isEmpty() && !lastDriver1.isEmpty(); }

    // ---- save ---------------------------------------------------------------------------------------

    /** Text of the first toast/alert that shows within the time, "" if none. */
    protected String toast(int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                Object r = page.evaluate("() => { const t=[...document.querySelectorAll('[role=alert],[role=status],.toast,.p-toast')].map(x=>x.innerText.trim()).filter(x=>x); return t.length? t[0] : ''; }");
                if (r != null && !r.toString().isEmpty()) return r.toString();
            } catch (Exception ignore) { }
            page.waitForTimeout(250);
        }
        return "";
    }

    /** Click Save and return the toast text. &#9888; creates a real record. */
    public String saveAndGetToast() {
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Save").setExact(true)).first().click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) { return "(Save not clickable: " + firstLine(e) + ")"; }
        return toast(8000);
    }
}
