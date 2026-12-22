package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Intake Output Chart (/nursing/intake-output) on the redesigned UI: load a patient, enter intake and output for a shift, Save. A REAL entry is saved. */
public class IntakeOutputUiTest extends IpUiBase {

    public IntakeOutputUiTest() { super("NursingStation_IntakeOutputChart", "Intake Output Chart", "/nursing/intake-output"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open the Intake Output Chart, load a patient by MRN, choose the Morning shift, enter intake and output values with a note, Save, and check the Records list."; }

    private int records() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Records\\s+(\\d+)").matcher(page.locator("main").innerText().replaceAll("\\s+", " "));
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private void type(Locator l, String v) { l.scrollIntoViewIfNeeded(); l.click(); l.press("Control+a"); l.pressSequentially(v); l.press("Tab"); }

    @Override
    protected void screen() {
        String mrn = "";
        for (String c : new String[]{System.getProperty("io.mrn", "1100339760"), "1100338847", "ED000144"}) {
            Locator box = page.locator("#io-mrn");
            box.click(); box.press("Control+a"); box.pressSequentially(c);
            box.locator("xpath=following::button[1]").click();
            page.waitForTimeout(4500);
            String t = page.locator("main").innerText().replaceAll("\\s+", " ");
            if (t.contains("MR.No : " + c) || t.contains("MRN: " + c)) { mrn = c; break; }
            if (!said().isEmpty()) System.out.println("MRN " + c + ": " + said());
        }
        String body = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = body.indexOf("MR.No");
        int before = records();
        check("Load the patient", "Type the MRN and click the search icon", "The patient's chart loads (shift records and the chart grid)",
                mrn.isEmpty() ? "No MRN loaded. " + said() : "MRN " + mrn + " - " + (at >= 0 ? body.substring(Math.max(0, at - 20), Math.min(body.length(), at + 60)) : "") + " | Records=" + before
                        + " | chart inputs=" + page.locator("main input[type=number]").count(), !mrn.isEmpty() && page.locator("main input[type=number]").count() > 0);
        if (mrn.isEmpty()) return;

        // the shift heading is an Expand / Collapse toggle (a click HIDES its rows), so it is left alone: the Morning rows are open by default
        Locator first = page.locator("main input[type=number][aria-label='Oral/Ng 07:00:00']").first();
        pass("Morning shift rows", "Look at the Morning shift (07:00 - 13:59) rows, open by default", "The 07:00 cells can be typed into", "Cell visible=" + first.isVisible() + " enabled=" + first.isEnabled());

        String[][] cells = {{"Oral/Ng 07:00:00", "100"}, {"IV/SC 07:00:00", "50"}, {"Oral Fluids 07:00:00", "150"}, {"Urine 07:00:00", "120"}};
        StringBuilder done = new StringBuilder();
        boolean all = true;
        for (String[] c : cells) {
            Locator n = page.locator("main input[type=number][aria-label='" + c[0] + "']").first();
            if (n.count() == 0) { all = false; done.append(c[0]).append("=(missing) | "); continue; }
            type(n, c[1]);
            Locator note = n.locator("xpath=following::input[1]");
            type(note, "Auto note");
            boolean ok = n.inputValue().equals(c[1]);
            all &= ok;
            done.append(c[0]).append('=').append(n.inputValue()).append(ok ? "" : "(NOT kept)").append(" | ");
        }
        check("Enter intake and output", "Type values and a note in the Oral/Ng, IV/SC, Oral Fluids (intake) and Urine (output) cells of 07:00", "The cells hold the values", done.toString(), all);

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String b0 = "";
            try { b0 = r.text(); } catch (Exception ignore) { }
            String b = b0.replaceAll("\\s+", " ");
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ').append(b.substring(0, Math.min(160, b.length()))).append(" ; ");
        });
        page.locator("button:text-is('Save'):visible").first().click();
        String toast = "";
        for (int i = 0; i < 10 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
        String tl = toast.toLowerCase();
        boolean ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error");
        check("Click Save", "Click Save", "A success message appears",
                toast.isEmpty() ? "No message within 15 s. Server calls: " + (net.length() == 0 ? "none seen" : net) : ok ? toast : "Save not confirmed - the screen answered: \"" + toast + "\". Server calls: " + (net.length() == 0 ? "none seen" : net), ok);
        page.waitForTimeout(2500);
        int after = records();
        String sum = page.locator("main").innerText().replaceAll("\\s+", " ");
        int ri = sum.indexOf("SR. NO.");
        check("Record listed", "Read the Records count and list after Save", "The new chart record appears", "Records before=" + before + ", after=" + after + (ri >= 0 ? " | " + sum.substring(ri, Math.min(sum.length(), ri + 200)) : ""), ok && after > before);
        addSummary("Patient", mrn);
        addSummary("Result", ok ? toast : "Not confirmed");
    }
}
