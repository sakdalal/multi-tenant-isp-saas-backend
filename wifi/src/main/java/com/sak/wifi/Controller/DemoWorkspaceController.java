
package com.sak.wifi.Controller;

import com.sak.wifi.entity.Company;
import com.sak.wifi.entity.DemoWorkspace;
import com.sak.wifi.entity.User;
import com.sak.wifi.entity.Role;
import com.sak.wifi.dto.LoginResponse;
import com.sak.wifi.repository.CompanyRepository;
import com.sak.wifi.repository.UserRepository;
import com.sak.wifi.service.AuthService;
import com.sak.wifi.service.DemoWorkspaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/demo")
@RequiredArgsConstructor
public class DemoWorkspaceController {

    private final DemoWorkspaceService demoWorkspaceService;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    @PostMapping("/workspace")
    public ResponseEntity<?> createWorkspace() {

        DemoWorkspace workspace =
                demoWorkspaceService.createWorkspace();

        List<Company> companies =
                companyRepository.findByDemoWorkspaceId(workspace.getId());

        Map<String, String> loginEmails = new HashMap<>();

        for (Company company : companies) {

            List<User> users =
                    userRepository.findByCompanyId(company.getId());

            for (User user : users) {

                if (user.getRole() == null) {
                    continue;
                }

                String role = user.getRole().name();

                if ("ADMIN".equals(role)) {
                    loginEmails.put("adminEmail", user.getEmail());
                }

                if ("EMPLOYEE".equals(role)) {
                    loginEmails.put("employeeEmail", user.getEmail());
                }
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("workspaceKey", workspace.getWorkspaceKey());
        response.put("expiresAt", workspace.getExpiresAt());
        response.putAll(loginEmails);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login/EMPLOYEE")
    public ResponseEntity<LoginResponse> loginAsEmployee() {

        return ResponseEntity.ok(
                authService.demoLogin(Role.EMPLOYEE)
        );
    }

    @PostMapping("/login/ADMIN")
    public ResponseEntity<LoginResponse> loginAsAdmin() {

        return ResponseEntity.ok(
                authService.demoLogin(Role.ADMIN)
        );
    }
}
