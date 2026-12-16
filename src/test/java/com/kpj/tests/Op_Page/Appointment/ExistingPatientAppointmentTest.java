package com.kpj.tests.Op_Page.Appointment;

import com.kpj.pages.newui.NewUi;

/** OP > Appointment > Existing (/appointments/book?patient=existing) on the redesigned UI. */
public class ExistingPatientAppointmentTest extends BookingBase {

    private static final String MRN = System.getProperty("existing.mrn", "1200009214").trim();

    public ExistingPatientAppointmentTest() { super("Op_ExistingAppointment"); }

    @Override
    protected void body() {
        meta("OP - Appointment - Existing", "OP > Appointment > Existing",
                "Search patient MRN " + MRN + " on the Existing screen, then book an appointment for tomorrow.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.go("/appointments/book?patient=existing");
        boolean opened = page.url().contains("patient=existing") && page.locator("#b-mrn").isVisible();
        step("Open Existing screen", "OP > Appointment > Existing", "Existing booking form",
                opened ? "Opened " + page.url() : "Screen did not open", opened ? "PASS" : "FAIL");
        if (!opened) return;

        ui.type("b-mrn", MRN);
        page.locator("button[aria-label='Find Patient'], button:has-text('Find Patient')").first().click();
        page.waitForTimeout(5000);
        String name = page.locator("#b-first").inputValue();
        step("Enter MRN, click Search", "MRN " + MRN, "Patient details are filled",
                name.isEmpty() ? "No patient found. " + ui.popups() : "Found: " + name, name.isEmpty() ? "FAIL" : "PASS");
        if (name.isEmpty()) return;

        if (page.locator("#b-email").inputValue().isEmpty()) ui.type("b-email", "test" + MRN + "@example.com");
        ui.pickFirst("b-btype");
        ui.select("b-type", "Doctor");
        String department = System.getProperty("appt.department", "GENERAL SURGERY");
        ui.select("b-dept", department);
        String doctor = ui.pickFirst("b-doc");
        step("Select Appointment Type, Department, Booking Type", "Doctor / " + department, "Doctor selected",
                department + " / " + doctor, doctor.isEmpty() ? "FAIL" : "PASS");
        if (doctor.isEmpty()) return;
        bookSlotAndSave(ui);
    }
}
