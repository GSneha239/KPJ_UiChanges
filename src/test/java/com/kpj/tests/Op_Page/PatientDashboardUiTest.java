package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;

/** OP > Patient Dashboard (/dashboard). */
public class PatientDashboardUiTest extends DevHisBase {

    public PatientDashboardUiTest() { super("Op_PatientDashboard"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private String figures() {
        String t = page.locator("main").innerText().replaceAll("\\s+", " ");
        int a = t.indexOf("Total no. of appointments"), b = t.indexOf("Patient Journey");
        return a >= 0 && b > a ? t.substring(a, b).trim() : "";
    }

    @Override
    protected void body() {
        meta("OP - Patient Dashboard", "OP > Patient Dashboard", "Figures, date ranges, refresh and chart / table.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        ui.go("/dashboard");
        String today = figures();
        step("Open Patient Dashboard", "OP > Patient Dashboard", "Figures are shown", today.isEmpty() ? "No figures" : today, today.isEmpty() ? "FAIL" : "PASS");
        if (today.isEmpty()) return;
        for (String range : new String[]{"7 days", "30 days", "This month", "Today"}) {
            page.locator("main button:text-is('" + range + "')").click();
            page.waitForTimeout(3000);
            String now = figures(), dates = page.locator("#dash-range").inputValue();
            step("Date range · " + range, "Click " + range, "Figures for that range", dates + " | " + now, now.isEmpty() ? "FAIL" : "PASS");
        }
        page.locator("main button[aria-label='Refresh dashboard']").click();
        page.waitForTimeout(3000);
        step("Refresh", "Click Refresh", "Figures stay", figures(), figures().isEmpty() ? "FAIL" : "PASS");
        for (String view : new String[]{"table", "chart"}) {
            page.locator("main button[aria-label='Show " + view + " for Patient Journey']").click();
            page.waitForTimeout(1500);
            int tables = page.locator("main table:visible").count();
            step("Patient Journey · " + view, "Show " + view, "The " + view + " is shown", tables + " table(s) visible",
                    view.equals("table") == (tables > 0) ? "PASS" : "FAIL");
        }
    }
}
