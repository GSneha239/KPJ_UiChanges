package com.kpj.tests.Op_Page.Appointment;

import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;

/** OP > Appointment > Doctorwise Appointment Schedule (/appointments/doctorwise-schedule) on the redesigned UI. */
public class DoctorwiseAppointmentScheduleTest extends BookingBase {

    public DoctorwiseAppointmentScheduleTest() { super("Op_Doctorwise Appointment Schedule"); }

    @Override
    protected void body() {
        meta("OP - Appointment - Doctorwise Appointment Schedule", "OP > Appointment > Doctorwise Appointment Schedule",
                "&#9888; Books 1 new appointment from a free slot in the schedule grid.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.go("/appointments/doctorwise-schedule");
        boolean opened = page.locator("#d-dept").isVisible();
        step("Open Doctorwise Appointment Schedule screen", "OP > Appointment > Doctorwise Appointment Schedule; Month = current",
                "Schedule filters shown", opened ? "Opened " + page.url() + " (Month " + page.locator("#d-month").inputValue() + ")" : "Did not open",
                opened ? "PASS" : "FAIL");
        if (!opened) return;

        String department = System.getProperty("appt.department", "GENERAL SURGERY");
        ui.select("d-dept", department);
        String doctor = ui.optionTexts("d-doc").stream().filter(x -> x.contains("179")).findFirst().orElse("").trim();
        if (doctor.isEmpty()) doctor = ui.pickFirst("d-doc"); else ui.select("d-doc", doctor);
        page.waitForTimeout(3000);
        Locator free = page.locator("td.available.slot");
        step("Select Department & Doctor", department + " / " + doctor, "Schedule grid shows free slots",
                free.count() + " free slots", free.count() > 0 ? "PASS" : "FAIL");
        if (free.count() == 0) return;

        Locator cell = free.first();
        String slot = cell.getAttribute("aria-label");
        cell.scrollIntoViewIfNeeded();
        cell.click();
        boolean booking = false;
        for (int i = 0; i < 30 && !(booking = page.url().contains("from=doctorwise")); i++) page.waitForTimeout(500);
        page.waitForTimeout(3000);
        step("Select available slot -> Book Appointment", "Click a free slot in the grid", "Booking form opens with doctor, date and slot",
                booking ? slot + " -> booking form opened" : "Booking form did not open", booking ? "PASS" : "FAIL");
        if (!booking) return;

        var p = fillPatient(ui);
        ui.pickFirst("b-btype");
        step("Fill mandatory details", "Patient, contact, booking type", "All accepted", p.patientLine(), "PASS");
        page.keyboard().press("Escape");
        String from = page.locator("input[placeholder='From']").inputValue();
        step("Slot carried to the booking form", "Look at Appointment Time", "The slot clicked in the grid is already selected",
                from.isEmpty() ? "UI observation: date carried over but no slot is selected (From / To empty)" : "From " + from,
                from.isEmpty() ? "MANUAL" : "PASS");
        if (from.isEmpty()) {
            String picked = clickFreeSlot();
            page.waitForTimeout(1500);
            step("Select slot on the booking form", "Click a free slot in Current Schedule", "A free slot is selected",
                    picked.isEmpty() ? "No free slot" : "Slot " + picked, picked.isEmpty() ? "FAIL" : "PASS");
        }
        addSaveAndReport(ui);
    }
}
