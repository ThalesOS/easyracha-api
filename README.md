<div align="center">

# 🟠⚽ EasyRacha API - Spring Boot & JPA

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

Uma API RESTful desenvolvida em **Java** com **Spring Boot** para gerenciar partidas de futebol ("rachas"), controlar a confirmação de presença (check-in) dos jogadores e automatizar o cálculo do rateio financeiro de forma transparente e segura.  
Ideal para demonstrar a construção de um backend robusto com **arquitetura em camadas**, **segurança JWT stateless** e **persistência em MySQL**.

</div>

---

### ✍🏻 Autor

<div align="center">
  <img src="https://avatars.githubusercontent.com/u/174385896?v=4" width="200" style="border-radius:50%" alt="Foto de Thales Oliveira"/>
</div>

<div align="center">

👋 Olá, sou **Thales Oliveira**  

📍 Campina Grande, Paraíba  
🎓 ADS - UniFacisa (2° Semestre)  
💼 [LinkedIn](https://www.linkedin.com/in/thalesoliveiras)  

</div>

---

### ✨ Funcionalidades

✔️ **Arquitetura em Camadas**: `Controller`, `Service`, `Repository`, `Model`, `Security`  
✔️ **Autenticação Stateless**: Login, cadastro e controle de perfil (`ADMIN`/`PLAYER`) via **JWT (JSON Web Token)**  
✔️ **Gerenciamento de Rachas**: CRUD completo de partidas com controle de data, hora e custo da quadra (Exclusivo para `ADMIN`)  
✔️ **Check-in Inteligente**: Confirmação de presença do jogador na partida exigindo telefone/WhatsApp de contato  
✔️ **Privacidade de Dados**: Exibição dos números de contato dos jogadores na lista de rateio de forma restrita, visível **apenas** para administradores (`ADMIN`)  
✔️ **Controle de Lotação**: Bloqueio automático de novas presenças assim que a partida atinge o limite máximo de vagas definido  
✔️ **Divisão de Custos Dinâmica**: Cálculo automático e em tempo real do rateio financeiro individual da partida  
✔️ **Estatísticas Pessoais**: Contador de partidas jogadas e dashboard financeiro no perfil do usuário  

---

### 🛠️ Tecnologias

| Tecnologia            | Finalidade                                                 |
| --------------------- | ---------------------------------------------------------- |
| **Java 17**           | Linguagem de programação principal                         |
| **Spring Boot 3**     | Framework para construção da API RESTful                   |
| **Spring Security**   | Controle de acesso, CORS e segurança de endpoints           |
| **JSON Web Token**    | Autenticação stateless baseada em tokens criptografados    |
| **Spring Data JPA**   | Mapeamento objeto-relacional e queries com o banco         |
| **MySQL 8**           | Banco de dados físico para produção/persistência           |
| **H2 Database**       | Banco de dados em memória para desenvolvimento e testes    |
| **Lombok**            | Redução de código boilerplate (Getters, Setters, etc.)     |

---

### 🛠️ Arquitetura do Sistema

O sistema é estruturado em três camadas distintas para garantir a manutenibilidade e separação de conceitos:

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

### 📊 Modelo de Dados (DER)

Abaixo está o Diagrama de Entidade-Relacionamento que sustenta o banco de dados `easyracha_db`:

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

### ⚙️ Como Executar o Projeto

#### 1. Requisitos Prévios
- Java JDK 17 instalado.
- MySQL rodando localmente (para perfil `prod`).

#### 2. Configuração do MySQL
Certifique-se de que a sua instância local do MySQL está configurada de acordo com as propriedades em `src/main/resources/application.yml`:
- **Database:** `easyracha_db` (criada automaticamente caso inexistente)
- **Usuário:** `root`
- **Senha:** `root`

#### 3. Executando por Scripts Rápidos
Adicionamos scripts utilitários na raiz do projeto para facilitar o desenvolvimento:
- Run H2 (Em Memória): Executa o script `run.bat`
- Run MySQL (Produção): Executa o script `run-prod.bat`
- Compilar: Executa o script `compile.bat`

Ou via terminal convencional:
```bash
# Perfil MySQL (Prod)
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod

# Perfil H2 (Dev)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

---

### 📡 Endpoints da API

A autenticação é feita via Bearer Token JWT no header das requisições: `Authorization: Bearer <token>`.

| Tipo | Rota | Descrição | Acesso |
| :--- | :--- | :--- | :--- |
| **POST** | `/api/auth/register` | Cadastro de novos jogadores | Público |
| **POST** | `/api/auth/login` | Login com geração de Token JWT | Público |
| **GET** | `/api/auth/me` | Detalhes do perfil autenticado | Autenticado |
| **GET** | `/api/matches` | Listagem cronológica de rachas | Autenticado |
| **POST** | `/api/matches` | Criação de novos rachas | Exclusivo `ADMIN` |
| **GET** | `/api/matches/{id}` | Informações e rateio de uma partida | Autenticado |
| **DELETE**| `/api/matches/{id}` | Exclusão de uma partida | Exclusivo `ADMIN` |
| **POST** | `/api/attendances/{playerId}/{matchId}?phone=...` | Confirmar check-in informando telefone | Autenticado |
| **DELETE**| `/api/attendances/{playerId}/{matchId}` | Cancelar check-in (recalcula o rateio) | Autenticado |
