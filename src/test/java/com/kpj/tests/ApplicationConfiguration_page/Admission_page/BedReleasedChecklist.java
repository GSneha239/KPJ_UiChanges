package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named BedReleasedChecklist — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Bed Released CheckList</b>.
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
public class BedReleasedChecklist extends DevHisBase {

    public BedReleasedChecklist() { super("ApplicationConfig_Admission_Bed Release Check List"); }

    public static void main(String[] args) {
        BedReleasedChecklist t = new BedReleasedChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Bed Release Check List", "Application Configuration > Admission > Bed Released CheckList",
                "Read the existing checklist items; Add; enter a new Code + Remark (not in the table); Submit; verify the success toast. SAVES A REAL CHECKLIST ITEM.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.BedReleasedChecklist brc =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.BedReleasedChecklist(page);

        boolean on = brc.navigateViaMenu();
        step(page, "Open Bed Released CheckList screen", "Click Application Configuration -> Bed Released CheckList", "The Bed Released CheckList list is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Bed Released CheckList not reached"); return; }

        List<String[]> rows = brc.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the checklist items already in the table", "Read the Bed Released CheckList table (all pages)", "The existing codes and remarks are known",
                haveList ? rows.size() + " item(s) exist (pager: \"" + brc.pagerText() + "\")" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing checklist items could not be read"); return; }

        boolean opened = brc.clickAdd();
        step(page, "Click Add", "Click Add", "The Bed Released CheckList form opens", opened ? "Form opened (" + page.url() + ")" : "Problem — " + brc.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Add: " + brc.problems); return; }

        String toast = "";
        boolean ok = false;
        String code = "", remark = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            String[] pick = brc.pickNew(rows, attempt);
            code = pick[0];
            remark = pick[1];
            boolean codeOk = brc.enterCode(code);
            if (attempt == 0) step(page, "Enter code", "Enter a Code that is not in the table (" + code + ")", "The code is accepted",
                    codeOk ? "Code \"" + code + "\" entered" : "Problem — " + brc.problems, codeOk ? "PASS" : "FAIL");
            if (!codeOk) { if (attempt != 0) step(page, "Enter code (retry)", "Enter the Code " + code, "The code is accepted", "Problem — " + brc.problems, "FAIL"); addSummary("Result", "FAILED — code: " + brc.problems); return; }
            boolean remarkOk = brc.enterRemark(remark);
            if (attempt == 0) step(page, "Enter remark", "Enter a suitable, unique Remark that is not in the table (" + remark + ")", "The remark is accepted",
                    remarkOk ? "Remark \"" + remark + "\" entered" : "Problem — " + brc.problems, remarkOk ? "PASS" : "FAIL");
            if (!remarkOk) { if (attempt != 0) step(page, "Enter remark (retry)", "Enter the Remark " + remark, "The remark is accepted", "Problem — " + brc.problems, "FAIL"); addSummary("Result", "FAILED — remark: " + brc.problems); return; }

            toast = brc.submitAndGetToast();
            ok = brc.ok() && brc.saveSucceeded();
            if (!ok && brc.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + code + " / " + remark + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The checklist item is submitted", brc.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + brc.problems,
                brc.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared"
                                     : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : brc.searchByCode(code)) if (r[0].equalsIgnoreCase(code) && r[1].equalsIgnoreCase(remark)) listed = r[0] + " = " + r[1] + " (status " + r[2] + ")";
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
