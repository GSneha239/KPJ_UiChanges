package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; CSSD Configuration &gt; <b>Recall Reason</b> in the redesigned nHIS UI. */
public class RecallReason extends MasterScreen {

    public RecallReason(Page page) { super(page, "Recall Reason", "/ancillary/config/recall-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RR", "Failed Biological Indicator");
        // Not yet run: the login has no access to this screen, so the boxes are found by their labels.
        type(boxLabelled("Code"), lastCode, "Code");
        type(boxLabelled("Recall Reason"), lastRemark, "Recall Reason");
        return "Code = " + lastCode + ", Recall Reason = " + lastRemark;
    }

    private String boxLabelled(String label) {
        Object id = page.evaluate("text => { const l = [...document.querySelectorAll('main label')]"
                + ".find(x => x.textContent.replace(/[*\\s]+/g, ' ').trim() === text); return l ? l.htmlFor : ''; }", label);
        return id.toString().isEmpty() ? "missing-field" : id.toString();
    }
}
