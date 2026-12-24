package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>File Type</b> in the redesigned nHIS UI. */
public class FileType extends MasterScreen {

    public FileType(Page page) { super(page, "File Type", "/masters/common/file-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FT", "Outpatient File");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        type("cm-dur", "7", "MRD File Discard Duration (Year)");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", MRD File Discard Duration = 7 years";
    }
}
