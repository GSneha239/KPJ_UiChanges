package com.kpj.pages.AncillaryServices_page.Ambulance_page;

import com.microsoft.playwright.Page;

/**
 * Ancillary Services &gt; Ambulance &gt; <b>Ambulance Requisition</b> - Page Object for the redesigned UI
 * ({@code /ancillary/ambulance-requisition}, form at {@code .../new}).
 *
 * <p>The list screen and the "New" form are the same as for Booking, except the form has no Booking Details block
 * (Booking Details = Booking No., Date, Vehicle, Drivers, Km, Charges), so navigation, Add, the MRN lookup and Save are inherited.</p>
 */
public class AmbulanceRequisition extends AmbulanceBooking {

    public AmbulanceRequisition(Page page) { super(page); }

    @Override protected String listRoute() { return "/ancillary/ambulance-requisition"; }
    @Override protected String menuLabel() { return "Ambulance Requisition"; }
    @Override protected boolean hasBookingDetails() { return false; }

    /** @throws UnsupportedOperationException always: this form has no Booking Details block. */
    @Override
    public String fillBookingDetails() {
        throw new UnsupportedOperationException("Ambulance Requisition has no Booking Details section - use AmbulanceBooking for that flow.");
    }
}
