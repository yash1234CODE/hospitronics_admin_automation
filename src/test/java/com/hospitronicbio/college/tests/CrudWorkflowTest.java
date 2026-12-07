package com.hospitronicbio.college.tests;

import com.hospitronicbio.college.base.BaseTest;
import com.hospitronicbio.college.base.CrudLifecycle;
import com.hospitronicbio.college.config.ConfigReader;
import com.hospitronicbio.college.pages.CrudPage;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;

/**
 * Full CRUD end-to-end tests. These WRITE to the live site, so they only run with -Dcrud=true
 * (run-tests.ps1 -Crud). Every record is named AutoTestXXXX (letters only) and is deleted at the end of each test.
 *
 * Optional: -Dcrud.modules=departments,designations   run only some modules
 *           -Dcrud.negative=false                      skip the empty-form validation check
 */
public class CrudWorkflowTest extends BaseTest {

    @Override
    protected boolean requiresAuthenticatedSession() {
        return ConfigReader.getBoolean("crud", false);
    }

    private void runModule(String key, String section, String item, String hash, String heading, String[] createKeywords) {
        runModule(key, section, item, hash, heading, createKeywords, Collections.emptyMap());
    }

    private void runModule(String key, String section, String item, String hash, String heading,
                           String[] createKeywords, Map<String, String> overrides) {
        if (!ConfigReader.getBoolean("crud", false)) {
            throw new SkipException("CRUD tests write to the live site. Enable with -Dcrud=true (run-tests.ps1 -Crud).");
        }
        String only = ConfigReader.get("crud.modules");
        if (!only.isEmpty() && !Arrays.asList(only.toLowerCase(Locale.ROOT).split("\\s*,\\s*")).contains(key)) {
            throw new SkipException("Module '" + key + "' not selected via -Dcrud.modules=" + only);
        }
        navigateAndVerifyModule(section, item, hash, heading);
        CrudPage crud = new CrudPage(driver);
        if (key.equals("academicyears")) {
            crud.useYearNames();
        }
        if (key.equals("terms")) {
            crud.useShortDates();
        }
        CrudLifecycle.run(crud, item, createKeywords, overrides,
                ConfigReader.getBoolean("crud.negative", true));
    }

    @Test(priority = 1, description = "CRUD 2.1 Departments: empty-form validation, create, edit, toggle status, delete")
    public void testDepartmentsCrud() {
        runModule("departments", "Faculty & Staff", "Departments", "faculty-departments", "Departments",
                new String[]{"Create", "Add"});
    }

    @Test(priority = 2, description = "CRUD 2.2 Designations: empty-form validation, create, edit, toggle status, delete")
    public void testDesignationsCrud() {
        runModule("designations", "Faculty & Staff", "Designations", "faculty-designations", "Designations",
                new String[]{"Create", "Add"});
    }

    @Test(priority = 3, description = "CRUD 2.3 Employment Types: empty-form validation, create, edit, toggle status, delete")
    public void testEmploymentTypesCrud() {
        runModule("employmenttypes", "Faculty & Staff", "Employment Types", "faculty-employment-types", "Employment Types",
                new String[]{"Create", "Add"});
    }

    @Test(priority = 4, description = "CRUD 1.1 Degree & Courses: empty-form validation, create, edit, toggle status, delete")
    public void testCoursesCrud() {
        runModule("courses", "Academic Setup", "Degree & Courses", "academic-courses", "Degree & Courses",
                new String[]{"Create", "Add Course"});
    }

    @Test(priority = 5, description = "CRUD 1.2 Academic Years: empty-form validation, create, edit, toggle status, delete")
    public void testAcademicYearsCrud() {
        runModule("academicyears", "Academic Setup", "Academic Years", "academic-years", "Academic Years",
                new String[]{"Create", "Add"});
    }

    @Test(priority = 6, description = "CRUD 1.3 Academic Terms: empty-form validation, create, edit, toggle status, delete")
    public void testTermsCrud() {
        runModule("terms", "Academic Setup", "Academic Terms (Phases)", "academic-terms", "Academic Terms",
                new String[]{"Create", "Add"});
    }

    @Test(priority = 7, description = "CRUD 1.4 Subjects Master: empty-form validation, create, edit, toggle status, delete")
    public void testSubjectsCrud() {
        runModule("subjects", "Academic Setup", "Subjects Master", "academic-subjects", "Subjects Master",
                new String[]{"Create", "Add"}, Collections.singletonMap("code", "{alnum}"));
    }

    @Test(priority = 8, description = "CRUD 1.5 Student Batches: empty-form validation, create, edit, toggle status, delete")
    public void testStudentBatchesCrud() {
        runModule("batches", "Academic Setup", "Student Batches", "academic-batches", "Student Batches",
                new String[]{"Create", "Add"});
    }
}