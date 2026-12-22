package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named Template — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Template</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Click <b>Add</b>; enter a new, unique <b>Code</b> + <b>Description</b>; tick one <b>Template
 *       Type</b> checkbox; click <b>Submit</b>.</li>
 *   <li>Verify the success toast, and that the new template now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL TEMPLATE into the master on every run; it stays (it can only be made inactive,
 * which this test does not do).</p>
 *
 * <p><b>Confirmed genuine server defect:</b> POST /api/ipd/masters/discharge-template/save returns a success
 * response ({@code resultStatus: 1}, a valid new {@code responseId}) and the UI shows a "Template saved
 * successfully" toast, but the record is never actually persisted — the very next list fetch
 * (GET .../discharge-template?pageIndex=0&amp;pageSize=100) still reports the same {@code totalrecords} as
 * before the save, and the new Code/Description never appears in the table. Confirmed twice: once via this
 * automated run, then reproduced manually in the browser with a second, completely different Code/Description
 * pair, inspecting the raw network response directly — ruling out a display/pagination issue. Steps 1-8
 * (through the success toast) are expected to PASS; the final "Verify entered data is stored" step is expected
 * to FAIL until the backend actually persists the record.</p>
 */
public class Template extends DevHisBase {

    public Template() { super("ApplicationConfig_Admission_Template"); }

    public static void main(String[] args) {
        Template t = new Template();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Template", "Application Configuration > Admission > Template",
                "Read the existing templates; enter a new, unique Code + Description; tick a Template Type; Submit; verify the success toast. SAVES A REAL TEMPLATE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.Template tpl =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.Template(page);

        boolean on = tpl.navigateViaMenu();
        step(page, "Open Template screen", "Click Application Configuration -> Admission -> Template", "The Template screen is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Template not reached"); return; }

        List<String[]> rows = tpl.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the templates already in the table", "Read the Template table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " template(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing templates could not be read"); return; }

        boolean opened = tpl.clickAdd();
        step(page, "Click Add", "Click Add", "The Template form opens",
                opened ? "Form opened (" + page.url() + ")" : "Problem — " + tpl.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Add: " + tpl.problems); return; }

        String toast = "";
        boolean ok = false;
        String code = "", desc = "", templateType = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            String[] pick = tpl.pickNew(rows, attempt);
            code = pick[0];
            desc = pick[1];
            boolean codeOk = tpl.enterCode(code);
            boolean descOk = codeOk && tpl.enterDescription(desc);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    descOk ? "Code \"" + code + "\" / Description \"" + desc + "\" entered" : "Problem — " + tpl.problems, descOk ? "PASS" : "FAIL");
            if (!descOk) { addSummary("Result", "FAILED — " + tpl.problems); return; }

            if (attempt == 0) {
                templateType = tpl.selectTemplateType();
                step(page, "Select a Template Type", "Tick one Template Type checkbox", "A Template Type is selected",
                        templateType.isEmpty() ? "Problem — " + tpl.problems : "Selected: " + templateType, templateType.isEmpty() ? "FAIL" : "PASS");
                if (templateType.isEmpty()) { addSummary("Result", "FAILED — " + tpl.problems); return; }
            }

            toast = tpl.submitAndGetToast();
            ok = tpl.ok() && tpl.saveSucceeded();
            if (!ok && tpl.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + code + " / " + desc + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The template is submitted",
                tpl.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + tpl.problems,
                tpl.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : tpl.searchByCode(code)) if (r[0].equalsIgnoreCase(code) && r[1].equalsIgnoreCase(desc)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }

        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed
                        : "The new row was NOT found in the table after the success toast (known app defect: POST /api/ipd/masters/discharge-template/save "
                                + "returns a success response with a valid responseId, but the record is never actually persisted — confirmed live, "
                                + "reproduced with a second, different Code/Description pair)")
                        : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing templates before", String.valueOf(rows.size()));
        addSummary("Code / Description added", code + " / " + desc);
        addSummary("Template Type ticked", templateType);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
