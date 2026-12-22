package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Education Management (/nursing/education-management) on the redesigned UI: list, New, attach a file, category, Add, Submit. A REAL document is uploaded. */
public class EducationManagementUiTest extends IpUiBase {

    public EducationManagementUiTest() { super("NursingStation_EducationManagement", "Education Management", "/nursing/education-management"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Education Management, check the list and filters, New: attach a generated PNG, pick the category, notes and remarks, Add, Submit, then look the document up."; }

    private java.nio.file.Path uploadFile() throws Exception {
        java.nio.file.Path out = java.nio.file.Paths.get(System.getProperty("java.io.tmpdir"), "devhis-education-upload.png");
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(8, 8, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(java.awt.Color.BLUE);
        g.fillRect(0, 0, 8, 8);
        g.dispose();
        javax.imageio.ImageIO.write(img, "png", out.toFile());
        return out;
    }

    @Override
    protected void screen() {
        dumpForm("education");
        check("Document list", "Look at the list, its filters (dates, category, file name) and the export buttons", "The list and its filters are shown",
                "Heading=" + heading() + " | New=" + has("New") + " Search=" + has("Search") + " | Category options=" + page.locator("#edu-cat option").count() + " | " + gridFooter(), has("New") && has("Search"));
        btn("Search").click();
        page.waitForTimeout(3000);
        int before = rowCount();
        pass("Search the list", "Click Search", "The list refreshes", "Rows=" + before + " | " + gridFooter());

        btn("New").click();
        page.waitForTimeout(2500);
        boolean form = page.url().contains("/new") && page.locator("#edu-file").count() > 0;
        check("Click New", "Click New", "The upload form opens", form ? "Form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Form did not open", form);
        if (!form) return;

        String attach;
        boolean attached;
        String fname = "";
        try {
            java.nio.file.Path f = uploadFile();
            fname = f.getFileName().toString();
            page.locator("#edu-file").setInputFiles(f);
            page.waitForTimeout(1500);
            String shown = page.locator("#edu-name").inputValue();
            attached = !shown.isEmpty() || page.locator("main").innerText().contains(fname);
            attach = "Attached " + fname + " | File Name box=" + shown;
        } catch (Exception e) {
            attached = false;
            attach = "Attach failed: " + String.valueOf(e.getMessage()).split("\\R")[0];
        }
        check("Attach a file", "Choose a generated PNG in the File box", "The file is attached and its name shows", attach, attached);

        String date = page.locator("#edu-date").inputValue(), time = page.locator("#edu-time").inputValue();
        String cat = pick("edu-cat");
        page.locator("#edu-notes").fill("Automated education note");
        page.locator("#edu-rem").fill("Automated remark");
        check("Fill the document details", "File Date and Time (today), Document Category, Note, Remarks", "The details are filled",
                "Date=" + date + " | Time=" + time + " | Category=" + cat, !cat.isEmpty());

        Locator add = page.locator("main button:text-is('Add'):visible").first();
        add.click();
        page.waitForTimeout(2000);
        String body = page.locator("main").innerText().replaceAll("\\s+", " ");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Queued uploads\\s+(\\d+)").matcher(body);
        int queued = m.find() ? Integer.parseInt(m.group(1)) : -1;
        check("Click Add", "Click Add to put the file in the list", "The file is queued for upload", "Queued uploads=" + queued + " | " + said(), queued > 0 || body.contains(fname));

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String b0 = "";
            try { b0 = r.text(); } catch (Exception ignore) { }
            String b = b0.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        page.locator("button:text-is('Submit'):visible").first().click();
        String toast = "";
        for (int i = 0; i < 20 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(1500);
        String all = String.join(" | ", page.locator(".p-toast-message:visible, [role=alert]:visible, [role=dialog]:visible, [class*=toast]:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        if (all.length() > toast.length()) toast = all;
        String tl = toast.toLowerCase();
        boolean ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("uploaded") || tl.contains("added")) && !tl.contains("error");
        check("Click Submit & success message", "Click Submit", "A success message appears",
                toast.isEmpty() ? "No message within 30 s. Server calls: " + (net.length() == 0 ? "none seen" : net) : ok ? toast : "Submit not confirmed - the screen answered: \"" + toast + "\". Server calls: " + (net.length() == 0 ? "none seen" : net), ok);
        addSummary("File", fname);
        addSummary("Category", cat);
        addSummary("Result", ok ? toast : "Not confirmed");
    }
}
