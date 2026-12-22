package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Vitals Details (/nursing/vitals-details) on the redesigned UI: load a patient, enter the mandatory vitals, Save. */
public class VitalsDetailsUiTest extends IpUiBase {

    public VitalsDetailsUiTest() { super("NursingStation_VitalsDetails", "Vitals Details", "/nursing/vitals-details"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Vitals Details, load a patient by MRN, tick the mandatory vitals, enter values and remarks, pick Taken By, Save. REAL vital signs are recorded."; }

    private Locator vital(String label) { return page.locator("main input[aria-label='" + label + "']").first(); }

    @Override
    protected void screen() {
        dumpForm("vitals");
        String[] candidates = {System.getProperty("vd.mrn", "1100338847"), "ED000144", "ED000182"};
        String mrn = "";
        for (String c : candidates) {
            Locator box = page.locator("#vd-mrn");
            box.click();
            box.press("Control+a");
            box.pressSequentially(c);
            box.locator("xpath=following::button[1]").click();
            page.waitForTimeout(4000);
            if (page.locator("body").innerText().replaceAll("\\s+", " ").contains("MRN: " + c) || page.locator("body").innerText().replaceAll("\\s+", " ").contains("MRN : " + c)) { mrn = c; break; }
            String m = said();
            if (!m.isEmpty()) System.out.println("MRN " + c + ": " + m);
        }
        String all = page.locator("main").innerText().replaceAll("\\s+", " ");
        int at = all.indexOf("Name :");
        check("Enter MRN & search", "Type the MRN and click the MRN search icon", "The patient is loaded and the vitals list is shown",
                mrn.isEmpty() ? "No MRN loaded a patient. " + said() : "Loaded MRN " + mrn + (at >= 0 ? " - " + all.substring(at, Math.min(all.length(), at + 90)) : ""), !mrn.isEmpty());
        if (mrn.isEmpty()) return;
        String listBefore = page.locator("main").innerText().replaceAll("\\s+", " ");
        java.util.regex.Matcher m0 = java.util.regex.Pattern.compile("List of Vital Details (\\d+)").matcher(listBefore);
        int before = m0.find() ? Integer.parseInt(m0.group(1)) : -1;

        String[][] vitals = {{"Systolic BP", "120"}, {"Diastolic BP", "80"}, {"Pulse (Heart Rate)", "75"}, {"Body Temperature", "36.8"},
                {"Respiration Rate", "16"}, {"Height", "170"}, {"Weight", "70"}};
        StringBuilder done = new StringBuilder();
        boolean ticked = true;
        for (String[] v : vitals) {
            Locator num = vital(v[0]);
            if (num.count() == 0) { ticked = false; done.append(v[0]).append("=(missing) "); continue; }
            num.scrollIntoViewIfNeeded();
            Locator tick = num.locator("xpath=preceding::input[@type='checkbox'][1]");
            if (!tick.isChecked()) tick.check();
            num.click();
            num.press("Control+a");
            num.pressSequentially(v[1]);
            Locator rem = num.locator("xpath=following::input[@type='text'][1]");
            rem.click();
            rem.press("Control+a");
            rem.pressSequentially("Automated test reading");
            rem.press("Tab");
            boolean ok = tick.isChecked() && num.inputValue().equals(v[1]);
            ticked &= ok;
            done.append(v[0]).append('=').append(num.inputValue()).append(ok ? "" : "(NOT kept)").append(" | ");
        }
        check("Tick vitals, enter values and remarks", "Tick Select on the mandatory vitals (Systolic, Diastolic, Pulse, Temperature, Respiration, Height, Weight), enter a realistic value and a remark on each",
                "Every chosen row is selected with its value and remark", done.toString(), ticked);

        String takenBy = pick("vd-tb");
        String time = page.locator("#vd-t").inputValue(), date = page.locator("#vd-d").inputValue();
        check("Select Taken By", "Choose Taken By (Date and Time are already filled)", "Taken By is selected", "Taken By=" + takenBy + " | Date=" + date + " | Time=" + time, !takenBy.isEmpty());

        StringBuilder net = new StringBuilder();
        page.onResponse(r -> {
            if (r.request().method().equals("GET") && r.status() < 400) return;
            String body = "";
            try { body = r.text(); } catch (Exception ignore) { }
            net.append(r.request().method()).append(' ').append(r.url().replaceFirst("https?://[^/]+", "")).append(" -> ").append(r.status()).append(' ')
                    .append(body.replaceAll("\\s+", " ").substring(0, Math.min(160, body.replaceAll("\\s+", " ").length()))).append(" ; ");
        });
        page.locator("button:text-is('Save'):visible").last().click();
        String toast = "";
        for (int i = 0; i < 12 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
        String tl = toast.toLowerCase();
        boolean ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("added")) && !tl.contains("error");
        check("Click Save & success message", "Click Save", "A success message appears",
                toast.isEmpty() ? "No message within 18 s" : ok ? toast : "Save not confirmed - the screen answered: \"" + toast + "\". Server calls: " + (net.length() == 0 ? "none seen" : net), ok);
        page.waitForTimeout(2500);
        String list = page.locator("main").innerText().replaceAll("\\s+", " ");
        java.util.regex.Matcher m1 = java.util.regex.Pattern.compile("List of Vital Details (\\d+)").matcher(list);
        int after = m1.find() ? Integer.parseInt(m1.group(1)) : -1;
        check("New reading listed", "Read the 'List of Vital Details' count after Save", "The saved reading appears in the list",
                "List count before=" + before + ", after=" + after, ok && after > before);
        addSummary("Patient", mrn);
        addSummary("Taken By", takenBy);
        addSummary("Result", ok ? toast : "Not confirmed");
    }
}
