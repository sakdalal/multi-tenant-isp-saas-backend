package com.sak.wifi.service;

import com.sak.wifi.dto.*;
import com.sak.wifi.entity.*;
import com.sak.wifi.exception.ResourceAlreadyExistsException;
import com.sak.wifi.repository.CompanyRepository;
import com.sak.wifi.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyRepository companyRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final DemoWorkspaceService demoWorkspaceService;

    @Transactional
    public void registerUser(RegisterUserRequest request){

        if(userRepository.existsByEmail(request.getEmail())){
            throw new ResourceAlreadyExistsException("Email Already Exists");
        }

        Company company =
                companyRepository.findById(
                        request.getCompanyId()
                ).orElseThrow(
                        () -> new RuntimeException(
                                "Company not found"
                        )
                );

        String token= UUID.randomUUID().toString();

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(
                        passwordEncoder.encode(request.getPassword())
                )
                .company(company)
                .role(Role.EMPLOYEE)
                .phone(request.getPhone())
                .status(AccountStatus.UNVERIFIED)
                .verificationToken(token)
                .verificationExpiry(LocalDateTime.now().plusHours(24))
                .failedLoginAttempts(0)
                .build();

        userRepository.save(user);

        emailService.sendVerificationEmail(
                user.getEmail(),token
        );
    }



    @Transactional
    public LoginResponse demoLogin(Role requestedRole) {

        if (requestedRole != Role.ADMIN
                && requestedRole != Role.EMPLOYEE) {
            throw new RuntimeException("Invalid demo role");
        }

        // Create a fresh isolated workspace for this visitor.
        DemoWorkspace workspace =
                demoWorkspaceService.createWorkspace();

        // Find the companies copied into this workspace.
        var companies =
                companyRepository.findByDemoWorkspaceId(workspace.getId());

        User demoUser = null;

        // Find the copied account for the requested role.
        for (Company company : companies) {

            var users = userRepository.findByCompanyId(company.getId());

            for (User user : users) {

                if (user.getRole() == requestedRole) {
                    demoUser = user;
                    break;
                }
            }

            if (demoUser != null) {
                break;
            }
        }

        if (demoUser == null) {
            throw new RuntimeException(
                    "Demo account not found for " + requestedRole
            );
        }

        if (demoUser.getStatus() != AccountStatus.ACTIVE) {
            throw new RuntimeException(
                    "Demo account is not active"
            );
        }

        // Generate tokens without asking for a password.
        String accessToken =
                jwtService.generateAccessToken(demoUser);

        RefreshToken refreshToken =
                refreshTokenService.createRefreshToken(demoUser);

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .companyId(demoUser.getCompany().getId())
                .role(demoUser.getRole())
                .build();
    }


    public LoginResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(()->new RuntimeException("user not found"));

        checkAccountStatus(user);

        try{
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
        } catch (Exception e) {
            handleFailedLogin(user);
            throw new RuntimeException("Invalid credentials");
        }

        user.setFailedLoginAttempts(0);
        userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);



        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .companyId(user.getCompany().getId())
                .role(user.getRole())
                .build();
    }

    public LoginResponse refreshToken(RefreshRequest request){

        String refreshToken = request.getRefreshToken();

        RefreshToken refreshToken1= refreshTokenService.findByToken(refreshToken)
                .orElseThrow(()->new RuntimeException("Invalid Refresh Token "));

        refreshTokenService.verifyExpiration(refreshToken1);

        User user= refreshToken1.getUser();

        Company company = user.getCompany();

        if (company != null && company.getDemoWorkspace() != null) {

            DemoWorkspace workspace = company.getDemoWorkspace();

            if (!workspace.isActive()
                    || workspace.getExpiresAt() == null
                    || !workspace.getExpiresAt().isAfter(
                    java.time.LocalDateTime.now())) {

                refreshTokenService.deleteByUser(user);

                throw new RuntimeException(
                        "Demo workspace expired. Please start a new demo session."
                );
            }
        }

        if (user.getStatus()
                != AccountStatus.ACTIVE) {

            throw new RuntimeException(
                    "Account inactive"
            );
        }

        String accessToken = jwtService.generateAccessToken(user);

        return  LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken1.getToken())
                .companyId(user.getCompany().getId())
                .role(user.getRole())
                .build();

    }

    @Transactional
    public  void verifyEmail(String token){

        User user= userRepository.findByVerificationToken(token)
                .orElseThrow(()->new RuntimeException("Invalid Token"));

        if(user.getVerificationExpiry().isBefore(LocalDateTime.now())){
            throw new RuntimeException("Link Expired");
        }

        user.setStatus(AccountStatus.ACTIVE);
        user.setVerificationExpiry(null);
        user.setVerificationToken(null);
        userRepository.save(user);
    }

    private void handleFailedLogin(User user){

        user.setFailedLoginAttempts(user.getFailedLoginAttempts()+1);
        if(user.getFailedLoginAttempts()>=5){
            user.setStatus(AccountStatus.LOCKED);
            user.setLockTime(LocalDateTime.now());
        }
        userRepository.save(user);
    }

    private void checkAccountStatus(User user){
        if(user.getStatus()==AccountStatus.UNVERIFIED){
            throw new RuntimeException("Verify Email first");
        }
        if(user.getStatus()==AccountStatus.DISABLED){
            throw new RuntimeException("Account Disabled");
        }
        if(user.getStatus()==AccountStatus.LOCKED){
            if(user.getLockTime()
                    .plusMinutes(30)
                    .isBefore(
                            LocalDateTime.now()
                    ))
            {
                user.setStatus(
                        AccountStatus.ACTIVE
                );

                user.setFailedLoginAttempts(0);

                user.setLockTime(null);

                userRepository.save(user);
            }
            throw new RuntimeException("Account Locked. Try Again Later");
        }
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request){
        Optional<User> optionalUser = userRepository.findByEmail(request.getEmail());

        if(optionalUser.isEmpty()){
            return;
        }

        User user=optionalUser.get();
        String token = UUID.randomUUID().toString();

        user.setResetPasswordToken(token);
        user.setResetPasswordExpiry(LocalDateTime.now().plusMinutes(30));

        userRepository.save(user);

        emailService.sendPasswordResetEmail(user.getEmail(),token);

    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request){

        System.out.println("========== RESET PASSWORD DEBUG ==========");
        System.out.println("Token received = [" + request.getToken() + "]");
        System.out.println("Token length = " + (request.getToken() == null ?
                "NULL" : request.getToken().length()));

        Optional<User> optionalUser= userRepository
                .findByResetPasswordToken(request.getToken());

        if(optionalUser.isEmpty()){
            throw new RuntimeException("Invalid token");
        }

        User user=optionalUser.get();


        if(user.getResetPasswordExpiry().isBefore(LocalDateTime.now())){
            throw new RuntimeException("Token Expired");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword())
        );
        user.setResetPasswordToken(null);
        user.setResetPasswordExpiry(null);

        userRepository.save(user);
    }

    @Transactional
    public void logout(User user) {

        if (user == null) {
            return;
        }

        Long companyId = user.getCompany() != null
                ? user.getCompany().getId()
                : null;

        // Delete the current user's refresh token.
        refreshTokenService.deleteByUser(user);

        // Delete the complete demo workspace, if applicable.
        if (companyId != null) {
            demoWorkspaceService.deleteWorkspaceForCompany(companyId);
        }
    }

    @Transactional
    public void changePassword(String email,
                               ChangePasswordRequest request){

        User user= userRepository.findByEmail(email)
                .orElseThrow(()->
                    new RuntimeException("User not found")
                );

        if(!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())){
            throw new RuntimeException("Current Password is incorrect");
        }

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new RuntimeException(
                    "New passwords do not match"
            );
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword()
        )) {

            throw new RuntimeException(
                    "New password must be different from current password"
            );
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword())
        );

        userRepository.save(user);

    }



}
