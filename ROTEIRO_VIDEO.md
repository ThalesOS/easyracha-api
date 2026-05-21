# Roteiro de Vídeo para Apresentação Final - EasyRacha (Até 5 Minutos) 🎬🎥

Este roteiro serve como guia para gravar o vídeo de entrega final do projeto. Ele foi estruturado para cobrir todos os pontos exigidos pela banca com clareza e dinamismo.

---

## ⏱️ Distribuição de Tempo Sugerida
- **0:00 - 0:45 (45s):** Introdução, Problema e Solução.
- **0:45 - 1:30 (45s):** Integração e Como a IA foi Utilizada.
- **1:30 - 3:45 (2min 15s):** Demonstração Prática do Sistema (com MySQL em tempo real).
- **3:45 - 4:45 (1min):** Lições Aprendidas e Conclusão.
- **4:45 - 5:00 (15s):** Encerramento.

---

## 📝 Script Detalhado

### 🌟 Parte 1: Introdução, Problema e Solução (0:00 - 0:45)
*   **(Visual sugerido):** Você na câmera ou mostrando a tela de login inicial do EasyRacha no celular/computador.
*   **(Fala):**
    > "Olá! Meu nome é [Seu Nome] e hoje vou apresentar o **EasyRacha**, uma solução mobile-first que resolve uma dor comum de milhões de pessoas: a organização de rachas de futebol e a divisão financeira.
    >
    > Quem organiza racha sabe como é difícil: controlar vagas para não encher a partida de mais, calcular o rateio manualmente quando alguém cancela na última hora, cobrar quem esqueceu de pagar e lidar com a falta de privacidade de dados.
    >
    > O **EasyRacha** automatiza todo esse fluxo. O administrador cria o racha, define o valor da quadra e a lotação. O jogador se cadastra, confirma a presença (faz o check-in) e o valor individual do rateio é recalculado instantaneamente em tempo real na tela."

---

### 🧠 Parte 2: O Papel da Inteligência Artificial no Projeto (0:45 - 1:30)
*   **(Visual sugerido):** Mostrar os diagramas de arquitetura (ou o README com o diagrama Mermaid) e o código no editor.
*   **(Fala):**
    > "Para construir essa plataforma, a **Inteligência Artificial** desempenhou um papel fundamental como copiloto de desenvolvimento.
    >
    > Nós aplicamos a IA em três frentes principais:
    > 1. **Modelagem Arquitetural:** Estruturação da Clean Architecture no back-end em Java com Spring Boot, gerando os esqueletos de controllers, services e a proteção stateless via Spring Security com tokens JWT.
    > 2. **Desenvolvimento Front-end React:** Criação rápida de componentes CSS reutilizáveis, garantindo que o layout mobile-first ficasse limpo, fluido e moderno sem a necessidade de bibliotecas pesadas de terceiros.
    > 3. **Implementação de Regras Críticas:** Apoio na lógica de negócios complexa, como a validação de check-ins duplicados, controle de lotação máxima da partida e o recálculo do rateio financeiro dinâmico."

---

### 💻 Parte 3: Demonstração Prática do Sistema (1:30 - 3:45)
*   **(Visual sugerido):** Captura de tela da aplicação rodando (lado a lado: front-end e o banco de dados MySQL ou terminal aberto para mostrar a atualização em tempo real).
*   **(Fluxo para demonstrar):**
    1.  **Login/Cadastro:** Mostre a tela de login. Entre com uma conta de `ADMIN` (ex: `admin/admin`).
    2.  **Criação de Partida (Fluxo do Admin):** Crie um novo racha (ex: "Racha de Sexta", custo R$ 120.00, limite de 3 jogadores). Mostre a partida listada com 0 confirmados e rateio em R$ 0.00.
    3.  **Check-in com Telefone (Fluxo do Jogador):** Faça logout e entre com uma conta de `PLAYER` (ou crie uma nova na hora). Vá em "Confirmar Presença", mostre que o sistema agora pede o **Telefone/WhatsApp**. Digite o número e confirme.
    4.  **Recálculo de Rateio e Visualização do Admin:** Entre novamente como Admin. Mostre a tela de detalhes financeiros (Rateio).
        *   Destaque o gráfico donut atualizado com 1 confirmado e o valor unitário recalculado para R$ 120.00.
        *   Destaque que, por você ser **Admin**, o número de telefone do jogador aparece logo abaixo do avatar dele (comportamento exclusivo de Admin para segurança dos dados).
    5.  **Validação de Lotação:** Registre presenças de outros jogadores até atingir o limite de 3. Tente fazer check-in com um 4º jogador e mostre a mensagem de bloqueio amigável: *"Limite de vagas atingido!"*.
    6.  **Integração no Banco:** Abra o MySQL Workbench ou rode um SELECT simples no terminal mostrando a tabela `attendances` e `players` atualizadas com as informações que você acabou de inserir.

---

### 🎓 Parte 4: Lições Aprendidas e Conclusão (3:45 - 4:45)
*   **(Visual sugerido):** Tela final da aplicação ou você falando diretamente para a câmera.
*   **(Fala):**
    > "O desenvolvimento do EasyRacha trouxe lições valiosas. A principal delas foi entender como a Inteligência Artificial acelera o desenvolvimento de software. 
    >
    > Ao invés de gastar horas escrevendo código repetitivo (como configurações de banco, conexões JPA ou estruturas básicas de controllers), a IA nos permitiu **focar nas regras de negócio e na experiência do usuário**. Pudemos investir tempo em resolver problemas reais como a privacidade do telefone dos jogadores e o controle rígido de lotação das vagas.
    >
    > Além disso, aprendemos na prática sobre a portabilidade de banco de dados no Spring Boot através do uso de múltiplos perfis (H2 para testes locais ágeis e MySQL persistente para produção) e a importância de manter um repositório Git limpo e organizado em branches funcionais."

---

### 👋 Parte 5: Encerramento (4:45 - 5:00)
*   **(Visual sugerido):** Links de contato ou o repositório GitHub na tela.
*   **(Fala):**
    > "Este é o EasyRacha, uma ferramenta moderna, segura e pronta para otimizar os rachas de futebol de forma simples. O código-fonte completo está disponível no repositório GitHub apresentado na tela. Muito obrigado pela atenção!"

---

## 💡 Dicas de Gravação
1.  **Pratique antes:** Leia o roteiro em voz alta uma ou duas vezes para ajustar o tom e garantir que o tempo não passe de 5 minutos.
2.  **Mostre o código e o sistema rodando:** Evite slides teóricos longos. O foco desse vídeo é demonstrar o sistema funcionando de verdade e a integração entre o front-end, back-end e o banco MySQL.
3.  **Use zoom se necessário:** Ao mostrar o banco de dados MySQL ou trechos do código Java/React no vídeo, aumente o tamanho da fonte para que os avaliadores consigam ler na gravação.
