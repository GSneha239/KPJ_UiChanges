package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Image Management</b> in the redesigned nHIS UI. */
public class ImageManagement extends NursingScreen {

    public ImageManagement(Page page) { super(page, "Image Management", "/nursing/config/image-management"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IM", "Lung Diagram");
        type("im-code", lastCode, "Code");
        type("im-desc", lastRemark, "Description");
        choose("im-cat", "LUNGS", "Image Category");
        type("im-name", lastRemark, "Image Name");
        upload("im-file", "Image");
        if (!lineListed("Lung icon")) {
            type("im-iname", "Lung icon", "Icon Name");
            upload("im-ifile", "Icon Image");
            addLine("Lung icon", "the icon");
        }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Image Category = LUNGS, Image and Icon uploaded";
    }

    /** Uploads a small picture drawn here, so no file of the user is sent. */
    private void upload(String id, String what) {
        try {
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(120, 120, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = picture.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, 120, 120);
            g.setColor(java.awt.Color.PINK);
            g.fillOval(15, 20, 40, 80);
            g.fillOval(65, 20, 40, 80);
            g.dispose();
            java.io.ByteArrayOutputStream png = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(picture, "png", png);
            page.locator("#" + id).setInputFiles(new com.microsoft.playwright.options.FilePayload("lungs.png", "image/png", png.toByteArray()));
            page.waitForTimeout(1500);
        } catch (Exception e) { problems.add(what + " could not be uploaded"); }
    }

    /** The form stays open after a save, so the list is opened with Back. */
    @Override
    public String findSavedRow() {
        for (int i = 0; i < 16 && !onScreen(); i++) page.waitForTimeout(250);
        if (!onScreen()) {
            try { button("Back").click(new Locator.ClickOptions().setTimeout(8000)); }
            catch (Exception e) { return ""; }
        }
        return super.findSavedRow();
    }
}
