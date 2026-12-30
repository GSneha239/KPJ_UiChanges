package com.kpj.tests.Investigation_page.Histopathology_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.Investigation_page.Histopathology_page.HistoScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Plumbing for the four Histopathology tests: login once, open the screen through the menu, one report row per scenario.
 * Each screen has its own test class, scenarios and report.
 *
 * <pre>
 * -Ddevhis.timezone=Asia/Kuala_Lumpur   hospital clock (set by the .bat files)
 * -Dhisto.mrn=...  -Dhisto.orderNo=...  dedicated QA record
 * -Dhisto.daysBack=30                   how far back to search for it
 * -Dhisto.allowSave=true                only with a QA order number: press Specimen / Gross / Slide
 * </pre>
 */
public abstract class HistoTestBase<P extends HistoScreen> extends DevHisBase {

    protected static final String PASS_S = "PASS", FAIL_S = "FAIL", BLOCKED = "BLOCKED", SKIPPED = "SKIPPED";

    protected P screen;
    private int passed, failed, blocked, skipped;
    private final List<String> developer = new ArrayList<>();

    protected HistoTestBase(String testId) { super(testId); }

    protected abstract String title();
    protected abstract P create();
    protected abstract void scenarios();

    protected static String property(String name) { return System.getProperty(name, "").trim(); }
    protected static int daysBack() {
        try { return Integer.parseInt(property("histo.daysBack")); } catch (NumberFormatException e) { return 30; }
    }
    protected static boolean allowSave() { return Boolean.parseBoolean(property("histo.allowSave")); }

    protected void runAndCheck() {
        // the screens take "today" from the browser, so it must be on the hospital's clock even without the .bat file
        if (property("devhis.timezone").isEmpty()) System.setProperty("devhis.timezone", HistoScreen.HOSPITAL_ZONE);
        try { run(); } finally { stop(); }
        org.junit.jupiter.api.Assertions.assertEquals(0, failed, title() + ": " + failed + " check(s) failed, see the report");
    }

    protected interface Check { String[] run() throws Exception; }

    protected static String[] result(boolean ok, String actual) { return new String[]{ok ? PASS_S : FAIL_S, actual}; }
    protected static String[] blockedBy(String why) { return new String[]{BLOCKED, why}; }
    protected static String[] skippedBecause(String why) { return new String[]{SKIPPED, why}; }

    /** Runs one scenario. An exception is reported as a problem in the automation, not as an application defect. */
    protected String check(String name, String steps, String expected, Check c) {
        String[] r;
        try {
            if (screen.signedOut()) r = blockedBy("The session was signed out, so this could not be checked.");
            else r = c.run();
        } catch (Exception e) {
            developer.add(name + ": " + String.valueOf(e.getMessage()).replaceAll("\\s+", " "));
            r = new String[]{FAIL_S, "Automation issue: the check could not be completed. This is not an application defect until reviewed."};
        }
        if (PASS_S.equals(r[0])) passed++;
        else if (FAIL_S.equals(r[0])) failed++;
        else if (BLOCKED.equals(r[0])) blocked++;
        else skipped++;
        step(page, name, steps, expected, r[1], r[0]);
        return r[0];
    }

    @Override
    protected void body() {
        System.setProperty("devhis.report.stepNumbers", "off");
        meta(title(), "Investigation > Lab > Histopathology > " + title(),
                "The screen is opened through the menu. Nothing is saved unless a QA order number is given and saving is switched on.");
        useTemplateReport(title());

        String user = property("devhis.user").isEmpty() ? env("DEVHIS_USER") : property("devhis.user");
        String pass = property("devhis.pass").isEmpty() ? env("DEVHIS_PASS") : property("devhis.pass");
        if (user.isEmpty() || pass.isEmpty()) {
            blocked++;
            step("Login", "Sign in with DEVHIS_USER and DEVHIS_PASS", "Signed in", "DEVHIS_USER and DEVHIS_PASS are not set.", BLOCKED);
            totals();
            return;
        }
        screen = create();
        screen.watch();
        try {
            new LoginPage(page).login(BASE, user, pass);
        } catch (Exception e) {
            developer.add("Login: " + e.getMessage());
            failed++;
            step(page, "Login", "Sign in to the application", "Signed in", "Automation issue: sign-in did not complete.", FAIL_S);
            totals();
            return;
        }
        String open = check("Open the screen from the menu", "Investigation, Lab, Histopathology, " + title(), "The screen opens with its heading", () -> {
            String problem = screen.openFromMenu();
            return result(problem.isEmpty(), problem.isEmpty() ? "The screen opened." : problem);
        });
        if (PASS_S.equals(open)) scenarios();
        totals();
    }

    private void totals() {
        addSummary("Test cases", String.valueOf(passed + failed + blocked + skipped));
        addSummary("Passed / Failed / Blocked / Skipped", passed + " / " + failed + " / " + blocked + " / " + skipped);
        addSummary("Saving", allowSave() && !property("histo.orderNo").isEmpty() ? "Switched on for the QA order" : "Switched off");
        if (screen != null) {
            addDiagnostic("Console errors", screen.consoleErrors.isEmpty() ? "none" : String.join(" ; ", screen.consoleErrors));
            addDiagnostic("Failed requests", screen.apiFailures.isEmpty() ? "none" : String.join(" ; ", screen.apiFailures));
            addDiagnostic("Stopped save requests", screen.blockedCalls.isEmpty() ? "none" : String.join(" ; ", screen.blockedCalls));
            System.out.println("Requests sent with POST: " + screen.postCalls);
        }
        if (!developer.isEmpty()) addDiagnostic("Developer findings", String.join(" ;; ", developer));
        developer.forEach(System.out::println);
    }

    private static String env(String name) { String v = System.getenv(name); return v == null ? "" : v.trim(); }
}
