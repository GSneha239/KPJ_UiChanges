package com.kpj.tests.AncillaryServices_page.Linen_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.AncillaryServices_page.Linen_page.LinenScreen;
import com.kpj.pages.LoginPage;
import com.microsoft.playwright.Route;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import java.util.ArrayList;
import java.util.List;

/** Login, read-only guard, report rows and the JUnit verdict shared by the Linen tests on the redesigned application. */
abstract class LinenTestBase extends DevHisBase {

    protected final List<String> failed = new ArrayList<>();
    protected final List<String> attempted = new ArrayList<>();
    /** API calls that could change data, as sent to the server (only filled when saving is allowed). */
    protected final List<String> sent = new ArrayList<>();
    protected final boolean write = LinenScreen.allowSave(BASE);
    private int passed, notRun;

    protected LinenTestBase(String testId) { super(testId); }

    protected void runTest() {
        try { run(); } finally { stop(); }
        dropStepNameColumn();
        System.out.println("[" + testId + "] PASS=" + passed + " FAIL=" + failed.size() + " NOT-RUN/SKIPPED/BLOCKED=" + notRun);
        if (!failed.isEmpty()) org.junit.jupiter.api.Assertions.fail(failed.size() + " step(s) FAILED: " + String.join(" ; ", failed));
    }

    /** Logs in; without save approval every API call that could change data is aborted from here on. */
    protected void start(String title, String path, String scope) {
        meta("Ancillary Services - Linen - " + title, path, scope + (write ? " SAVE ENABLED (-Ddevhis.allowSave=true)." : " Read-only run."));
        addSummary("Environment", BASE);
        addSummary("Save mode", write ? "WRITE enabled" : "READ-ONLY (save steps not run)");
        ctx.onRequest(r -> {
            String api = r.url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", "");
            if (write && api.startsWith("/api/") && !List.of("GET", "HEAD", "OPTIONS").contains(r.method()) && !api.startsWith("/api/identity/")
                    && !api.startsWith("/api/config/")) sent.add(r.method() + " " + api);
        });
        LoginPage login = new LoginPage(page);
        login.login(BASE, USER, PASS);
        check("Login", "Log in as the DEVHIS_USER account", "Authenticated; Patient Dashboard", !login.isLoginFormVisible(), "Signed in");
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
    }

    protected boolean open(LinenScreen s, String name) {
        String why = s.open();
        return check("Open " + name, "Ancillary Services -> Linen -> " + name, "The " + name + " screen opens", why.isEmpty(),
                why.isEmpty() ? "Opened " + s.route() + ", heading '" + s.heading() + "'" : why);
    }

    protected boolean check(String name, String desc, String expected, boolean ok, String actual) {
        step(page, name, desc, expected, actual, ok ? "PASS" : "FAIL");
        if (ok) passed++; else failed.add(name);
        return ok;
    }

    /** A step that did not run: status NOT RUN, SKIPPED or BLOCKED. */
    protected void not(String status, String name, String desc, String expected, String why) {
        step(page, name, desc, expected, status + " - " + why, status);
        notRun++;
    }

    /** Data-changing calls seen so far: sent to the server, or aborted by the guard. */
    protected int writes() { return attempted.size() + sent.size(); }

    protected void noWrites(String name, String desc) {
        List<String> all = new ArrayList<>(attempted);
        all.addAll(sent);
        check(name, desc, "No write request is made", all.isEmpty(), all.isEmpty() ? "None" : "Write request(s): " + all);
    }

    /** Runs {@code action} with every data-changing call aborted, so a missing validation cannot create a record. */
    protected void blocked(Runnable action) {
        Pattern api = Pattern.compile(".*/api/(?!identity/).*");
        Consumer<Route> guard = r -> {
            if (List.of("GET", "HEAD", "OPTIONS").contains(r.request().method())) { r.fallback(); return; }
            String path = r.request().url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", "");
            if (!path.startsWith("/api/config/")) { attempted.add(r.request().method() + " " + path); sent.remove(r.request().method() + " " + path); }
            r.abort("blockedbyclient");
        };
        ctx.route(api, guard);
        try { action.run(); page.waitForTimeout(500); }
        finally { ctx.unroute(api, guard); }
    }

    /** The report's "Step Name" column is not wanted on the Linen screens; the shared report writer is left as it is. */
    private void dropStepNameColumn() {
        Path file = reportDir.resolve(testId.replaceAll("[^A-Za-z0-9 ._&()-]", "_") + ".html");
        try {
            String html = Files.readString(file, StandardCharsets.UTF_8).replace("<th>Step Name</th>", "");
            html = html.replaceAll("(<tr><td class='step-num'>\\d+</td>)<td>[^<]*</td>", "$1");
            Files.writeString(file, html, StandardCharsets.UTF_8);
        } catch (Exception e) { System.out.println("[" + testId + "] Step Name column not removed: " + e.getMessage()); }
    }
}
