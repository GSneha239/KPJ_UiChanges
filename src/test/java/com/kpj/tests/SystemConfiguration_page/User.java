package com.kpj.tests.SystemConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;
import com.kpj.pages.SystemConfiguration_page.UserPage;

/**
 * System Configuration &gt; <b>User</b> ({@code /config/users}) - redesigned UI.
 *
 * <p>The Add form ({@code /config/users/new}) has four tabs and ONE <b>Submit</b> that saves all of them together
 * ("New user: these settings are saved together with the User Details"). So the flow is a single Add session:</p>
 *
 * <ol>
 *   <li><b>Add user</b> → <b>User Details</b> (default tab): select <b>Payable Type</b> + <b>Payable</b> (cascade),
 *       enter <b>Login ID</b>/<b>Password</b>/<b>Confirm Password</b>, tick a <b>Location Details</b> row,
 *       select <b>OPD Waiting Area</b>, tick a user right.</li>
 *   <li><b>Inventory Details</b> tab: tick a checkbox in each table (PO / PR Approval Level).</li>
 *   <li><b>Report Field Settings</b> tab: tick a checkbox in each of Outpatient Queue Management,
 *       Occupancy List, Doctor Queue, Emergency Visit, Dispense Process (Preparation), Dispense Process
 *       (Dispensing) - a table whose records are already selected is skipped; FAIL if a table has no data.</li>
 *   <li><b>Integration Access Control</b> tab: tick a checkbox in each table.</li>
 *   <li>Click <b>Submit</b> ONCE → success toast.</li>
 * </ol>
 *
 * <p>This flow CREATES A LOGIN ACCOUNT on the QA environment, with a throwaway password.</p>
 */
public class User extends DevHisBase {

    private static final String[] REPORT_FIELD_TABLES = {
            "Outpatient Queue Management", "Occupancy List", "Doctor Queue", "Emergency Visit",
            "Dispense Process (Preparation)", "Dispense Process (Dispensing)"
    };

    public User() { super("SystemConfig_Users"); }

    public static void main(String[] args) {
        User t = new User();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("System Configuration - Users", "System Configuration > User",
                "Add a user: fill the User Details tab, then the Inventory Details, Report Field Settings and "
                        + "Integration Access Control tabs of the SAME Add form, and click Submit once - a single "
                        + "Submit saves all four tabs together.");

        LoginPage loginPage = new LoginPage(page);
        loginPage.login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        UserPage up = new UserPage(page);

        // If the app serves a different screen, FAIL and say so plainly rather than filling leftover markup.
        boolean on = up.navigateViaMenu();
        String landed = up.currentScreen();
        step(page, "Open User screen", "System Configuration -> User",
                "The User list is shown",
                on ? "Opened " + landed : "WRONG PAGE - expected User but the app opened: " + landed,
                on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED - wrong page opened: " + landed); return; }

        // ===== Tab 1: User Details =====

        boolean addOk = up.clickAdd() || up.onAddForm();
        step(page, "Click Add", "Click Add to open the user entry form",
                "The user entry form is shown",
                addOk ? "Add form opened - " + up.currentScreen() : "Add did NOT open the form - " + up.currentScreen(),
                addOk ? "PASS" : "FAIL");
        if (!addOk) { addSummary("Result", "FAILED - Add did not open the entry form"); return; }

        String details = up.fillUserDetails();
        boolean loginOk = details.contains("LoginID=QAUSER") && !details.contains("(no field)");
        // The first Payable Type tried can legitimately have NO Payables configured on an environment (real master
        // data, not a defect). Heal it here so this step reports the Payable Type/Payable that is actually submitted.
        if (loginOk && (details.contains("PayableType=(none)") || details.contains("Payable=(none)"))) {
            String healed = up.ensurePayableSelected();
            details = "PayableType=" + up.lastPayableType + " | Payable=" + up.lastPayable
                    + " | LoginID=" + up.lastLoginId + " | Password=set | ConfirmPassword=set"
                    + " (first pick landed on an empty Payable Type; healed: " + healed + ")";
        }
        boolean detOk = loginOk && !up.lastPayableType.isEmpty() && !up.lastPayable.isEmpty();
        step(page, "Select Payable Type + Payable; enter Login ID, Password, Confirm Password",
                "Select Payable Type* then Payable* (cascade); enter Login ID*, Password*, Confirm Password*",
                "Payable Type, Payable, Login ID and both password fields are set",
                details, detOk ? "PASS" : "FAIL");

        String loc = up.fillLocationAndTypes();
        // DEPOSIT/RECEIPT TYPE IS NOT ASSERTED (removed 2026-08-10, deliberately - not an oversight): the field
        // (now labelled "Sub Group") has no options for the Payable Types on the QA environments, and the app
        // does not enforce it. It is master data (Sub Group master under Billing), not something this flow drives.
        boolean locOk = !loc.contains("Location=(none)") && !loc.contains("OPDWaitingArea=(not found)");
        step(page, "Select Location Details, OPD Waiting Area",
                "Tick a Location Details row; select OPD Waiting Area",
                "Location and OPD Waiting Area are selected",
                loc + "\nDeposit/Receipt Type: NOT ASSERTED — no options exist for any Payable Type on this"
                        + " environment (Sub Group master not configured); the app saves without it",
                locOk ? "PASS" : "FAIL");

        String right = up.tickUserRight();
        boolean rightOk = right.contains("(ticked)");
        step(page, "Tick a user right", "Tick any checkbox in the user-rights block (User rights group)",
                "One user right is ticked", right, rightOk ? "PASS" : "FAIL");

        // ===== Tab 2: Inventory Details - same Add form, no separate Submit =====

        String invTab = up.clickInventoryDetails1Tab();
        boolean invTabOk = invTab.contains("clicked");
        step(page, "Click Inventory Details1 tab", "Click the Inventory Details1 tab",
                "The Inventory Details1 tab is shown", invTab, invTabOk ? "PASS" : "FAIL");

        // "No Add button" is a no-op, not a failure - this tab is inline (tables already visible).
        String invAdd = invTabOk ? up.clickAddInInventoryTab() : "(skipped — tab did not open)";
        boolean invAddOk = invTabOk && (invAdd.contains("Add clicked") || invAdd.contains("no Add button"));
        step(page, "Click Add (inside Inventory Details1)", "Click Add again inside the Inventory Details1 tab, if present",
                "The inventory table(s) are shown", invAdd, invAddOk ? "PASS" : "FAIL");

        String invCb = invAddOk ? up.tickCheckboxInEachTable() : "(skipped — tab did not open)";
        boolean invCbOk = invAddOk && invCb.contains("ticked=") && !invCb.contains("ticked=0")
                && !invCb.contains("tables=0") && !invCb.contains("(no data)") && !invCb.contains("click-failed");
        step(page, "Select any checkbox in each table (Inventory Details1)",
                "Tick one checkbox in each table on the Inventory Details1 tab",
                "A checkbox is ticked in every table", invCb, invCbOk ? "PASS" : "FAIL");

        // ===== Tab 3: Report Field Settings =====

        String rfsTab = up.clickReportFieldSettingsTab();
        boolean rfsTabOk = rfsTab.contains("clicked");
        step(page, "Click Report Field Settings tab", "Click the Report Field Settings tab",
                "The Report Field Settings tab is shown", rfsTab, rfsTabOk ? "PASS" : "FAIL");

        String rfsTicks = rfsTabOk ? up.tickCheckboxInNamedTables(REPORT_FIELD_TABLES) : "(skipped — tab did not open)";
        // A table whose records are ALREADY selected needs nothing ticked - reported as "records already selected -
        // skipped" and not a failure. Only a table with no data, not found, or a failed click fails the step.
        boolean rfsOk = rfsTabOk && !rfsTicks.contains("(no data)") && !rfsTicks.contains("(table not found)")
                && !rfsTicks.contains("no checkbox found") && !rfsTicks.contains("click-failed");
        step(page, "Select any checkbox in each table (Report Field Settings)",
                "Tick a checkbox in each of: " + String.join(", ", REPORT_FIELD_TABLES) + " (skip a table whose records are already selected)",
                "A checkbox is ticked in every table, or the table's records were already selected", rfsTicks, rfsOk ? "PASS" : "FAIL");

        // ===== Tab 4: Integration Access Control =====

        String iacTab = up.clickIntegrationAccessControlTab();
        boolean iacTabOk = iacTab.contains("clicked");
        step(page, "Click Integration Access Control tab", "Click the Integration Access Control tab",
                "The Integration Access Control tab is shown", iacTab, iacTabOk ? "PASS" : "FAIL");

        String iacCb = iacTabOk ? up.tickCheckboxInEachTable() : "(skipped — tab did not open)";
        boolean iacCbOk = iacTabOk && iacCb.contains("ticked=") && !iacCb.contains("ticked=0")
                && !iacCb.contains("tables=0") && !iacCb.contains("(no data)") && !iacCb.contains("click-failed");
        step(page, "Select any checkbox in each table (Integration Access Control)",
                "Tick one checkbox in each table on the Integration Access Control tab",
                "A checkbox is ticked in every table", iacCb, iacCbOk ? "PASS" : "FAIL");

        // ===== ONE Submit for the whole form =====

        submitAndStep(up, "Click Submit & success toast (all tabs)",
                "Click Submit once - saves User Details, Inventory Details, Report Field Settings and Integration Access Control together");

        addSummary("Login ID", up.lastLoginId);
        addSummary("Payable Type / Payable", up.lastPayableType + " / " + up.lastPayable);
        addSummary("Location", up.lastLocation);
        addSummary("OPD Waiting Area", up.lastWaitingArea);
        addSummary("Deposit/Receipt Type", up.lastDepositType);
        addSummary("User right ticked", up.lastRight);
        addSummary("Inventory Details1", invCb);
        addSummary("Report Field Settings", rfsTicks);
        addSummary("Integration Access Control", iacCb);
        addSummary("Route", "/config/users -> /config/users/new");
    }

    /** Click the single Submit and report the toast; ONLY a success message passes. */
    private void submitAndStep(UserPage up, String stepName, String desc) {
        String toast = up.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        String detail = "";
        if (!ok && (tl.contains("mark fields") || tl.contains("required") || tl.contains("please"))) {
            // "Please fill * mark fields!" never says WHICH - list them.
            detail = "\nStarred fields still empty: " + up.emptyStarredFields();
        }
        String actual = toast == null || toast.isEmpty()
                ? "No toast appeared" + (up.lastToasts.isEmpty() ? "" : " - " + up.lastToasts)
                : (ok ? toast : "WRONG MESSAGE - expected a success message but the app showed: \"" + toast + "\"" + detail);
        if (up.toastPng != null && up.toastPng.length > 0) {
            step(up.toastPng, stepName, desc, "A '... saved successfully' success toast is shown", actual, ok ? "PASS" : "FAIL");
        } else {
            step(page, stepName, desc, "A '... saved successfully' success toast is shown", actual, ok ? "PASS" : "FAIL");
        }
    }
}
