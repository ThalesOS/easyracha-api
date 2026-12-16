<div align="center">

# 🟠⚽ EasyRacha API — Spring Boot & JPA

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-brightgreen)

API RESTful desenvolvida em **Java 21** com **Spring Boot 3.4.5** para gerenciamento de partidas de futebol ("rachas"), controle de check-in de jogadores, sorteio de times, gestão de pagamentos e cálculo dinâmico de rateio financeiro.

</div>

---

## 👤 Autor

- **Thales de Oliveira Silva** — ADS — UNIFACISA (Campina Grande - PB)
- **GitHub Back-end:** `https://github.com/ThalesOS/easyracha-api`
- **GitHub Front-end:** `https://github.com/ThalesOS/easyracha-front`

---

## 🌐 Aplicação Implantada (Produção)

- **Aplicação Web (Vercel):** https://easyracha-front.vercel.app
- **API REST (Render):** https://easyracha-api.onrender.com
- **Swagger UI (Produção):** https://easyracha-api.onrender.com/swagger-ui.html
- **Healthcheck:** https://easyracha-api.onrender.com/api/health

> *Nota sobre o plano gratuito do Render:* após 15 minutos sem uso, o servidor entra em modo de espera e leva ~40–50 segundos para responder na primeira requisição (o front-end envia um ping automático em `/api/health` ao abrir a tela de login e aguarda até 65s).

---

## ✨ Funcionalidades Implementadas

- **Autenticação & Segurança Stateless (JWT):** cadastro (`POST /api/auth/register`), login (`POST /api/auth/login`) e perfil autenticado (`GET /api/auth/me`) com vínculo automático `User ↔ Player`.
- **Controle de Acesso por Papel (`ADMIN` e `PLAYER`):** apenas organizadores (`ADMIN`) criam/editam/encerram/excluem rachas e confirmam pagamentos; jogadores (`PLAYER`) confirmam e cancelam apenas a própria presença.
- **Gestão de Rachas:** criação com local, modalidade (`sport`), data/hora, custo da quadra, limite de vagas, chave PIX (`pixKey`) e encerramento/reabertura (`finished`).
- **Check-in com Validações:** bloqueio automático contra check-in duplicado, partida lotada ou partida encerrada, além de atualização de telefone/WhatsApp.
- **Rateio Real e Transparente (`GET /api/matches/{id}/rateio`):** divide o valor da quadra apenas entre jogadores confirmados do tipo `CASUAL` (isentando `MONTHLY`), calcula total arrecadado (`collected`) com base nos pagamentos confirmados (`paid`), lista pendentes e protege telefones de terceiros para usuários não-admin.
- **Sorteio de Times (`GET /api/matches/{id}/teams`):** divide os jogadores confirmados em **Time A** e **Time B**.
- **Indicadores (`GET /api/matches/analytics`):** consolida total de rachas, abertos/encerrados, presenças, custo total e arrecadação.
- **Documentação Interativa OpenAPI/Swagger:** disponível em `/swagger-ui.html`.

---

## 🛠️ Stack Tecnológica

| Tecnologia | Versão / Finalidade |
| :--- | :--- |
| **Java** | JDK 21 (compatível com JDK 23 em runtime local) |
| **Spring Boot** | 3.4.5 (Web, Data JPA, Security, Validation) |
| **JJWT (`io.jsonwebtoken`)** | 0.12.6 — Tokens JWT HMAC-SHA256 |
| **MySQL 8 / H2** | Persistência em produção (`prod`) e banco em memória (`dev`/testes) |
| **SpringDoc OpenAPI** | 2.8.8 — Swagger UI |
| **JUnit 5 + Mockito + MockMvc** | Testes unitários e de integração |
| **Docker / Docker Compose** | Empacotamento e execução containerizada |

---

## 📊 Modelo de Dados

- **users**: `id`, `name`, `email` (único), `password` (BCrypt), `role` (`ADMIN` \| `PLAYER`), `player_id` (FK opcional 1:1 para `players`)
- **players**: `id`, `name`, `phone`, `type` (`CASUAL` \| `MONTHLY`)
- **matches**: `id`, `location`, `sport`, `date_time`, `court_cost`, `max_players`, `pix_key`, `finished`, `creator_name`
- **attendances**: `id`, `player_id` (FK), `match_id` (FK), `confirmed`, `paid`

---

## ⚙️ Instalação, Configuração e Execução

### 1. Pré-requisitos
- **Java JDK 21+** (ou Docker / Docker Compose)
- **MySQL 8+** (apenas caso rode com perfil `prod` sem Docker)

### 2. Variáveis de Ambiente

| Variável | Padrão Local | Descrição |
| :--- | :--- | :--- |
| `PORT` | `8080` | Porta HTTP do servidor |
| `SPRING_PROFILES_ACTIVE` | `prod` | `dev` (H2 em memória) ou `prod` (MySQL) |
| `DB_URL` | `jdbc:mysql://localhost:3306/easyracha_db?...` | URL JDBC do MySQL |
| `DB_USERNAME` | `root` | Usuário do banco |
| `DB_PASSWORD` | `8609` | Senha do banco |
| `JWT_SECRET` | *(chave padrão de dev)* | Segredo HMAC-SHA256 (>= 32 chars em produção) |
| `JWT_EXPIRATION` | `86400000` | Expiração do JWT em ms (24h) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000,http://127.0.0.1:5173` | Origens permitidas no CORS (separadas por vírgula) |

### 3. Executando Localmente com Maven Wrapper

**Modo DEV (H2 em memória — não precisa de MySQL):**
```bash
# Windows (PowerShell/CMD)
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev

# Linux/macOS
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

**Modo PROD (MySQL local) ou scripts rápidos Windows:**
- `run.bat` — executa no perfil `dev` (H2)
- `run-prod.bat` — executa no perfil `prod` (MySQL)
- `compile.bat` — compila o projeto
- `package.bat` — gera o `.jar` executável em `target/`

**Dados Iniciais (Seed Automático):** ao iniciar com o banco vazio, o [DataInitializer](src/main/java/br/com/thales/easyracha/config/DataInitializer.java) cria 6 jogadores/usuários e 3 partidas (2 abertas e 1 encerrada) para demonstração imediata:
- **Organizador (`ADMIN`):** `thales@easyracha.com` / `123456`
- **Jogador (`PLAYER`):** `carlos@easyracha.com` / `123456`

### 4. Executando com Docker Compose (API + MySQL)
```bash
docker compose up --build -d
```
A API ficará acessível em `http://localhost:8080`, com Swagger em `http://localhost:8080/swagger-ui.html` e healthcheck em `http://localhost:8080/api/health`.

---

## 🧪 Executando os Testes

Os testes utilizam `@ActiveProfiles("dev")` com H2 em memória (sem necessidade de banco externo):
```bash
.\mvnw.cmd clean test
```
Documentação completa dos cenários e evidências em [TestCasePlan.md](TestCasePlan.md).

---

## 📡 Principais Endpoints da API

| Método | Rota | Descrição | Acesso |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Status da aplicação | Público |
| `POST` | `/api/auth/register` | Cadastro de usuário e definição do cookie JWT `HttpOnly` | Público |
| `POST` | `/api/auth/login` | Autenticação e emissão de cookie JWT `HttpOnly; SameSite=Strict` | Público |
| `POST` | `/api/auth/logout` | Encerramento de sessão e limpeza do cookie JWT | Público |
| `GET` | `/api/auth/me` | Dados do usuário logado e `playerId` | Autenticado |
| `GET` | `/api/matches` | Lista rachas com telefones protegidos por perfil (DTO seguro) | Autenticado |
| `GET` | `/api/matches/analytics` | Indicadores financeiros e de partidas | Autenticado |
| `POST` | `/api/matches` | Cria novo racha | `ADMIN` |
| `PUT` | `/api/matches/{id}` | Atualiza dados de um racha | `ADMIN` |
| `PATCH` | `/api/matches/{id}/finish?finished=true` | Encerra ou reabre um racha | `ADMIN` |
| `DELETE` | `/api/matches/{id}` | Remove um racha | `ADMIN` |
| `GET` | `/api/matches/{id}/rateio` | Rateio detalhado, confirmados e pendentes | Autenticado |
| `GET` | `/api/matches/{id}/teams` | Sorteia Time A e Time B | Autenticado |
| `POST` | `/api/attendances` | Confirma check-in via JSON (`matchId`, `phone`, `playerId` do JWT) | Autenticado |
| `PATCH` | `/api/attendances/{attendanceId}/payment?paid=true` | Marca/desmarca pagamento | `ADMIN` |
| `DELETE` | `/api/attendances/{attendanceId}` | Cancela check-in | Próprio ou `ADMIN` |

---

## 🔧 Manutenção e Boas Práticas

- **Atualizar dependências / build:** rodar `.\mvnw.cmd clean package` antes de deploy.
- **Alterar segredo JWT em produção:** nunca reutilize a chave padrão de desenvolvimento; configure `JWT_SECRET` via variável de ambiente no provedor (Render/Railway/Docker).
- **CORS em produção:** inclua a URL do front-end publicado na variável `CORS_ALLOWED_ORIGINS`.
- **Logs e diagnóstico:** cheque `/api/health` e os logs do container/JVM para validar conexão JDBC e migração automática JPA (`ddl-auto: update`).
