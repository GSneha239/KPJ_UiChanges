package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Billing &gt; Payment Settlement &gt; Self on the new UI, with the bill it needs made first:
 * OPD Charges (add a service) -&gt; OPD Bill (final bill, left unpaid) -&gt; Self Payment Settlement (settle it).
 * Patient: -Dss.mrn (a test patient with an open OPD visit). -Dss.service is the service searched for.
 */
public class SelfSettlementUiTest extends IpUiBase {

    private static final String MRN = System.getProperty("ss.mrn", "1100338867");
    private static final String SERVICE = System.getProperty("ss.service", "consult");

    private String server = "";

    public SelfSettlementUiTest() { super("Billing_SelfSettlement", "Self", "/billing/self-settlement", "Payment Settlement"); }

    @Override
    protected String area() { return "Billing"; }

    /** Waits for a toast or popup after a click; toasts fade quickly, so read as soon as one shows. */
    private String answer() {
        String m = "";
        for (int i = 0; i < 60 && m.isEmpty(); i++) {
            page.waitForTimeout(500);
            m = said();
            if (m.isEmpty()) m = dialogText();
        }
        return m;
    }

    private String told(String m) {
        if (!server.isEmpty() && !good(m)) { String t = "App defect: the server refused the save: " + server; server = ""; return t; }
        return m.isEmpty() ? "No message" : m;
    }

    private static boolean good(String m) {
        String l = m.toLowerCase();
        return l.matches("(?s).*(success|saved|settled|generated).*") && !l.matches("(?s).*(error|failed|unable|not allowed).*");
    }

    private boolean load(String route, String mrnBox) {
        if (!page.url().endsWith(route)) { ui.go(route); quiet(); page.waitForTimeout(3000); }
        fill(mrnBox, MRN);
        page.locator("button[aria-label='Find patient']").click();
        page.waitForTimeout(4000);
        try { page.waitForLoadState(com.microsoft.playwright.options.LoadState.NETWORKIDLE, new Page.WaitForLoadStateOptions().setTimeout(30000)); } catch (RuntimeException ignore) { }
        page.waitForTimeout(4000);
        closeDialog();
        return page.locator("main").innerText().contains(MRN);
    }

    private int rows() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) service\\(s\\)").matcher(page.locator("main").innerText());
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private void settled() {
        page.waitForTimeout(2000);
        for (int i = 0; i < 30 && page.locator("main").innerText().contains("Loading"); i++) page.waitForTimeout(1000);
    }

    /** Gives every bill line that has no cost centre the first one in its list; returns how many were set. */
    private int costCentres() {
        int set = 0;
        for (int guard = 0; guard < 40; guard++) {
            Locator empty = page.locator(".ag-row select");
            Locator target = null;
            for (int i = 0; i < empty.count() && target == null; i++)
                if (((Number) empty.nth(i).evaluate("e => e.selectedIndex")).intValue() <= 0 && empty.nth(i).isEnabled()) target = empty.nth(i);
            if (target == null) break;
            target.selectOption(new SelectOption().setIndex(1));
            page.waitForTimeout(700);
            set++;
        }
        return set;
    }

    /** The server refuses a save with no validation time, so choose "Validated by" (this login's employee if listed). */
    private String validatedBy() {
        Locator box = page.locator("p-select:has(#ob-vby)");
        if (box.count() == 0) return "";
        box.click();
        page.waitForTimeout(1000);
        Locator mine = page.locator("li[role=option]:has-text('1301')");
        Locator o = mine.count() > 0 ? mine.first() : page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasNotText("-Select-")).first();
        if (o.count() > 0) o.click(); else page.keyboard().press("Escape");
        page.waitForTimeout(800);
        return box.locator(".p-select-label").innerText().trim();
    }

    @Override
    protected void screen() {
        page.onDialog(d -> d.dismiss());
        page.onResponse(r -> {        // the screen's toast only says "Error": keep the server's own message
            if (!r.url().contains("/api/billing/") || r.request().method().equals("GET")) return;
            try {
                java.util.regex.Matcher e = java.util.regex.Pattern.compile("\"message\":\"(Error[^\"]{0,220})").matcher(r.text());
                if (e.find()) server = e.group(1).replace("\\r\\n", " ");
            } catch (RuntimeException ignore) { }
        });

        // 1) charges
        ui.go("/billing/opd-charges"); quiet(); page.waitForTimeout(3000);
        boolean loaded = load("/billing/opd-charges", "ob-mrn");
        settled();
        int before = rows();
        check("OPD Charges: find patient", "MRN " + MRN + ", Find patient", "The patient and the OPD visit are loaded",
                loaded ? "Loaded, unbilled services: " + before : "Patient not loaded: " + said(), loaded);
        if (!loaded) return;

        Locator name = page.locator("#ob-sname");
        name.click();
        name.pressSequentially(SERVICE, new Locator.PressSequentiallyOptions().setDelay(60));
        Locator option = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasNotText("No results")).first();
        try { option.waitFor(new Locator.WaitForOptions().setTimeout(60000)); } catch (RuntimeException ignore) { }
        String service = option.count() == 0 ? "" : option.innerText().replaceAll("\\s+", " ").trim();
        if (!service.isEmpty()) { option.click(); page.waitForTimeout(3000); }
        if (page.locator("#ob-sqty").inputValue().isBlank()) fill("ob-sqty", "1");
        check("OPD Charges: choose a service", "Type '" + SERVICE + "' in Service name and pick the first", "The service is filled in",
                service.isEmpty() ? "No service offered" : service, !service.isEmpty());
        if (!service.isEmpty()) {
            btn("Add").click();
            page.waitForTimeout(4000);
            closeDialog();
            check("OPD Charges: Add", "Click Add", "A line is added to Bill details", "Lines " + before + " -> " + rows(), rows() > before);
        }
        int cc = costCentres();
        String by = validatedBy();
        Locator save = btn("Save");
        if (save.isEnabled()) {
            save.click();
            String m = answer();
            check("OPD Charges: Save", "Set cost centre on " + cc + " line(s), Validated by " + by + ", Save", "The charges are saved", told(m), good(m));
            closeDialog();
        } else check("OPD Charges: Save", "Save", "Save is available", "The Save button is disabled", false);

        // 2) final bill, left unpaid
        ui.go("/billing/opd-bill"); quiet(); page.waitForTimeout(3000);
        loaded = load("/billing/opd-bill", "ob-mrn");
        settled();
        int lines = rows();
        cc = costCentres();
        check("OPD Bill: find patient", "MRN " + MRN, "The unbilled services are listed", "Lines: " + lines + " | cost centre set on " + cc, loaded && lines > 0);
        if (lines == 0) return;
        by = validatedBy();
        btn("Save").click();
        String m = answer();
        if (m.toLowerCase().contains("are you sure")) {        // confirm saving the final bill
            dialog().locator("button:text-is('Yes')").click();
            page.waitForTimeout(1500);
            m = answer();
        }
        check("OPD Bill: generate the final bill", "Validated by " + by + ", Final, Save, Yes", "The bill is generated (payment left for settlement)", told(m),
                good(m) || m.toLowerCase().contains("payment"));
        closeDialog();
        for (Page p : page.context().pages()) if (p != page) p.close();

        // 3) settle
        ui.go("/billing/self-settlement"); quiet(); page.waitForTimeout(3000);
        page.locator("button:text-is('All')").first().click();
        fill("ss-mrn", MRN);
        search();
        settled();
        Locator row = page.locator(".ag-row:has-text('" + MRN + "')").first();
        String bill = row.count() == 0 ? "" : row.innerText().replaceAll("\\s+", " ").trim();
        check("Self: find the outstanding bill", "Patient type All, MRN " + MRN + ", Search", "The new bill is listed", bill.isEmpty() ? "No outstanding bill (none could be generated). Settle bill was not tried." : bill, !bill.isEmpty());
        if (bill.isEmpty()) return;
        page.locator(".ag-row input[type=checkbox], .ag-row input[type=radio]").first().check();
        page.waitForTimeout(2000);
        btn("Settle bill").click();
        page.waitForTimeout(5000);
        String after = answer();
        check("Self: Settle bill", "Tick the bill, click Settle bill", "The payment window opens or the bill is settled", after.isEmpty() ? "Nothing shown" : after.substring(0, Math.min(300, after.length())), !after.isEmpty());
        addSummary("Patient", MRN);
        addSummary("Service", service);
    }
}
