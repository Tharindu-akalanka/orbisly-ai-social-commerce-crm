# Orbisly AI Social Commerce CRM

<p align="center">
  <strong>Intelligent. Secure. Connected.</strong>
  <br />
  A multi-tenant AI-powered CRM platform built for modern social commerce businesses.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=openjdk" />
  <img src="https://img.shields.io/badge/Spring%20Boot-Backend-brightgreen?style=for-the-badge&logo=springboot" />
  <img src="https://img.shields.io/badge/PostgreSQL-Database-4169E1?style=for-the-badge&logo=postgresql" />
  <img src="https://img.shields.io/badge/Expo-Mobile-000020?style=for-the-badge&logo=expo" />
  <img src="https://img.shields.io/badge/AI-Gemini-8E75B2?style=for-the-badge&logo=google" />
</p>

---

## Overview

**Orbisly** is a security-first, reliability-focused, multi-tenant SaaS CRM designed for businesses that sell products and manage customers through social conversations.

It brings business operations into one platform, helping businesses manage customers, products, conversations, orders, payments, and customer support through a unified system.

Orbisly is being developed with a mobile-first approach, supporting Android, iOS, and responsive web experiences.

The platform is designed to support configurable business workflows rather than being restricted to a particular industry.

### Core Capabilities

- Multi-tenant business management.
- Customer relationship management (CRM).
- Configurable product catalogs and inventory.
- Conversation and message management.
- Order creation and fulfillment.
- Payment review and billing simulation.
- AI-powered business learning and customer reply generation.
- Multilingual support, including Sinhala, Tamil, and English.
- Private product media management.
- Security-focused authentication and authorization.

---

## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 17, Spring Boot |
| Database | PostgreSQL |
| Database Migration | Flyway |
| Security | Spring Security, BCrypt |
| Mobile Application | Expo / React Native |
| Web Dashboard | Responsive Web Application |
| AI Integration | Google Gemini API |
| Containerization | Docker |
| CI/CD | GitHub Actions |
| Code Security | CodeQL, Gitleaks |
| Dependency Management | Dependabot |

---

## System Architecture

```text
        Android / iOS / Web Dashboard
                    |
                    |
           Spring Boot REST API
                    |
        -------------------------
        |           |           |
     Security     Business    AI Services
        |           |           |
        -------------------------
                    |
                PostgreSQL
                    |
        -------------------------
        |           |           |
      Outbox    Webhook Inbox  Audit Log
                    |
             Provider Adapters
                    |
        -------------------------
        |          |            |
     WhatsApp   Messenger   AI / Payment
```

The architecture follows a modular backend structure with tenant isolation, controlled integrations, and durable event processing.

---

## Key Features

### 1. Multi-Tenant Architecture

- Isolated business data.
- Tenant-scoped API operations.
- Role-based access control.
- Owner and administrator management.
- Team-member provisioning.
- Session revocation and token rotation.

### 2. Customer Relationship Management

- Customer profiles.
- Channel identity mapping.
- Customer notes and tags.
- Customer assignment.
- Communication preferences.
- Conversation history.
- Search and pagination.

### 3. Product Catalog

- Generic product management.
- SKU and pricing.
- Product variants.
- Custom product attributes.
- Currency and availability settings.
- Private product media.
- Stock balances and order reservations.

### 4. Orders & Payments

- Draft order creation.
- Server-calculated order totals.
- Product and SKU snapshots.
- Payment review workflow.
- Approve, reject, and refund simulation.
- Transactional outbox events.
- Idempotent payment callbacks.

**Note:** Live payment gateway integration is disabled. Current billing and payment operations use deterministic mock states.

### 5. AI Business Assistant

Orbisly includes a business-learning system designed to understand individual business operations.

- Persistent business-learning conversations.
- Structured business knowledge.
- Owner-approved AI memories.
- Configurable customer reply styles.
- Gemini-powered reply generation.
- AI usage tracking.
- Tenant-level AI limits and kill switches.

AI-generated responses do not independently approve payments or refunds.

### 6. Multilingual Experience

The platform is designed for configurable multilingual business operations.

Supported language experiences include:

- English
- Sinhala
- Tamil

### 7. Security & Reliability

- BCrypt password hashing.
- Bearer-token authentication.
- Session revocation.
- Tenant-scoped authorization.
- Request correlation IDs.
- Immutable audit records.
- Private media storage.
- MIME and file-size validation.
- SHA-256 file verification.
- Quarantine-first media scanning.
- Webhook signature verification.
- Duplicate-event protection.
- Safe error responses.

---

## Project Structure

```text
CRM/
│
├── src/
│   ├── main/
│   │   ├── java/lk/crm/api/
│   │   │   ├── tenant/
│   │   │   ├── security/
│   │   │   ├── team/
│   │   │   ├── customer/
│   │   │   ├── identity/
│   │   │   ├── customernote/
│   │   │   ├── conversation/
│   │   │   ├── message/
│   │   │   ├── webhook/
│   │   │   ├── catalog/
│   │   │   ├── media/
│   │   │   ├── order/
│   │   │   ├── billing/
│   │   │   ├── outbox/
│   │   │   ├── audit/
│   │   │   ├── business/
│   │   │   ├── knowledge/
│   │   │   ├── ai/
│   │   │   ├── channel/
│   │   │   └── system/
│   │   │
│   │   └── resources/
│   │       └── db/migration/
│   │
│   └── test/
│
├── docs/
├── .github/
│   └── workflows/
│
├── Dockerfile
├── docker-compose.yml
└── README.md
```

---

## Getting Started

### Prerequisites

Make sure you have installed:

- Java 17
- Maven
- Docker Desktop
- Git
- Node.js (for the Expo client)

### 1. Clone the Repository

```bash
git clone https://github.com/Tharindu-akalanka/orbisly-ai-social-commerce-crm.git

cd orbisly-ai-social-commerce-crm
```

### 2. Start PostgreSQL

```bash
docker compose up -d postgres
```

### 3. Run Tests

```bash
mvn test
```

### 4. Start the Backend

```bash
mvn spring-boot:run
```

The API will be available at:

```text
http://localhost:8080
```

### 5. Environment Configuration

The application supports the following environment variables:

| Variable | Description |
|---|---|
| `DB_URL` | PostgreSQL connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `PORT` | API server port |
| `MEDIA_ROOT` | Private media storage directory |

Local development defaults:

```text
Database: crm
Username: crm
Password: crm
Port: 8080
```

Never use these development credentials in production.

---

## API Overview

Base URL:

```text
http://localhost:8080/api/v1
```

| Module | Endpoint |
|---|---|
| Registration | `/tenants` |
| Authentication | `/auth/login` |
| Session Refresh | `/auth/refresh` |
| Team Management | `/team-members` |
| Customers | `/customers` |
| Product Catalog | `/catalog/products` |
| Conversations | `/conversations` |
| Orders | `/orders` |
| Business Profile | `/business-profile` |
| Business Knowledge | `/business-knowledge/facts` |
| AI Assistant | `/ai/preview` |
| AI Usage | `/ai/usage` |
| Billing | `/billing/invoices` |
| Channel Connections | `/channel-connections` |
| Webhooks | `/test/webhooks/{channel}` |
| Audit Events | `/audit-events` |

---

## Billing Model

Orbisly Starter is designed around the following commercial model:

| Item | Price |
|---|---:|
| One-time Registration | LKR 2,500 |
| Monthly Base Subscription | LKR 2,000 |
| AI Usage | Based on measured usage |

Current development uses mock billing and payment states.

Live payment gateway integration requires explicit product-owner approval.

---

## Reliability Targets

The initial system targets include:

| Metric | Target |
|---|---:|
| Monthly API Availability | 99.9% |
| Recovery Point Objective | ≤ 5 minutes |
| Recovery Time Objective | ≤ 60 minutes |
| Durable Webhook Acceptance | p95 ≤ 2 seconds |

These are engineering targets, not verified production guarantees.

---

## Development Status

<details>
<summary><strong>Implemented</strong></summary>

- Java 17 Spring Boot backend foundation.
- PostgreSQL and Flyway migrations.
- Authentication and authorization.
- Multi-tenant customer management.
- Product catalog and variants.
- Private media metadata and storage.
- Order and payment-review workflows.
- Mock billing and invoice simulation.
- Business knowledge management.
- Gemini AI adapter and usage controls.
- Business profile versioning.
- Webhook inbox and signature verification.
- Audit logging.
- Initial responsive web dashboard.
- Expo mobile application foundations.
- GitHub Actions CI and security workflows.

</details>

<details>
<summary><strong>Remaining Development</strong></summary>

- Official WhatsApp Business Platform integration.
- Facebook Messenger integration.
- Live message delivery and reconciliation.
- PostgreSQL Row-Level Security.
- MFA and password recovery.
- External malware scanning.
- Cloud object storage.
- Courier integrations.
- Advanced inventory reconciliation.
- Advanced AI retrieval and prompt-injection defenses.
- Subscription ledger and complete billing workflows.
- Android/iOS release verification.
- Cloud infrastructure and production deployment.
- Backup restoration and disaster recovery testing.
- Load testing and independent security review.

</details>

---

## Documentation

Further technical and product documentation:

- [Product Requirements Document](docs/product-requirements-document.md)
- [Security & Reliability Blueprint](docs/security-reliability-blueprint.md)
- [Business Knowledge & AI Agent](docs/business-knowledge-ai-agent.md)
- [AI Provider & Billing Implementation](docs/ai-provider-billing-implementation.md)
- [UI/UX Requirements](docs/ui-ux-requirements.md)
- [Local Development Guide](docs/local-development.md)
- [Business Setup Implementation](docs/business-setup-implementation.md)

---

## Security Principles

Security is a core design requirement of Orbisly.

- Never commit credentials or API keys.
- Never store raw card information.
- Never expose provider tokens to clients.
- Never allow cross-tenant data access.
- Keep payment integrations disabled until approved.
- Keep AI provider credentials server-side.
- Protect customer information and private media.
- Preserve audit records for important business operations.

If you discover a security vulnerability, avoid publishing sensitive exploit details in public issues. Report it privately to the repository maintainers.

---

## Current Project Stage

Orbisly is an actively developed software project.

The current repository represents a progressing development foundation, not a finished production product.

Production deployment requires completion and verification of the remaining security, privacy, infrastructure, integration, backup, recovery, and operational requirements.

---

## License

All rights reserved.

Unless otherwise stated, this project and its source code are proprietary. No permission is granted to redistribute, modify, or commercially use the software without authorization from the copyright owner.

---

<p align="center">
  <strong>Orbisly</strong>
  <br />
  Building smarter connections between businesses and customers.
  <br /><br />
  Developed by <strong>Tharindu Akalanka</strong>
</p>
