package com.kpj.pages.SystemConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * System Configuration &gt; <b>Application Configuration</b> ({@code /config/app-settings}) - Page Object for the
 * redesigned nHIS UI: five sections (General, Nursing Station, Investigation, Ancillary, HL7/FTP) stacked on ONE
 * scrolling page, with a left section list ({@code #nursing}, {@code #investigation}, {@code #ancillary},
 * {@code #hl7}) that scrolls to each one.
 *
 * <p>The field tables below were taken from screenshots of the live screen (labels are copied exactly as shown,
 * including the screen's own spellings such as "Default Payament Mode", "QC Manger", "LAB Manger",
 * "Default Payble Time slot"). Only what was visible is listed; what was cut off in the screenshots is NOT listed
 * (see {@link #UNSEEN}). The accessible names / roles behind the labels could not be read in a browser (the screen
 * holds password-type boxes and the inspection browser locks on them), so each control is located by role + name,
 * then by label, then by the label's position in the page - and its kind (dropdown / text / time / checkbox) is
 * reported as found.</p>
 *
 * <p><b>Safety:</b> nothing here saves or edits. {@link #blockSaveRequests()} aborts every write to the API.
 * Values of {@link #SENSITIVE} fields (TIN numbers, FTP login / password / path, the DMS folder path, the report
 * delivery password) are never read, logged or returned, and {@link #maskSensitive()} hides them on screen (display
 * only) before any screenshot.</p>
 */
public class ApplicationPage extends BasePage {

    public ApplicationPage(Page page) { super(page); }

    public static final String ROUTE = "/config/app-settings";
    public static final String HEADING = "Application Configuration";
    public static final String SUBHEADING = "Hospital-wide defaults and options for each location.";

    /** Kinds: dropdown (searchable custom dropdown), text, time, checkbox, any (control not seen in the screenshots). */
    private static String[] f(String label, String kind) { return new String[]{label, kind}; }

    public static final String GENERAL = "General";
    public static final String NURSING = "Nursing Station";
    public static final String INVESTIGATION = "Investigation";
    public static final String ANCILLARY = "Ancillary";
    public static final String HL7 = "HL7/FTP";

    /** Section -> {nav hash, first field label}. */
    public static final Map<String, String[]> SECTIONS = new LinkedHashMap<>();
    /** Section (non-Ancillary) -> {label, kind} rows in screen order. */
    public static final Map<String, List<String[]>> FIELDS = new LinkedHashMap<>();
    /** Ancillary sub-section (heading) -> {label, kind} rows. */
    public static final Map<String, List<String[]>> ANCILLARY_PARTS = new LinkedHashMap<>();
    /** Radio groups on Investigation: title -> options. */
    public static final Map<String, String[]> RADIO_GROUPS = new LinkedHashMap<>();

    /** Controls that were cut off in the screenshots - labels only, or not seen at all. Reported, never assumed. */
    public static final String[] UNSEEN = {
        "General: controls of Default Mobile No. Digit / Default Civil ID Digit / Default Postal Code Digit / Default Password Digit, and anything below them",
        "Investigation: the options of 'Radiology Charging based on:' and anything below it",
        "Ancillary > DMS: fields below 'Server Folder Path'; Ancillary > MRD: all fields; Ambulance heading and any field above 'Vehicle Type'",
        "Save / Update control, validation messages and notifications (none visible; Save may appear only after an edit)",
        "Show / Hide password toggle (none visible; the FTP password box shows its text in the screenshot)"
    };

    /** Fields whose value is never read or logged. */
    private static final Set<String> SENSITIVE = Set.copyOf(Arrays.asList(
        "Default TIN Number (Malaysian)", "Default TIN Number (Foreign)", "Default Report Delivery Password",
        "Default Password Digit", "Server Folder Path", "Ftp Login Name", "Ftp Password", "Ftp Physical Path"));

    static {
        SECTIONS.put(GENERAL,       new String[]{"general", "Default Sponsor Type"});
        SECTIONS.put(NURSING,       new String[]{"nursing", "Drug Admin Time Before(min.)"});
        SECTIONS.put(INVESTIGATION, new String[]{"investigation", "Default Normal Test Type"});
        SECTIONS.put(ANCILLARY,     new String[]{"ancillary", "Blood Bank Store"});
        SECTIONS.put(HL7,           new String[]{"hl7", "FileServerType"});

        List<String[]> g = new ArrayList<>();
        for (String l : new String[]{"Default Sponsor Type", "Default Self Sponsor", "DefaultSelfPricingPolicyName",
                "Default Department Name", "Default Billing Department"}) g.add(f(l, "dropdown"));
        g.add(f("Default TIN Number (Malaysian)", "text"));
        g.add(f("Default TIN Number (Foreign)", "text"));
        for (String l : new String[]{"Deposit/Receipt Against", "Default Provider Name", "Default Pathology Group",
                "Default Radiology Group", "Default Doctor Payable", "Default Employee Payable", "Default Supplier Payable",
                "Default Pathologist Payable Type", "Default Radiologist Payable Type", "Default Registration Service",
                "Default Consultation Service", "Default Followup Service", "Default Appointment Service",
                "Payable GST License Type", "Default Patient Source", "Default OT Medicine Charge", "Default OPD Class",
                "Default Payament Mode", "Default Currency", "Default Encounter Type",
                "Staff Advance Utilization Type"}) g.add(f(l, "dropdown"));
        for (String l : new String[]{"Default OT Slot", "Default Decimal Digit", "Default Country Code No. Digit",
                "Default Country Code"}) g.add(f(l, "text"));
        for (String l : new String[]{"Default Mobile No. Digit", "Default Civil ID Digit", "Default Postal Code Digit",
                "Default Password Digit"}) g.add(f(l, "any"));
        FIELDS.put(GENERAL, g);

        List<String[]> n = new ArrayList<>();
        n.add(f("Drug Admin Time Before(min.)", "text"));
        n.add(f("Drug Admin Time After(min.)", "text"));
        n.add(f("Default Kitchen Store", "dropdown"));
        n.add(f("Dialysis Start Time", "time"));
        n.add(f("Dialysis End Time", "time"));
        n.add(f("Dialysis Time Slot(min.)", "text"));
        n.add(f("Intake Start Time", "time"));
        n.add(f("Intake End Time", "time"));
        n.add(f("Intake Time slot(In mins)", "text"));
        n.add(f("Frequency", "dropdown"));
        n.add(f("Drug Contra Indication Required", "checkbox"));
        FIELDS.put(NURSING, n);

        List<String[]> inv = new ArrayList<>();
        for (String l : new String[]{"Default Normal Test Type", "Default Dummy Test Type", "Pathologist Store",
                "Default Medicine Charge"}) inv.add(f(l, "dropdown"));
        inv.add(f("Default Payble Time slot", "text"));
        inv.add(f("Default Report Delivery Password", "text"));
        inv.add(f("QC Manger", "dropdown"));
        inv.add(f("LAB Manger", "dropdown"));
        inv.add(f("Default AutoCharges Added Hours", "text"));
        for (String l : new String[]{"Default Medicine Item Group", "Quality Control Patient", "Default Radiology Store"}) inv.add(f(l, "dropdown"));
        inv.add(f("Token Message", "text"));
        for (String l : new String[]{"Default Lab Payable", "SampleChargeService", "SurchargeService"}) inv.add(f(l, "dropdown"));
        inv.add(f("MaxCapping", "text"));
        inv.add(f("Is Token Generation Before Sample Coll.", "checkbox"));
        inv.add(f("Enable Due to Expire Notification", "checkbox"));
        inv.add(f("Notification Trigger Window (Hours)", "text"));
        inv.add(f("Result Entry Compulsory For All Parameter", "checkbox"));
        inv.add(f("Is Medication Order Req.", "checkbox"));
        inv.add(f("Generate Unique Sample Number Per Lab Sub-Department", "checkbox"));
        inv.add(f("Sample No as Accession No", "checkbox"));
        FIELDS.put(INVESTIGATION, inv);

        RADIO_GROUPS.put("OPD Investigation", new String[]{"PRE Billing", "Post Billing", "Both"});
        RADIO_GROUPS.put("IPD Investigation", new String[]{"PRE Billing", "Post Billing", "Both"});
        RADIO_GROUPS.put("Investigation Charges on", new String[]{"Work Order", "Sample Collection", "Sample Acceptance"});

        ANCILLARY_PARTS.put("Blood Bank", rows("dropdown", "Blood Bank Store", "Blood Bank Camp Type", "Blood Bag Type",
                "Whole Bloodbag Component", "Blood Bag Charge"));
        List<String[]> eq = new ArrayList<>();
        eq.add(f("Equip Group", "dropdown"));
        eq.add(f("Equip amc Alert in Months", "text"));
        eq.add(f("Equip Insurance Alert in Months", "text"));
        eq.add(f("Equip Warranty expiry Alert in Months", "text"));
        eq.add(f("Equip Consumable Subgroup", "dropdown"));
        eq.add(f("Near Expiry Months", "text"));
        eq.add(f("Is MRP Required On GRN", "checkbox"));
        ANCILLARY_PARTS.put("Equipment", eq);
        ANCILLARY_PARTS.put("CSSD", rows("dropdown", "CSSD Group", "CSSD Wrapper Subgroup", "CSSD Indicator Subgroup", "CSSD Set Subgroup"));
        ANCILLARY_PARTS.put("Linen", rows("dropdown", "Linen Group", "Linen Store"));
        ANCILLARY_PARTS.put("DMS", rows("text", "Server Folder Path"));
        ANCILLARY_PARTS.put("MRD", new ArrayList<>());
        ANCILLARY_PARTS.put("Ambulance", rows("dropdown", "Vehicle Type", "Nurse Payable Type", "Driver Payable Type", "Ambulance Charge"));
        ANCILLARY_PARTS.put("Vital", rows("dropdown", "Height", "Weight", "BMI", "Temperature"));

        List<String[]> h = new ArrayList<>();
        h.add(f("FileServerType", "dropdown"));
        h.add(f("Ftp Login Name", "text"));
        h.add(f("Ftp Password", "text"));
        h.add(f("Ftp Physical Path", "text"));
        h.add(f("Generate HL7 msg", "checkbox"));
        for (String l : new String[]{"Appointment", "Registration", "Visit", "Admission", "Transfer", "Discharge",
                "Pathology Work Order", "Pathology Result Entry", "Radiology Work Order", "Radiology Result Entry",
                "OPD Bill", "IPD Bill", "CPOE", "Prescription", "Vitals", "Diagnosis", "Patient Demographic Update",
                "Patient Merge", "Radiology Order Cancellation", "Lab Order Cancellation"}) h.add(f(l, "checkbox"));
        FIELDS.put(HL7, h);
    }

    private static List<String[]> rows(String kind, String... labels) {
        List<String[]> out = new ArrayList<>();
        for (String l : labels) out.add(f(l, kind));
        return out;
    }

    // Playwright turns a java.util.regex.Pattern into a JavaScript RegExp: use the CASE_INSENSITIVE FLAG, never an
    // inline "(?i)" (valid in Java, "Invalid group" in JavaScript). WRITE_API goes to page.route(); READ_CALL is
    // matched in Java only.
    private static final Pattern WRITE_API = Pattern.compile("/api/", Pattern.CASE_INSENSITIVE);
    private static final Pattern READ_CALL = Pattern.compile("/(fetch|get|list|search|query|load|read|view|lookup|options)[A-Za-z0-9_-]*(\\?|/|$)", Pattern.CASE_INSENSITIVE);

    private final AtomicInteger saveAttempts = new AtomicInteger();
    private final AtomicInteger apiWrites = new AtomicInteger();
    private volatile int viewStatus = -1;

    private Locator main() { return page.locator("main").first(); }

    private static boolean visible(Locator l) {
        try { return l.first().isVisible(); } catch (Exception e) { return false; }
    }

    public static boolean isSensitive(String label) { return SENSITIVE.contains(label); }

    // ---- safety + diagnostics -------------------------------------------

    /** Abort every non-read /api/ call (save, update, upload, delete) for this page's life and count them. */
    public void blockSaveRequests() {
        page.route(WRITE_API, route -> {
            String m = route.request().method();
            String url = route.request().url();
            if ("GET".equalsIgnoreCase(m) || "HEAD".equalsIgnoreCase(m) || "OPTIONS".equalsIgnoreCase(m) || READ_CALL.matcher(url).find()) {
                route.resume();
                return;
            }
            saveAttempts.incrementAndGet();
            route.abort();   // URL only, never the body: bodies hold configuration values
        });
        page.onResponse((Response r) -> {
            if (viewStatus < 0 && "GET".equalsIgnoreCase(r.request().method()) && r.url().toLowerCase(Locale.ROOT).contains("app-settings")) viewStatus = r.status();
        });
        page.onRequest(r -> {
            if (r.url().toLowerCase(Locale.ROOT).contains("/api/") && !"GET".equalsIgnoreCase(r.method())) apiWrites.incrementAndGet();
        });
    }

    public int apiWrites() { return apiWrites.get(); }
    public int saveAttempts() { return saveAttempts.get(); }
    /** HTTP status of the first read of the screen's data, or -1 if none was seen. */
    public int viewStatus() { return viewStatus; }

    // ---- navigation ------------------------------------------------------

    /** Side menu: Toggle menu -&gt; System Configuration -&gt; Application Configuration. */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onScreen(); attempt++) {
            Locator link = page.locator("a[href='" + ROUTE + "']");
            if (!visible(link)) {
                Locator group = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("System Configuration").setExact(true));
                if (!visible(group)) {
                    try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu"))
                            .first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                    waitForAngular(600);
                }
                try { group.first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                waitForAngular(600);
            }
            try { link.first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) {
                System.out.println("ApplicationPage.navigateViaMenu: " + String.valueOf(e.getMessage()).split("\\n")[0]);
            }
            waitForLoaded(30000);
        }
        return onScreen();
    }

    /** On the route with the page heading shown. */
    public boolean waitForLoaded(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*/config/app-settings/?(\\?.*)?(#.*)?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            main().getByText(HEADING, new Locator.GetByTextOptions().setExact(true)).first()
                    .waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(800);
            return true;
        } catch (Exception e) {
            System.out.println("ApplicationPage.waitForLoaded: " + String.valueOf(e.getMessage()).split("\\n")[0]);
            return false;
        }
    }

    public boolean onScreen() {
        return page.url().matches(".*/config/app-settings/?(\\?.*)?(#.*)?$") && visible(main());
    }

    public String currentScreen() {
        return page.url().replaceAll("^https?://[^/]+", "").replaceAll("#.*$", "") + " | heading shown: " + headingShown();
    }

    // ---- header area -----------------------------------------------------

    public boolean headingShown() { return visible(main().getByText(HEADING, new Locator.GetByTextOptions().setExact(true))); }

    public boolean subheadingShown() { return visible(main().getByText(SUBHEADING, new Locator.GetByTextOptions().setExact(true))); }

    private Locator location() {
        Pattern p = Pattern.compile("^\\s*Location\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE);
        Locator c = main().getByRole(AriaRole.COMBOBOX, new Locator.GetByRoleOptions().setName(p));
        return c.count() > 0 ? c : main().getByLabel(p);
    }

    public boolean locationShown() { return visible(location()); }

    /** True when the label carries the required marker "*" (or aria-required). */
    public boolean locationRequired() {
        return visible(main().getByText(Pattern.compile("^\\s*Location\\s*\\*\\s*$"))) || "true".equals(attr(location(), "aria-required"));
    }

    /** Selected hospital name (a location, not a configuration value). */
    public String locationSelectedText() {
        Locator l = location();
        if (l.count() == 0) return "";
        try {
            String v = l.first().inputValue();
            if (v != null && !v.isBlank()) return v.trim();
        } catch (Exception ignore) { }
        try { return String.valueOf(l.first().textContent()).replaceAll("\\s+", " ").trim(); } catch (Exception e) { return ""; }
    }

    public boolean logoSectionShown() { return visible(main().getByText("Hospital Logo", new Locator.GetByTextOptions().setExact(true))); }

    public boolean logoUploadControlPresent() {
        return main().locator("input[type=file]").count() > 0 || visible(main().getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName(Pattern.compile("upload|choose|browse|change", Pattern.CASE_INSENSITIVE))));
    }

    private static String attr(Locator l, String name) {
        try { return l.count() == 0 ? null : l.first().getAttribute(name); } catch (Exception e) { return null; }
    }

    // ---- sections --------------------------------------------------------

    /** The left section list entry: link to {@code #hash}, else a link / button / tab named after the section. */
    private Locator navEntry(String section) {
        String hash = SECTIONS.get(section)[0];
        Locator byHref = page.locator("a[href$='#" + hash + "']");
        if (byHref.count() > 0) return byHref.first();
        Pattern p = Pattern.compile("^\\s*" + Pattern.quote(section) + "\\s*$", Pattern.CASE_INSENSITIVE);
        for (AriaRole r : new AriaRole[]{AriaRole.LINK, AriaRole.BUTTON, AriaRole.TAB}) {
            Locator l = page.getByRole(r, new Page.GetByRoleOptions().setName(p));
            if (l.count() > 0) return l.first();
        }
        return byHref;
    }

    /** Click the section in the left list and wait until its first field is on screen. */
    public boolean openSection(String section) {
        String[] s = SECTIONS.get(section);
        if (s == null) return false;
        Locator nav = navEntry(section);
        if (nav.count() == 0) { System.out.println("ApplicationPage.openSection(" + section + "): section list entry not found"); return false; }
        try {
            nav.scrollIntoViewIfNeeded();
            nav.click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) {
            System.out.println("ApplicationPage.openSection(" + section + "): " + String.valueOf(e.getMessage()).split("\\n")[0]);
        }
        for (int i = 0; i < 15 && !fieldShown(s[1]); i++) page.waitForTimeout(400);
        page.waitForTimeout(500);   // scroll animation
        maskSensitive();
        return fieldShown(s[1]);
    }

    /** An uppercase group heading inside a section (e.g. "Blood Bank", "HL7 Events", "Billing and Charging"). */
    public boolean groupHeadingShown(String title) {
        Pattern p = Pattern.compile("^\\s*" + Pattern.quote(title) + "\\s*$", Pattern.CASE_INSENSITIVE);
        Locator h = main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(p));
        if (h.count() == 0) h = main().getByText(p);
        if (h.count() == 0) return false;
        try { h.first().scrollIntoViewIfNeeded(); } catch (Exception ignore) { }
        maskSensitive();
        return visible(h);
    }

    // ---- fields ----------------------------------------------------------

    private static String esc(String s) { return s.replace("'", "\\'"); }

    /** Regex for an accessible name: exact label, optional trailing "*". The screen spells "Payament"; "Payment" is accepted too. */
    private static Pattern labelPattern(String label) {
        String body = label.contains("Payament")
                ? Pattern.quote(label.substring(0, label.indexOf("Payament") + 3)) + "a?" + Pattern.quote(label.substring(label.indexOf("Payament") + 4))
                : Pattern.quote(label);
        return Pattern.compile("^\\s*" + body + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE);
    }

    private static String textCond(String label) {
        if (label.contains("Payament")) {
            return "(starts-with(normalize-space(text()),'Default Pay') and contains(normalize-space(text()),'ment Mode'))";
        }
        String l = esc(label);
        return "(normalize-space(text())='" + l + "' or normalize-space(text())='" + l + " *' or normalize-space(text())='" + l + "*')";
    }

    /** The control called {@code label}: by role + name, then by label, then the first control after the label text. */
    private Locator control(String label) {
        Pattern p = labelPattern(label);
        for (AriaRole r : new AriaRole[]{AriaRole.COMBOBOX, AriaRole.TEXTBOX, AriaRole.SPINBUTTON, AriaRole.CHECKBOX, AriaRole.RADIO}) {
            Locator l = main().getByRole(r, new Locator.GetByRoleOptions().setName(p));
            if (l.count() > 0) return l.first();
        }
        Locator byLabel = main().getByLabel(p);
        if (byLabel.count() > 0) return byLabel.first();
        return main().locator("xpath=(//*[" + textCond(label) + "])[1]/ancestor::*[.//input or .//*[@role='combobox'] or .//textarea][1]"
                + "//*[(self::input and not(@type='hidden')) or @role='combobox' or self::textarea][1]").first();
    }

    public boolean fieldShown(String label) {
        Locator c = control(label);
        try { if (c.count() == 0) return false; } catch (Exception e) { return false; }
        try { c.scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(3000)); } catch (Exception ignore) { }
        return visible(c);
    }

    /** "dropdown", "checkbox", "radio", "time" or "text" for a present control; "missing" when it is not on screen. */
    public String fieldKind(String label) {
        Locator c = control(label);
        try { if (c.count() == 0) return "missing"; } catch (Exception e) { return "missing"; }
        try {
            Object r = c.evaluate("e => { const t=(e.type||'').toLowerCase(); const role=(e.getAttribute('role')||'').toLowerCase();"
                    + " const hp=(e.getAttribute('aria-haspopup')||'').toLowerCase();"
                    + " if(role==='combobox'||hp==='listbox'||hp==='true'||e.tagName==='SELECT') return 'dropdown';"
                    + " if(t==='checkbox'||role==='checkbox') return 'checkbox'; if(t==='radio'||role==='radio') return 'radio';"
                    + " if(t==='time') return 'time'; return 'text'; }");
            return r == null ? "text" : r.toString();
        } catch (Exception e) { return "missing"; }
    }

    /** Does the kind found satisfy the kind the screenshot shows? (time boxes may be plain text boxes) */
    public static boolean kindMatches(String expected, String found) {
        if ("missing".equals(found)) return false;
        if ("any".equals(expected)) return true;
        if ("time".equals(expected)) return "time".equals(found) || "text".equals(found);
        return expected.equals(found);
    }

    /**
     * What the control holds, without the value: "preselected" / "empty" (dropdown, text, time), "checked" /
     * "unchecked" (checkbox), "value not read" (sensitive). Never returns a configuration value.
     */
    public String fieldDetail(String label) {
        if (isSensitive(label)) return "value not read";
        Locator c = control(label);
        try {
            String kind = fieldKind(label);
            if ("checkbox".equals(kind) || "radio".equals(kind)) return c.isChecked() ? "checked" : "unchecked";
            String v = "";
            try { v = c.inputValue(); } catch (Exception ignore) { }
            if (v == null || v.isBlank()) v = String.valueOf(c.textContent()).replaceAll("\\s+", " ").trim();
            if (v == null) v = "";
            String t = v.toLowerCase(Locale.ROOT).replace("-", "").trim();
            return (t.isEmpty() || t.equals("select") || t.equals("null")) ? "empty" : "preselected";
        } catch (Exception e) { return "state not readable"; }
    }

    /** Hide sensitive boxes on screen (display only - values are not touched) so screenshots never show them. */
    public void maskSensitive() {
        for (String label : SENSITIVE) {
            try {
                Locator c = control(label);
                if (c.count() > 0) c.evaluate("e => { e.style.setProperty('-webkit-text-security','disc'); e.style.setProperty('text-security','disc'); }");
            } catch (Exception ignore) { }
        }
    }

    /**
     * "options=PRE Billing|Post Billing|Both;selected=1" for a radio group found by its title, or "" if not found.
     * Reads state only; which option is selected is not reported.
     */
    public String radioGroupInfo(String title) {
        try {
            Object r = page.evaluate("(title) => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim().replace(/:$/,'');"
                    + " const el=[...document.querySelectorAll('main *')].find(e=>e.children.length===0 && norm(e.textContent).toLowerCase()===title.toLowerCase());"
                    + " if(!el) return ''; let c=el; let radios=[];"
                    + " for(let i=0;i<5 && c;i++){ c=c.parentElement; if(!c) return ''; radios=[...c.querySelectorAll('input[type=radio],[role=radio]')]; if(radios.length) break; }"
                    + " if(!radios.length) return '';"
                    + " const name=r=>{ let t=''; if(r.labels&&r.labels[0]) t=r.labels[0].textContent; if(!t) t=r.getAttribute('aria-label')||''; if(!t&&r.nextSibling) t=r.nextSibling.textContent||'';"
                    + "   if(!t&&r.parentElement) t=r.parentElement.textContent||''; return norm(t); };"
                    + " const sel=radios.filter(r=>r.checked||r.getAttribute('aria-checked')==='true').length;"
                    + " return 'options='+radios.map(name).join('|')+';selected='+sel; }", title);
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    /** Names of the options the radio group offers, from {@link #radioGroupInfo(String)}. */
    public static List<String> radioOptions(String info) {
        List<String> out = new ArrayList<>();
        if (info == null || !info.startsWith("options=")) return out;
        String opts = info.substring(8, info.indexOf(";selected="));
        for (String o : opts.split("\\|")) if (!o.isBlank()) out.add(o.trim());
        return out;
    }

    public static int radioSelectedCount(String info) {
        try { return Integer.parseInt(info.substring(info.indexOf(";selected=") + 10).trim()); } catch (Exception e) { return -1; }
    }

    /**
     * Opens a searchable dropdown, reads its option labels and closes it again (Escape). Nothing is chosen. Never
     * used on sensitive fields.
     */
    public List<String> dropdownOptions(String label, int max) {
        List<String> out = new ArrayList<>();
        if (isSensitive(label) || !"dropdown".equals(fieldKind(label))) return out;
        Locator c = control(label);
        try {
            c.scrollIntoViewIfNeeded();
            c.click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForTimeout(500);
            Locator opts = page.getByRole(AriaRole.OPTION);
            int n = Math.min(opts.count(), max);
            for (int i = 0; i < n; i++) out.add(opts.nth(i).innerText().replaceAll("\\s+", " ").trim());
        } catch (Exception e) {
            System.out.println("ApplicationPage.dropdownOptions(" + label + "): " + String.valueOf(e.getMessage()).split("\\n")[0]);
        } finally {
            try { page.keyboard().press("Escape"); } catch (Exception ignore) { }
        }
        return out;
    }

    /** Choose {@code text} in a searchable dropdown (type to filter, click the option). For edit flows; not used by the view-only test. */
    public boolean pickDropdown(String label, String text) {
        if (isSensitive(label)) return false;
        Locator c = control(label);
        try {
            c.scrollIntoViewIfNeeded();
            c.click(new Locator.ClickOptions().setTimeout(6000));
            try { c.fill(text); } catch (Exception ignore) { }
            page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(Pattern.compile("^\\s*" + Pattern.quote(text) + "\\s*$", Pattern.CASE_INSENSITIVE)))
                    .first().click(new Locator.ClickOptions().setTimeout(6000));
            return true;
        } catch (Exception e) {
            try { page.keyboard().press("Escape"); } catch (Exception ignore) { }
            return false;
        }
    }

    // ---- save + messages (read only) ---------------------------------------

    /** A Save / Save changes / Update control is on screen. Presence only - never clicked by the view-only test. */
    public boolean saveControlShown() {
        return visible(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName(Pattern.compile("^\\s*(save changes|save|update)\\s*$", Pattern.CASE_INSENSITIVE))));
    }

    /** Text of any validation / notification message currently on screen ("" if none). */
    public String visibleMessages() {
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('[role=alert],[role=status],[class*=toast i],[class*=snack i],[class*=invalid-feedback i],[class*=error i]')]"
                    + ".filter(e=>e.getClientRects().length>0).map(e=>(e.textContent||'').replace(/\\s+/g,' ').trim()).filter(t=>t && t.length<200).slice(0,5).join(' | ')");
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }
}
