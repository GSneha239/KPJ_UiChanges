package com.kpj.tests.Ip;

import com.kpj.pages.newui.ChargeConversionUiPage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Billing &gt; Charge Conversion on the new UI, from the user's recorded steps (2026-12-29): Reg. Type, Search Patient by Reg Date,
 * pick a patient, tick a service, Convert, success message.
 * <p>A patient can be converted only with a service AND a second payor. The test tries patient after patient (IPD, then OPD) until
 * one qualifies. Only patients registered on this test server (MRN "PRN-...") or with a test-like name are tried.
 * Options: -Dcc.mrn (tried first), -Dcc.from, -Dcc.max (patients to try).</p>
 */
public class ChargeConversionUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("cc.from", "05/01/2026");
    private static final String FIRST = System.getProperty("cc.mrn", "");
    private static final int MAX = Integer.getInteger("cc.max", 30);

    private boolean blockConvert;
    private final List<String> sent = new ArrayList<>();

    public ChargeConversionUiTest() { super("Billing_ChargeConversion", "Charge Conversion", "/billing/charge-conversion", "Billing"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    @Override
    protected void screen() {
        page.route("**/api/billing/**/charge-conversion**", this::guard);
        page.route("**/api/billing/**/charge-conversion/**", this::guard);
        ChargeConversionUiPage cc = new ChargeConversionUiPage(page);

        List<String> tried = new ArrayList<>();
        String mrn = "", type = "";
        for (String t : new String[] {"IPD", "OPD"}) {
            cc.regType(t);
            Set<String> list = new LinkedHashSet<>();
            if (!FIRST.isEmpty()) list.add(FIRST);
            list.addAll(testPatients(cc, t));
            for (String candidate : list) {
                if (tried.size() >= MAX) break;
                String why = tryPatient(cc, candidate);
                tried.add(t + " " + candidate + ": " + (why.isEmpty() ? "can be converted" : why));
                if (why.isEmpty()) { mrn = candidate; type = t; break; }
            }
            if (!mrn.isEmpty()) break;
        }
        check("Find a patient that can be converted", "Pick patient after patient (IPD, then OPD) until one has a service and a second payor", "A patient qualifies",
                tried.size() + " tried: " + String.join("; ", tried), !mrn.isEmpty());
        if (mrn.isEmpty()) return;

        String from = cc.shown(0);
        String to = cc.options(1).stream().filter(p -> !p.equals(from)).findFirst().orElseThrow();
        List<String> before = cc.services();
        blockConvert = true;
        String m = cc.convert();
        check("Convert with nothing ticked", "Click Convert", "A message stops it; nothing is sent", shown(m) + (sent.isEmpty() ? "; nothing sent" : "; SENT"), !m.isEmpty() && sent.isEmpty());

        cc.tickFirst();
        String service = before.get(0);
        check("Tick a service", "Tick " + service, "One service is ticked", cc.ticked(), cc.ticked().startsWith("1 ticked"));
        sent.clear();
        m = cc.convert();
        check("Convert without a Convert Sponsor", "Convert Sponsor left on --Select--, click Convert (the request is blocked by the test)", "A message asks for the Convert Sponsor; nothing is sent",
                sent.isEmpty() ? shown(m) + "; nothing sent" : "No warning: the app SENT the conversion " + sent.get(0), !m.isEmpty() && sent.isEmpty());
        blockConvert = false;

        // start clean: the blocked request may have changed the form
        String why = tryPatient(cc, mrn);
        if (!why.isEmpty()) { check("Reload the patient", "Search Patient " + mrn, "Ready to convert", why, false); return; }
        String chosen = cc.choose(1, to);
        cc.tickFirst();
        check("Choose the Convert Sponsor", "Payor " + from + ", Convert Sponsor " + to + ", tick the service", "Another payor is chosen", chosen + "; " + cc.ticked(), chosen.equals(to) && cc.ticked().startsWith("1 ticked"));
        sent.clear();
        m = cc.convert();
        String low = m.toLowerCase();
        check("Convert - success message", "Click Convert", "\"Charges Converted updated Sucessfully\" is shown (the app's spelling)", shown(m),
                low.matches("(?s).*converted.*suc+es+ful+y.*") && !low.contains("error") && !low.contains("fail"));

        String code = service.split(" ")[0];
        why = load(cc, mrn);
        long had = before.stream().filter(s -> s.startsWith(code)).count();
        if (!cc.shown(0).equals(from) && cc.options(0).contains(from)) cc.choose(0, from);
        long left = cc.shown(0).equals(from) ? cc.services().stream().filter(s -> s.startsWith(code)).count() : 0;
        if (!cc.shown(0).equals(to)) cc.choose(0, to);
        List<String> moved = cc.services();
        check("Verify the service moved", "Find the patient again, look under each Payor", code + " is under " + to + " and no longer under " + from,
                why + "Under " + from + ": " + had + " -> " + left + "; under " + to + ": " + moved, left == had - 1 && moved.stream().anyMatch(s -> s.startsWith(code)));
        addSummary("Converted", type + " " + mrn + ", " + service + ": " + from + " -> " + to);
    }

    /** Records every convert request, and aborts it while {@link #blockConvert} is set. */
    private void guard(com.microsoft.playwright.Route r) {
        if (r.request().method().equals("GET")) { r.resume(); return; }
        sent.add(r.request().url().replaceAll(".*/api/", "") + " " + r.request().postData());
        if (blockConvert) r.abort(); else r.resume();
    }

    /** MRNs of test patients registered since FROM, from the first pages of the popup. */
    private List<String> testPatients(ChargeConversionUiPage cc, String type) {
        List<String> out = new ArrayList<>();
        List<String> shown = cc.patients.searchPatients(FROM, LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        check("Search Patient (" + type + ")", "Reg. Type " + type + ", Search Patient, Reg Date from " + FROM + ", Search", "Patients are listed", shown.size() + " on the first page", !shown.isEmpty());
        for (int p = 0; p < 4 && !shown.isEmpty() && out.size() < MAX; p++) {
            for (String x : shown)
                if (x.startsWith("PRN-") || cc.patients.rowText(x).matches("(?i).*(test|auto|\\bts ).*")) out.add(x);
            shown = cc.patients.nextPatients();
        }
        cc.patients.closePopup();
        return out;
    }

    /** Picks the patient in the popup; "" when the screen really shows that patient, else the reason. */
    private String load(ChargeConversionUiPage cc, String mrn) {
        if (!cc.patients.searchMrn(mrn).contains(mrn)) { cc.patients.closePopup(); return "not in Search Patient. "; }
        cc.patients.pick(mrn);
        return cc.shows(mrn) ? "" : "the screen does not show this patient. ";
    }

    /** "" when the patient has a service and a payor to convert to, else why not. */
    private String tryPatient(ChargeConversionUiPage cc, String mrn) {
        String why = load(cc, mrn);
        if (!why.isEmpty()) return why.trim();
        if (cc.services().isEmpty()) return "no services";
        String payor = cc.shown(0);
        return cc.options(1).stream().anyMatch(p -> !p.equals(payor)) ? "" : "only one payor";
    }
}
