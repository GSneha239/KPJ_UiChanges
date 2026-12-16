package com.kpj.tests.Op_Page.Appointment;

import com.kpj.pages.newui.NewUi;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;

/** OP > Appointment > New (/appointments/book?patient=new) on the redesigned UI. */
public class BookAppointmentTest extends BookingBase {

    private static final String DEPARTMENT = System.getProperty("appt.department", "GENERAL SURGERY");

    public BookAppointmentTest() { super("Op_BookAppointment"); }

    @Override
    protected void body() {
        meta("OP - Appointment - New", "OP > Appointment > New", "&#9888; Books 1 new appointment.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.go("/appointments/book?patient=new");
        boolean opened = page.locator("#b-first").isVisible();
        step("Open New appointment screen", "OP > Appointment > New", "Empty booking form",
                opened ? "Opened " + page.url() : "Screen did not open", opened ? "PASS" : "FAIL");
        if (!opened) return;

        PatientProfile p = fillPatient(ui);
        ui.pickFirst("b-btype");
        ui.select("b-type", "Doctor");
        ui.select("b-dept", DEPARTMENT);
        String doctor = ui.optionTexts("b-doc").stream().filter(d -> d.contains("179")).findFirst().orElse("");
        if (doctor.isEmpty()) doctor = ui.pickFirst("b-doc"); else ui.select("b-doc", doctor.trim());
        step("Fill mandatory details", "Patient, contact, booking type, appointment type, department, doctor", "All accepted",
                p.patientLine() + " | " + DEPARTMENT + " / " + doctor, doctor.isEmpty() ? "FAIL" : "PASS");
        if (doctor.isEmpty()) return;

        bookSlotAndSave(ui);
    }
}
