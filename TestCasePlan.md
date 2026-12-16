# TestCasePlan — Plano e Casos de Teste (EasyRacha)

**Projeto:** EasyRacha (Back-end Spring Boot + Front-end React/Vite)  
**Disciplina:** Projeto Integrador [224064] — ADS — UNIFACISA  
**Responsável:** Thales de Oliveira Silva  
**Data de Execução:** 03/12/2026  

---

## 1. Objetivo e Estratégia de Testes

Este documento define o plano de testes, os cenários de validação, os defeitos identificados durante a implementação assistida por IA e as evidências de execução para garantir a confiabilidade das regras de negócio, segurança JWT/RBAC e integração entre front-end e back-end.

### Níveis de Teste Adotados
1. **Testes Unitários (`JUnit 5` + `Mockito`):** validação isolada da lógica de negócio em `MatchServiceTest` e `AttendanceServiceTest`.
2. **Testes de Integração HTTP (`@SpringBootTest` + `MockMvc` + `H2` em perfil `dev`):** validação ponta a ponta dos endpoints REST, autenticação JWT, autorização por papel (`ADMIN` vs `PLAYER`), serialização JSON e persistência JPA (`EasyrachaIntegrationTest`, `EasyrachaApplicationTests`).
3. **Validação de Build e Integração do Front-end (`Vite`):** compilação de produção (`npm run build`) garantindo integridade dos módulos, serviços Axios e telas React.

---

## 2. Casos de Teste

| ID | Cenário / Funcionalidade | Pré-condições | Passos / Entrada | Resultado Esperado | Critério de Validação | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **CT-01** | Carregamento do Contexto Spring | Perfil `dev` (H2) configurado | Executar `EasyrachaApplicationTests.contextLoads()` | Aplicação inicializa sem erros de beans/propriedades | `BUILD SUCCESS` e contexto ativo | **PASSOU** |
| **CT-02** | Endpoint público de Healthcheck | Aplicação em execução | `GET /api/health` sem token | Status `200 OK` com `status: "UP"` | JSON contém `status == "UP"` | **PASSOU** |
| **CT-03** | Bloqueio de rota protegida sem JWT | Usuário não autenticado | `GET /api/matches` sem header `Authorization` | Status `401 Unauthorized` | HTTP status == 401 | **PASSOU** |
| **CT-04** | Cadastro e Login com cookie JWT HttpOnly | E-mail ainda não cadastrado | `POST /api/auth/register` com `name`, `email`, `password`, `role` | Status `201 Created`, cria `User` e `Player`, emite cookie `HttpOnly; Secure; SameSite=Strict` sem expor `token` no JSON | Header `Set-Cookie` contém `HttpOnly; Secure; SameSite=Strict` e `/api/auth/me` autentica via cookie | **PASSOU** |
| **CT-05** | Controle de acesso RBAC (`PLAYER` criando racha / listando players) | Cookie JWT de usuário `PLAYER` | `POST /api/matches` e `GET /api/players` | Acesso negado (`403 Forbidden`) | HTTP status == 403 | **PASSOU** |
| **CT-06** | Criação de racha por `ADMIN` e anti-IDOR no check-in | Cookie JWT `ADMIN` e `PLAYER` | `ADMIN` cria partida; `PLAYER` envia `POST /api/attendances` com `playerId` alheio e depois sem `playerId` | Tentativa com `playerId` alheio retorna `403`; check-in sem `playerId` deriva do JWT (`200 OK`) | Bloqueio IDOR validado e `confirmed == true` | **PASSOU** |
| **CT-07** | Check-in com atualização de telefone | Jogador e partida aberta existentes | `AttendanceService.checkIn(playerId, matchId, "(83) 98888-7777")` | Presença confirmada (`confirmed=true`, `paid=false`) e telefone salvo | `confirmed == true` e `player.getPhone()` atualizado | **PASSOU** |
| **CT-08** | Bloqueio de check-in duplicado | Jogador já confirmado na partida | Chamar `checkIn` novamente para o mesmo `playerId` e `matchId` | Lança `BusinessRuleException` (HTTP `400`) | Exceção lançada antes de salvar | **PASSOU** |
| **CT-09** | Bloqueio de check-in em partida lotada | Partida com `confirmed == maxPlayers` | Novo jogador tenta fazer `checkIn` | Lança `BusinessRuleException` informando limite atingido | Exceção lançada e sem novo registro | **PASSOU** |
| **CT-10** | Bloqueio de check-in em partida encerrada | Partida com `finished == true` | Jogador tenta fazer `checkIn` | Lança `BusinessRuleException` ("Esta partida já foi encerrada.") | Exceção lançada | **PASSOU** |
| **CT-11** | Cálculo real de rateio (`CASUAL` vs `MONTHLY`) | Quadra R$ 300,00; 2 `CASUAL` e 1 `MONTHLY` confirmados | `MatchService.calculateRateioDetails(matchId, null)` | `costPerPerson = 150.00` (mensalista isento), `casualCount = 2`, `monthlyCount = 1` | Valores exatos no `RateioResponse` | **PASSOU** |
| **CT-12** | Privacidade de PII em `GET /api/matches` e `/rateio` | `PLAYER` vs `ADMIN` consultando partidas e rateio | Consultar `GET /api/matches/{id}` e `/rateio` como outro `PLAYER` e como `ADMIN` | Outro `PLAYER` recebe `(**) *****-1234`; `ADMIN` recebe telefone completo | Mascaramento aplicado em ambos os endpoints (OWASP API3:2023) | **PASSOU** |
| **CT-13** | Rateio sem `CASUAL` confirmado | Partida sem avulsos confirmados | Consultar `calculateRateioDetails` | `costPerPerson == 0` e `estimatedCostPerSlot` calculado por `maxPlayers` | Sem divisão por zero | **PASSOU** |
| **CT-14** | Marcação de pagamento e atualização do arrecadado | Presença `CASUAL` confirmada (`paid=false`) | `PATCH /api/attendances/{id}/payment?paid=true` como `ADMIN` | Atualiza `paid=true` e `GET /rateio` passa a somar em `collected` e zerar `remainingAmount` | `collected == 280.00` e `remainingAmount == 0.00` | **PASSOU** |
| **CT-15** | Sorteio de times | 3 jogadores confirmados na partida | `MatchService.drawTeams(matchId)` | Divide em `teamA` (2) e `teamB` (1); lança exceção se `< 2` confirmados | Soma dos times == total e regra `< 2` valida | **PASSOU** |
| **CT-16** | Busca de partida inexistente | ID `99` não existe | `MatchService.findById(99L)` | Lança `ResourceNotFoundException` (HTTP `404`) | Exceção lançada | **PASSOU** |
| **CT-17** | Build de produção do Front-end React e higienização AppSec | Dependências instaladas em `easyracha-front` | Executar `npm run build` e verificar bundle gerado | Bundle Vite gerado sem erros, sem `localStorage` e sem credenciais hardcoded | Código de saída `0` (`dist/` gerado e verificado) | **PASSOU** |

---

## 3. Defeitos Identificados e Corrigidos

| ID | Descrição do Defeito | Causa Raiz | Correção Aplicada |
| :--- | :--- | :--- | :--- |
| **DEF-01** | Rateio retornava valor fixo `courtCost / maxPlayers` ignorando confirmados reais e mensalistas | `MatchService.calculateRateio` não consultava `AttendanceRepository` nem filtrava `PlayerType.CASUAL` | Implementado `calculateRateioDetails` retornando `RateioResponse` com divisão real por confirmados `CASUAL` e isenção de `MONTHLY`. |
| **DEF-02** | Requisições do front-end (`localhost:5173`) bloqueadas por CORS | `SecurityConfig` possuía `.cors(AbstractHttpConfigurer::disable)` | Habilitado `CorsConfigurationSource` configurável via variável `CORS_ALLOWED_ORIGINS` e liberado preflight `OPTIONS`. |
| **DEF-03** | Desalinhamento de contrato entre React e API Spring | `CheckIn.jsx` chamava `POST /attendances/{matchId}` sem JWT e `Rateio.jsx` esperava objeto completo enquanto a API retornava `BigDecimal` | Criada tela `AuthPage` com JWT/interceptor, ajustado check-in para `/attendances/{playerId}/{matchId}` e padronizado `RateioResponse`. |
| **DEF-04** | Token JWT expirado ou inválido gerava erro HTTP 500 no filtro | `JwtAuthFilter` não capturava `JwtException` durante `extractUsername` | Adicionado bloco `try/catch (JwtException \| IllegalArgumentException \| UsernameNotFoundException)` limpando o contexto de segurança para retornar `401`. |
| **DEF-05** | Testes `@SpringBootTest` falhavam com `PlaceholderResolutionException: jwt.secret` | `src/test/resources/application.yml` sombreava o `application.yml` principal | Removido o arquivo de sombra e aplicada anotação `@ActiveProfiles("dev")` nos testes de integração para herdar `jwt.secret` e usar H2. |
| **DEF-06** | Vazamento de telefone em `GET /api/matches`, PII na query string do check-in, sessão em `localStorage` e botões demo em produção | Serialização direta da entidade JPA `Match` expunha `player.phone`, check-in enviava `?phone=` na URL e SPA salvava JWT em `localStorage` | Introduzidos `MatchResponse` com mascaramento de telefone, `POST /api/attendances` JSON derivando `playerId` do JWT, cookie `HttpOnly; Secure; SameSite=Strict` via proxy same-origin `/api`, security headers no `vercel.json` e remoção de acesso rápido em produção. |

---

## 4. Evidências de Execução

### Back-end (`mvnw.cmd clean test`)
Executado em `16/12/2026` após endurecimento AppSec:
```text
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in br.com.thales.easyracha.EasyrachaIntegrationTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in br.com.thales.easyracha.service.AttendanceServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in br.com.thales.easyracha.service.MatchServiceTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in br.com.thales.easyracha.EasyrachaApplicationTests
[INFO]
[INFO] Results:
[INFO]
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] BUILD SUCCESS
```

### Front-end (`npm.cmd run build`)
Executado em `16/12/2026` em `easyracha-front`:
```text
vite v4.5.14 building for production...
transforming...
✓ 1813 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.51 kB │ gzip:  0.32 kB
dist/assets/index-01c081f2.css   17.02 kB │ gzip:  3.64 kB
dist/assets/index-e71da6bb.js   229.60 kB │ gzip: 74.47 kB
✓ built in 18.18s
```
