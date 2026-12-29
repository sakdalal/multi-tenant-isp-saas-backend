package com.sak.wifi.service;

import com.sak.wifi.config.TenantContext;
import com.sak.wifi.entity.ActivityLog;
import com.sak.wifi.entity.Company;
import com.sak.wifi.repository.ActivityLogRepository;
import com.sak.wifi.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final CompanyRepository companyRepository;

    public void logActivity(String action,
                            String description,
                            String performedBy) {

        ActivityLog.ActivityLogBuilder logBuilder = ActivityLog.builder()
                .action(action)
                .description(description)
                .performedBy(performedBy)
                .createdAt(LocalDateTime.now());

        Long companyId = TenantContext.getCompanyId();

        if (companyId != null) {
            Company company = companyRepository.findById(companyId)
                    .orElse(null);

            if (company != null && company.getDemoWorkspace() != null) {
                logBuilder.demoWorkspace(company.getDemoWorkspace());
            }
        }

        activityLogRepository.save(logBuilder.build());
    }
}
