package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named BillTemplateMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Bill Template Master</b>.
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Bill Template Master</b>; click <b>Add</b>.</li>
 *   <li>Enter <b>Code</b>, <b>Template Name</b>, <b>Print Name</b>; pick the Group → Sub Group → Services
 *       cascade; enter <b>Quantity</b> + <b>Rate</b>; click the form's own <b>Add</b> to append the
 *       service line.</li>
 *   <li>Click <b>Submit</b>; verify the success toast, then verify the new row is stored in the list.</li>
 * </ol>
 *
 * <p>This test SAVES A REAL BILL TEMPLATE on every run.</p>
 */
public class BillTemplateMaster extends DevHisBase {

    /** How many times to re-enter fresh details when the server says the code/name already exists. */
    private static final int MAX_ATTEMPTS = 20;

    public BillTemplateMaster() { super("ApplicationConfig_Billing_BillTemplateMaster"); }

    public static void main(String[] args) {
        BillTemplateMaster t = new BillTemplateMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Bill Template Master", "Application Configuration > Billing > Bill Template Master",
                "Add a Bill Template: Add, fill Code/Template Name/Print Name, pick the Group/Sub Group/Services cascade, "
                        + "add the service line, Submit. SAVES A REAL BILL TEMPLATE.");

        LoginPage loginPage = new LoginPage(page);
        loginPage.login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.BillTemplateMaster bt =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.BillTemplateMaster(page);

        // 1) Navigate
        boolean onScreen = bt.navigateViaMenu();
        step(page, "Open Bill Template Master screen", "Click Application Configuration -> Billing -> Bill Template Master",
                "The Bill Template Master screen is shown", onScreen ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        // 2) Add
        boolean added = bt.clickAdd();
        step(page, "Click Add", "Click Add", "The Bill Template add form opens",
                added ? "Add form opened (" + page.url() + ")" : "Problem — " + bt.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + bt.problems); return; }

        // 3) Fill Code/Template Name/Print Name + cascade — retry with fresh details on "already exists".
        String fill = "";
        boolean fillOk = false;
        int used = 0;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && !fillOk; attempt++) {
            fill = bt.fillDetails(attempt);
            used++;
            fillOk = bt.ok() && fill.contains("Code=BT") && fill.contains("Services=") && !fill.contains("Services=(none)");
            if (!fillOk) System.out.println("BillTemplateMaster: attempt " + used + " (" + fill + ") did not find a full Group/Sub Group/Services chain — retrying");
        }
        step(page, "Fill the details", "Fill Code, Template Name, Print Name, Group, Sub Group, Services, Quantity, Rate",
                "All fields are filled, including a full Group/Sub Group/Services chain",
                fillOk ? fill + (used > 1 ? "  [retried " + (used - 1) + "x]" : "") : "Problem — " + bt.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + bt.problems); return; }

        // 4) Add the service line
        String total = bt.addServiceLine();
        boolean lineAdded = bt.ok() && total != null && !total.isEmpty();
        step(page, "Add the service line", "Click the form's own Add to append the service line",
                "The line is added and Total Template Amount updates", lineAdded ? "Total Template Amount = " + total : "Problem — " + bt.problems,
                lineAdded ? "PASS" : "FAIL");
        if (!lineAdded) { addSummary("Result", "FAILED — " + bt.problems); return; }

        // 5) Submit -> success toast
        String toast = bt.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Verify success toast message", "Click Submit; wait for the success toast",
                "'Bill Template Saved Successfully' toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : (ok ? toast : "Not saved — server returned: \"" + toast + "\""),
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : bt.searchByCode(bt.lastCode)) if (r[0].equalsIgnoreCase(bt.lastCode) && r[1].equalsIgnoreCase(bt.lastTemplateName)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Search Code filter", "The newly added Code + Template Name appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Code / Template Name", bt.lastCode + " / " + bt.lastTemplateName);
        addSummary("Attempts", String.valueOf(used));
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
