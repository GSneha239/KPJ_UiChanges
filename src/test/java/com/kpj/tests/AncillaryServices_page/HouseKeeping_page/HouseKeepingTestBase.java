package com.kpj.tests.AncillaryServices_page.HouseKeeping_page;

import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.AncillaryServices_page.HouseKeeping_page.HouseKeepingSchedule;
import com.kpj.pages.AncillaryServices_page.HouseKeeping_page.HouseKeepingScreen;
import com.kpj.pages.LoginPage;
import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/** Run and report steps shared by the five House Keeping tests. Nothing is saved unless writes are enabled. */
public abstract class HouseKeepingTestBase extends MaintenanceTestBase {

    protected static final String TODAY = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    protected static final String WEEKDAY = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);

    private int notRun, blocked;

    protected HouseKeepingTestBase(String testId) { super(testId); }

    protected abstract void body();

    @Override
    protected void runTest() {
        try { run(); } finally { stop(); }
        if (!failed.isEmpty()) org.junit.jupiter.api.Assertions.fail(failed.size() + " step(s) FAILED: " + String.join(" ; ", failed));
        org.junit.jupiter.api.Assumptions.assumeTrue(blocked == 0, blocked + " step(s) BLOCKED by missing data or an earlier step");
    }

    @Override
    protected void start(String title, String path, String scope) {
        meta(title, path, scope + (write ? " Saving is ON: real records are created or changed." : " Read-only run: nothing is saved."));
        useTemplateReport(title.replace("Ancillary Services - ", ""));
        addSummary("Run mode", write ? "Saving enabled" : "Read-only");
        LoginPage login = new LoginPage(page);
        login.login(BASE, USER, PASS);
        check("Login", "Log in to the application", "The user is signed in", !login.isLoginFormVisible(), "Signed in");
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
    }

    /** Call last: states how much did not run, so that a PASS is never read as covering it. */
    protected void finish() {
        if (notRun > 0) addSummary("Not run", notRun + " step(s) that save data were not executed");
        if (!attempted.isEmpty()) addDiagnostic("Developer Findings - write calls stopped by the read-only guard", String.join(", ", attempted));
    }

    @Override
    protected void not(String status, String name, String desc, String expected, String why) {
        if ("NOT RUN".equals(status)) notRun++;
        if ("BLOCKED".equals(status)) blocked++;
        super.not(status, name, desc, expected, why);
    }

    @Override
    protected boolean open(com.kpj.pages.AncillaryServices_page.MaintenanceScreen s, String menu) {
        String why = s.open();
        return check("Open screen", "Open Ancillary Services -> " + menu, "The screen opens", why.isEmpty(),
                why.isEmpty() ? "The " + s.heading() + " screen opened" : "The screen did not open", why);
    }

    /** A check with technical detail kept for developers when it fails. */
    protected boolean check(String name, String desc, String expected, boolean ok, String actual, String developer) {
        if (!ok && developer != null && !developer.isBlank()) addDiagnostic("Developer Findings - " + name, developer);
        return check(name, desc, expected, ok, actual);
    }

    /**
     * A Save / Submit step: NOT RUN in read-only mode, BLOCKED when an earlier step did not succeed (the button is then not clicked),
     * otherwise clicked and judged by the message on screen.
     */
    protected boolean writeStep(boolean ready, String name, String desc, java.util.function.Supplier<HouseKeepingScreen.Saved> action) {
        String expected = "A success message is shown";
        if (!write) { not("NOT RUN", name, desc, expected, "read-only run, nothing is saved"); return false; }
        if (!ready) { not("BLOCKED", name, desc, expected, "an earlier step did not succeed, so nothing was saved"); return false; }
        HouseKeepingScreen.Saved s = action.get();
        return check(name, desc, expected, HouseKeepingScreen.saved(s.message),
                s.message.isEmpty() ? "No message appeared" : s.message, "Server: " + s.server);
    }

    /**
     * Makes sure the employee has an activity today, which the two tracking screens need. Call only in write mode. Uses an existing
     * schedule template; a template is created only when there is none.
     */
    protected boolean assignActivityToday(String employee) {
        var hk = new HouseKeepingSchedule(page);
        if (!open(hk, "House Keeping -> House Keeping Schedule")) return false;
        if (!hk.tab("Schedule Template")) return false;
        String activity = System.getProperty("assignActivity", "Cleaning");
        List<String> templates = hk.templateNames();
        String template;
        if (!templates.isEmpty()) {
            template = null;
            not("SKIPPED", "Create a schedule template", "Create a template for the assignment", "A template is available", "an existing template is used");
        } else {
            template = "AutoTest Template " + System.currentTimeMillis();
            boolean ready = template.equals(hk.enter("Name of Schedule Template", template))
                    && !hk.chooseExact("Activity", activity).isEmpty() && !hk.chooseExact("Day", WEEKDAY).isEmpty() && !hk.add().isEmpty();
            if (!writeStep(ready, "Create a schedule template", "Name, Activity, Day, Add, Save Template", () -> hk.write("Save Template"))) return false;
        }
        if (!hk.tab("Assigning Schedule")) return false;
        String schedule = template == null ? hk.chooseAny("Schedule", null, 0) : hk.chooseExact("Schedule", template);
        boolean ready = !schedule.isEmpty() && hk.pick("Employee Name", employee).isEmpty() && TODAY.equals(hk.enter("Assigned Date", TODAY))
                && !hk.chooseExact("Activity", activity).isEmpty() && !hk.chooseExact("Day", WEEKDAY).isEmpty()
                && "30".equals(hk.enter("Duration (mins)", "30")) && !hk.add().isEmpty();
        return writeStep(ready, "Assign an activity for today to " + employee, "Schedule, Employee, today, Activity, Day, Duration, Add, Save Schedule",
                () -> hk.write("Save Schedule"));
    }
}
