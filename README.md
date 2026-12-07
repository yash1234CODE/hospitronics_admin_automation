# College Administration Portal — Selenium Java Automation

Automated Selenium 4 + TestNG Page Object Model (POM) test suite for [https://college.hospitronicbio.com/](https://college.hospitronicbio.com/).

## Coverage (Login + 13 Administration Workflows)

0. **Login (`LoginTest`)**: Password visibility toggle, Forgot Password modal, invalid login validation, and College Admin login.
1. **Academic Setup (`AcademicSetupWorkflowTest`)**: Degree & Courses → Academic Years → Academic Terms (Phases) → Subjects Master → Student Batches
2. **Faculty & Staff (`FacultyStaffWorkflowTest`)**: Departments → Designations → Employment Types → Faculty Directory
3. **Student Directory (`StudentDirectoryWorkflowTest`)**: Students Overview → Student List
4. **Timetable & Schedule (`TimetableScheduleWorkflowTest`)**: Lectures Master → Lecture Schedules → Timetable View & Export
5. **Clinical & Practical (`ClinicalPracticalWorkflowTest`)**: Batch Groups & Split → Clinical Rotations → Logbook Manager
6. **Examinations & Results (`ExaminationsResultsWorkflowTest`)**: Examinations Schedule → Exam Results Entry → Student Promotions → Student Backlogs
7. **Assessments & Tests (`AssessmentsTestsWorkflowTest`)**: Question Bank → Online Tests & Quizzes → Online Tests Results
8. **Assignments (`AssignmentsWorkflowTest`)**: Assignments Directory → Submissions & Results
9. **Central Library (`CentralLibraryWorkflowTest`)**: Book Catalogue → Borrow Requests → Issued Books Tracking
10. **Campus Broadcast (`CampusBroadcastWorkflowTest`)**: Events & Calendar → Notice Board → Custom Notification
11. **Student Doubts (`StudentDoubtsWorkflowTest`)**: Student Doubt Management
12. **Helpdesk (`HelpdeskWorkflowTest`)**: Ticket Directory → Support Management (`#support`)
13. **Administration (`AdministrationWorkflowTest`)**: College Profile → Access Control & Staff

## Configuration

Update `src/test/resources/config.properties` (or pass `-D` system properties):
- `base.url=https://college.hospitronicbio.com/`
- `admin.email=...`
- `admin.password=...`
- `headless=false` (override with `-Dheadless=true`)

## Running Tests

```powershell
# Run full suite with visible Chrome
.\run-tests.ps1

# Run full suite in headless Chrome
.\run-tests.ps1 -Headless

# Run a single workflow test class
.\run-tests.ps1 -Headless -Test AcademicSetupWorkflowTest

# Run and automatically open the generated HTML report
.\run-tests.ps1 -Headless -OpenReport
```

## Reports & Screenshots

Every test run automatically generates:
- `reports/latest-report.html` — self-contained HTML dashboard with pass/fail/skip summary cards, status filters, search, error traces, and clickable screenshot thumbnails.
- `reports/TestReport_<timestamp>.html` — timestamped archive for each run.
- `reports/screenshots/<timestamp>/` — PNG screenshots captured automatically for **every** executed test (`PASS`, `FAIL`, and `SKIP`).
