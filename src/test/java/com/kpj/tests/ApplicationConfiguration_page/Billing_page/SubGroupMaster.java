package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named SubGroupMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Sub Group</b> (list header "SubGroup").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Sub Group</b>; click <b>Add</b>.</li>
 *   <li>Select Location and Group — both confirmed permanently disabled on this Add form (genuine app
 *       defect).</li>
 * </ol>
 */
public class SubGroupMaster extends DevHisBase {

    public SubGroupMaster() { super("ApplicationConfig_Billing_SubGroupMaster"); }

    public static void main(String[] args) {
        SubGroupMaster t = new SubGroupMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Sub Group", "Application Configuration > Billing > Sub Group",
                "Add a Sub Group: Add, select Location/Group, fill Sub Group Code/Name, select a row, Submit.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.SubGroupMaster sg =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.SubGroupMaster(page);

        boolean onScreen = sg.navigateViaMenu();
        step(page, "Open Sub Group screen", "Click Application Configuration -> Billing -> Sub Group", "The SubGroup screen is shown",
                onScreen ? "Opened " + sg.currentScreen() : "Did NOT reach the screen (" + sg.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = sg.clickAdd();
        step(page, "Click Add", "Click Add", "The Sub Group add form opens",
                added ? "Add form opened (" + sg.currentScreen() + ")" : "Problem — " + sg.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + sg.problems); return; }

        boolean disabled = sg.locationAndGroupAreDisabled();
        if (disabled) {
            step(page, "Select Location and Group", "Select the required Location and Group dropdowns",
                    "Both dropdowns are selectable",
                    "App defect: Location (#sg-loc) and Group (#sg-grp) are rendered permanently disabled on this Add form — confirmed on a fresh login. A new Sub Group cannot be created via the UI at all right now.",
                    "FAIL");
            addSummary("Result", "GENUINE APP DEFECT — Add Sub Group's Location/Group dropdowns are disabled; not script-fixable, needs the dev team.");
            return;
        }

        step(page, "Select Location and Group", "Select the required Location and Group dropdowns", "Both dropdowns are selectable",
                "Both dropdowns are enabled — defect no longer reproduces; the rest of the flow still needs implementing", "FAIL");
        addSummary("Result", "The disabled-dropdown defect no longer reproduces — re-investigate the full Add flow.");
    }
}
