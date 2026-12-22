package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Group Cross Matching Master</b>: check the donor groups
 * are displayed, select one same-group donor / recipient pair, Save, verify the toast, reopen the screen and
 * verify the pair is stored. The pair is then cleared and saved again, so the setup is left as it was.
 */
public class BloodGroupCrossMatchingMaster extends MasterSaveFlow {

    public BloodGroupCrossMatchingMaster() { super("ApplicationConfig_BloodBank_BloodGroupCrossMatchingMaster"); }

    public static void main(String[] args) {
        BloodGroupCrossMatchingMaster t = new BloodGroupCrossMatchingMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Group Cross Matching Master", "Application Configuration > Blood Bank > Blood Group Cross Matching Master",
                "Select a donor / recipient pair, Save, verify the success message and that the pair is stored, then restore the original setup.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodGroupCrossMatchingMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodGroupCrossMatchingMaster(page);
        if (!open(screen, "Blood Bank", "Blood Group Cross Matching Master")) return;

        int donors = screen.donorCards(), boxes = screen.recipientBoxes();
        boolean shown = donors > 0 && boxes > 0;
        step(page, "Verify the blood groups are displayed", "Check the donor groups and their recipient groups", "Every donor group lists its recipient groups",
                shown ? donors + " donor groups with " + boxes + " recipient choices are displayed" : "No blood groups are displayed", shown ? "PASS" : "FAIL");
        if (!shown) { addSummary("Result", "FAILED — no blood groups displayed"); return; }

        String group = screen.unmatchedGroup();
        if (group.isEmpty()) {
            step(page, "Select a donor / recipient pair", "Select a pair that is not selected yet", "A pair is selected", "Every blood group is already matched to itself, so there is nothing new to save", "SKIP");
            addSummary("Result", "Displayed; nothing new to save");
            return;
        }
        screen.setSelected(group, true);
        step(page, "Select a donor / recipient pair", "Under donor " + group + ", select recipient " + group, "The pair is selected",
                screen.ok() ? "Selected donor " + group + " with recipient " + group : "Problem — " + screen.problems, screen.ok() ? "PASS" : "FAIL");
        if (!screen.ok()) { addSummary("Result", "FAILED — the pair could not be selected"); return; }

        screen.submit("Save");
        if (!toastStep(screen, "Save", "")) return;

        boolean reopened = screen.reopen();
        if (reopened) screen.searchGroup(group);
        boolean stored = reopened && screen.isSelected(group);
        step(page, "Verify entered data is stored", "Reopen the screen and search " + group, "The pair is still selected",
                stored ? "Donor " + group + " with recipient " + group + " is still selected" : "The pair is no longer selected, although the save showed a success message", stored ? "PASS" : "FAIL");

        if (stored) {
            screen.searchGroup("");
            screen.setSelected(group, false);
            if (screen.ok()) screen.submit("Save");
            boolean restored = screen.saveSucceeded() && screen.reopen() && !screen.isSelected(group);
            step(page, "Restore the original setup", "Clear the pair, click Save and reopen the screen", "The pair is no longer selected",
                    restored ? "The setup is back to how it was before the test" : "The pair could not be cleared — please clear " + group + " / " + group + " manually", restored ? "PASS" : "FAIL");
        }
        addSummary("Pair tested", group + " / " + group);
        addSummary("Result", stored ? "Saved and stored" : "FAILED — saved but not stored");
    }
}
