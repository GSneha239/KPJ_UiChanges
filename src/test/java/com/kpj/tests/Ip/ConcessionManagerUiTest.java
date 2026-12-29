package com.kpj.tests.Ip;

import com.kpj.pages.newui.ConcessionManagerPage;
import com.kpj.pages.newui.ConcessionManagerPage.Concession;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.RequestOptions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Concession Manager List on the new UI, from the user's recorded steps (2026-12-29): From date, Search,
 * Attachment, Print; also Search by MRN and Print all. Approve is never clicked.
 * <p>The attached file is made on the machine that runs the test (its temp folder); to use your own: -Dcm.file=&lt;path&gt;.</p>
 */
public class ConcessionManagerUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("cm.from", "05/01/2026");

    public ConcessionManagerUiTest() { super("Billing_ConcessionManager", "Concession Manager List", "/billing/concession-manager", "Concession"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    /** -Dcm.file if given, else a small PNG created in this machine's temp folder. */
    private static Path attachment() {
        String own = System.getProperty("cm.file", "");
        if (!own.isEmpty()) {
            if (!Files.isRegularFile(Path.of(own))) throw new IllegalArgumentException("-Dcm.file does not exist: " + own);
            return Path.of(own);
        }
        try {
            Path file = Files.createTempDirectory("concession").resolve("concession-" + System.currentTimeMillis() % 1_000_000 + ".png");
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(320, 120, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, 320, 120);
            g.setColor(java.awt.Color.BLACK);
            g.drawString("Concession test attachment", 20, 60);
            g.dispose();
            javax.imageio.ImageIO.write(img, "png", file.toFile());
            file.toFile().deleteOnExit();
            return file;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    @Override
    protected void screen() {
        List<String> serverErrors = new ArrayList<>();
        page.context().onResponse(r -> { if (r.status() >= 400 && (r.url().contains("/api/") || r.url().contains("Report"))) serverErrors.add(r.status() + " " + r.url().replaceAll("https?://", "").replaceAll("\\?.*", "")); });
        ConcessionManagerPage cm = new ConcessionManagerPage(page);
        check("Screen sections", "Read the screen", "Filters, list, Add, Print all and Search", headers(), List.of("Add", "Print all", "Search").stream().allMatch(b -> page.locator("main button:has-text('" + b + "')").count() > 0)
                        && page.locator("main").innerText().contains("Concession reason"));

        String from = cm.fromDate(FROM);
        cm.search();
        List<Concession> rows = cm.rows();
        check("Search", "From date " + FROM + ", Search", "Concessions are listed", "From " + from + "; " + rows.size() + " row(s): " + rows.stream().map(r -> r.bill() + " / " + r.number()).toList(), from.equals(FROM) && !rows.isEmpty());
        if (rows.isEmpty()) return;
        Concession c = rows.stream().filter(r -> r.patient().matches("(?i).*(test|auto|\\bts ).*")).findFirst().orElse(rows.get(0));

        section("Attachment", () -> attach(cm, c, serverErrors));
        section("Print", () -> report("Print", "Click Print on " + c.number(), cm.print(c.row()), List.of(c.bill())));
        section("Print all", () -> report("Print all", "Click Print all", cm.printAll(), rows.stream().map(Concession::bill).distinct().toList()));
        section("Search by MRN", () -> {
            cm.mrn(c.mrn());
            cm.search();
            List<String> mrns = cm.rows().stream().map(Concession::mrn).toList();
            check("Search by MRN", "MRN " + c.mrn() + ", Search", "Only this patient's concessions", mrns.toString(), !mrns.isEmpty() && mrns.stream().allMatch(c.mrn()::equals));
        });
        addSummary("Concession used", c.number() + " (bill " + c.bill() + ", MRN " + c.mrn() + ")");
        addSummary("Server errors", serverErrors.isEmpty() ? "none" : serverErrors.toString());
        addSummary("Not clicked", "Approve");
    }

    private void attach(ConcessionManagerPage cm, Concession c, List<String> serverErrors) {
        String text = cm.openAttachment(c.row());
        check("Open Attachment", "Click Attachment on " + c.number(), "Document Details opens", text, text.contains("Document list"));
        Path file = attachment();
        String name = file.getFileName().toString();
        text = cm.addFile(file);
        check("Add a file", "Choose " + name + " from this computer, Add", "The file is in the document list", text, text.contains(name));
        int before = serverErrors.size();
        String m = cm.saveAttachment();
        String low = m.toLowerCase();
        check("Save the attachment", "Click Save", "A success toast message is shown", shown(m) + (serverErrors.size() > before ? "; server: " + serverErrors.subList(before, serverErrors.size()) : ""),
                low.matches("(?s).*(success|saved|uploaded).*") && !low.matches("(?s).*(error|fail|not ).*"));
        cm.closeAttachment();
        text = cm.openAttachment(c.row());
        check("Verify the attachment is kept", "Open Attachment again", name + " is listed", text, text.contains(name));
        cm.closeAttachment();
    }

    /**
     * The report tab must hold a PDF naming every bill of {@code bills}. The browser's PDF viewer has no readable text,
     * so the tab's address is fetched again and the file itself is read.
     */
    private void report(String title, String did, Page tab, List<String> bills) {
        String actual;
        boolean ok = false;
        try {
            APIResponse r = page.context().request().get(tab.url(), RequestOptions.create().setTimeout(90000).setIgnoreHTTPSErrors(true));
            byte[] body = r.body();
            actual = tab.url().replaceAll("\\?.*", "") + " -> HTTP " + r.status() + "; ";
            if (body.length > 4 && new String(body, 0, 4).equals("%PDF")) {
                String text = pdfText(body).replaceAll("\\s+", "");
                List<String> missing = bills.stream().filter(n -> !text.contains(n)).toList();
                ok = r.ok() && missing.isEmpty();
                actual += "PDF; " + (missing.isEmpty() ? "all " + bills.size() + " bill(s) found" : "missing " + missing);
            } else {
                String text = new String(body).replaceAll("(?s)<(script|style).*?</\\1>|<[^>]+>", " ").replaceAll("\\s+", " ").trim();
                actual += "no PDF; page shows: " + text.substring(0, Math.min(220, text.length()));
            }
        } catch (Exception e) { actual = tab.url().replaceAll("\\?.*", "") + ": " + String.valueOf(e.getMessage()).replaceAll("\\s+", " "); }
        step(tab, title, did, "The concession report opens as a PDF with " + bills, actual, ok ? "PASS" : "FAIL");
        if (tab != page) { tab.close(); page.bringToFront(); }
    }

    private static String pdfText(byte[] pdf) throws java.io.IOException {
        try (var doc = org.apache.pdfbox.pdmodel.PDDocument.load(pdf)) { return new org.apache.pdfbox.text.PDFTextStripper().getText(doc); }
    }
}
