package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.tests.Op_Page.Appointment.BookingBase;
import com.kpj.pages.newui.NewUi;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Work Order List</b> (/investigation/lab-order/lab-work-order).
 *
 * <ol>
 *   <li>Default filters; From / To date (two months); Search; Test Details.</li>
 *   <li>One patient: MRN, Find Patient, Search lists only this patient's tests; List of Orders.</li>
 *   <li>Tick the test (when the app closes Appointment for this order, only the patient is used), Appointment: the Book Appointment form opens with the patient; book tomorrow; Save; report (shared steps in {@link BookingBase}).</li>
 * </ol>
 *
 * <p>&#9888; Each run BOOKS ONE REAL APPOINTMENT for tomorrow. No SMS, e-mail or WhatsApp is sent.</p>
 */
public class WorkOrderList extends BookingBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab-order/lab-work-order";
    private static final int TESTS = 0;
    private static final Pattern MRN = Pattern.compile("PRN-\\d+-\\d+|\\b1\\d{9}\\b");

    private InventorySteps s;
    private PurchaseUi ui;

    public WorkOrderList() { super("Investigation_Lab_Lab Work Order List"); }

    public static void main(String[] args) {
        WorkOrderList t = new WorkOrderList();
        try { t.run(); } finally { t.stop(); }
    }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Investigation - Lab - Lab Work Order List", "Investigation > Lab > Work Order List (" + ROUTE + ")", "&#9888; BOOKS A REAL APPOINTMENT for tomorrow from a lab test.");
        s.start("Work Order List", ROUTE);
        String group = chosen("#woGr"), status = chosen("#woSt");
        s.check("Check the screen's default filters", "Read Group and Order Status", "Group Laboratory, Order Status Pending", group.equalsIgnoreCase("Laboratory") && status.equalsIgnoreCase("Pending"), "Group " + group + ", Order Status " + status);
        s.dates("woFrom", "woTo", 2);
        s.clickSearch();
        s.must("Click Search and verify Test Details", "Two months, Pending, Search", "The pending tests are listed", count() > 0 && s.lastSearch.startsWith("200"), count() + " test(s) on the page; first: " + first());
        Set<String> listed = new LinkedHashSet<>();
        for (int i = 0; i < count(); i++) { Matcher m = MRN.matcher(row(i)); if (m.find()) listed.add(m.group()); }
        s.must("Read the patients of Test Details", "Read the MRN of each test", "Each test shows an MRN", !listed.isEmpty(), listed.toString());

        // ---- one patient
        String mrn = System.getProperty("wol.mrn", listed.iterator().next());
        ui.fill(page.locator("#woMrn"), mrn);
        page.locator("main button[aria-label='Find Patient']:visible").first().click();
        ui.pause(3000);
        String found = ui.toastNow();
        s.clickSearch();
        int others = 0;
        for (int i = 0; i < count(); i++) if (!row(i).contains(mrn)) others++;
        s.must("Find the patient and search the patient's tests", "MRN " + mrn + ", Find Patient, Search", "Only this patient's tests are listed", count() > 0 && others == 0, count() + " test(s), " + others + " of another patient; first: " + first() + " " + found);
        String test = row(0);
        Locator orders = page.locator("main button:visible, main summary:visible, main [role=button]:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("List of Orders", Pattern.CASE_INSENSITIVE))).first();
        orders.click();
        ui.pause(2000);
        String all = PurchaseUi.clean(String.join(" | ", page.locator("main ag-grid-angular").first().locator(".ag-row").allInnerTexts()));
        boolean two = page.locator("main ag-grid-angular").count() > 1;
        s.check("Open List of Orders", "Click List of Orders", "The patient's order is listed", two && all.contains(mrn), two ? all.substring(0, Math.min(250, all.length())) : "The list does not open");
        if (two) { orders.click(); ui.pause(1500); }

        // ---- appointment
        page.locator("main ag-grid-angular").last().locator(".ag-row[row-index='0'] input[type=checkbox]").first().click();
        ui.pause(1000);
        s.closeAlert();   // "Urgent Sample"
        s.must("Select the test", "Tick the test of MRN " + mrn, "The test is ticked", page.locator("main ag-grid-angular").last().locator(".ag-row[row-index='0'] input[type=checkbox]").first().isChecked(), test);
        ui.pause(1500);
        boolean closed = !ui.button("Appointment").isEnabled();
        if (closed) {   // the app closes the buttons for an order that is expired or waits for approval: Appointment then uses the patient found above
            page.locator("main ag-grid-angular").last().locator(".ag-row[row-index='0'] input[type=checkbox]").first().click();
            ui.pause(1500);
            s.closeAlert();   // "Urgent Sample"
        }
        s.must("Appointment can be clicked", closed ? "The app closes Appointment for the ticked order (expired or waiting for approval), so untick it and use the patient of Find Patient" : "Read the button", "Appointment is enabled", ui.button("Appointment").isEnabled(), "MRN " + mrn + (closed ? ", without a ticked test" : ", with the ticked test"));
        String name = book(mrn);
        s.must("Click Appointment", "Click Appointment", "The Book Appointment form opens with the patient of the test", !name.isEmpty(), page.url() + "; Name " + name + " " + ui.toastNow());
        if (passportLocked()) {
            s.check("The required Passport No. can be entered", "Read Passport No. on the form", "A required field is filled or can be filled", false, "MRN " + mrn + ": Passport No. is required and empty, but the box is locked, so this appointment cannot be saved");
            name = "";
            String not = "";
            Set<String> patients = new LinkedHashSet<>(java.util.List.of(System.getProperty("wol.appointmentMrn", "1200009214"), "1100338959"));   // the patients the appointment tests use
            patients.addAll(listed);
            patients.remove(mrn);
            for (String other : patients) if (name.isEmpty()) {
                s.open(ROUTE);
                ui.pause(1500);
                ui.fill(page.locator("#woMrn"), other);
                page.locator("main button[aria-label='Find Patient']:visible").first().click();
                ui.pause(3000);
                String found2 = ui.toastNow();
                s.closeAlert();
                String who = book(other);
                if (!who.isEmpty() && !passportLocked()) { name = who; mrn = other; }
                else not += other + ": " + (who.isEmpty() ? "no patient on the form " + found2 + " " + page.url().replaceFirst("^.*/", "") : "Passport No. locked") + "; ";
            }
            if (name.isEmpty()) {
                s.skipped("Book the appointment", "Fill the form, select a slot, Save", "The appointment is booked", "No patient can be used because of the locked Passport No.: " + not);
                return;
            }
            s.must("Use another patient", "Work Order List, MRN, Find Patient, Appointment", "The Book Appointment form opens with the patient", true, "MRN " + mrn + ", Name " + name + (not.isEmpty() ? "" : "; not used: " + not));
        }

        NewUi form = new NewUi(page);
        if (page.locator("#b-email").inputValue().isEmpty()) form.type("b-email", "test" + mrn.replaceAll("\\D", "") + "@example.com");
        form.pickFirst("b-btype");
        form.select("b-type", "Doctor");
        String department = System.getProperty("appt.department", "GENERAL SURGERY");
        form.select("b-dept", department);
        String doctor = pickDoctor(form);
        s.must("Select Appointment Type, Department, Doctor, Booking Type", "Doctor / " + department, "A doctor is selected", !doctor.isEmpty(), department + " / " + doctor);
        String on = "";
        for (String box : new String[]{"b-ssms", "b-semail", "b-swa"}) {   // nothing is sent to the patient
            Locator b = page.locator("#" + box);
            if (b.count() > 0 && b.isChecked()) b.click();
            if (b.count() > 0 && b.isChecked()) on += box + " ";
        }
        s.must("Send SMS, E-mail and WhatsApp are off", "Untick the three boxes", "No message will be sent", on.isEmpty(), on.isEmpty() ? "All off" : "Still on: " + on);
        bookSlotAndSave(form);
        addSummary("Appointment for", "MRN " + mrn + " (" + name + ")");
    }

    /** Clicks Appointment; returns the patient's name on the Book Appointment form ("" when it does not open with a patient). */
    private String book(String mrn) {
        ui.button("Appointment").click();
        for (int i = 0; i < 24 && page.locator("#b-first:visible").count() == 0; i++) ui.pause(500);
        ui.pause(4000);
        boolean open = page.locator("#b-first:visible").count() > 0 && page.url().contains("mrno=" + mrn);
        return open ? page.locator("#b-first").inputValue().trim() : "";
    }

    /** True when the form requires a Passport No., has none, and does not let anyone enter it. */
    private boolean passportLocked() {
        return Boolean.TRUE.equals(page.evaluate("() => { const l = [...document.querySelectorAll('main label')].find(x => x.getClientRects().length && x.innerText.trim().startsWith('Passport No'));"
                + " if (!l || !(l.innerText.includes('*') || l.classList.contains('req'))) return false; const b = document.getElementById(l.htmlFor); return !!b && !b.value.trim() && (b.disabled || b.readOnly); }"));
    }

    private String chosen(String css) { return String.valueOf(page.locator(css).evaluate("e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()")); }

    // ---- list ----------------------------------------------------------------------------------------------------

    private Locator cells(int index) { return page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int index) { return PurchaseUi.clean(String.join(" ", cells(index).allInnerTexts())); }

    private int count() { int n = 0; while (cells(n).count() > 0) n++; return n; }

    private String first() { return count() == 0 ? "no test; " + s.lastSearch + " " + ui.toastNow() : row(0); }
}
