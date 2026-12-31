package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named AssociateSponsor — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Associate Sponsor</b> ("Associate Receivable" in this UI).
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Associate Sponsor</b>.</li>
 *   <li>Click <b>Add</b>.</li>
 *   <li>Select <b>Location</b>, <b>Pricing Policy</b>, <b>Payor</b>, <b>Associate Sponsor</b> (the last
 *       three cascade from the one before).</li>
 *   <li>Click <b>Submit</b> → success toast. If the combination already exists, pick a DIFFERENT Pricing
 *       Policy and Submit again.</li>
 *   <li>Verify the new row is stored in the (ag-Grid) list.</li>
 * </ol>
 */
public class AssociateSponsor extends DevHisBase {

    /** How many different Pricing Policy ordinals to try when the combination already exists. */
    private static final int MAX_ATTEMPTS = 20;

    public AssociateSponsor() { super("ApplicationConfig_Billing_Associate receivable"); }

    public static void main(String[] args) {
        AssociateSponsor t = new AssociateSponsor();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Associate receivable", "Application Configuration > Billing > Associate Receivable",
                "Add an Associate Sponsor: Add, select the Location/Pricing Policy/Payor/Associate Sponsor cascade, Submit. "
                        + "On 'already exists', retry with a different Pricing Policy.");

        LoginPage loginPage = new LoginPage(page);
        loginPage.login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.AssociateSponsor as =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.AssociateSponsor(page);

        // 1) Navigate
        boolean onScreen = as.navigateViaMenu();
        step(page, "Open Associate Sponsor screen", "Click Application Configuration -> Billing -> Associate Sponsor",
                "The Associate Sponsor screen is shown", onScreen ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        // 2) Add
        boolean added = as.clickAdd();
        step(page, "Click Add", "Click Add", "The Associate Sponsor add form opens",
                added ? "Add form opened (" + page.url() + ")" : "Problem — " + as.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + as.problems); return; }

        // 3) + 4) Fill the cascade, Submit — retry with a different Pricing Policy ordinal on "already exists".
        String fill = "", toast = "";
        boolean ok = false, exists = false;
        int used = 0;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            fill = as.fillCascade(attempt);
            used++;
            if (!as.ok()) { toast = ""; break; }
            toast = as.submitAndGetToast();
            String tl = toast == null ? "" : toast.toLowerCase();
            ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
            exists = tl.contains("exist") || tl.contains("already");
            if (ok || !exists) break;
            System.out.println("AssociateSponsor: attempt " + used + " (" + fill + ") already exists — trying the next Pricing Policy");
        }

        boolean fillOk = as.ok() && fill.contains("Location=") && !fill.contains("=(none)");
        String fillActual = fill + (used > 1 ? "  [Pricing Policy changed " + (used - 1) + "x after 'already exists']" : "");
        step(page, "Select Location, Pricing Policy, Payor, Associate Sponsor", "Select the four cascading dropdowns",
                "All four dropdowns are selected", fillOk ? fillActual : "Problem — " + as.problems, fillOk ? "PASS" : "FAIL");

        String actual = toast == null || toast.isEmpty() ? "No toast appeared"
                : (ok ? toast : (exists ? "Still 'already exists' after " + used + " attempt(s): \"" + toast + "\""
                                         : "Save not confirmed — server returned: \"" + toast + "\""));
        step(page, "Verify success toast message", "Click Submit; on 'already exists' try a different Pricing Policy and Submit again",
                "'Associate Sponsor Saved Successfully' toast", actual, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : as.searchByText(as.lastAssociate))
                    if (r[0].equalsIgnoreCase(as.lastPayor) && r[1].equalsIgnoreCase(as.lastAssociate) && r[2].equalsIgnoreCase(as.lastPricingPolicy))
                        listed = r[0] + " / " + r[1] + " / " + r[2];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Associate Sponsor in the list's own filter", "The newly added Payor / Associate Sponsor / Pricing Policy appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Location", as.lastLocation);
        addSummary("Pricing Policy / Payor / Associate Sponsor", as.lastPricingPolicy + " / " + as.lastPayor + " / " + as.lastAssociate);
        addSummary("Attempts", String.valueOf(used));
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
