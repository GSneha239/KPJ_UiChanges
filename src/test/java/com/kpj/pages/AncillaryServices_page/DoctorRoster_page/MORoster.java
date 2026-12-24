package com.kpj.pages.AncillaryServices_page.DoctorRoster_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Ancillary Services &gt; Doctor Roster &gt; <b>MO Roster (Medical Officer)</b> on the redesigned (L2) application. */
public class MORoster extends DoctorRosterScreen {

    public MORoster(Page page) { super(page); }

    public String lastShift = "", lastMedicalOfficer = "";
    public int attemptsTried = 0;
    public String lastAddResult = "";

    @Override
    protected String routePath() { return "/ancillary/mo-roster"; }

    /** Dates as yyyy-MM-dd. */
    public String selectDates(String fromDate, String toDate) {
        String out = setDates(fromDate, toDate);
        System.out.println("MORoster: " + out);
        return out;
    }

    public boolean datesSet() { return isReal(lastFromDate) && isReal(lastToDate); }

    /** Department and Shift: the option containing the preferred text, else the first. Medical Officer: a random one. */
    public String selectDepartmentShiftAndOfficer(String deptPrefer, String shiftPrefer) {
        lastDepartment = choosePreferred("Department", deptPrefer);
        page.waitForTimeout(1200);
        lastShift = choosePreferred("Shift", shiftPrefer);
        lastMedicalOfficer = selectMedicalOfficer();
        String out = "Department=" + lastDepartment + " | Shift=" + lastShift + " | MedicalOfficer=" + lastMedicalOfficer;
        System.out.println("MORoster: " + out);
        return out;
    }

    public boolean departmentShiftOfficerSelected() { return isReal(lastDepartment) && isReal(lastShift) && isReal(lastMedicalOfficer); }

    private String choosePreferred(String label, String prefer) {
        List<String> o = realOptions(label);
        if (o.isEmpty()) return "(no-option)";
        String pick = o.get(0);
        if (prefer != null && !prefer.isBlank())
            for (String s : o) if (s.toLowerCase().contains(prefer.toLowerCase())) { pick = s; break; }
        String chosen = choose(label, pick);
        return chosen.isEmpty() ? "(no-option)" : chosen;
    }

    /** The Medical Officer box is a searchable list with tick boxes, not a native drop-down. */
    private String selectMedicalOfficer() {
        Locator field = main().locator("label").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*Medical Officer\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE))).first().locator("xpath=..");
        try {
            field.locator("p-multiselect, .p-multiselect, [role=combobox]").first().click(click());
            Locator options = page.getByRole(AriaRole.LISTBOX).last().getByRole(AriaRole.OPTION);
            options.first().waitFor(new Locator.WaitForOptions().setTimeout(8000));
            List<String> names = new ArrayList<>();
            for (String s : options.allInnerTexts()) if (!s.isBlank()) names.add(s.trim());
            int wanted = Integer.getInteger("mo.officerIndex", -1);
            String name = names.get(wanted < 0 ? RANDOM.nextInt(names.size()) : Math.min(wanted, names.size() - 1));
            options.filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + jsLiteral(name) + "\\s*$"))).first().click(click());
            page.keyboard().press("Escape");
            page.waitForTimeout(500);
            return field.innerText().contains(name) ? name : "(no-choice: '" + name + "' was clicked but is not shown)";
        } catch (Exception e) {
            page.keyboard().press("Escape");
            return "(no-choices: " + firstLine(e) + ")";
        }
    }

    /**
     * Add then Save; when the server says the roster rows already exist, start again on a fresh form with another future date
     * window. @return the message of the accepted Save, or the last rejection
     */
    public String addAndSaveWithDuplicateRetry(String deptPrefer, String shiftPrefer, int maxAttempts) {
        String toast = "";
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            attemptsTried = attempt;
            lastAddResult = clickAdd();
            if (!lastAddResult.startsWith("rowsAdded=") || lastAddResult.startsWith("rowsAdded=0")) return "";
            toast = saveAndGetToast();
            if (saved(toast) || !toast.toLowerCase().contains("already exist") || attempt == maxAttempts) return toast;
            System.out.println("MORoster: attempt " + attempt + " rejected as a duplicate - retrying with new dates");
            if (route().endsWith("/new")) clickBack();
            if (!navigateViaMenu() || !clickNewRoster()) break;
            LocalDate base = LocalDate.now().plusDays(30 + RANDOM.nextInt(1500));
            selectDates(base.toString(), base.plusDays(6).toString());
            selectDepartmentShiftAndOfficer(deptPrefer, shiftPrefer);
        }
        return toast;
    }
}
