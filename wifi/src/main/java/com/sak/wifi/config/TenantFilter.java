package com.sak.wifi.config;

import com.sak.wifi.entity.Company;
import com.sak.wifi.repository.CompanyRepository;
import com.sak.wifi.security.CustomUserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class TenantFilter extends OncePerRequestFilter {

    private final CompanyRepository companyRepository;

    public TenantFilter(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();
        System.out.println("TenantFilter path: " + path);

        if (request.getRequestURI().equals("/demo/workspace")) {
            return true;
        }

        return path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/auth/")
                || path.startsWith("/demo/login/")
                || path.equals("/company")
                || path.equals("/actuator/health")
                || path.startsWith("/actuator/health/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String companyIdHeader= request.getHeader("X-Company-Id");

        try{

            Authentication authentication =
                    SecurityContextHolder.getContext()
                            .getAuthentication();

            if (authentication == null
                    || !authentication.isAuthenticated()
                    || !(authentication.getPrincipal()
                    instanceof CustomUserPrincipal principal)) {

                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Authentication required"
                );
                return;
            }


            if (companyIdHeader == null
                    || companyIdHeader.isBlank()) {

                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "X-Company-Id header is required"
                );
                return;
            }

            Long requestedCompanyId;

            try {
                requestedCompanyId =
                        Long.parseLong(companyIdHeader.trim());

                if (requestedCompanyId <= 0) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException ex) {

                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid X-Company-Id"
                );
                return;
            }

            // 3. Get user's authorized company
            Long authorizedCompanyId =
                    principal.getCompanyId();

            System.out.println("===== TENANT DEBUG =====");
            System.out.println("User Email: " + principal.getUsername());
            System.out.println("User ID: " + principal.getUserId());
            System.out.println("User Role: " + principal.getRole());
            System.out.println("Requested Company ID: " + requestedCompanyId);
            System.out.println("Authorized Company ID: " + authorizedCompanyId);
            System.out.println("========================");

            // 4. Handle SUPER_ADMIN
            if ("SUPER_ADMIN".equals(principal.getRole())) {

                if (authorizedCompanyId == null) {

                    response.sendError(
                            HttpServletResponse.SC_FORBIDDEN,
                            "SUPER_ADMIN requires explicit tenant authorization"
                    );
                    return;
                }
            }

            // 5. Reject users without company association
            if (authorizedCompanyId == null) {

                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "User is not associated with a company"
                );
                return;
            }

            // 6. Verify company ownership
            if (!authorizedCompanyId.equals(requestedCompanyId)) {

                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to access this company"
                );
                return;
            }

            // 6A. Validate demo workspace expiry
            Optional<Company> companyOptional =
                    companyRepository.findById(authorizedCompanyId);

            Company company = companyRepository
                    .findByIdWithDemoWorkspace(authorizedCompanyId)
                    .orElse(null);

            if (company == null) {
                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Company not found"
                );
                return;
            }

            if (company.getDemoWorkspace() != null) {

                var workspace = company.getDemoWorkspace();

                if (!workspace.isActive()
                        || workspace.getExpiresAt() == null
                        || !workspace.getExpiresAt().isAfter(
                        java.time.LocalDateTime.now())) {

                    response.sendError(
                            HttpServletResponse.SC_UNAUTHORIZED,
                            "Demo workspace expired. Please start a new demo session."
                    );
                    return;
                }
            }

            // 7. Set verified company ID
            TenantContext.setCompanyId(authorizedCompanyId);

            // 8. Continue request
            filterChain.doFilter(request, response);

        } finally {

            // 9. Always clear tenant context
            TenantContext.clear();
        }

    }
}
