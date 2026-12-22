package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named DeathManagementCheckList — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Death Management CheckList</b>.
 *
 * <ol>
 *   <li>Read the checklist items that already exist in the table, so the new one can differ from them.</li>
 *   <li>Click <b>Add</b>; enter the <b>Code</b>; enter a new, suitable <b>Remark</b> not in the table;
 *       click <b>Submit</b>. The Mandatory tick is left as it is.</li>
 *   <li>Verify the success toast, and that the new item now appears in the list.</li>
 * </ol>
 *
 * <p>If the server still rejects the pair as a duplicate, the next unused remark is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL CHECKLIST ITEM into the master on every run; it stays (it can only be made
 * inactive, which this test does not do).</p>
 */
public class DeathManagementCheckList extends DevHisBase {

    public DeathManagementCheckList() { super("ApplicationConfiguration_Admission_DeathManagementCheckList"); }

    public static void main(String[] args) {
        DeathManagementCheckList t = new DeathManagementCheckList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Death Management CheckList", "Application Configuration > Admission > Death Management CheckList",
                "Read the existing checklist items; Add; enter a new Code + Remark (not in the table); Submit; verify the success toast. SAVES A REAL CHECKLIST ITEM.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.DeathManagementCheckList dmc =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.DeathManagementCheckList(page);

        boolean on = dmc.navigateViaMenu();
        step(page, "Open Death Management CheckList screen", "Click Application Configuration -> Death Management CheckList", "The Death Management CheckList list is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Death Management CheckList not reached"); return; }

        List<String[]> rows = dmc.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the checklist items already in the table", "Read the Death Management CheckList table (all pages)", "The existing codes and remarks are known",
                haveList ? rows.size() + " item(s) exist (pager: \"" + dmc.pagerText() + "\")" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing checklist items could not be read"); return; }

        boolean opened = dmc.clickAdd();
        step(page, "Click Add", "Click Add", "The Death Management CheckList form opens", opened ? "Form opened (" + page.url() + ")" : "Problem — " + dmc.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Add: " + dmc.problems); return; }

        String toast = "";
        boolean ok = false;
        String code = "", remark = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            String[] pick = dmc.pickNew(rows, attempt);
            code = pick[0];
            remark = pick[1];
            boolean codeOk = dmc.enterCode(code);
            if (attempt == 0) step(page, "Enter code", "Enter a Code that is not in the table (" + code + ")", "The code is accepted",
                    codeOk ? "Code \"" + code + "\" entered" : "Problem — " + dmc.problems, codeOk ? "PASS" : "FAIL");
            if (!codeOk) { if (attempt != 0) step(page, "Enter code (retry)", "Enter the Code " + code, "The code is accepted", "Problem — " + dmc.problems, "FAIL"); addSummary("Result", "FAILED — code: " + dmc.problems); return; }
            boolean remarkOk = dmc.enterRemark(remark);
            if (attempt == 0) step(page, "Enter remark", "Enter a suitable, unique Remark that is not in the table (" + remark + ")", "The remark is accepted",
                    remarkOk ? "Remark \"" + remark + "\" entered" : "Problem — " + dmc.problems, remarkOk ? "PASS" : "FAIL");
            if (!remarkOk) { if (attempt != 0) step(page, "Enter remark (retry)", "Enter the Remark " + remark, "The remark is accepted", "Problem — " + dmc.problems, "FAIL"); addSummary("Result", "FAILED — remark: " + dmc.problems); return; }

            toast = dmc.submitAndGetToast();
            ok = dmc.ok() && dmc.saveSucceeded();
            if (!ok && dmc.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + code + " / " + remark + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The checklist item is submitted", dmc.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + dmc.problems,
                dmc.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared"
                                     : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : dmc.searchByCode(code)) if (r[0].equalsIgnoreCase(code) && r[1].equalsIgnoreCase(remark)) listed = r[0] + " = " + r[1] + " (status " + r[2] + ")";
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Remark appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing items before", String.valueOf(rows.size()));
        addSummary("Code / Remark added", code + " / " + remark);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
