package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>File Type</b>: enter Code, Description and MRD File Discard Duration,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class FileType extends MasterSaveFlow {

    public FileType() { super("ApplicationConfig_MRD_FileType"); }

    public static void main(String[] args) {
        FileType t = new FileType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - File Type", "Application Configuration > MRD > File Type",
                "Enter Code, Description and MRD File Discard Duration, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.FileType screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.FileType(page);
        if (!open(screen, "MRD", "File Type")) return;
        if (!fillAndSubmit(screen, "Code, Description and MRD File Discard Duration", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
