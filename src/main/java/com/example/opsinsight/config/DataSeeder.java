package com.example.opsinsight.config;

import com.example.opsinsight.entity.Department;
import com.example.opsinsight.entity.Employee;
import com.example.opsinsight.entity.OperationalTask;
import com.example.opsinsight.enums.TaskPriority;
import com.example.opsinsight.enums.TaskStatus;
import com.example.opsinsight.repository.DepartmentRepository;
import com.example.opsinsight.repository.EmployeeRepository;
import com.example.opsinsight.repository.OperationalTaskRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataSeeder implements ApplicationRunner {
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final OperationalTaskRepository taskRepository;

    public DataSeeder(DepartmentRepository departmentRepository,
                      EmployeeRepository employeeRepository,
                      OperationalTaskRepository taskRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedDepartments();
        seedEmployees();
        seedTasks();
    }

    private void seedDepartments() {
        seedDepartment("Operations", "OPS", "Coordinates day-to-day operational execution and service delivery.", "Maya Patel");
        seedDepartment("Finance", "FIN", "Manages budgeting, reporting, accounts and financial controls.", "Daniel Kim");
        seedDepartment("Human Resources", "HR", "Supports talent, culture, workforce planning and employee experience.", "Sophia Martinez");
        seedDepartment("Information Technology", "IT", "Maintains infrastructure, applications, security and technical support.", "Ethan Brooks");
        seedDepartment("Sales", "SAL", "Drives customer growth, pipeline management and account relationships.", "Olivia Chen");
        seedDepartment("Customer Experience", "CX", "Improves customer journeys, support quality and retention.", "Noah Williams");
    }

    private void seedDepartment(String name, String code, String description, String manager) {
        if (departmentRepository.findByCodeIgnoreCase(code).isPresent()) {
            return;
        }
        Department department = new Department();
        department.setName(name);
        department.setCode(code);
        department.setDescription(description);
        department.setManager(manager);
        department.setActive(true);
        department.setCreatedAt(LocalDateTime.now().minusMonths(10));
        departmentRepository.save(department);
    }

    private void seedEmployees() {
        seedEmployee("Maya Patel", "maya.patel@opsinsight.example", "Operations Director", "OPS", 40, "2021-03-15");
        seedEmployee("Aisha Rahman", "aisha.rahman@opsinsight.example", "Operations Analyst", "OPS", 40, "2022-07-11");
        seedEmployee("Marcus Lee", "marcus.lee@opsinsight.example", "Supply Chain Coordinator", "OPS", 40, "2023-01-23");
        seedEmployee("Daniel Kim", "daniel.kim@opsinsight.example", "Finance Director", "FIN", 40, "2020-11-02");
        seedEmployee("Priya Nair", "priya.nair@opsinsight.example", "Senior Accountant", "FIN", 40, "2022-02-14");
        seedEmployee("Liam O'Connor", "liam.oconnor@opsinsight.example", "Financial Analyst", "FIN", 36, "2023-06-19");
        seedEmployee("Sophia Martinez", "sophia.martinez@opsinsight.example", "HR Director", "HR", 40, "2021-05-10");
        seedEmployee("Grace Turner", "grace.turner@opsinsight.example", "Talent Acquisition Lead", "HR", 40, "2022-09-05");
        seedEmployee("Benjamin Scott", "benjamin.scott@opsinsight.example", "People Operations Specialist", "HR", 36, "2024-02-12");
        seedEmployee("Ethan Brooks", "ethan.brooks@opsinsight.example", "IT Director", "IT", 40, "2020-08-17");
        seedEmployee("Zara Ahmed", "zara.ahmed@opsinsight.example", "Senior Systems Engineer", "IT", 40, "2021-10-04");
        seedEmployee("Lucas Rossi", "lucas.rossi@opsinsight.example", "Security Analyst", "IT", 40, "2023-04-24");
        seedEmployee("Olivia Chen", "olivia.chen@opsinsight.example", "Sales Director", "SAL", 40, "2021-01-18");
        seedEmployee("Mateo Garcia", "mateo.garcia@opsinsight.example", "Account Executive", "SAL", 40, "2022-12-01");
        seedEmployee("Amelia Davis", "amelia.davis@opsinsight.example", "Sales Development Representative", "SAL", 36, "2024-05-20");
        seedEmployee("Noah Williams", "noah.williams@opsinsight.example", "Customer Experience Director", "CX", 40, "2021-06-07");
        seedEmployee("Emily Foster", "emily.foster@opsinsight.example", "Customer Success Manager", "CX", 40, "2022-08-29");
        seedEmployee("Samuel Adeyemi", "samuel.adeyemi@opsinsight.example", "Support Operations Analyst", "CX", 36, "2023-11-13");
    }

    private void seedEmployee(String name, String email, String designation,
                              String departmentCode, double capacity, String joiningDate) {
        if (employeeRepository.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }
        Department department = departmentRepository.findByCodeIgnoreCase(departmentCode)
                .orElseThrow(() -> new IllegalStateException("Missing seed department: " + departmentCode));
        Employee employee = new Employee();
        employee.setName(name);
        employee.setEmail(email);
        employee.setDesignation(designation);
        employee.setDepartment(department);
        employee.setWeeklyCapacityHours(capacity);
        employee.setJoiningDate(LocalDate.parse(joiningDate));
        employee.setActive(true);
        employeeRepository.save(employee);
    }

    private void seedTasks() {
        LocalDateTime now = LocalDateTime.now();
        seedTask("Finalize quarterly operations review", "Consolidate KPI results and prepare the leadership review pack.", "OPS", "maya.patel@opsinsight.example", TaskPriority.HIGH, TaskStatus.IN_PROGRESS, -10, 5, 8);
        seedTask("Reconcile vendor payments", "Resolve outstanding purchase ledger discrepancies before month-end.", "FIN", "priya.nair@opsinsight.example", TaskPriority.CRITICAL, TaskStatus.DELAYED, -12, -3, 6);
        seedTask("Publish annual workforce plan", "Complete headcount forecasts and hiring priorities for the next fiscal year.", "HR", "sophia.martinez@opsinsight.example", TaskPriority.HIGH, TaskStatus.IN_PROGRESS, -8, 12, 10);
        seedTask("Patch production authentication service", "Apply security updates and validate the authentication deployment.", "IT", "zara.ahmed@opsinsight.example", TaskPriority.CRITICAL, TaskStatus.COMPLETED, -18, -10, 5);
        seedTask("Prepare enterprise account proposal", "Create the commercial proposal for the Northwind enterprise renewal.", "SAL", "mateo.garcia@opsinsight.example", TaskPriority.HIGH, TaskStatus.PENDING, -4, 8, 7);
        seedTask("Analyze customer churn signals", "Review churn indicators and identify the highest-risk accounts.", "CX", "emily.foster@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.IN_PROGRESS, -9, 4, 9);
        seedTask("Optimize warehouse handoff process", "Map the receiving-to-storage workflow and remove repeat delays.", "OPS", "marcus.lee@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.PENDING, -6, 15, 12);
        seedTask("Complete tax provision estimate", "Update regional tax estimates and document key assumptions.", "FIN", "liam.oconnor@opsinsight.example", TaskPriority.HIGH, TaskStatus.PENDING, -5, 10, 8);
        seedTask("Launch manager feedback program", "Configure survey questions and communicate the pilot schedule.", "HR", "grace.turner@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.IN_PROGRESS, -7, 9, 6);
        seedTask("Upgrade backup monitoring", "Add alerting coverage for backup failures and retention gaps.", "IT", "lucas.rossi@opsinsight.example", TaskPriority.HIGH, TaskStatus.DELAYED, -15, -2, 7);
        seedTask("Refresh regional sales forecast", "Validate pipeline stages and update the regional revenue forecast.", "SAL", "olivia.chen@opsinsight.example", TaskPriority.HIGH, TaskStatus.COMPLETED, -20, -12, 6);
        seedTask("Implement service escalation workflow", "Define ownership and response targets for priority customer cases.", "CX", "samuel.adeyemi@opsinsight.example", TaskPriority.CRITICAL, TaskStatus.IN_PROGRESS, -11, 3, 11);
        seedTask("Audit operational SOP compliance", "Review current procedures and record non-compliance findings.", "OPS", "aisha.rahman@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.COMPLETED, -25, -16, 10);
        seedTask("Close monthly expense accounts", "Finalize expense allocations and send the close checklist.", "FIN", "daniel.kim@opsinsight.example", TaskPriority.HIGH, TaskStatus.COMPLETED, -30, -21, 5);
        seedTask("Onboard summer interns", "Prepare equipment, access and orientation sessions for new interns.", "HR", "benjamin.scott@opsinsight.example", TaskPriority.LOW, TaskStatus.PENDING, -3, 18, 6);
        seedTask("Document disaster recovery runbook", "Update recovery steps and assign validation owners.", "IT", "ethan.brooks@opsinsight.example", TaskPriority.CRITICAL, TaskStatus.PENDING, -7, 20, 14);
        seedTask("Qualify inbound partner leads", "Score and route new partner leads to the right account owners.", "SAL", "amelia.davis@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.IN_PROGRESS, -5, 7, 5);
        seedTask("Review knowledge base gaps", "Identify unanswered customer topics and assign content owners.", "CX", "noah.williams@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.COMPLETED, -16, -8, 8);
        seedTask("Benchmark vendor lead times", "Compare supplier lead times and recommend buffer adjustments.", "OPS", "marcus.lee@opsinsight.example", TaskPriority.LOW, TaskStatus.PENDING, -2, 25, 7);
        seedTask("Validate procurement controls", "Test approval thresholds and document control exceptions.", "FIN", "priya.nair@opsinsight.example", TaskPriority.HIGH, TaskStatus.IN_PROGRESS, -13, 6, 9);
        seedTask("Update compensation bands", "Review market benchmarks and prepare revised salary ranges.", "HR", "sophia.martinez@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.DELAYED, -18, -4, 12);
        seedTask("Retire legacy VPN gateway", "Migrate remaining users and decommission the legacy gateway.", "IT", "zara.ahmed@opsinsight.example", TaskPriority.HIGH, TaskStatus.IN_PROGRESS, -14, 11, 16);
        seedTask("Create partner referral campaign", "Define audience, offers and tracking for the referral campaign.", "SAL", "olivia.chen@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.PENDING, -4, 14, 9);
        seedTask("Publish quarterly customer scorecard", "Summarize satisfaction, resolution and retention performance.", "CX", "emily.foster@opsinsight.example", TaskPriority.HIGH, TaskStatus.COMPLETED, -22, -14, 7);
        seedTask("Complete service capacity forecast", "Forecast workload and staffing requirements for the next quarter.", "OPS", "aisha.rahman@opsinsight.example", TaskPriority.HIGH, TaskStatus.IN_PROGRESS, -8, 13, 10);
        seedTask("Automate monthly variance report", "Build the recurring variance report and reconcile source totals.", "FIN", "liam.oconnor@opsinsight.example", TaskPriority.MEDIUM, TaskStatus.PENDING, -3, 16, 11);
        seedTask("Review employee wellbeing survey", "Analyze survey themes and propose a focused action plan.", "HR", "grace.turner@opsinsight.example", TaskPriority.LOW, TaskStatus.COMPLETED, -28, -19, 6);
        seedTask("Conduct endpoint security review", "Evaluate endpoint controls and track remediation items.", "IT", "lucas.rossi@opsinsight.example", TaskPriority.CRITICAL, TaskStatus.DELAYED, -17, -1, 8);
    }

    private void seedTask(String title, String description, String departmentCode,
                          String employeeEmail, TaskPriority priority, TaskStatus status,
                          int createdDaysAgo, int dueDaysFromNow, double estimatedHours) {
        if (taskRepository.existsByTitle(title)) {
            return;
        }
        Department department = departmentRepository.findByCodeIgnoreCase(departmentCode)
                .orElseThrow(() -> new IllegalStateException("Missing seed department: " + departmentCode));
        Employee employee = employeeRepository.findByEmailIgnoreCase(employeeEmail)
                .orElseThrow(() -> new IllegalStateException("Missing seed employee: " + employeeEmail));
        LocalDateTime now = LocalDateTime.now();
        OperationalTask task = new OperationalTask();
        task.setTitle(title);
        task.setDescription(description);
        task.setDepartment(department);
        task.setAssignedEmployee(employee);
        task.setPriority(priority);
        task.setStatus(status);
        task.setCreatedAt(now.plusDays(createdDaysAgo));
        task.setDueDate(now.plusDays(dueDaysFromNow));
        task.setEstimatedHours(estimatedHours);
        if (status == TaskStatus.COMPLETED) {
            task.setCompletedAt(now.plusDays(Math.min(dueDaysFromNow, -1)));
        }
        taskRepository.save(task);
    }
}
