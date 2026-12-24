package com.kpj.pages.AncillaryServices_page.HQM_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Ancillary Services &gt; NABH &gt; Incident Severity (formerly under HQM): /ancillary/masters/incident-severity. */
public class IncidentSeverity extends AncillaryScreen {
    public IncidentSeverity(Page page) { super(page); }

    @Override
    protected String routePath() { return "/ancillary/masters/incident-severity"; }

    @Override
    protected String menuGroup() { return "NABH"; }

    /** The levels in the table as {code, remark}. */
    public List<String[]> levels() {
        List<String[]> out = new ArrayList<>();
        for (Map<String, String> r : tableRows(0)) {
            String code = r.getOrDefault("code", ""), remark = r.getOrDefault("remark", "");
            if (!code.isBlank()) out.add(new String[]{code, remark});
        }
        return out;
    }
}
