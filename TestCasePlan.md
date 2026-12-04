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
| **CT-04** | Cadastro e Login com geração de JWT | E-mail ainda não cadastrado | `POST /api/auth/register` com `name`, `email`, `password`, `role` | Status `201 Created`, cria `User` e `Player` vinculados e retorna `token` | `token` não nulo e `GET /api/auth/me` retorna `playerId` | **PASSOU** |
| **CT-05** | Controle de acesso RBAC (`PLAYER` criando racha) | Token JWT de usuário `PLAYER` | `POST /api/matches` com payload válido | Acesso negado (`403 Forbidden`) | HTTP status == 403 | **PASSOU** |
| **CT-06** | Criação de racha por `ADMIN` | Token JWT de usuário `ADMIN` | `POST /api/matches` com `location`, `sport`, `dateTime`, `courtCost`, `maxPlayers`, `pixKey` | Status `201 Created` com partida salva e `creatorName` preenchido | HTTP status == 201 e `location` persistido | **PASSOU** |
| **CT-07** | Check-in com atualização de telefone | Jogador e partida aberta existentes | `AttendanceService.checkIn(playerId, matchId, "(83) 98888-7777")` | Presença confirmada (`confirmed=true`, `paid=false`) e telefone salvo | `confirmed == true` e `player.getPhone()` atualizado | **PASSOU** |
| **CT-08** | Bloqueio de check-in duplicado | Jogador já confirmado na partida | Chamar `checkIn` novamente para o mesmo `playerId` e `matchId` | Lança `BusinessRuleException` (HTTP `400`) | Exceção lançada antes de salvar | **PASSOU** |
| **CT-09** | Bloqueio de check-in em partida lotada | Partida com `confirmed == maxPlayers` | Novo jogador tenta fazer `checkIn` | Lança `BusinessRuleException` informando limite atingido | Exceção lançada e sem novo registro | **PASSOU** |
| **CT-10** | Bloqueio de check-in em partida encerrada | Partida com `finished == true` | Jogador tenta fazer `checkIn` | Lança `BusinessRuleException` ("Esta partida já foi encerrada.") | Exceção lançada | **PASSOU** |
| **CT-11** | Cálculo real de rateio (`CASUAL` vs `MONTHLY`) | Quadra R$ 300,00; 2 `CASUAL` e 1 `MONTHLY` confirmados | `MatchService.calculateRateioDetails(matchId, null)` | `costPerPerson = 150.00` (mensalista isento), `casualCount = 2`, `monthlyCount = 1` | Valores exatos no `RateioResponse` | **PASSOU** |
| **CT-12** | Privacidade do telefone no rateio | Usuário comum vs `ADMIN` consultando rateio | Consultar `calculateRateioDetails` sem `ADMIN` e com `ADMIN` | Comum vê telefone mascarado `(**) *****-1111`; `ADMIN` vê telefone completo | Comparação direta do campo `phone` | **PASSOU** |
| **CT-13** | Rateio sem `CASUAL` confirmado | Partida sem avulsos confirmados | Consultar `calculateRateioDetails` | `costPerPerson == 0` e `estimatedCostPerSlot` calculado por `maxPlayers` | Sem divisão por zero | **PASSOU** |
| **CT-14** | Marcação de pagamento e atualização do arrecadado | Presença `CASUAL` confirmada (`paid=false`) | `PATCH /api/attendances/{id}/payment?paid=true` como `ADMIN` | Atualiza `paid=true` e `GET /rateio` passa a somar em `collected` e zerar `remainingAmount` | `collected == 280.00` e `remainingAmount == 0.00` | **PASSOU** |
| **CT-15** | Sorteio de times | 3 jogadores confirmados na partida | `MatchService.drawTeams(matchId)` | Divide em `teamA` (2) e `teamB` (1); lança exceção se `< 2` confirmados | Soma dos times == total e regra `< 2` valida | **PASSOU** |
| **CT-16** | Busca de partida inexistente | ID `99` não existe | `MatchService.findById(99L)` | Lança `ResourceNotFoundException` (HTTP `404`) | Exceção lançada | **PASSOU** |
| **CT-17** | Build de produção do Front-end React | Dependências instaladas em `easyracha-front` | Executar `npm run build` | Bundle Vite gerado sem erros de sintaxe ou imports quebrados | Código de saída `0` (`dist/` gerado) | **PASSOU** |

---

## 3. Defeitos Identificados e Corrigidos

| ID | Descrição do Defeito | Causa Raiz | Correção Aplicada |
| :--- | :--- | :--- | :--- |
| **DEF-01** | Rateio retornava valor fixo `courtCost / maxPlayers` ignorando confirmados reais e mensalistas | `MatchService.calculateRateio` não consultava `AttendanceRepository` nem filtrava `PlayerType.CASUAL` | Implementado `calculateRateioDetails` retornando `RateioResponse` com divisão real por confirmados `CASUAL` e isenção de `MONTHLY`. |
| **DEF-02** | Requisições do front-end (`localhost:5173`) bloqueadas por CORS | `SecurityConfig` possuía `.cors(AbstractHttpConfigurer::disable)` | Habilitado `CorsConfigurationSource` configurável via variável `CORS_ALLOWED_ORIGINS` e liberado preflight `OPTIONS`. |
| **DEF-03** | Desalinhamento de contrato entre React e API Spring | `CheckIn.jsx` chamava `POST /attendances/{matchId}` sem JWT e `Rateio.jsx` esperava objeto completo enquanto a API retornava `BigDecimal` | Criada tela `AuthPage` com JWT/interceptor, ajustado check-in para `/attendances/{playerId}/{matchId}` e padronizado `RateioResponse`. |
| **DEF-04** | Token JWT expirado ou inválido gerava erro HTTP 500 no filtro | `JwtAuthFilter` não capturava `JwtException` durante `extractUsername` | Adicionado bloco `try/catch (JwtException \| IllegalArgumentException \| UsernameNotFoundException)` limpando o contexto de segurança para retornar `401`. |
| **DEF-05** | Testes `@SpringBootTest` falhavam com `PlaceholderResolutionException: jwt.secret` | `src/test/resources/application.yml` sombreava o `application.yml` principal | Removido o arquivo de sombra e aplicada anotação `@ActiveProfiles("dev")` nos testes de integração para herdar `jwt.secret` e usar H2. |

---

## 4. Evidências de Execução

### Back-end (`mvnw.cmd clean test`)
Executado em `03/12/2026` após todas as correções finais:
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
Executado em `03/12/2026` em `easyracha-front`:
```text
vite v4.5.14 building for production...
transforming...
✓ 1813 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.39 kB │ gzip:  0.27 kB
dist/assets/index-b2ed5e04.css   16.38 kB │ gzip:  3.44 kB
dist/assets/index-1bb1626d.js   229.75 kB │ gzip: 74.47 kB
✓ built in 5.68s
```
