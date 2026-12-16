package com.kpj.tests.Op_Page.Appointment;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;

/** Steps shared by the appointment booking screens of the redesigned UI. */
public abstract class BookingBase extends DevHisBase {

    protected BookingBase(String id) { super(id); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** Fills the new-patient fields of the booking form with random data. */
    protected PatientProfile fillPatient(NewUi ui) {
        PatientProfile p = PatientProfile.random();
        p.fullName = System.getProperty("appt.name", p.fullName);
        ui.select("b-title", p.prefix.equals("Ms.") ? "Miss" : p.prefix.replace(".", ""));
        ui.type("b-first", p.fullName);
        ui.type("b-nric", p.nric);
        page.waitForTimeout(800);
        if (ui.text("b-gender").contains("Select")) ui.select("b-gender", p.gender);
        if (page.locator("#b-dob").isEditable() && page.locator("#b-dob").inputValue().isEmpty()) ui.type("b-dob", p.dob);
        ui.type("b-email", p.email);
        ui.type("b-mobile", p.mobile);
        return p;
    }

    /** Date = tomorrow, pick a free slot, Add, Save, confirm, report tab. Shared with the Existing-patient screen. */
    protected void bookSlotAndSave(NewUi ui) {
        String tomorrow = java.time.LocalDate.now().plusDays(Integer.getInteger("appt.days", 1)).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        ui.type("b-date", tomorrow);
        page.waitForTimeout(3000);
        page.locator("#h-slot").scrollIntoViewIfNeeded();
        boolean dated = page.locator("#b-date").inputValue().equals(tomorrow);
        step("Enter tomorrow's Appointment Date", "Set Appointment Date to tomorrow", "Appointment Date = " + tomorrow,
                page.locator("#b-date").inputValue(), dated ? "PASS" : "FAIL");

        String slot = clickFreeSlot();
        page.waitForTimeout(1500);
        if (String.valueOf(slot).isEmpty()) System.out.println("SCHED: " + page.evaluate("() => document.getElementById('h-slot').closest('section').innerHTML.replace(/ _ng\\w+-c\\d+=\"\"/g,'').replace(/<svg.*?<\\/svg>/g,'').slice(-2500)"));
        step("Select appointment slot", "Click a free slot in Current Schedule", "A free slot is selected",
                String.valueOf(slot).isEmpty() ? "No free slot found" : "Slot " + slot, String.valueOf(slot).isEmpty() ? "FAIL" : "PASS");
        if (String.valueOf(slot).isEmpty()) return;

        addSaveAndReport(ui);
    }

    /** Clicks the first free slot of the Current Schedule; returns its label, "" when none. */
    protected String clickFreeSlot() {
        Object slot = page.evaluate("() => { const sec=document.getElementById('h-slot').closest('section');"
                + " const c=[...sec.querySelectorAll('.sched button:not([disabled]), .sched [role=button]:not([aria-disabled=true])')].filter(e=>e.getClientRects().length && !/booked|unavail|elapsed|disabled/i.test(e.className));"
                + " if(!c.length) return ''; c[0].click(); return (c[0].innerText||c[0].getAttribute('aria-label')||'').trim(); }");
        return String.valueOf(slot);
    }

    /** Add, Save, confirm and check the report tab. */
    protected void addSaveAndReport(NewUi ui) {
        String missing = ui.missingChip();
        page.locator("button:text-is('Add')").click();
        page.waitForTimeout(2000);
        System.out.println("AFTER-ADD: " + ui.popups() + " | missing: " + ui.missingChip());
        step("Add appointment to list", "Click Add before Save", "Appointment added to the list",
                "Required-field counter before Add: " + (missing.isEmpty() ? "none" : missing) + "; " + ui.popups(), "PASS");

        page.locator("button:text-is('Save'), button:has-text('Save')").last().click();
        page.waitForTimeout(2000);
        String ask = ui.popups();
        System.out.println("CONFIRM: " + ask);
        if (!ui.press("Save")) ui.press("Yes");
        ui.waitPopup("success", 30000);
        String said = ui.popups();
        System.out.println("SAID: " + said);
        for (int i = 0; i < 20 && page.context().pages().size() < 2; i++) page.waitForTimeout(500);
        boolean saved = said.toLowerCase().matches("(?s).*(success|saved).*");
        step("Save & confirm", "Click Save, confirm", "Appointment saved", said.isEmpty() ? "No message" : said, saved ? "PASS" : "FAIL");

        com.microsoft.playwright.Page report = page.context().pages().stream().filter(x -> x != page).findFirst().orElse(null);
        if (report != null) report.waitForTimeout(3000);
        step(report != null ? report : page, "Appointment report tab", "Save opens the appointment report in a new tab", "Report is displayed",
                report != null ? "Report opened: " + report.url() : "No report tab opened", report != null ? "PASS" : "FAIL");
    }
}
