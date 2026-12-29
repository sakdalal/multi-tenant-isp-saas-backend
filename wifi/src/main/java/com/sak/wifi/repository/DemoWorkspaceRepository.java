
package com.sak.wifi.repository;

import com.sak.wifi.entity.DemoWorkspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

@Repository
public interface DemoWorkspaceRepository
        extends JpaRepository<DemoWorkspace, Long> {

    Optional<DemoWorkspace> findByWorkspaceKey(String workspaceKey);

    Optional<DemoWorkspace> findByWorkspaceKeyAndActiveTrue(
            String workspaceKey
    );

    List<DemoWorkspace> findByActiveTrueAndExpiresAtBefore(
            LocalDateTime currentTime
    );

}
