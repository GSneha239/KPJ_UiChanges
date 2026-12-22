package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > File Linking (/nursing/file-linking) on the redesigned UI: load a patient by MRN, add a file, Submit. */
public class FileLinkingUiTest extends IpUiBase {

    public FileLinkingUiTest() { super("NursingStation_FileLinking", "File Linking", "/nursing/file-linking"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open File Linking, load a patient by MRN, fill the file details, attach a file, Add, Submit; wait for the success message and the list row."; }

    private java.nio.file.Path attachFile() throws Exception {
        java.nio.file.Path out = java.nio.file.Paths.get(System.getProperty("java.io.tmpdir"), "devhis-filelinking-upload.png");
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(8, 8, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(java.awt.Color.GREEN);
        g.fillRect(0, 0, 8, 8);
        g.dispose();
        javax.imageio.ImageIO.write(img, "png", out.toFile());
        return out;
    }

    @Override
    protected void screen() {
        dumpForm("file-linking");
        // The MRN box has no id on the new screen: it is the first text box in the page body
        Locator mrnBox = page.locator("input[placeholder='MRN']").first();
        String[] candidates = {"1100338847", "1100338846", "100000273", "100000025", "100000034"};
        String mrn = "";
        for (String c : candidates) {
            mrnBox.click();
            mrnBox.press("Control+a");
            mrnBox.pressSequentially(c);
            // the search button sits right after the box
            mrnBox.locator("xpath=following::button[1]").click();
            page.waitForTimeout(4000);
            if (page.locator("body").innerText().replaceAll("\\s+", " ").contains("MRN " + c)) { mrn = c; break; }
            String m = said();
            if (!m.isEmpty()) System.out.println("MRN " + c + ": " + m);
        }
        String header = page.locator("body").innerText().replaceAll("\\s+", " ");
        int at = header.indexOf("Name :");
        check("Enter MRN", "Type the MRN and click the search button", "The patient is loaded by MRN",
                mrn.isEmpty() ? "No MRN loaded a patient. " + said() : "Loaded MRN " + mrn + (at >= 0 ? " - " + header.substring(at, Math.min(header.length(), at + 90)) : ""), !mrn.isEmpty());
        if (mrn.isEmpty()) return;

        int before = rowCount();
        String attach;
        boolean attached;
        try {
            java.nio.file.Path f = attachFile();
            page.locator("input[type=file]").first().setInputFiles(f);
            page.waitForTimeout(1500);
            String scan = String.join(" | ", page.locator("input[readonly]").evaluateAll("els => els.map(e=>e.value)").toString());
            attached = page.locator("body").innerText().contains(f.getFileName().toString()) || scan.contains("devhis");
            attach = "Attached " + f.getFileName() + "; page shows: " + (attached ? "the file name" : "no file name");
        } catch (Exception e) {
            attached = false;
            attach = "Attach failed: " + String.valueOf(e.getMessage()).split("\\R")[0];
        }
        check("Attach file", "Choose a generated PNG with Browse", "The file is attached", attach, attached);

        Locator name = page.locator("input:not([placeholder='MRN']):not([readonly]):not([type=radio]):not([type=checkbox]):not([type=file]):not([type=hidden])").last();
        String fname = "Automation file " + System.currentTimeMillis() % 100000;
        name.click();
        name.press("Control+a");
        name.pressSequentially(fname);
        name.press("Tab");
        Locator cat = page.locator("select").last();
        cat.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1));
        String category = String.valueOf(cat.evaluate("e => e.selectedOptions[0].text"));
        Locator notes = page.locator("textarea");
        notes.first().fill("Automation note");
        notes.last().fill("Automation remark");
        String date = page.locator("input[readonly]").first().inputValue(), time = page.locator("input[readonly]").nth(1).inputValue();
        check("Fill file details", "File Received Date/Time (already today), File Name, File Category, notes and remarks", "The mandatory fields are filled",
                "Date=" + date + " | Time=" + time + " | File Name=" + fname + " | Category=" + category, !category.equals("Select"));

        page.locator("button:text-is('Add'):visible").last().click();
        page.waitForTimeout(2500);
        int rows = rowCount();
        check("Click Add", "Click Add", "The file entry is added to the list", rows + " row(s) in the list (before " + before + ") " + said() + " | " + page.locator("body").innerText().replaceAll("\\s+", " ").replaceFirst(".*(Files \\d+ Confidential \\d+ Locked \\d+).*", "$1"), rows > before || page.locator("body").innerText().contains(fname));

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String body = "";
            try { body = r.text(); } catch (Exception ignore) { }
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(body.replaceAll("\\s+", " ").substring(0, Math.min(220, body.replaceAll("\\s+", " ").length()))).append(" ## ");
        });
        page.locator("button:text-is('Submit'):visible").last().click();
        String toast = "";
        for (int i = 0; i < 20 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(1500);
        // the toast title can be just "Error": read every message and popup body so the reason is in the report
        String all = String.join(" | ", page.locator(".p-toast-message:visible, [role=alert]:visible, [role=dialog]:visible, [class*=toast]:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        if (all.length() > toast.length()) toast = all;
        String tl = toast.toLowerCase();
        boolean ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("linked") || tl.contains("uploaded") || tl.contains("added")) && !tl.contains("error");
        check("Click Submit & success message", "Click Submit; wait for the message", "A success message appears",
                toast.isEmpty() ? "No message within 30 s" : ok ? toast : "Submit not confirmed - the screen answered: \"" + toast + "\". The server call: " + (net.length() == 0 ? "none seen" : net.toString().replaceAll(" ## $", "")), ok);
        addSummary("Patient", mrn);
        addSummary("File Name", fname);
        addSummary("File Category", category);
        addSummary("Result", ok ? toast : "Not confirmed");
    }
}
