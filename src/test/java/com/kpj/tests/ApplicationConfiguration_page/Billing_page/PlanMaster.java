package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named PlanMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Plan</b> (list header "Plan Master").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Plan</b>; click <b>Add</b>.</li>
 *   <li>Enter Plan Code + Plan Name; select Location, Pricing Policy, and a Group whose cascade offers a
 *       Service, then Class, Co-Pay% and Discount%; click the form's own <b>Add</b> to append the detail
 *       row.</li>
 *   <li>Click <b>Submit</b> → success toast → verify the new Plan is stored in the list (via its own Code
 *       filter).</li>
 * </ol>
 */
public class PlanMaster extends DevHisBase {

    public PlanMaster() { super("ApplicationConfig_Billing_PlanMaster"); }

    public static void main(String[] args) {
        PlanMaster t = new PlanMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Plan", "Application Configuration > Billing > Plan",
                "Add a Plan: Add, fill Plan Code/Plan Name, select the Location/Pricing Policy/Group/Services/Class cascade "
                        + "+ Co-Pay/Discount, add the detail row, Submit.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.PlanMaster pl =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.PlanMaster(page);

        boolean onScreen = pl.navigateViaMenu();
        step(page, "Open Plan screen", "Click Application Configuration -> Billing -> Plan", "The Plan Master screen is shown",
                onScreen ? "Opened " + pl.currentScreen() : "Did NOT reach the screen (" + pl.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = pl.clickAdd();
        step(page, "Click Add", "Click Add", "The Plan add form opens",
                added ? "Add form opened (" + pl.currentScreen() + ")" : "Problem — " + pl.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + pl.problems); return; }

        String code = "PL" + (100000 + (int) (Math.random() * 900000));
        String name = "Test Plan Automation " + (int) (Math.random() * 10000);
        boolean namedOk = pl.fillCodeAndName(code, name);
        step(page, "Enter Plan Code + Plan Name", "Fill the Plan Code and Plan Name fields", "Both fields are filled",
                namedOk ? "Code=" + code + " | Name=" + name : "Problem — " + pl.problems, namedOk ? "PASS" : "FAIL");
        if (!namedOk) { addSummary("Result", "FAILED — " + pl.problems); return; }

        String cascade = pl.fillCascade(1, "10", "5");
        boolean cascadeOk = pl.ok() && !cascade.contains("ServiceLineAdded=false") && !cascade.contains("Services=(none)");
        step(page, "Select the Location/Pricing Policy/Group/Services/Class cascade + Co-Pay/Discount, add the row",
                "Select Location, Pricing Policy, a Group whose cascade offers a Service, then Class, Co-Pay% and Discount%; click the form's own Add",
                "The detail row is appended", cascadeOk ? cascade : "Problem — " + cascade + (pl.ok() ? "" : " — " + pl.problems),
                cascadeOk ? "PASS" : "FAIL");
        if (!cascadeOk) { addSummary("Result", "FAILED — " + cascade); return; }

        String toast = pl.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Click Submit & success toast", "Click Submit; wait for the success toast", "'Plan Saved Successfully' toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : toast, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : pl.searchByCode(code)) if (r[0].equalsIgnoreCase(code) && r[1].equalsIgnoreCase(name)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own filter", "The newly added Code + Name appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Plan Code / Name", code + " / " + name);
        addSummary("Cascade", cascade);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
