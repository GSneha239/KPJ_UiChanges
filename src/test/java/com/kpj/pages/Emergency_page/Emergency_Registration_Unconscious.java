package com.kpj.pages.Emergency_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Emergency &gt; <b>Emergency Registration</b> (Unconscious / unidentified patient registration).
 *
 * <p>Rewritten against the redesigned nHIS UI (confirmed live on nhistestl2.sancyberhad.com, Dec 2026):
 * the screen is now plain Angular (Ivy) with stable field {@code id}s, not AngularJS {@code ng-model} —
 * none of the old {@code angular.element(...).scope()} access works here ({@code window.angular} does not
 * exist). Fields are driven with Playwright's native {@code fill()}/{@code selectOption()}, which operate
 * at the browser-automation level and are respected by Angular's reactive forms, unlike a raw
 * {@code element.value = x} + synthetic {@code dispatchEvent} poke (confirmed live: the form's own change
 * detection reverts that back to "--Select--" immediately).</p>
 */
public class Emergency_Registration_Unconscious extends BasePage {

    public Emergency_Registration_Unconscious(Page page) { super(page); }

    // ---- navigation -------------------------------------------------------

    /** The real URL path this screen now lives at in the redesigned UI (confirmed live, Dec 2026). */
    public static final String PATH = "/emergency/registration";

    /**
     * Open the sidebar drawer, expand <b>Emergency</b> and click <b>Emergency Registration</b> (href
     * {@code /emergency/registration}) — confirmed live that this is the Unconscious form: its own
     * subtitle reads "Unconscious / unidentified patient registration".
     */
    public boolean navigateViaMenu() {
        try {
            if (page.locator("input[placeholder='Search menu']").count() == 0) {
                page.locator("button[aria-label='Toggle menu']").first().click(new Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("EmergencyRegistration.nav: could not open the menu drawer - " + e.getMessage()); }
        waitForAngular(400);
        try {
            if (page.locator("a[href='" + PATH + "']").count() == 0) {
                page.locator("button:has-text('Emergency')").first().click(new Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("EmergencyRegistration.nav: could not expand the Emergency group - " + e.getMessage()); }
        waitForAngular(400);
        try {
            page.locator("a[href='" + PATH + "']").first().click(new Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            System.out.println("EmergencyRegistration.nav: link not found - " + e.getMessage());
            return false;
        }
        try { page.waitForURL(u -> u.endsWith(PATH), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { System.out.println("EmergencyRegistration.nav: form not ready in time"); }
        waitForAngular(800);
        return onScreen();
    }

    /** On this screen — the exact URL path (not a prefix match, so the Conscious sibling cannot pass). */
    public boolean onScreen() {
        return page.url().endsWith(PATH);
    }

    // ---- registration -----------------------------------------------------

    /**
     * Pick a dropdown's first real (non-"Select"/"--Select--") option by Playwright's native
     * {@code selectOption()} — returns the chosen label, or a marker string if the field is missing or has
     * no selectable option yet (cascading lists, e.g. Doctor, populate only after Department is set).
     */
    private String pickFirstReal(String id) {
        Locator sel = page.locator("#" + id);
        if (sel.count() == 0) return "(no field)";
        java.util.List<String> labels = sel.locator("option").allTextContents();
        String chosen = null;
        for (String l : labels) {
            String norm = l == null ? "" : l.trim();
            if (!norm.isEmpty() && !norm.equalsIgnoreCase("Select") && !norm.matches("(?i)-*\\s*select\\s*-*")) { chosen = norm; break; }
        }
        if (chosen == null) return "(no options)";
        // Already on a real value (e.g. Location often has only one real option, pre-set by the app) -
        // skip selectOption() entirely: confirmed live it throws on a disabled/"current value" <option>.
        String current = sel.inputValue();
        if (current != null && !current.isEmpty() && !current.equalsIgnoreCase("0: null")) return chosen + " (kept)";
        try {
            sel.selectOption(new SelectOption().setLabel(chosen));
        } catch (Exception e) {
            return chosen + " (already set; selectOption skipped - " + e.getMessage().split("\n")[0] + ")";
        }
        return chosen;
    }

    /** Wait until {@code <select id=id>} has at least one real (non-"Select") option — cascading lists
     *  (e.g. Doctor after Department) populate asynchronously. */
    private void waitForRealOption(String id, int timeoutMs) {
        try {
            page.waitForFunction(
                    "(id) => { const e=document.getElementById(id); if(!e) return false;"
                            + " return [...e.options].some(o => { const t=(o.textContent||'').trim(); return o.value && t && !/^-*\\s*select\\s*-*$/i.test(t); }); }",
                    id, new Page.WaitForFunctionOptions().setTimeout(timeoutMs));
        } catch (Exception ignore) { System.out.println("waitForRealOption: #" + id + " had no options within " + timeoutMs + "ms"); }
    }

    /**
     * Fill the Emergency Registration (Unconscious) form: Gender, Encounter Type, Cash Counter, Location,
     * Department (then wait for Doctor's cascaded list), Doctor, Visit Type, Disaster Type — each set to
     * its first real option via Playwright's native {@code selectOption()}. First Name is left blank
     * (an unconscious patient is registered as Unknown by design — the field's own placeholder says so).
     * Returns a summary of what was chosen, for the report.
     */
    public String fillRequiredFields() {
        StringBuilder out = new StringBuilder();
        out.append("Gender=").append(pickFirstReal("er-g"));
        out.append(" | Encounter=").append(pickFirstReal("er-enc"));
        out.append(" | CashCounter=").append(pickFirstReal("er-cc"));
        out.append(" | Location=").append(pickFirstReal("er-loc"));
        out.append(" | Department=").append(pickFirstReal("er-dep"));
        waitForRealOption("er-doc", 10000);
        out.append(" | Doctor=").append(pickFirstReal("er-doc"));
        out.append(" | VisitType=").append(pickFirstReal("er-vt"));
        out.append(" | Disaster=").append(pickFirstReal("er-dis"));
        try { page.locator("#er-time").fill("0900"); out.append(" | Time=0900"); } catch (Exception ignore) { }
        waitForAngular(500);
        return out.toString();
    }

    /**
     * Click <b>Save</b> and return whatever message appears (a success toast, or a validation/error
     * message naming the missing field) so the test can judge the real outcome rather than assume.
     */
    public String saveAndGetMessage() {
        page.evaluate("() => { window.__erMsgs=[]; if(window.__erObs) window.__erObs.disconnect();"
                + " const grab=()=>{ document.querySelectorAll(\"[class*=toast],[class*=alert],[role=alert]\").forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(t && !window.__erMsgs.includes(t)) window.__erMsgs.push(t); }); };"
                + " window.__erObs=new MutationObserver(grab); window.__erObs.observe(document.body,{childList:true,subtree:true}); grab(); }");
        try {
            page.locator("button:has-text('Save')").first().click(new Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            return "(Save button not clickable: " + e.getMessage() + ")";
        }
        try {
            page.waitForFunction("() => (window.__erMsgs||[]).length > 0", null, new Page.WaitForFunctionOptions().setTimeout(15000));
        } catch (Exception ignore) { page.waitForTimeout(2000); }
        Object r = page.evaluate("() => (window.__erMsgs||[]).join(' || ')");
        waitForAngular(500);
        return r == null ? "" : r.toString().trim();
    }

    // ---- post-save report / consent ---------------------------------------

    /**
     * Wait up to {@code timeoutMs} for any newly-visible modal/dialog whose text mentions "consent" -
     * the redesigned UI has no AngularJS scope to inspect, so this is a plain DOM check rather than the
     * old {@code angular.element(...).scope()} lookup.
     */
    public boolean waitForConsentModal(int timeoutMs) {
        try {
            page.waitForFunction(
                    "() => [...document.querySelectorAll('[class*=modal],[role=dialog]')].some(m => m.getBoundingClientRect().width > 0 && /consent/i.test(m.textContent||''))",
                    null, new Page.WaitForFunctionOptions().setTimeout(timeoutMs));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** A server-generated report is often a PDF; fetch it in-browser (shares session cookies) and
     *  rasterize page 1 to PNG, falling back to a direct screenshot for HTML reports. */
    public byte[] captureReportPng(Page reportTab) {
        try {
            String url = reportTab.url();
            if (url != null && url.startsWith("http")) {
                Object b64 = reportTab.evaluate(
                        "async (u) => { const r = await fetch(u, {credentials:'include'});"
                                + " const buf = await r.arrayBuffer(); const bytes = new Uint8Array(buf);"
                                + " let bin=''; const chunk=0x8000;"
                                + " for (let i=0;i<bytes.length;i+=chunk) bin += String.fromCharCode.apply(null, bytes.subarray(i,i+chunk));"
                                + " return btoa(bin); }", url);
                if (b64 != null && !b64.toString().isEmpty()) {
                    byte[] pdf = java.util.Base64.getDecoder().decode(b64.toString());
                    boolean isPdf = pdf.length > 4 && pdf[0] == '%' && pdf[1] == 'P' && pdf[2] == 'D' && pdf[3] == 'F';
                    if (isPdf) {
                        byte[] pngFromPdf = com.kpj.core.PdfUtil.firstPageToPng(pdf);
                        if (pngFromPdf != null && pngFromPdf.length > 0) return pngFromPdf;
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("captureReportPng: PDF fetch/rasterize failed (" + e.getMessage() + ")");
        }
        byte[] png = null;
        try {
            reportTab.bringToFront();
            try { reportTab.waitForLoadState(com.microsoft.playwright.options.LoadState.DOMCONTENTLOADED); } catch (Exception ignore) { }
            reportTab.waitForTimeout(2500);
            png = reportTab.screenshot(new Page.ScreenshotOptions().setTimeout(12000));
        } catch (Exception e) {
            System.out.println("captureReportPng: " + e.getMessage());
        } finally {
            try { page.bringToFront(); } catch (Exception ignore) { }
        }
        return png;
    }
}
