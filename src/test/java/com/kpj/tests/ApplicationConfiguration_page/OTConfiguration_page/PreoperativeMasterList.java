package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>PreoperativeMasterList</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class PreoperativeMasterList extends MasterSaveFlow {

    public PreoperativeMasterList() { super("ApplicationConfiguration_OTConfiguration_PreoperativeMasterList"); }

    public static void main(String[] args) {
        PreoperativeMasterList t = new PreoperativeMasterList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - PreoperativeMasterList", "Application Configuration > OT Configuration > PreoperativeMasterList",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.PreoperativeMasterList screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.PreoperativeMasterList(page);
        if (!open(screen, "OT Configuration", "PreoperativeMasterList")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
