package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named PaymodeMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Paymode Master</b>.
 *
 * <p>Read-only screen: no Add/Edit/Submit exists. Verifies navigation, the Location Search, and the list's
 * own filter box actually narrow the results — there is nothing to save, so no "data is stored" step
 * applies.</p>
 */
public class PaymodeMaster extends DevHisBase {

    public PaymodeMaster() { super("ApplicationConfig_Billing_PaymodeMaster"); }

    public static void main(String[] args) {
        PaymodeMaster t = new PaymodeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Paymode Master", "Application Configuration > Billing > Paymode Master",
                "Read-only screen: open, Search, and confirm the filter box narrows the pay mode list.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.PaymodeMaster pm =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.PaymodeMaster(page);

        boolean onScreen = pm.navigateViaMenu();
        step(page, "Open Paymode Master", "Click Application Configuration -> Billing -> Paymode Master", "The Paymode Master screen is shown",
                onScreen ? "Opened " + pm.currentScreen() : "Did NOT reach the screen (" + pm.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean searched = pm.clickSearch();
        List<String> all = pm.existing();
        boolean haveList = searched && !all.isEmpty();
        step(page, "Click Search", "Click the Search button for the default Location", "The pay mode list populates",
                haveList ? all.size() + " pay mode(s) listed" : "Problem — " + pm.problems, haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the pay mode list did not populate"); return; }

        List<String> filtered = pm.filter("AMEX");
        boolean narrowed = !filtered.isEmpty() && filtered.size() < all.size()
                && filtered.stream().allMatch(r -> r.toUpperCase().contains("AMEX"));
        step(page, "Filter the list", "Type \"AMEX\" into the list's own filter box", "Only matching rows remain",
                narrowed ? filtered.size() + " row(s) matched \"AMEX\" (down from " + all.size() + ")" : "The filter did not narrow the list as expected",
                narrowed ? "PASS" : "FAIL");

        addSummary("Total pay modes", String.valueOf(all.size()));
        addSummary("Matching \"AMEX\"", String.valueOf(filtered.size()));
        addSummary("Result", narrowed ? "Read-only screen confirmed working" : "Filter behavior did not match expectations");
    }
}
