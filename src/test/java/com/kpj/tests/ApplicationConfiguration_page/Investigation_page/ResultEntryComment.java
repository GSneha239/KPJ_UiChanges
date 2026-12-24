package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Result Entry Comment</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ResultEntryComment extends MasterSaveFlow {

    public ResultEntryComment() { super("ApplicationConfig_Investigation_ResultEntryComment"); }

    public static void main(String[] args) {
        ResultEntryComment t = new ResultEntryComment();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Result Entry Comment", "Application Configuration > Investigation > Result Entry Comment",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.ResultEntryComment screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.ResultEntryComment(page);
        if (!open(screen, "Investigation", "Result Entry Comment")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
