# EasyRacha API 🟠⚽

A API do **EasyRacha** é o motor back-end desenvolvido em Java com Spring Boot que gerencia partidas de futebol ("rachas"), controla a confirmação de presença (check-in) dos jogadores e automatiza o cálculo do rateio financeiro de forma transparente e segura.

## 🚀 Tecnologias e Recursos

- **Java 17** & **Spring Boot 3**
- **Spring Security** com autenticação baseada em **JWT (JSON Web Token)**
- **Spring Data JPA** para mapeamento objeto-relacional
- **MySQL 8** (Banco de dados de produção)
- **H2 Database** (Banco de dados em memória para desenvolvimento/testes rápidos)
- **Lombok** para redução de código boilerplate
- **Validation (Jakarta)** para validação de dados de entrada

---

## 🛠️ Arquitetura do Sistema

O back-end foi estruturado seguindo os princípios de **Clean Architecture** e responsabilidade única.

```mermaid
graph TD
    subgraph Client ["Client Side (Mobile-First Web)"]
        FE["React + Vite App (Port 3000)"]
        Context["AuthContext (JWT Status & State)"]
    end

    subgraph Server ["Server Side (Spring Boot REST API)"]
        Security["Spring Security + JWT Filter (Port 8080)"]
        Controllers["REST Controllers (Auth, Match, Attendance, Player)"]
        Services["Business Logic Services"]
        Repositories["Spring Data JPA Repositories"]
    end

    subgraph Data ["Data Persistence Layer"]
        DB[("MySQL Database (Port 3306)")]
    end

    FE -->|HTTP Requests with JWT Bearer Token| Security
    Security --> Controllers
    Controllers --> Services
    Services --> Repositories
    Repositories -->|JDBC/Hibernate| DB
    Context -.-> FE
```

---

## 📊 Modelo de Dados (DER)

Abaixo está a estrutura do banco de dados relacional que sustenta as regras de negócio:

```mermaid
erDiagram
    USERS {
        Long id PK
        String username UK
        String password
    }
    ROLES {
        Long id PK
        String name UK
    }
    PLAYERS {
        Long id PK
        String name
        String phone
        String position
        Integer age
        Double evaluation
        Long user_id FK
    }
    MATCHES {
        Long id PK
        String description
        LocalDate date
        LocalTime time
        Double court_cost
        Integer max_players
        Boolean finished
    }
    ATTENDANCES {
        Long id PK
        Long player_id FK
        Long match_id FK
        Boolean confirmed
    }

    USERS ||--|{ ROLES : "has roles"
    USERS ||--|| PLAYERS : "is associated with"
    PLAYERS ||--|{ ATTENDANCES : "registers"
    MATCHES ||--|{ ATTENDANCES : "contains"
```

---

## ⚙️ Como Executar o Projeto

O projeto possui dois perfis principais do Spring (Profiles) para execução:

### 1. Requisitos Prévios
- Java JDK 17 ou superior instalado.
- Maven (ou usar o Maven Wrapper `./mvnw` incluso).
- MySQL rodando localmente (para o perfil de produção).

### 2. Configurando o Banco de Dados MySQL (Perfil de Produção - Padrão)
O banco de dados principal é o MySQL. Certifique-se de que a instância local está rodando nos seguintes parâmetros ou ajuste-os no arquivo `src/main/resources/application.yml`:
- **Porta:** `3306`
- **Database:** `easyracha_db` (o Hibernate criará automaticamente caso não exista: `createDatabaseIfNotExist=true`)
- **Usuário:** `root`
- **Senha:** `root`

### 3. Scripts de Execução Rápida
Criamos scripts utilitários na raiz do projeto para facilitar o seu dia a dia:

- **`run.bat`**: Inicia o projeto utilizando o perfil de desenvolvimento em memória (**H2**). Não necessita de MySQL instalado.
- **`run-prod.bat`**: Inicia o projeto utilizando o perfil de produção (**MySQL**).
- **`compile.bat`**: Compila e valida o código do projeto.
- **`package.bat`**: Compila e gera o arquivo `.jar` otimizado para produção.

Ou execute manualmente pelo terminal:
```bash
# Executar com Perfil MySQL (Prod)
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod

# Executar com Perfil H2 (Dev)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

---

## 📡 Endpoints da API

A autenticação é feita via Bearer Token JWT no header das requisições: `Authorization: Bearer <seu_token>`.

### 🔑 Autenticação & Usuários
- `POST /api/auth/register` - Cadastro de novos usuários (Jogadores).
- `POST /api/auth/login` - Login que retorna o token JWT.
- `GET /api/auth/me` - Retorna o perfil completo do usuário logado (nome, função, telefone).

### ⚽ Partidas (Rachas)
- `GET /api/matches` - Listagem geral de partidas cadastradas.
- `POST /api/matches` - Criação de uma nova partida (Exclusivo para `ADMIN`).
- `GET /api/matches/{id}` - Detalhes específicos de uma partida com rateio calculado.
- `DELETE /api/matches/{id}` - Exclusão de partida (Exclusivo para `ADMIN`).

### 📝 Presenças (Check-in)
- `POST /api/attendances/{playerId}/{matchId}?phone={telefone}` - Registra o check-in do jogador na partida (solicita ou atualiza o telefone do jogador).
- `DELETE /api/attendances/{playerId}/{matchId}` - Cancela a presença do jogador na partida.
