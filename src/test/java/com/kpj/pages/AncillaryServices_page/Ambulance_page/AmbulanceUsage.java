package com.kpj.pages.AncillaryServices_page.Ambulance_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Ancillary Services &gt; Ambulance &gt; <b>Ambulance Usage</b> - Page Object for the redesigned UI
 * ({@code /ancillary/ambulance-usage}, form at {@code .../new}).
 *
 * <p>List: Vehicle Type {@code #auVt}, From/To Date ({@code #auFrom}, {@code #auTo}), Search, Add, tiles (Trips, Kilometers,
 * Vehicle Charges) and a grid (Patient Name, Date, Vehicle, Driver, Booking From/To Time). Form "Ambulance Usage - New": Vehicle Type
 * {@code #usVt}, MRN {@code #usMrn} with Find Patient / Search Patient, Against Booking {@code #usBd}, patient name {@code #usPname}, Vehicle
 * {@code #usVeh}, Driver {@code #usDrv}, {@code #usDate}, {@code #usFt}, {@code #usTt}, {@code #usRef}, {@code #usKm}, {@code #usCh},
 * {@code #usOr}, {@code #usDe}, {@code #usRs}; buttons Save, Modify and Back. &#9888; Save creates a real record.</p>
 */
public class AmbulanceUsage extends AmbulanceBooking {

    public AmbulanceUsage(Page page) { super(page); }

    @Override protected String listRoute() { return "/ancillary/ambulance-usage"; }
    @Override protected String menuLabel() { return "Ambulance Usage"; }
    @Override protected boolean hasBookingDetails() { return false; }
    @Override protected String vtSel()   { return "#usVt"; }
    @Override protected String mrnSel()  { return "#usMrn"; }
    @Override protected String nameSel() { return "#usPname"; }

    public boolean onUsageForm() { return onBookingForm(); }
    public boolean onListScreen() { return super.onListScreen(); }

    @Override
    public boolean onBookingForm() {
        return page.url().replaceAll("[?#].*$", "").endsWith(listRoute() + "/new") && vis(page.locator("#usVt"));
    }

    private String pick(String id) {
        try {
            Locator s = page.locator("#" + id);
            for (String t : s.locator("option").allInnerTexts()) {
                String x = t.trim();
                if (!x.isEmpty() && !x.startsWith("-")) { s.selectOption(new SelectOption().setLabel(x), new Locator.SelectOptionOptions().setTimeout(6000)); waitForAngular(300); return x; }
            }
        } catch (Exception e) { System.out.println("AmbulanceUsage.pick(" + id + "): " + firstLine(e)); }
        return "";
    }

    /** Vehicle and Driver in the Trip block. */
    public String selectVehicleAndDriver() {
        lastVehicle = pick("usVeh");
        lastDriver = pick("usDrv");
        return "Vehicle=" + (lastVehicle.isEmpty() ? "(none)" : lastVehicle) + "; Driver=" + (lastDriver.isEmpty() ? "(none)" : lastDriver);
    }

    public boolean vehicleAndDriverSelected() { return !lastVehicle.isEmpty() && !lastDriver.isEmpty(); }
}
