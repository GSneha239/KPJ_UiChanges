package com.kpj.tests.Telemedicine_page;

import com.kpj.pages.newui.NewUi;
import com.kpj.tests.Op_Page.Appointment.BookingBase;

/**
 * Telemedicine &gt; <b>Existing Appointment</b> (/telemedicine/appointments/book?patient=existing) on the redesigned UI.
 * Search an existing patient by MRN, then book an appointment for tomorrow (shared steps in {@link BookingBase}).
 */
public class TelemedicineExistingAppointment extends BookingBase {

    // An MRN that exists on the test environment; override with -Dexisting.mrn=...
    private static final String MRN = System.getProperty("existing.mrn", "1100338959").trim();

    public TelemedicineExistingAppointment() { super("Telemedicine_ExistingAppointment"); }

    public static void main(String[] args) {
        TelemedicineExistingAppointment t = new TelemedicineExistingAppointment();
        try { t.run(); } finally { t.stop(); }
    }

    @Override
    protected void body() {
        meta("Telemedicine - Existing Appointment", "Telemedicine > Existing Appointment (/telemedicine/appointments/book?patient=existing)",
                "&#9888; Search existing MRN " + MRN + ", then book 1 telemedicine appointment for tomorrow.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.openMenu("Telemedicine", "/telemedicine/appointments/book?patient=existing");
        boolean opened = page.url().contains("patient=existing") && page.locator("#b-mrn").isVisible();
        step("Open Telemedicine > Existing Appointment", "Side menu Telemedicine > Existing Appointment", "Existing booking form",
                opened ? "Opened " + page.url() : "Screen did not open: " + page.url(), opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED - Existing Appointment screen not opened"); return; }

        ui.type("b-mrn", MRN);
        page.locator("button[aria-label='Find Patient'], button:has-text('Find Patient')").first().click();
        page.waitForTimeout(5000);
        String name = page.locator("#b-first").inputValue();
        step("Enter MRN, click Find Patient", "MRN " + MRN, "Patient details are filled",
                name.isEmpty() ? "No patient found. " + ui.popups() : "Found: " + name + " | NRIC " + page.locator("#b-nric").inputValue(),
                name.isEmpty() ? "FAIL" : "PASS");
        if (name.isEmpty()) { addSummary("Result", "FAILED - MRN " + MRN + " not found"); return; }

        if (page.locator("#b-email").inputValue().isEmpty()) ui.type("b-email", "test" + MRN + "@example.com");
        ui.pickFirst("b-btype");
        ui.select("b-type", "Doctor");
        String department = System.getProperty("appt.department", "GENERAL SURGERY");
        ui.select("b-dept", department);
        String doctor = pickDoctor(ui);
        step("Select Appointment Type, Department, Booking Type", "Doctor / " + department, "Doctor selected",
                department + " / " + doctor, doctor.isEmpty() ? "FAIL" : "PASS");
        if (doctor.isEmpty()) { addSummary("Result", "FAILED - no doctor for " + department); return; }

        bookSlotAndSave(ui);
        addSummary("Application URL", BASE + "/telemedicine/appointments/book?patient=existing");
    }
}
