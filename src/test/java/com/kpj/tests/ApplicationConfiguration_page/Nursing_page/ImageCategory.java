package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Image Category</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class ImageCategory extends MasterSaveFlow {

    public ImageCategory() { super("ApplicationConfig_Nursing_ImageCategory"); }

    public static void main(String[] args) {
        ImageCategory t = new ImageCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Image Category", "Application Configuration > Nursing > Image Category",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ImageCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ImageCategory(page);
        if (!open(screen, "Nursing", "Image Category")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
