package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named DepartmentWiseDischargedChecklist — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Department Wise Discharged Checklist</b>.
 *
 * <ol>
 *   <li>Read the checklist items that already exist in the table.</li>
 *   <li>Click <b>Add</b>; enter the <b>Code</b>; pick a random <b>Department</b> from the dropdown;
 *       enter a <b>Remark</b>; click <b>Submit</b>.</li>
 *   <li>Verify the success toast, and that the new item now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the Code as a duplicate, a fresh one is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL CHECKLIST ITEM into the master on every run; it stays (it can only be made
 * inactive, which this test does not do).</p>
 */
public class DepartmentWiseDischargedChecklist extends DevHisBase {

    public DepartmentWiseDischargedChecklist() { super("ApplicationConfiguration_Admission_DepartmentWiseDischargedChecklist"); }

    public static void main(String[] args) {
        DepartmentWiseDischargedChecklist t = new DepartmentWiseDischargedChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Department Wise Discharged Checklist", "Application Configuration > Admission > Department Wise Discharged Checklist",
                "Read the existing checklist items; Add; enter Code + Department + Remark; Submit; verify the success toast. SAVES A REAL CHECKLIST ITEM.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.DepartmentWiseDischargedChecklist dw =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.DepartmentWiseDischargedChecklist(page);

        boolean on = dw.navigateViaMenu();
        step(page, "Open Department Wise Discharged Checklist screen", "Click Application Configuration -> Department Wise Discharged Checklist", "The Department Wise Discharged Checklist list is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Department Wise Discharged Checklist not reached"); return; }

        List<String[]> rows = dw.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the checklist items already in the table", "Read the Department Wise Discharged Checklist table", "The existing codes are known",
                haveList ? rows.size() + " item(s) exist (pager: \"" + dw.pagerText() + "\")" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing checklist items could not be read"); return; }

        boolean opened = dw.clickAdd();
        step(page, "Click Add", "Click Add", "The Department Wise Discharged Checklist form opens", opened ? "Form opened (" + page.url() + ")" : "Problem — " + dw.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Add: " + dw.problems); return; }

        String toast = "";
        boolean ok = false;
        String code = "", remark = "", department = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            String[] pick = dw.pickNew(rows, attempt);
            code = pick[0];
            remark = pick[1];
            boolean codeOk = dw.enterCode(code);
            if (attempt == 0) step(page, "Enter code", "Enter a Code that is not in the table (" + code + ")", "The code is accepted",
                    codeOk ? "Code \"" + code + "\" entered" : "Problem — " + dw.problems, codeOk ? "PASS" : "FAIL");
            if (!codeOk) { if (attempt != 0) step(page, "Enter code (retry)", "Enter the Code " + code, "The code is accepted", "Problem — " + dw.problems, "FAIL"); addSummary("Result", "FAILED — code: " + dw.problems); return; }

            if (attempt == 0) {
                department = dw.selectDepartment();
                boolean deptOk = dw.ok() && !department.isEmpty();
                step(page, "Select Department", "Open the Department dropdown and pick an option", "A department is selected",
                        deptOk ? "Department \"" + department + "\" selected" : "Problem — " + dw.problems, deptOk ? "PASS" : "FAIL");
                if (!deptOk) { addSummary("Result", "FAILED — department: " + dw.problems); return; }
            }

            boolean remarkOk = dw.enterRemark(remark);
            if (attempt == 0) step(page, "Enter remark", "Enter a Remark (" + remark + ")", "The remark is accepted",
                    remarkOk ? "Remark \"" + remark + "\" entered" : "Problem — " + dw.problems, remarkOk ? "PASS" : "FAIL");
            if (!remarkOk) { if (attempt != 0) step(page, "Enter remark (retry)", "Enter the Remark " + remark, "The remark is accepted", "Problem — " + dw.problems, "FAIL"); addSummary("Result", "FAILED — remark: " + dw.problems); return; }

            toast = dw.submitAndGetToast();
            ok = dw.ok() && dw.saveSucceeded();
            if (!ok && dw.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + code + " / " + remark + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The checklist item is submitted", dw.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + dw.problems,
                dw.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared"
                                     : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : dw.searchByCode(code)) if (r[0].equalsIgnoreCase(code)) listed = r[0] + " / " + r[1] + " / " + r[2] + " (status " + r[3] + ")";
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing items before", String.valueOf(rows.size()));
        addSummary("Code / Department / Remark added", code + " / " + department + " / " + remark);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
