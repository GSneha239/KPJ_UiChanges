package com.kpj.tests.Telemedicine_page;

import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.kpj.pages.newui.NewUi;
import com.kpj.tests.Op_Page.Appointment.BookingBase;

/**
 * Telemedicine &gt; <b>Appointment</b> (/telemedicine/appointments/book?patient=new) on the redesigned nHIS UI.
 * Same booking form as OP &gt; Appointment &gt; New (ids b-*), reached from the Telemedicine side menu; the shared
 * slot / Add / Save / report steps come from {@link BookingBase}.
 */
public class TelemedicineAppointment extends BookingBase {

    private static final String DEPARTMENT = System.getProperty("appt.department", "GENERAL SURGERY");

    public TelemedicineAppointment() { super("Telemedicine_Appointment"); }

    public static void main(String[] args) {
        TelemedicineAppointment t = new TelemedicineAppointment();
        try { t.run(); } finally { t.stop(); }
    }

    @Override
    protected void body() {
        meta("Telemedicine - Appointment", "Telemedicine > Appointment (/telemedicine/appointments/book?patient=new)",
                "&#9888; Books 1 new telemedicine appointment: fill details, pick a free slot, Add, Save; the appointment report opens in a new tab.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.openMenu("Telemedicine", "/telemedicine/appointments/book?patient=new");
        boolean opened = page.url().contains("/telemedicine/appointments/book") && page.locator("#b-first").isVisible();
        step("Open Telemedicine > Appointment", "Side menu Telemedicine > Appointment", "Empty booking form",
                opened ? "Opened " + page.url() : "Screen did not open: " + page.url(), opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED - Telemedicine appointment screen not opened"); return; }

        PatientProfile p = fillPatient(ui);
        ui.pickFirst("b-btype");
        ui.select("b-type", "Doctor");
        ui.select("b-dept", DEPARTMENT);
        String doctor = pickDoctor(ui);
        step("Fill mandatory details", "Patient, contact, booking type, appointment type, department, doctor", "All accepted",
                p.patientLine() + " | " + DEPARTMENT + " / " + doctor, doctor.isEmpty() ? "FAIL" : "PASS");
        if (doctor.isEmpty()) { addSummary("Result", "FAILED - no doctor for " + DEPARTMENT); return; }

        notifyAndHistory();
        bookSlotAndSave(ui);
        addSummary("Application URL", BASE + "/telemedicine/appointments/book?patient=new");
    }
}
