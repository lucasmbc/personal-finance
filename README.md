# Personal Finance

Sistema de gerenciamento de finanças pessoais.

## Tecnologias

### Backend
- Java
- Spring Boot
- Spring Security
- Spring Data JPA
- PostgreSQL
- Flyway

### Frontend
- Next.js
- TypeScript
- Tailwind CSS

### Infrastructure
- Docker
- Docker Compose

## Project Structure

```text
personal-finance/
├── backend/
├── frontend/
├── infrastructure/
├── docs/
├── docker-compose.yml
└── README.md
```

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/lucasmbc/personal-finance.git
cd personal-finance
```

### 2. Configure environment variables

Create a `.env` file in the root directory.

### 3. Start PostgreSQL

```bash
docker compose up -d
```

### 4. Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

### 5. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Database](docs/DATABASE.md)
- [Requirements](docs/REQUIREMENTS.md)
