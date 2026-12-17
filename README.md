# ISP SaaS – Backend

A multi-tenant ISP (Internet Service Provider) Management System backend built using **Java, Spring Boot, Spring Security, and PostgreSQL**. The platform helps internet service providers manage customers, subscription plans, billing, payments, complaints, and business analytics through a secure REST API.

## 🚀 Features

- **Authentication & Authorization:** JWT-based authentication with access and refresh tokens.
- **Multi-Tenancy:** Company-level data isolation to ensure each ISP can access only its own data.
- **Customer Management:** Create, update, retrieve, and manage ISP customers.
- **Internet Plans:** Manage subscription plans, pricing, validity, and internet speeds.
- **Billing Management:** Generate and manage customer bills.
- **Payment Management:** Track and manage customer payments.
- **Complaint Management:** Register complaints, assign employees, and update complaint statuses.
- **Employee Management:** Manage employees and their responsibilities.
- **Analytics Dashboard:** Aggregated business metrics, revenue statistics, customer growth, and complaint analytics.
- **Redis Caching:** Improve performance through caching.
- **API Documentation:** Interactive API documentation using Swagger/OpenAPI.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Java | Backend programming |
| Spring Boot | Application framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database operations |
| Hibernate | ORM |
| PostgreSQL | Relational database |
| Redis | Caching |
| JWT | Secure authentication |
| Maven | Dependency management |
| Docker | Containerization |
| Swagger/OpenAPI | API documentation |

## 🏗️ Project Architecture

The backend follows a layered architecture:

```text
src/main/java/com/sak/wifi/
│
├── config/          # Application configuration
├── controller/      # REST API endpoints
├── service/         # Business logic
├── repository/      # Database access
├── entity/          # JPA entities
├── dto/             # Data Transfer Objects
├── security/        # JWT and security configuration
├── exception/       # Global exception handling
└── util/            # Utility classes
```

## 🔐 Multi-Tenancy Architecture

The application implements multi-tenancy using company-level data isolation.

- `TenantFilter` intercepts incoming requests.
- `TenantContext` maintains the current company context.
- JWT authentication identifies the authenticated user.
- Company-scoped repository queries restrict access to tenant-specific data.

This ensures that one ISP cannot access another ISP's customers, payments, plans, or complaints.

## ⚙️ Getting Started

### Prerequisites

- Java 17 or compatible version required by the project
- Maven
- PostgreSQL
- Redis (if caching is enabled)

### 1. Clone the repository

```bash
git clone https://github.com/sakdalal/multi-tenant-isp-saas-backend.git
cd multi-tenant-isp-saas-backend
```

### 2. Configure environment variables

Configure the database, JWT, email, and Redis settings in your environment or application properties.

Example:

```env
DB_URL=jdbc:postgresql://localhost:5432/isp_saas
DB_USERNAME=postgres
DB_PASSWORD=your_password

JWT_SECRET=your_secret_key

MAIL_USERNAME=your_email
MAIL_PASSWORD=your_email_password
```

Use your project's actual environment variable names and configuration.

### 3. Run the application

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

The application runs on:

```text
http://localhost:8080
```

## 📖 API Documentation

Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

## ☁️ Deployment

- Backend: Render
- Database: Neon PostgreSQL
- Caching: Redis

## 🎯 Learning Outcomes

- Designed RESTful APIs using Spring Boot.
- Implemented JWT authentication and role-based authorization.
- Developed multi-tenant architecture and company-level data isolation.
- Worked with relational database modelling and Hibernate.
- Implemented caching using Redis.
- Containerized the application using Docker.

## 👩‍💻 Author

**Sakshi Dalal**

- GitHub: https://github.com/sakdalal

---

If you find this project useful, feel free to explore the repository!
