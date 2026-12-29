
package com.sak.wifi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DemoWorkspaceCleanupScheduler {

    private final DemoWorkspaceService demoWorkspaceService;

    @Scheduled(fixedDelay = 900000)
    public void cleanupExpiredWorkspaces() {
        demoWorkspaceService.cleanupExpiredWorkspaces();
    }
}
