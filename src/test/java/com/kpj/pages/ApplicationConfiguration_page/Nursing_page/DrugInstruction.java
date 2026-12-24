package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Drug Instruction</b> in the redesigned nHIS UI. */
public class DrugInstruction extends NursingScreen {

    public DrugInstruction(Page page) { super(page, "Drug Instruction", "/nursing/config/drug-instruction"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DI", "Take after breakfast");
        type("di-code", lastCode, "Code");
        type("di-desc", lastRemark, "Drug Instruction");
        return "Code = " + lastCode + ", Drug Instruction = " + lastRemark;
    }
}
