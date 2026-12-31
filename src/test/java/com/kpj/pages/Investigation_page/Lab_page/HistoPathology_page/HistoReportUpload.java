package com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FilePayload;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

/** Histo Report Upload: attaches the finished report file to a histology test. */
public class HistoReportUpload extends HistoScreen {

    public HistoReportUpload(Page page) { super(page, "Histo Report Upload", "/investigation/histo/report-upload/histo"); }

    /** 1 year, all patient types and the histology sub group. */
    public String enterFilter(String where) {
        fresh();
        String dates = lastYear("ruFrom", "ruTo") + ", " + wholeDay("ruFromT", "ruToT");
        box("All", true);
        box(where, true);
        return dates + ", Patient Type All, " + where + ", Sub Group " + pickIn("ruSub", SUB_GROUP, "Sub Group");
    }

    public String fileName() { return "histo-report-" + stamp + ".png"; }

    public String fillUpload() {
        fresh();
        String date = enterDate("ruUpDate", now(), "Sample Upload Date");
        enter("ruUpTime", "10:00", "Time");
        try { page.locator("#ruFile").setInputFiles(new FilePayload(fileName(), "image/png", reportFile())); page.waitForTimeout(700); }
        catch (Exception e) { problems.add("the file could not be attached"); }
        enter("ruNote", "Test note " + stamp, "Note/Suggestions");
        enter("ruRem", "Test remark " + stamp, "Remarks");
        boolean outside = page.locator("#ruBill").isEnabled(); // only for a test done by an outside laboratory
        if (outside) { enter("ruBill", "BN" + stamp, "Bill No / Consignment Note No"); enter("ruAgent", "Test agent", "Sample Collection Agent"); }
        return "Sample Upload Date " + date + ", Time 10:00, file " + fileName() + ", Note, Remarks" + (outside ? ", Bill No BN" + stamp + ", Sample Collection Agent" : "") + ". Uploaded by " + value("ruBy");
    }

    /** A small picture made for this test, without any patient details. */
    private byte[] reportFile() throws java.io.IOException {
        BufferedImage image = new BufferedImage(640, 240, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 640, 240);
        g.setColor(Color.BLACK);
        g.setFont(g.getFont().deriveFont(24f));
        g.drawString("Histo report upload test " + stamp, 30, 120);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    /** Clicks Preview on the first uploaded test; what the window shows. */
    public boolean preview() {
        fresh();
        Locator button = page.locator("main ag-grid-angular").last().locator("button[title='Preview']").first();
        if (!click(button, "Preview") || !windowOpens()) return false;
        page.waitForTimeout(1500);
        return inWindow(".viewer").count() > 0;
    }
}
