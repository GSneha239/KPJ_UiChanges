package com.kpj.tests.Ip;

/** Application Configuration > General > Override Justification Master on the redesigned UI. Creates a real justification (it becomes a choice in the MIMS override windows). */
public class OverrideJustificationUiTest extends GeneralMasterUiBase {

    public OverrideJustificationUiTest() { super("ApplicationConfiguration_General_MimsOverrideJustificationMaster", "Override Justification Master", "/config/general/override-justifications"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String before = mainText();
        check("Read the justifications in the table", "Read the codes and descriptions already listed", "They are known", before.contains("Benefit outweighs risk") ? "BOR, DAM and the others are listed" : "Listed: " + before.substring(0, Math.min(200, before.length())), before.contains("Code Description"));
        if (!openAdd("#mj-code")) return;
        long n = Long.parseLong(stamp);
        String code = type("#mj-code", "" + (char) ('G' + n % 19) + (char) ('A' + n / 19 % 26) + (char) ('A' + n / 494 % 26));
        String desc = type("#mj-desc", "Monitoring plan agreed with prescriber " + stamp);
        check("Enter code and description", "Type a three-letter Code and a Description", "Both are accepted", code + " / " + desc, code.length() == 3 && !desc.isEmpty());
        submitDialog("Save");
        verifyStored("Code", code, "Code", code, "Description", desc);
    }
}
