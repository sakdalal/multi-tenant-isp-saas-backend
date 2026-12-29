package com.sak.wifi.service;

import com.sak.wifi.entity.*;
import com.sak.wifi.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DemoWorkspaceService {
    private final DemoWorkspaceRepository workspaceRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final CustomerRepository customerRepository;
    private final PlanRepository planRepository;
    private final BillRepository billRepository;
    private final ComplaintRepository complaintRepository;
    private final PaymentRepository paymentRepository;
    private final TokenRepository tokenRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;

    // Original demo companies — protected source data
    private static final Long SOURCE_EMPLOYEE_COMPANY_ID = 38L;
    private static final Long SOURCE_ADMIN_COMPANY_ID = 39L;

    private static final int WORKSPACE_EXPIRY_HOURS = 24;


    @Transactional
    public DemoWorkspace createWorkspace() {

        DemoWorkspace workspace = DemoWorkspace.builder()
                .workspaceKey(UUID.randomUUID().toString())
                .active(true)
                .build();

        workspace = workspaceRepository.saveAndFlush(workspace);

        Company sourceEmployeeCompany =
                companyRepository.findById(SOURCE_EMPLOYEE_COMPANY_ID)
                        .orElseThrow(() -> new RuntimeException(
                                "Source employee company not found"));

        Company sourceAdminCompany =
                companyRepository.findById(SOURCE_ADMIN_COMPANY_ID)
                        .orElseThrow(() -> new RuntimeException(
                                "Source admin company not found"));

        Company employeeCompany = copyCompany(sourceEmployeeCompany, workspace);
        Company adminCompany = copyCompany(sourceAdminCompany, workspace);

        employeeCompany = companyRepository.saveAndFlush(employeeCompany);
        adminCompany = companyRepository.saveAndFlush(adminCompany);

        Map<Long, Employee> employeeMap =
                copyUsersAndEmployees(
                        sourceEmployeeCompany, employeeCompany, workspace);

        copyUsersAndEmployees(
                sourceAdminCompany, adminCompany, workspace);

        Map<Long, Plan> employeePlanMap =
                copyPlans(sourceEmployeeCompany, employeeCompany);

        Map<Long, Plan> adminPlanMap =
                copyPlans(sourceAdminCompany, adminCompany);

        Map<Long, Customer> employeeCustomerMap =
                copyCustomers(
                        sourceEmployeeCompany,
                        employeeCompany,
                        employeePlanMap,
                        workspace);

        Map<Long, Customer> adminCustomerMap =
                copyCustomers(
                        sourceAdminCompany,
                        adminCompany,
                        adminPlanMap,
                        workspace);

        Map<Long, Bill> employeeBillMap =
                copyBills(
                        sourceEmployeeCompany,
                        employeeCustomerMap,
                        employeePlanMap);

        Map<Long, Bill> adminBillMap =
                copyBills(
                        sourceAdminCompany,
                        adminCustomerMap,
                        adminPlanMap);

        copyComplaints(
                sourceEmployeeCompany,
                employeeCompany,
                employeeCustomerMap,
                employeeMap);

        copyComplaints(
                sourceAdminCompany,
                adminCompany,
                adminCustomerMap,
                new HashMap<>());

        copyPayments(
                sourceEmployeeCompany,
                employeeCompany,
                employeeCustomerMap,
                employeeBillMap);

        copyPayments(
                sourceAdminCompany,
                adminCompany,
                adminCustomerMap,
                adminBillMap);

        return workspace;
    }

    private Company copyCompany(
            Company source,
            DemoWorkspace workspace) {

        Company copy = new Company();

        copy.setCompanyName(source.getCompanyName());

        copy.setEmail(
                "demo-" + workspace.getWorkspaceKey()
                        + "-" + source.getId()
                        + "@workspace.local"
        );

        copy.setPhone(source.getPhone());
        copy.setAddress(source.getAddress());
        copy.setVerified(source.isVerified());
        copy.setDemoWorkspace(workspace);

        return copy;
    }

    private Map<Long, Employee> copyUsersAndEmployees(
            Company sourceCompany,
            Company copiedCompany,
            DemoWorkspace workspace) {

        Map<Long, Employee> employeeMap = new HashMap<>();

        List<User> sourceUsers =
                userRepository.findByCompanyId(sourceCompany.getId());

        for (User sourceUser : sourceUsers) {

            // Create a unique email for this visitor
            String copiedEmail =
                    "demo-" + workspace.getWorkspaceKey()
                            + "-user-" + sourceUser.getId()
                            + "@workspace.local";

            // Copy the login account
            final User copiedUser = User.builder()
                    .name(sourceUser.getName())
                    .email(copiedEmail)
                    .password(sourceUser.getPassword())
                    .role(sourceUser.getRole())
                    .phone(sourceUser.getPhone())
                    .status(sourceUser.getStatus())
                    .failedLoginAttempts(0)
                    .company(copiedCompany)
                    .build();

            User savedUser = userRepository.saveAndFlush(copiedUser);

            // Copy the employee profile if one exists
            employeeRepository.findByUserId(sourceUser.getId())
                    .ifPresent(sourceEmployee -> {

                        Employee copiedEmployee = Employee.builder()
                                .name(sourceEmployee.getName())
                                .email(
                                        "demo-" + workspace.getWorkspaceKey()
                                                + "-employee-" + sourceEmployee.getId()
                                                + "@workspace.local"
                                )
                                .phone(sourceEmployee.getPhone())
                                .department(sourceEmployee.getDepartment())
                                .designation(sourceEmployee.getDesignation())
                                .user(savedUser)
                                .company(copiedCompany)
                                .build();

                        Employee savedEmployee =
                                employeeRepository.saveAndFlush(copiedEmployee);

                        employeeMap.put(sourceEmployee.getId(), savedEmployee);
                    });
        }

        return employeeMap;
    }

    private Map<Long, Plan> copyPlans(
            Company sourceCompany,
            Company copiedCompany) {

        Map<Long, Plan> planMap = new HashMap<>();

        List<Plan> sourcePlans =
                planRepository.findByCompanyId(sourceCompany.getId());

        for (Plan sourcePlan : sourcePlans) {

            Plan copiedPlan = Plan.builder()
                    .planName(sourcePlan.getPlanName())
                    .speedMbps(sourcePlan.getSpeedMbps())
                    .price(sourcePlan.getPrice())
                    .validityDays(sourcePlan.getValidityDays())
                    .description(sourcePlan.getDescription())
                    .company(copiedCompany)
                    .active(sourcePlan.isActive())
                    .planStatus(sourcePlan.getPlanStatus())
                    .build();

            copiedPlan = planRepository.saveAndFlush(copiedPlan);

            planMap.put(sourcePlan.getId(), copiedPlan);
        }

        return planMap;
    }

    private Map<Long, Customer> copyCustomers(
            Company sourceCompany,
            Company copiedCompany,
            Map<Long, Plan> planMap,
            DemoWorkspace workspace) {

        Map<Long, Customer> customerMap = new HashMap<>();

        List<Customer> sourceCustomers =
                customerRepository.findByCompanyId(sourceCompany.getId());

        for (Customer sourceCustomer : sourceCustomers) {

            Plan copiedPlan = sourceCustomer.getPlan() == null
                    ? null
                    : planMap.get(sourceCustomer.getPlan().getId());

            Customer copiedCustomer = Customer.builder()
                    .name(sourceCustomer.getName())
                    .email(sourceCustomer.getEmail() == null ? null :
                            "demo-" + workspace.getWorkspaceKey()
                            + "-customer-" + sourceCustomer.getId()
                            + "@workspace.local")
                    .phone(sourceCustomer.getPhone())
                    .address(sourceCustomer.getAddress())
                    .installationDate(sourceCustomer.getInstallationDate())
                    .status(sourceCustomer.getStatus())
                    .isEnabled(sourceCustomer.isEnabled())
                    .company(copiedCompany)
                    .plan(copiedPlan)
                    .profileImageUrl(sourceCustomer.getProfileImageUrl())
                    .build();

            copiedCustomer =
                    customerRepository.saveAndFlush(copiedCustomer);

            customerMap.put(sourceCustomer.getId(), copiedCustomer);
        }

        return customerMap;
    }

    private Map<Long, Bill> copyBills(
            Company sourceCompany,
            Map<Long, Customer> customerMap,
            Map<Long, Plan> planMap) {

        List<Bill> sourceBills =
                billRepository.findByCustomerCompanyId(sourceCompany.getId());

        Map<Long, Bill> billMap = new HashMap<>();

        for (Bill sourceBill : sourceBills) {

            Customer copiedCustomer =
                    sourceBill.getCustomer() == null
                            ? null
                            : customerMap.get(sourceBill.getCustomer().getId());

            Plan copiedPlan =
                    sourceBill.getPlan() == null
                            ? null
                            : planMap.get(sourceBill.getPlan().getId());

            if (copiedCustomer == null) {
                continue;
            }

            Bill copiedBill = Bill.builder()
                    .amount(sourceBill.getAmount())
                    .billingDate(sourceBill.getBillingDate())
                    .billingMonth(sourceBill.getBillingMonth())
                    .dueDate(sourceBill.getDueDate())
                    .paymentStatus(sourceBill.getPaymentStatus())
                    .customer(copiedCustomer)
                    .plan(copiedPlan)
                    .build();

            Bill savedBill = billRepository.saveAndFlush(copiedBill);

            billMap.put(sourceBill.getId(), savedBill);
        }

        return billMap;
    }

    private void copyComplaints(
            Company sourceCompany,
            Company copiedCompany,
            Map<Long, Customer> customerMap,
            Map<Long, Employee> employeeMap) {

        List<Complaint> sourceComplaints =
                complaintRepository.findByCompanyId(sourceCompany.getId());

        for (Complaint sourceComplaint : sourceComplaints) {

            Customer copiedCustomer =
                    sourceComplaint.getCustomer() == null
                            ? null
                            : customerMap.get(sourceComplaint.getCustomer().getId());

            Employee copiedEmployee =
                    sourceComplaint.getAssignedEmployee() == null
                            ? null
                            : employeeMap.get(sourceComplaint.getAssignedEmployee().getId());

            Complaint copiedComplaint = Complaint.builder()
                    .title(sourceComplaint.getTitle())
                    .description(sourceComplaint.getDescription())
                    .status(sourceComplaint.getStatus())
                    .priority(sourceComplaint.getPriority())
                    .customer(copiedCustomer)
                    .company(copiedCompany)
                    .assignedEmployee(copiedEmployee)
                    .build();

            complaintRepository.save(copiedComplaint);
        }
    }


    private void copyPayments(
            Company sourceCompany,
            Company copiedCompany,
            Map<Long, Customer> customerMap,
            Map<Long, Bill> billMap) {

        List<Payment> sourcePayments =
                paymentRepository.findByCompanyId(sourceCompany.getId());

        for (Payment sourcePayment : sourcePayments) {

            Customer copiedCustomer =
                    sourcePayment.getCustomer() == null
                            ? null
                            : customerMap.get(sourcePayment.getCustomer().getId());

            Bill copiedBill =
                    sourcePayment.getBill() == null
                            ? null
                            : billMap.get(sourcePayment.getBill().getId());

            if (copiedCustomer == null) {
                continue;
            }

            Payment copiedPayment = Payment.builder()
                    .amount(sourcePayment.getAmount())
                    .paymentDate(sourcePayment.getPaymentDate())
                    .paymentMethod(sourcePayment.getPaymentMethod())
                    .status(sourcePayment.getStatus())
                    .transactionId(sourcePayment.getTransactionId())
                    .customer(copiedCustomer)
                    .company(copiedCompany)
                    .bill(copiedBill)
                    .build();

            paymentRepository.save(copiedPayment);
        }
    }

    @Transactional
    public void deleteWorkspace(Long workspaceId) {

        DemoWorkspace workspace = workspaceRepository.findById(workspaceId)
                .orElse(null);

        if (workspace == null) {
            return;
        }

        List<Company> companies =
                companyRepository.findByDemoWorkspaceId(workspaceId);

        List<User> users =
                userRepository.findByCompanyDemoWorkspaceId(workspaceId);

        // 1. Delete refresh tokens for every copied user.
        for (User user : users) {
            tokenRepository.deleteByUser(user);
        }

        // 2. Delete workspace-level records.
        notificationRepository.deleteByDemoWorkspaceId(workspaceId);
        activityLogRepository.deleteByDemoWorkspaceId(workspaceId);

        // 3. Delete company-related records in foreign-key-safe order.
        for (Company company : companies) {

            Long companyId = company.getId();

            paymentRepository.deleteAll(
                    paymentRepository.findByCompanyId(companyId));

            complaintRepository.deleteAll(
                    complaintRepository.findByCompanyId(companyId));

            billRepository.deleteAll(
                    billRepository.findByCustomerCompanyId(companyId));

            customerRepository.deleteAll(
                    customerRepository.findByCompanyId(companyId));

            employeeRepository.deleteAll(
                    employeeRepository.findByCompanyId(companyId));

            planRepository.deleteAll(
                    planRepository.findByCompanyId(companyId));
        }

        // 4. Delete copied users and companies.
        userRepository.deleteAll(users);
        companyRepository.deleteAll(companies);

        // 5. Finally, delete the workspace record.
        workspaceRepository.delete(workspace);
    }

    @Transactional
    public void cleanupExpiredWorkspaces() {

        List<DemoWorkspace> expiredWorkspaces =
                workspaceRepository.findByActiveTrueAndExpiresAtBefore(
                        java.time.LocalDateTime.now());

        for (DemoWorkspace workspace : expiredWorkspaces) {
            deleteWorkspace(workspace.getId());
        }
    }

    @Transactional
    public void deleteWorkspaceForCompany(Long companyId) {

        Company company = companyRepository.findById(companyId)
                .orElse(null);

        if (company == null || company.getDemoWorkspace() == null) {
            return;
        }

        Long workspaceId = company.getDemoWorkspace().getId();

        deleteWorkspace(workspaceId);
    }


}
