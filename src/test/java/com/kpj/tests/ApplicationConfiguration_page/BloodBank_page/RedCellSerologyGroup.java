package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Red Cell Serology Group</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class RedCellSerologyGroup extends MasterSaveFlow {

    public RedCellSerologyGroup() { super("ApplicationConfig_BloodBank_RedCellSerologyGroup"); }

    public static void main(String[] args) {
        RedCellSerologyGroup t = new RedCellSerologyGroup();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Red Cell Serology Group", "Application Configuration > Blood Bank > Red Cell Serology Group",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.RedCellSerologyGroup screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.RedCellSerologyGroup(page);
        if (!open(screen, "Blood Bank", "Red Cell Serology Group")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
