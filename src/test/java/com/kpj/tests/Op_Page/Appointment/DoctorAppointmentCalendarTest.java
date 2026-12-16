package com.kpj.tests.Op_Page.Appointment;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;

/** OP > Appointment > Dr. Appointment Calendar (/appointments/doctor-calendar) on the redesigned UI. */
public class DoctorAppointmentCalendarTest extends DevHisBase {

    public DoctorAppointmentCalendarTest() { super("Op_DoctorCalendar"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private String range() { return page.locator("main button.range").innerText().trim(); }
    private String view() { return page.locator("main .seg button.on").innerText().trim(); }
    private String total() { return page.locator("main .count, main [class*=count]").first().innerText().replaceAll("\\D", ""); }
    private void click(String button) {
        page.locator("main button:text-is('" + button + "'), main button[aria-label='" + button + "']").first().click();
        page.waitForTimeout(2000);
    }

    @Override
    protected void body() {
        meta("OP - Appointment - Doctorwise Appointment Calendar", "OP > Appointment > Dr. Appointment Calendar",
                "Views, navigation, filters, and opening a booking from a free slot.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        ui.go("/appointments/doctor-calendar");
        boolean opened = page.locator("#dc-type").isVisible();
        step("Open Doctorwise Appointment Calendar", "OP > Appointment > Dr. Appointment Calendar", "Calendar shown",
                opened ? view() + " view, " + range() : "Did not open", opened ? "PASS" : "FAIL");
        if (!opened) return;

        Locator book = page.locator("main button:has-text('Book Appointment')");
        step("Book Appointment locked without a slot", "Look at Book Appointment before choosing a slot", "Disabled",
                book.isDisabled() ? "Disabled" : "Enabled", book.isDisabled() ? "PASS" : "FAIL");

        String week = range();
        click("Day"); String day = range(), dayMode = view();
        click("Month"); String month = range(), monthMode = view();
        click("Week"); String back = range(), weekMode = view();
        step("Switch Day / Month / Week view", "Click Day, Month, Week", "Each view opens; Week returns to the same week",
                "Day: " + day + " | Month: " + month + " | Week: " + back,
                dayMode.equals("Day") && monthMode.equals("Month") && weekMode.equals("Week") && back.equals(week) ? "PASS" : "FAIL");

        click("Next"); String next = range();
        click("Previous"); String prev = range();
        click("Next"); click("Today"); String today = range(), todayMode = view();
        click("Week"); String again = range();
        step("Next / Previous / Today", "Next, Previous, Next, Today, Week", "Range moves and returns",
                "Next: " + next + " | Previous: " + prev + " | Today: " + todayMode + " " + today + " | Week: " + again,
                !next.equals(week) && prev.equals(week) && again.equals(week) ? "PASS" : "FAIL");

        String all = total();
        page.locator("#dc-type").selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("Doctor"));
        page.waitForTimeout(2000);
        Object doctor = page.evaluate("() => { const o=[...document.getElementById('dc-doctor').options].find(o=>/179/.test(o.text)); return o ? o.value : null; }");
        if (doctor != null) page.locator("#dc-doctor").selectOption(doctor.toString());
        page.waitForTimeout(3000);
        String mine = total();
        step("Filter by Appointment Type and Doctor", "Type = Doctor; Doctor = Doctor 179", "Calendar shows that doctor's bookings",
                "Total Booked " + all + " -> " + mine + " (" + page.locator("main .blk").count() + " blocks drawn)",
                doctor != null && !mine.isEmpty() ? "PASS" : "FAIL");

        page.locator("#dc-status").selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("No Show"));
        page.waitForTimeout(3000);
        String noShow = total();
        page.locator("#dc-status").selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(0));
        page.waitForTimeout(3000);
        String restored = total();
        step("Filter by Appointment Status", "Status = No Show, then --All--", "Total follows the filter",
                "No Show " + noShow + ", back to All " + restored, restored.equals(mine) ? "PASS" : "FAIL");

        // the grid is 2 px per minute; 11:00 on a weekday two days ahead
        java.time.LocalDate target = java.time.LocalDate.now().plusDays(2);
        int column = target.getDayOfWeek().getValue() % 7;
        if (target.getDayOfWeek().getValue() == 3) click("Next");
        Locator col = page.locator("main .grid-wrap .col").nth(column);
        col.scrollIntoViewIfNeeded();
        col.click(new Locator.ClickOptions().setPosition(20, 11 * 60 * 2 + 10));
        page.waitForTimeout(1500);
        boolean enabled = book.isEnabled();
        step("Select a free slot", "Click 11:00 on " + target, "Book Appointment becomes enabled",
                enabled ? "Enabled" : "Still disabled. " + ui.popups(), enabled ? "PASS" : "FAIL");
        if (!enabled) return;

        String before = page.url();
        book.scrollIntoViewIfNeeded();
        book.click();
        page.waitForTimeout(5000);
        com.microsoft.playwright.Page tab = page.context().pages().stream().filter(x -> x != page).findFirst().orElse(null);
        boolean onBooking = tab != null || page.url().contains("/appointments/book");
        step(tab != null ? tab : page, "Book Appointment from the slot", "Click Book Appointment", "Booking form opens for the slot",
                onBooking ? (tab != null ? "New tab: " + tab.url() : "Opened " + page.url()) : "Stayed on " + before + ". " + ui.popups(),
                onBooking ? "PASS" : "FAIL");
    }
}
