# Documento de Requisitos Consolidados - EasyRacha 🟠📋

Este documento consolida todos os requisitos, especificações técnicas e decisões de arquitetura acumulados ao longo do desenvolvimento do projeto **EasyRacha**.

---

## 1. Visão Geral do Projeto

O **EasyRacha** é uma plataforma mobile-first desenvolvida para sanar um problema recorrente entre praticantes de futebol amador: a organização de "rachas" semanais, o controle de presenças e a divisão financeira transparente (rateio).

### Problemas Resolvidos:
- Falta de controle sobre a quantidade de jogadores confirmados (gerando superlotação ou falta de gente).
- Inadimplência ou esquecimento de pagamentos do rateio da quadra.
- Cálculos manuais complexos de divisão financeira.
- Exposição excessiva de dados pessoais de contato dos jogadores.

---

## 2. Requisitos Funcionais (RF)

| ID | Requisito | Descrição | Nível de Acesso |
| :--- | :--- | :--- | :--- |
| **RF01** | **Autenticação e Perfis** | O sistema deve permitir o cadastro e login de usuários, distinguindo perfis de **ADMIN** (organizador) e **PLAYER** (jogador). | Público |
| **RF02** | **Gerenciamento de Partidas** | O administrador deve poder cadastrar novas partidas contendo: Descrição, Data, Hora, Custo Total da Quadra e Limite Máximo de Jogadores. | Exclusivo `ADMIN` |
| **RF03** | **Listagem de Rachas** | Exibição de todos os rachas cadastrados na tela principal de forma cronológica, sinalizando o status (aberto ou lotado). | Autenticado (`ADMIN` / `PLAYER`) |
| **RF04** | **Check-in com Validação** | O jogador deve poder confirmar presença informando ou confirmando seu telefone de contato (WhatsApp). O número é salvo permanentemente em seu cadastro. | Autenticado (`ADMIN` / `PLAYER`) |
| **RF05** | **Bloqueio de Vagas** | O sistema não deve permitir check-ins em uma partida que já atingiu o número máximo de jogadores configurados pelo administrador. | Autenticado (`ADMIN` / `PLAYER`) |
| **RF06** | **Cálculo Automático de Rateio** | O custo total do racha deve ser dividido igualmente e em tempo real pelo número total de jogadores confirmados. | Autenticado (`ADMIN` / `PLAYER`) |
| **RF07** | **Visualização de Contatos do Time** | Exibir a lista de avatares dos jogadores confirmados. O número de telefone deve ser exibido **exclusivamente** para usuários administradores. | Exclusivo `ADMIN` |
| **RF08** | **Cancelamento de Check-in** | O jogador cadastrado em uma partida pode retirar seu nome da lista de presença, recalculando o rateio financeiro instantaneamente. | Autenticado (`ADMIN` / `PLAYER`) |
| **RF09** | **Estatísticas do Perfil** | Exibição de dados consolidados do jogador em seu perfil (como o número total de partidas jogadas na plataforma). | Autenticado (`ADMIN` / `PLAYER`) |
| **RF10** | **Painel Analytics** | Visualização comparativa de gastos individuais e frequências entre as diferentes partidas participadas. | Autenticado (`ADMIN` / `PLAYER`) |

---

## 3. Requisitos Não Funcionais (RNF)

| ID | Requisito | Descrição |
| :--- | :--- | :--- |
| **RNF01** | **Segurança stateless** | A autenticação deve ser realizada via **JWT (JSON Web Token)** transmitido no cabeçalho HTTP `Authorization`. |
| **RNF02** | **Arquitetura modular** | O back-end deve seguir os padrões de arquitetura em camadas (Controller, Service, Repository, Model, Security). |
| **RNF03** | **Portabilidade do Banco** | O sistema deve suportar de forma transparente o banco de dados **H2** (para desenvolvimento local rápido) e **MySQL** (para produção persistente) via perfis do Spring. |
| **RNF04** | **Design Mobile-First** | A interface front-end deve ser responsiva e adaptada para dispositivos móveis utilizando CSS fluído. |
| **RNF05** | **Interface Reativa** | O front-end deve usar React 18 e Vite com gerenciamento de estado via Context API nativo. |

---

## 4. Arquitetura da Solução e Integração

O ecossistema é formado por três pilares principais:

1.  **Frontend (React + Vite):** Interface web móvel de alta performance, que consome os serviços REST enviando o token JWT.
2.  **Backend (Spring Boot + Spring Security):** Servidor REST que valida a segurança da requisição com base no perfil do usuário (`ADMIN`/`PLAYER`) e executa as regras de negócio.
3.  **Persistência (MySQL / H2):** Banco de dados relacional que gerencia a integridade das tabelas de Usuários, Jogadores, Partidas e Presenças.

```mermaid
graph LR
    subgraph Frontend [Camada de Apresentação]
        React[React / Vite Web Client]
        AuthC[Auth Context]
    end

    subgraph Backend [Camada de Serviços REST]
        Filter[JwtAuthFilter]
        Config[SecurityConfig]
        REST[REST Controllers]
        Serv[Services / Regras de Negócio]
    end

    subgraph Database [Camada de Dados]
        Repo[JPA Repositories]
        MySQL[("MySQL (Prod)")]
        H2[("H2 Database (Dev)")]
    end

    React -->|Request + Token JWT| Filter
    Filter -->|Validação| Config
    Config --> REST
    REST --> Serv
    Serv --> Repo
    Repo -->|Persistência| MySQL
    Repo -->|Persistência| H2
```

---

## 5. Estrutura Física do Banco de Dados (DER)

As tabelas do sistema estão mapeadas fisicamente da seguinte forma:

```sql
-- Estrutura aproximada gerada pelo Hibernate no MySQL (easyracha_db)

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (role_id) REFERENCES roles(id)
);

CREATE TABLE players (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(255),
    position VARCHAR(255),
    age INT,
    evaluation DOUBLE,
    user_id BIGINT UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE matches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    description VARCHAR(255) NOT NULL,
    date DATE NOT NULL,
    time TIME NOT NULL,
    court_cost DOUBLE NOT NULL,
    max_players INT NOT NULL,
    finished BOOLEAN DEFAULT FALSE
);

CREATE TABLE attendances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    match_id BIGINT NOT NULL,
    confirmed BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (player_id) REFERENCES players(id),
    FOREIGN KEY (match_id) REFERENCES matches(id)
);
```

---

## 6. Histórico de Evolução Técnica e Aprendizados

Durante o desenvolvimento das etapas do EasyRacha, foram implementados avanços significativos de design e código:
1.  **Migração H2 para MySQL:** Facilidade de troca de contexto de banco através de Spring Profiles (`dev` e `prod`).
2.  **Segurança JWT Robustecida:** Filtros HTTP para extrair e validar tokens JWT nas requisições sem guardar estados em memória.
3.  **Privacidade do Usuário:** Implementação da exibição condicional do número de telefone (WhatsApp) apenas para administradores (`ADMIN`) a fim de cumprir boas práticas de privacidade de dados.
4.  **Uso de IA:** A Inteligência Artificial acelerou a estruturação inicial da arquitetura limpa em Java e permitiu iterar layouts fluidos rapidamente no front-end, focando o tempo útil na lógica de rateio e segurança.
