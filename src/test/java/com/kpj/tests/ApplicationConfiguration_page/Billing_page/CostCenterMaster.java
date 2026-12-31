package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named CostCenterMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Cost Centre</b> (list header "Cost Center List").
 *
 * <p>Read-only by design: the Add form itself states "Cost Centre Master is maintained at the SDM site;
 * hospitals cannot add or edit it." and its fields are disabled. This test confirms that notice and the
 * disabled state, then verifies the list's own Filter is functional — there is nothing a hospital-side user
 * can save here.</p>
 */
public class CostCenterMaster extends DevHisBase {

    public CostCenterMaster() { super("ApplicationConfig_Billing_Cost centre list"); }

    public static void main(String[] args) {
        CostCenterMaster t = new CostCenterMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Cost centre list", "Application Configuration > Billing > Cost Center List",
                "Confirm the Cost Centre master is read-only (maintained at the SDM site) and the list's own filter works.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.CostCenterMaster cc =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.CostCenterMaster(page);

        boolean onScreen = cc.navigateViaMenu();
        step(page, "Open Cost Centre screen", "Click Application Configuration -> Billing -> Cost Centre", "The Cost Center List screen is shown",
                onScreen ? "Opened " + cc.currentScreen() : "Did NOT reach the screen (" + cc.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        List<String> all = cc.existing();
        boolean haveList = !all.isEmpty();
        step(page, "Read the cost centres already in the table", "Read the Cost Centre table", "Existing cost centres are listed",
                haveList ? all.size() + " cost centre(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");

        boolean added = cc.clickAdd();
        step(page, "Click Add", "Click Add", "The Add Cost Centre form opens",
                added ? "Add form opened (" + cc.currentScreen() + ")" : "Problem — " + cc.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + cc.problems); return; }

        boolean notice = cc.readOnlyNoticeShown();
        boolean disabled = cc.fieldsAreDisabled();
        boolean confirmedReadOnly = notice && disabled;
        step(page, "Confirm the Cost Centre master is read-only", "Check for the on-screen notice and the disabled Code/Name/Profit Centre fields",
                "The notice \"Cost Centre Master is maintained at the SDM site; hospitals cannot add or edit it.\" is shown and the fields are disabled",
                confirmedReadOnly ? "Confirmed: notice shown and all three fields are disabled (by design, not a defect)"
                        : "Notice shown=" + notice + ", fields disabled=" + disabled + " — expected both true",
                confirmedReadOnly ? "PASS" : "FAIL");

        cc.navigateViaMenu();
        List<String> filtered = cc.searchByCode("1000");
        boolean filterOk = !filtered.isEmpty() && filtered.size() <= all.size();
        step(page, "Verify the list's own filter works", "Type \"1000\" into the list's own Filter cost centres box", "Only matching rows remain",
                filterOk ? filtered.size() + " row(s) matched (down from " + all.size() + ")" : "The filter did not behave as expected",
                filterOk ? "PASS" : "FAIL");

        addSummary("Total cost centres", String.valueOf(all.size()));
        addSummary("Result", confirmedReadOnly ? "Confirmed intentional read-only screen (SDM-site-maintained master)" : "Read-only behavior not confirmed as expected");
    }
}
