package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Tag Creation</b>: Add, enter Code and Description,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class TagCreation extends MasterSaveFlow {

    public TagCreation() { super("ApplicationConfig_Nursing_TagCreation"); }

    public static void main(String[] args) {
        TagCreation t = new TagCreation();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Tag Creation", "Application Configuration > Nursing > Tag Creation",
                "Enter Code and Description, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.TagCreation screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.TagCreation(page);
        if (!open(screen, "Nursing", "Tag Creation")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
