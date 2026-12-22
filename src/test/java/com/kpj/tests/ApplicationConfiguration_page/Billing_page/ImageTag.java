package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named ImageTag — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Image Tag</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Select Form Name = "Image Tag"; enter a new, unique <b>Code</b> + <b>Description</b> directly on
 *       the list page (there is no separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL IMAGE TAG into the master on every run.</p>
 */
public class ImageTag extends DevHisBase {

    public ImageTag() { super("ApplicationConfig_Billing_ImageTag"); }

    public static void main(String[] args) {
        ImageTag t = new ImageTag();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Image Tag", "Application Configuration > Billing > Image Tag",
                "Read the existing image tags; select Form Name, enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL IMAGE TAG.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.ImageTag it =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.ImageTag(page);

        boolean on = it.navigateViaMenu();
        step(page, "Open Image Tag screen", "Click Application Configuration -> Billing -> Image Tag", "The Image Tag screen is shown",
                on ? "Opened " + it.currentScreen() : "Did NOT reach the screen (" + it.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Image Tag not reached"); return; }

        List<String[]> rows = it.awaitExisting();
        boolean haveList = !rows.isEmpty();
        boolean masterUnregistered = !haveList && it.hasUnregisteredMasterError();
        step(page, "Read the image tags already in the table", "Read the Image Tag table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " image tag(s) exist"
                        : (masterUnregistered ? "App defect: the screen's own banner reads \"This master (ImageTag) is not registered in the Common Master list, so the screen cannot load.\" — confirmed server-side config gap, not a script issue"
                                              : "The table listed no rows"),
                haveList ? "PASS" : (masterUnregistered ? "FAIL" : "FAIL"));
        if (masterUnregistered) {
            addSummary("Result", "GENUINE APP DEFECT — Image Tag is not registered in the Common Master list on this environment; the screen cannot load its list and Submit produces no toast at all. Not script-fixable; needs the dev/config team.");
            return;
        }
        if (!haveList) { addSummary("Result", "FAILED — the existing image tags could not be read"); return; }

        boolean formOk = it.selectFormName();
        step(page, "Select Form Name", "Open the Form Name dropdown and pick \"Image Tag\"", "\"Image Tag\" is selected",
                formOk ? "Form Name set to Image Tag" : "Problem — " + it.problems, formOk ? "PASS" : "FAIL");
        if (!formOk) { addSummary("Result", "FAILED — " + it.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = it.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    it.ok() ? fill : "Problem — " + it.problems, it.ok() ? "PASS" : "FAIL");
            if (!it.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + it.problems, "FAIL"); addSummary("Result", "FAILED — " + it.problems); return; }

            toast = it.submitAndGetToast();
            ok = it.ok() && it.saveSucceeded();
            if (!ok && it.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The image tag is submitted", it.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + it.problems,
                it.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : it.existing()) if (r[0].equalsIgnoreCase(it.lastCode) && r[1].equalsIgnoreCase(it.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Read the table again after Submit", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing image tags before", String.valueOf(rows.size()));
        addSummary("Code / Description added", it.lastCode + " / " + it.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
