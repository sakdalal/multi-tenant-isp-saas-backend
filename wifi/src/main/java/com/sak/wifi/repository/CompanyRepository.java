package com.sak.wifi.repository;

import com.sak.wifi.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyRepository extends JpaRepository<Company,Long> {

    @Query("""
    SELECT c FROM Company c
    LEFT JOIN FETCH c.demoWorkspace
    WHERE c.id = :companyId
""")
    Optional<Company> findByIdWithDemoWorkspace(
            @Param("companyId") Long companyId
    );

    boolean existsByEmail(String email);

    List<Company> findByDemoWorkspaceId(Long  workspaceId);
}
