package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Image Management</b>: Add, enter Code, Description, Image Category, the image and an icon,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class ImageManagement extends MasterSaveFlow {

    public ImageManagement() { super("ApplicationConfig_Nursing_ImageManagement"); }

    public static void main(String[] args) {
        ImageManagement t = new ImageManagement();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Image Management", "Application Configuration > Nursing > Image Management",
                "Enter Code, Description, Image Category, the image and an icon, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ImageManagement screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.ImageManagement(page);
        if (!open(screen, "Nursing", "Image Management")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Image Category, the image and an icon", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
