package com.kpj.tests.AncillaryServices_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.kpj.pages.LoginPage;

import java.util.ArrayList;
import java.util.List;

/** Shared run / report steps of the Equipment Asset and General Maintenance tests. Save and Submit are on for the L2 test site; see MaintenanceScreen.allowWrites. */
public abstract class MaintenanceTestBase extends DevHisBase {

    protected final List<String> failed = new ArrayList<>();
    protected final List<String> attempted = new ArrayList<>();
    protected final boolean write = MaintenanceScreen.allowWrites();

    protected MaintenanceTestBase(String testId) { super(testId); }

    protected void runTest() {
        try { run(); } finally { stop(); }
        if (!failed.isEmpty()) org.junit.jupiter.api.Assertions.fail(failed.size() + " step(s) FAILED: " + String.join(" ; ", failed));
    }

    protected void start(String title, String path, String scope) {
        meta(title, path, scope + (write ? " SAVE ENABLED." : " Read-only run: save / submit steps are not run."));
        addSummary("Environment", BASE);
        addSummary("Save mode", write ? "WRITE enabled" : "READ-ONLY (save steps NOT RUN)");
        LoginPage login = new LoginPage(page);
        login.login(BASE, USER, PASS);
        check("Login", "Log in as the DEVHIS_USER account", "Authenticated; Patient Dashboard", !login.isLoginFormVisible(), "Signed in");
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
    }

    protected boolean open(MaintenanceScreen s, String menu) {
        String why = s.open();
        return check("Open screen", "Ancillary Services -> " + menu, "The screen opens", why.isEmpty(),
                why.isEmpty() ? "Opened " + s.route() + ", heading '" + s.heading() + "'" : why);
    }

    protected boolean check(String name, String desc, String expected, boolean ok, String actual) {
        step(page, name, desc, expected, actual, ok ? "PASS" : "FAIL");
        if (!ok) failed.add(name);
        return ok;
    }

    /** A step that did not run: status NOT RUN, SKIPPED or BLOCKED. */
    protected void not(String status, String name, String desc, String expected, String why) {
        step(page, name, desc, expected, status + " - " + why, status);
    }

    /** Runs a Save / Submit step when allowed, otherwise reports it NOT RUN. */
    protected void saveStep(MaintenanceScreen s, String name, String desc, java.util.function.Supplier<String> action) {
        String expected = "A success message is shown";
        if (!write) { not("NOT RUN", name, desc, expected, "read-only run, nothing is saved"); return; }
        if (!failed.isEmpty()) { not("BLOCKED", name, desc, expected, "an earlier step did not succeed, so nothing was saved"); return; }
        String message = action.get();
        check(name, desc, expected, MaintenanceScreen.saved(message), message.isEmpty() ? "No message appeared" : message);
    }
}
