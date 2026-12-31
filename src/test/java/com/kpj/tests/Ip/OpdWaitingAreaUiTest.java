package com.kpj.tests.Ip;

/** Application Configuration > General > OPD Waiting Area on the redesigned UI. Creates a real record. */
public class OpdWaitingAreaUiTest extends GeneralMasterUiBase {

    public OpdWaitingAreaUiTest() { super("ApplicationConfiguration_General_OpdWaitingArea", "OPD Waiting Area", "/config/general/opd-waiting-areas"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#wa-code")) return;
        String code = type("#wa-code", "WA" + stamp), name = type("#wa-desc", "Auto Waiting Area " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        page.waitForTimeout(1500);
        com.microsoft.playwright.Locator boxes = page.locator("main input[type=checkbox]");
        java.util.List<String> labels = new java.util.ArrayList<>();
        for (int i = 0; i < boxes.count(); i++) labels.add(String.valueOf(boxes.nth(i).getAttribute("aria-label")));
        int rooms = labels.indexOf("Select all Consultation Room"), modalities = labels.indexOf("Select all Modality");
        int cabin = -1, modality = -1, taken = 0;
        for (int i = rooms + 1; rooms >= 0 && i < modalities && cabin < 0; i++) { if (labels.get(i).equals("null") || labels.get(i).startsWith("Unique")) continue; if (boxes.nth(i).isEnabled()) cabin = i; else taken++; }
        for (int i = modalities + 1; modalities >= 0 && i < boxes.count() && modality < 0; i++) if (boxes.nth(i).isEnabled()) modality = i;
        if (cabin >= 0) { boxes.nth(cabin).check(); check("Tick a cabin", "Tick a free cabin under Consultation Room", "A cabin is ticked", labels.get(cabin), boxes.nth(cabin).isChecked()); }
        else step(page, "Tick a cabin", "Tick a free cabin under Consultation Room", "A cabin is ticked", "No free cabin: all " + taken + " are already used in another waiting area", "MANUAL");
        if (modality >= 0) boxes.nth(modality).check();
        check("Tick a modality", "Tick a modality", "A modality is ticked", modality >= 0 ? labels.get(modality) : "No modality can be ticked", modality >= 0);
        submit("Save");
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
