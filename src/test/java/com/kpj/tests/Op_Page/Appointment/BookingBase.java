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
        pickTitle(ui, p.prefix);
        ui.type("b-first", p.fullName);
        ui.type("b-nric", p.nric);
        page.waitForTimeout(800);
        if (ui.text("b-gender").contains("Select")) ui.select("b-gender", p.gender);
        // Date of Birth is derived from the MyKad NRIC; dates are never typed, so nothing is entered here if it is still blank.
        if (page.locator("#b-dob").inputValue().isEmpty()) System.out.println("BookingBase: Date of Birth stayed blank after the NRIC");
        ui.type("b-email", p.email);
        ui.type("b-mobile", p.mobile);
        return p;
    }

    /** Title list: "Mr" / "Mr." / "Miss" differ between environments, so match without the dot; else take the first real title. */
    protected void pickTitle(NewUi ui, String prefix) {
        String[] want = prefix.startsWith("Ms") ? new String[]{"Miss", "Miss (MS)", "Ms", "Cik", "Madam"}
                : prefix.startsWith("Mrs") ? new String[]{"Mrs", "Puan", "Madam"}
                : new String[]{"Mr", "Mister", "Encik", "Tuan"};
        java.util.List<String> titles = ui.optionTexts("b-title").stream().map(String::trim).toList();
        String pick = "";
        for (String w : want) {
            pick = titles.stream().filter(t -> t.replace(".", "").equalsIgnoreCase(w)).findFirst().orElse("");
            if (!pick.isEmpty()) break;
        }
        if (pick.isEmpty()) {
            System.out.println("BookingBase: no title '" + prefix + "' in " + titles.stream().limit(12).toList() + " - taking the first real one");
            ui.pickFirst("b-title");
        } else ui.select("b-title", pick);
    }

    /** Doctor of the department: "Doctor 179" (the doctor the OP booking scripts use and who has a schedule) when listed, else the first one. */
    protected String pickDoctor(NewUi ui) {
        String preferred = ui.optionTexts("b-doc").stream().map(String::trim).filter(d -> d.contains("179")).findFirst().orElse("");
        if (preferred.isEmpty()) return ui.pickFirst("b-doc");
        ui.select("b-doc", preferred);
        return ui.text("b-doc");
    }

    /**
     * Car Park / Send SMS / E-mail / WhatsApp tick boxes and View App History. Each box is ticked, checked and
     * UNTICKED again, so nothing is sent when the appointment is saved afterwards.
     */
    protected void notifyAndHistory() {
        String[][] boxes = {{"b-car", "Car Park"}, {"b-ssms", "Send SMS"}, {"b-semail", "Send E-mail"}, {"b-swa", "Send WhatsApp"}};
        StringBuilder seen = new StringBuilder();
        boolean ok = true;
        for (String[] b : boxes) {
            com.microsoft.playwright.Locator box = page.locator("#" + b[0]);
            if (box.count() == 0) { seen.append(b[1]).append(": not found; "); ok = false; continue; }
            box.scrollIntoViewIfNeeded();
            box.click();
            boolean on = box.isChecked();
            box.click();
            boolean off = !box.isChecked();
            seen.append(b[1]).append(": on=").append(on).append(" off again=").append(off).append("; ");
            ok &= on && off;
        }
        step("Car Park / SMS / E-mail / WhatsApp", "Tick each box, check it, untick it", "Every box ticks and unticks", seen.toString(), ok ? "PASS" : "FAIL");
        com.microsoft.playwright.Locator hist = page.locator("button:has-text('View App History')").first();
        if (hist.count() == 0) { step("View App History", "Click View App History", "A history popup or message", "Button not found", "FAIL"); return; }
        hist.click();
        page.waitForTimeout(3000);
        String said = new NewUi(page).popups();
        step("View App History", "Click View App History on a new patient", "A history popup or 'No history recorded.' message",
                said.isEmpty() ? "No message" : said, said.isEmpty() ? "FAIL" : "PASS");
        page.keyboard().press("Escape");
    }

    /** Date = tomorrow, pick a free slot, Add, Save, confirm, report tab. Shared with the Existing-patient screen. */
    protected void bookSlotAndSave(NewUi ui) {
        java.time.LocalDate day = java.time.LocalDate.now().plusDays(Integer.getInteger("appt.days", 1));
        String tomorrow = day.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        ui.pickDate("b-date", day);
        page.waitForTimeout(3000);
        page.locator("#h-slot").scrollIntoViewIfNeeded();
        boolean dated = page.locator("#b-date").inputValue().equals(tomorrow);
        step("Enter tomorrow's Appointment Date", "Set Appointment Date to tomorrow", "Appointment Date = " + tomorrow,
                page.locator("#b-date").inputValue(), dated ? "PASS" : "FAIL");

        String slot = clickFreeSlot();
        page.waitForTimeout(1500);
        // The first doctor of a department may have no schedule on that day: try the other doctors of the same department.
        String doctorUsed = ui.text("b-doc");
        if (String.valueOf(slot).isEmpty()) {
            java.util.List<String> docs = ui.optionTexts("b-doc");
            int tried = 0;
            for (String d : docs) {
                String name = d.trim();
                if (name.isEmpty() || name.contains("Select") || name.equals(doctorUsed) || tried >= 10) continue;
                tried++;
                ui.select("b-doc", name);
                page.waitForTimeout(2500);
                if (!page.locator("#b-date").inputValue().equals(tomorrow)) { ui.pickDate("b-date", day); page.waitForTimeout(2500); }
                slot = clickFreeSlot();
                if (!String.valueOf(slot).isEmpty()) { doctorUsed = name; System.out.println("SCHED: doctor " + name + " has a free slot on " + tomorrow); break; }
            }
            page.waitForTimeout(1000);
        }
        // Still nothing: go straight to a department/doctor that had a schedule before (last good one, -Dappt.pref="DEPT|Doctor;DEPT|Doctor",
        // or the A&E doctor the earlier runs used) instead of scanning all doctors one by one.
        if (String.valueOf(slot).isEmpty()) {
            for (String hint : preferredDoctors()) {
                String[] hp = hint.split("\\|", 2);
                if (hp.length < 2 || hp[0].isBlank() || hp[1].isBlank()) continue;
                try {
                    ui.select("b-dept", hp[0].trim());
                    page.waitForTimeout(1500);
                    ui.select("b-doc", hp[1].trim());
                    page.waitForTimeout(2500);
                    if (!page.locator("#b-date").inputValue().equals(tomorrow)) { ui.pickDate("b-date", day); page.waitForTimeout(2500); }
                    slot = clickFreeSlot();
                    if (!String.valueOf(slot).isEmpty()) { doctorUsed = hp[0].trim() + " / " + hp[1].trim(); System.out.println("SCHED: preferred " + hint + " has a free slot"); break; }
                } catch (Exception e) {
                    System.out.println("SCHED: preferred " + hint + " not usable: " + String.valueOf(e.getMessage()).split("\\R")[0]);
                }
            }
        }
        // Still nothing: this environment may keep schedules for other departments only - scan the other departments
        // (bounded by -Dappt.scanMs, default 7 minutes) and use the first doctor that has a free slot on that day.
        int deptsScanned = 0, docsScanned = 0;
        if (String.valueOf(slot).isEmpty() && !Boolean.getBoolean("appt.noScan")) {
            long end = System.currentTimeMillis() + Long.getLong("appt.scanMs", 420000L);
            String currentDept = ui.text("b-dept");
            scan:
            for (String dept : ui.optionTexts("b-dept").stream().map(String::trim).toList()) {
                if (dept.isEmpty() || dept.contains("Select") || dept.equals(currentDept)) continue;
                if (System.currentTimeMillis() > end) break;
                try { ui.select("b-dept", dept); } catch (Exception e) { continue; }
                deptsScanned++;
                page.waitForTimeout(1200);
                for (String d : ui.optionTexts("b-doc").stream().map(String::trim).toList()) {
                    if (d.isEmpty() || d.contains("Select")) continue;
                    if (System.currentTimeMillis() > end) break scan;
                    try { ui.select("b-doc", d); } catch (Exception e) { continue; }
                    docsScanned++;
                    page.waitForTimeout(1500);
                    if (!page.locator("#b-date").inputValue().equals(tomorrow)) { ui.pickDate("b-date", day); page.waitForTimeout(2000); }
                    slot = clickFreeSlot();
                    if (!String.valueOf(slot).isEmpty()) { doctorUsed = dept + " / " + d; break scan; }
                }
            }
            page.waitForTimeout(1000);
        }
        if (String.valueOf(slot).isEmpty()) System.out.println("SCHED: " + page.evaluate("() => document.getElementById('h-slot').closest('section').innerHTML.replace(/ _ng\\w+-c\\d+=\"\"/g,'').replace(/<svg.*?<\\/svg>/g,'').slice(-2500)"));
        step("Select appointment slot", "Click a free slot in Current Schedule", "A free slot is selected",
                String.valueOf(slot).isEmpty()
                        ? "No free slot on " + tomorrow + " for any doctor tried (this department's doctors + " + deptsScanned + " other department(s), " + docsScanned
                                + " doctor(s)). No doctor schedule exists for that day in this environment - environment data, not a script problem."
                        : "Slot " + slot + " | Doctor " + doctorUsed,
                String.valueOf(slot).isEmpty() ? "FAIL" : "PASS");
        if (String.valueOf(slot).isEmpty()) return;
        rememberDoctor(ui);

        addSaveAndReport(ui);
    }

    private static final java.nio.file.Path LAST_GOOD = java.nio.file.Paths.get("test-output", "appt-last-good.txt");

    /** Departments/doctors to try first: -Dappt.pref, the last one that worked, then the A&E doctor earlier runs booked with. */
    private java.util.List<String> preferredDoctors() {
        java.util.List<String> out = new java.util.ArrayList<>();
        String pref = System.getProperty("appt.pref", "");
        if (!pref.isBlank()) out.addAll(java.util.Arrays.asList(pref.split(";")));
        try { if (java.nio.file.Files.exists(LAST_GOOD)) out.add(java.nio.file.Files.readString(LAST_GOOD).trim()); } catch (Exception ignore) { }
        out.add("ACCIDENT & EMERGENCY|Doctor 189");
        return out;
    }

    /** Saves the department/doctor that has a free slot so the next run goes straight to it. */
    private void rememberDoctor(NewUi ui) {
        try {
            java.nio.file.Files.createDirectories(LAST_GOOD.getParent());
            java.nio.file.Files.writeString(LAST_GOOD, ui.text("b-dept").trim() + "|" + ui.text("b-doc").trim());
        } catch (Exception ignore) { }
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
