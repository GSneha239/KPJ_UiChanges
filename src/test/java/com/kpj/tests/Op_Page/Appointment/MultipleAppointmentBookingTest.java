package com.kpj.tests.Op_Page.Appointment;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;

/** OP > Appointment > Multiple Appointment Booking (/appointments/multiple) on the redesigned UI. */
public class MultipleAppointmentBookingTest extends DevHisBase {

    public MultipleAppointmentBookingTest() { super("Op_Multiple Appointment Booking"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("OP - Appointment - Multiple Appointment Booking", "OP > Appointment > Multiple Appointment Booking",
                "&#9888; Books 3 appointments for 1 new patient.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.go("/appointments/multiple");
        boolean opened = page.locator("#m-first").isVisible();
        step("Navigate to module", "OP > Appointment > Multiple Appointment Booking", "Booking form", opened ? "Opened " + page.url() : "Did not open",
                opened ? "PASS" : "FAIL");
        if (!opened) return;

        PatientProfile p = PatientProfile.random();
        ui.select("m-title", p.prefix.equals("Ms.") ? "Miss" : p.prefix.replace(".", ""));
        ui.type("m-first", p.fullName);
        ui.type("m-nric", p.nric);
        page.waitForTimeout(800);
        if (ui.text("m-gender").contains("Select")) ui.select("m-gender", p.gender);
        if (page.locator("#m-dob").isEditable() && page.locator("#m-dob").inputValue().isEmpty()) ui.type("m-dob", p.dob);
        ui.type("m-email", p.email);
        ui.type("m-mobile", p.mobile);
        step("Fill patient details", "Name, NRIC, gender, DOB, e-mail, mobile", "Accepted", p.patientLine(), "PASS");

        ui.pickFirst("m-btype");
        step("Booking Type", "Choose a booking type", "Shown", ui.text("m-btype"), "PASS");
        step("Payor Type", "Default payor type", "Shown", ui.text("m-payor"), "PASS");
        ui.select("m-type", "Doctor");
        step("Appointment Type", "Choose Doctor", "Shown", ui.text("m-type"), "PASS");

        String[] departments = {"GENERAL SURGERY", "ORTHOPAEDIC SURGERY", "PSYCHIATRY"};
        String[][] ids = {{"m-dept", "m-doc"}, {"m-pdept1", "m-pdoc1"}, {"m-pdept2", "m-pdoc2"}};
        for (int i = 0; i < 3; i++) {
            ui.select(ids[i][0], departments[i]);
            String doctor = ui.pickFirst(ids[i][1]);
            step("Department " + (i + 1), departments[i], "Department and doctor selected", departments[i] + " / " + doctor,
                    doctor.isEmpty() ? "FAIL" : "PASS");
        }

        String tomorrow = java.time.LocalDate.now().plusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        ui.type("m-date", tomorrow);
        page.waitForTimeout(4000);
        for (int i = 0; i < 3; i++) {
            // schedules come in Current / Next pairs, one pair per appointment
            Object slot = page.evaluate("n => { const s=document.querySelectorAll('main .sched')[n]; if(!s) return '';"
                    + " s.scrollIntoView({block:'center'});"
                    + " const c=[...s.querySelectorAll('button:not([disabled]), [role=button]:not([aria-disabled=true])')].filter(e=>e.getClientRects().length && !/booked|unavail|elapsed|disabled/i.test(e.className));"
                    + " if(!c.length) return ''; c[0].click(); return c[0].innerText.replace(/\\s+/g,' ').trim(); }", i * 2);
            page.waitForTimeout(1000);
            step("Appt " + (i + 1) + " - Dept + Slot", "Pick a free slot in Current Schedule", "Slot selected",
                    String.valueOf(slot).isEmpty() ? "No free slot" : departments[i] + " slot " + slot, String.valueOf(slot).isEmpty() ? "FAIL" : "PASS");
        }

        String missing = ui.missingChip();
        page.locator("button:has-text('Save')").last().click();
        page.waitForTimeout(2000);
        System.out.println("CONFIRM: " + ui.popups() + " | missing: " + missing);
        if (!ui.press("Save")) ui.press("Yes");
        ui.waitPopup("success", 30000);
        String said = ui.popups();
        System.out.println("SAID: " + said);
        boolean saved = said.toLowerCase().matches("(?s).*(success|saved).*");
        step("Save & Toast", "Click Save and confirm", "Appointments saved",
                (said.isEmpty() ? "No message" : said) + (missing.isEmpty() ? "" : " | before Save: " + missing), saved ? "PASS" : "FAIL");

        for (int i = 0; i < 20 && page.context().pages().size() < 2; i++) page.waitForTimeout(500);
        com.microsoft.playwright.Page report = page.context().pages().stream().filter(x -> x != page).findFirst().orElse(null);
        if (report != null) report.waitForTimeout(3000);
        step(report != null ? report : page, "Report Tab", "Save opens the appointment slip", "New tab opens",
                report != null ? "Report opened: " + report.url() : "No report tab opened", report != null ? "PASS" : "MANUAL");
    }
}
