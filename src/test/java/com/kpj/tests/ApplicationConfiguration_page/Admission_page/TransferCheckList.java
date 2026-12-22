package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named TransferCheckList — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Transfer CheckList</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Remark rows.</li>
 *   <li>Click <b>Add</b>; enter a new, unique <b>Code</b> + <b>Remark</b>; click <b>Submit</b>.</li>
 *   <li>Verify the success toast, and that the new item now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused remark is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL CHECKLIST ITEM into the master on every run; it stays (it can only be made
 * inactive, which this test does not do).</p>
 */
public class TransferCheckList extends DevHisBase {

    public TransferCheckList() { super("ApplicationConfiguration_Admission_TransferCheckList"); }

    public static void main(String[] args) {
        TransferCheckList t = new TransferCheckList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Transfer CheckList", "Application Configuration > Admission > Transfer CheckList",
                "Read the existing checklist items; Add; enter a new Code + Remark; Submit; verify the success toast. SAVES A REAL CHECKLIST ITEM.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.TransferCheckList ac =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.TransferCheckList(page);

        boolean on = ac.navigateViaMenu();
        step(page, "Open Transfer Checklist screen", "Click Application Configuration -> Admission -> Transfer CheckList", "The Transfer CheckList screen is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Transfer CheckList not reached"); return; }

        List<String[]> rows = ac.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the checklist items already in the table", "Read the Transfer CheckList table", "The existing codes and remarks are known",
                haveList ? rows.size() + " item(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing checklist items could not be read"); return; }

        boolean opened = ac.clickAdd();
        step(page, "Click Add", "Click Add", "The Transfer CheckList form opens",
                opened ? "Form opened (" + page.url() + ")" : "Problem — " + ac.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Add: " + ac.problems); return; }

        String toast = "";
        boolean ok = false;
        String code = "", remark = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            String[] pick = ac.pickNew(rows, attempt);
            code = pick[0];
            remark = pick[1];
            boolean codeOk = ac.enterCode(code);
            if (attempt == 0) step(page, "Enter Code + Remark", "Enter a unique Code and Remark", "Both fields are accepted",
                    codeOk ? "Code \"" + code + "\" entered" : "Problem — " + ac.problems, codeOk ? "PASS" : "FAIL");
            if (!codeOk) { addSummary("Result", "FAILED — code: " + ac.problems); return; }
            boolean remarkOk = ac.enterRemark(remark);
            if (!remarkOk) { addSummary("Result", "FAILED — remark: " + ac.problems); return; }

            toast = ac.submitAndGetToast();
            ok = ac.ok() && ac.saveSucceeded();
            if (!ok && ac.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + code + " / " + remark + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The checklist item is submitted",
                ac.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + ac.problems,
                ac.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : ac.searchByCode(code)) if (r[0].equalsIgnoreCase(code) && r[1].equalsIgnoreCase(remark)) listed = r[0] + " = " + r[1];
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
