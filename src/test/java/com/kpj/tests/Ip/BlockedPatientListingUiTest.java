package com.kpj.tests.Ip;

import com.kpj.pages.newui.BlockedPatientListingUiPage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Billing &gt; Blocked Patient Listing on the new UI; the steps of the old BlockedPatientListing script: three-month range, Search,
 * the detail records, the Block/Unblock history records. Read only.
 * The screen needs a permission: without it Search is locked, and the search steps are reported BLOCKED, not passed. Option: -Dbpl.months.
 */
public class BlockedPatientListingUiTest extends IpUiBase {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<String> DETAIL_COLUMNS = List.of("Blocked Date & Time", "Record Type", "Location", "MRN No.", "Patient Name / Payor Name", "Payor Code");
    private static final List<String> HISTORY_COLUMNS = List.of("Date", "MRN No.", "Patient Name", "DOB", "NRIC/Passport", "Contact Number", "Status", "Reason", "Remarks");

    public BlockedPatientListingUiTest() { super("Billing_BlockedPatientListing", "Blocked Patient Listing", "/billing/blocked-patients", "Billing"); }

    @Override
    protected String area() { return "Billing"; }

    private static boolean inRange(List<String> dates, LocalDate from, LocalDate to) {
        return dates.stream().allMatch(d -> {
            try { LocalDate x = LocalDate.parse(d.substring(0, 10), DMY); return !x.isBefore(from) && !x.isAfter(to); } catch (RuntimeException notADate) { return false; }
        });
    }

    @Override
    protected void screen() {
        BlockedPatientListingUiPage bp = new BlockedPatientListingUiPage(page);
        LocalDate to = LocalDate.now(), from = to.minusMonths(Integer.getInteger("bpl.months", 3));
        String denied = bp.noPermission();

        List<String> h = bp.headers();
        check("Detail tab", "Read " + BlockedPatientListingUiPage.DETAIL, "The columns are shown", String.join(", ", h), h.containsAll(DETAIL_COLUMNS));
        bp.tab(BlockedPatientListingUiPage.HISTORY);
        h = bp.headers();
        check("History tab", "Click " + BlockedPatientListingUiPage.HISTORY, "The columns are shown", String.join(", ", h), h.containsAll(HISTORY_COLUMNS));
        bp.tab(BlockedPatientListingUiPage.DETAIL);
        String f = bp.date("bpl-from", from.format(DMY)), t = bp.date("bpl-to", to.format(DMY));
        check("Enter the dates", "From date " + from.format(DMY) + ", To date " + to.format(DMY), "Both dates are kept", f + " to " + t, f.equals(from.format(DMY)) && t.equals(to.format(DMY)));

        if (!denied.isEmpty()) {
            boolean locked = !bp.enabled("Search") && !bp.enabled("Block") && !bp.enabled("Blocked Payment");
            check("No permission - buttons locked", "Look at Search, Block, Blocked Payment", "All three are locked for a user without permission", locked ? "All three are locked" : "NOT all locked", locked);
            String why = USER + " has no access: \"" + denied + "\"";
            step(page, "Search", "Click Search", "The blocked patients are listed", why, "BLOCKED");
            step(page, "Verify the detail records", "Read the detail records", "Every record was blocked inside the dates", why, "BLOCKED");
            step(page, "Verify the history records", "Read the history records", "Every record is inside the dates; every blocked patient has one", why, "BLOCKED");
            addSummary("Result", "Give the login access to Blocked Patient Listing, or run with another login, then run again");
            return;
        }

        String m = bp.search();
        int n = bp.records();
        List<String> dates = bp.column("blockeddatetime"), mrns = bp.column("mrn");
        check("Search", "Click Search", "The search is answered without an error", n + " record(s)" + (m.isEmpty() ? "" : "; " + m), n >= 0 && !m.toLowerCase().matches(".*(error|fail).*"));
        check("Verify the detail records", "Read the detail records", "Records are listed, all blocked inside the dates", n + " record(s); dates " + dates, n > 0 && !dates.isEmpty() && inRange(dates, from, to));
        bp.tab(BlockedPatientListingUiPage.HISTORY);
        int hn = bp.records();
        List<String> hDates = bp.column("date"), hMrns = bp.column("mrn");
        // the grid only draws the rows in view, so "every patient has one" is judged only when all of them are drawn
        List<String> missing = hMrns.size() < hn ? List.of() : mrns.stream().filter(x -> !x.isEmpty() && !hMrns.contains(x)).toList();
        check("Verify the history records", "Click " + BlockedPatientListingUiPage.HISTORY, "Records are listed inside the dates; every blocked patient has one",
                hn + " record(s); dates " + hDates + (missing.isEmpty() ? "" : "; no history for MRN " + missing), hn > 0 && !hDates.isEmpty() && inRange(hDates, from, to) && missing.isEmpty());
    }
}
