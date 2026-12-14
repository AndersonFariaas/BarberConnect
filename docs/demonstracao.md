# BarberConnect — Roteiro de demonstração

Roteiro de 15 a 20 minutos para apresentar o sistema com os **dados de demonstração** do perfil `dev`. Esses dados existem apenas no ambiente local de desenvolvimento: não são carregados em teste nem em produção, e todos os e-mails usam o domínio reservado `.test`. A senha das contas está no [README](../README.md#dados-de-demonstração).

## 1. Preparação (5 minutos antes)

1. **Datas novas.** As datas dos agendamentos de demonstração são calculadas a partir do dia em que o banco é criado (hoje, ontem, amanhã… sempre em dias de funcionamento). Para a apresentação mostrar "hoje" de verdade, recrie o banco no dia. **Isso apaga tudo o que foi criado localmente.**

   ```bash
   docker compose --profile app down -v
   ```

   ```bash
   docker compose --profile app up -d --build
   ```

   Abra `http://localhost:4173` quando `docker compose --profile app logs api` mostrar `Started BarberConnectApplication` (cerca de 30 s depois que o MySQL fica pronto).
   Se preferir o modo de desenvolvimento (API com `./mvnw` e frontend com `npm run dev`), use `docker compose down -v` + `docker compose up -d mysql` e siga o [README](../README.md#execução); o endereço passa a ser `http://localhost:5173`.

2. **Duas janelas do navegador:** uma normal e uma anônima (a sessão fica no `localStorage` de cada uma). Assim dá para mostrar dois perfis ao mesmo tempo, por exemplo dois clientes disputando o mesmo horário.
3. **Celular (opcional):** as telas se adaptam a 375 px. No navegador do computador, a ferramenta de dispositivo móvel (F12 → ícone de celular) mostra o mesmo layout.
4. **Abas de apoio:** Swagger em `http://localhost:8080/swagger-ui.html` e os [diagramas](diagramas/README.md).

## 2. Contas usadas

| Perfil | Conta | O que tem nos dados |
|---|---|---|
| Visitante | — | 3 barbearias ativas em São Paulo e no Rio de Janeiro |
| Cliente | `ana.costa@barberconnect.test` | Atendimentos concluídos, um cancelado e agendamentos futuros |
| Cliente | `bruno.martins@barberconnect.test` | Usada na janela anônima para a disputa de horário |
| Barbeiro | `rafael.lima@barberconnect.test` | Barbeiro da Navalha de Ouro, com atendimentos hoje |
| Proprietário e barbeiro | `carlos.andrade@barberconnect.test` | Dono da Navalha de Ouro (Vila Madalena/SP), que também atende |
| Proprietária | `marina.souza@barberconnect.test` | Duas barbearias (Mooca/SP e Laranjeiras/RJ) |
| Administrador | `admin@barberconnect.test` | Visão geral da plataforma |

## 3. Roteiro

| # | Perfil | O que fazer | O que destacar |
|---|---|---|---|
| 1 | Visitante | Página inicial → "Barbearias" → filtrar por cidade "São Paulo" e serviço "Barba" | Busca por nome, cidade, bairro e serviço; os filtros ficam na URL (dá para compartilhar o link). Só aparecem barbearias que podem receber agendamentos (RN10, RN11) |
| 2 | Visitante | Abrir a **Navalha de Ouro** | Serviços com preço e duração, equipe com especialidades, horário de funcionamento da semana |
| 3 | Visitante → Cliente | "Agendar horário" → o sistema pede login → entrar como Ana | Depois do login, volta para o agendamento sem perder o caminho |
| 4 | Cliente (Ana) | Wizard: escolher **Rafael Lima** → **Corte masculino** → um dia do calendário → um horário → observação → confirmar | Calendário só habilita dias com vaga; horários a cada 15 min, respeitando expediente, almoço, bloqueios e outros atendimentos (RN24, RN25). Preço guardado no momento da reserva (RN29) |
| 5 | Cliente (Bruno, janela anônima) | Mesmo barbeiro, serviço e dia | O horário que a Ana acabou de reservar **não aparece mais** |
| 6 | Disputa | Ana e Bruno param na etapa de revisão com o **mesmo horário livre**; Ana confirma primeiro, depois Bruno | Bruno recebe "Este horário acabou de ser reservado. Escolha outro." (409) e volta à escolha de horário com a lista atualizada. Explicar o lock pessimista no barbeiro ([diagrama 3](diagramas/03-sequencia-reserva-sem-conflito.svg)) e o teste com 10 reservas simultâneas (1 aceita, 9 recusadas) |
| 7 | Cliente (Ana) | Painel → "Meus agendamentos" → cancelar um agendamento futuro | Limite de 5 agendamentos futuros; cancelamento até 2 h antes; o histórico mostra quem cancelou (RN31, RN32, RN33) |
| 8 | Barbeiro (Rafael) | Painel → "Minha agenda" (dia, com linha do tempo, e semana) | Atendimentos de hoje com cliente, serviço e telefone; marcar **concluído** ou **falta** só depois do horário de início |
| 9 | Barbeiro (Rafael) | "Bloqueios e folgas" → criar um bloqueio sobre um horário que já tem atendimento | A API recusa e lista os atendimentos em conflito; sem conflito, o horário some da agenda do cliente na hora |
| 10 | Proprietário (Carlos) | Painel → Agenda da barbearia → Serviços (editar um preço) | Indicadores do dia e da semana; o novo preço não altera agendamentos já feitos (snapshot) |
| 11 | Proprietário (Carlos) | Horários → tentar fechar mais cedo num dia com atendimento depois do novo horário | Recusado com a quantidade de atendimentos afetados (RN20) |
| 12 | Proprietário (Carlos) | Barbeiros → cadastrar um barbeiro com **senha provisória** → sair → entrar com a conta nova | Primeiro acesso: troca obrigatória da senha e aceite dos Termos e da Política de Privacidade (RN06, LGPD). O backend recusa qualquer outra operação até a troca |
| 13 | Administrador | Painel → Usuários → "Senha provisória" para um cliente | As sessões abertas dessa pessoa caem na próxima requisição (ADR-23) |
| 14 | Administrador | Barbearias → **suspender** a Studio Corte Fino com motivo → abrir a busca como visitante | A barbearia some da vitrine; os agendamentos futuros dela são cancelados com o motivo; só o ADMIN pode reativar |
| 15 | Qualquer perfil | Encolher a janela até a largura de celular | Menu recolhido, tabelas viram cartões, formulários em uma coluna |

## 4. Pontos técnicos para comentar

- **Arquitetura** ([diagrama 1](diagramas/01-arquitetura-geral.svg)): SPA React chamando uma API REST Spring Boot em camadas (controller → service → repository), MySQL com migrations versionadas pelo Flyway.
- **Segurança:** JWT assinado (sem dados pessoais no token), senhas com BCrypt, usuário recarregado do banco a cada requisição (desativação, troca de papel e troca de senha valem na hora), autorização decidida no backend e conferida com tokens reais de outros perfis e de outras barbearias (21 casos, [aceitacao.md §3.4](aceitacao.md)), limite de tentativas de login.
- **LGPD:** coleta mínima, aceite registrado com data, telefone do cliente visível só para quem o atende, rascunho do agendamento apagado ao sair.
- **Documentação da API:** Swagger com todos os endpoints, os modelos e os códigos de erro (`ProblemDetail`).
- **Qualidade:** 128 testes no backend (unitários + integração com MySQL real em contêiner) e 96 no frontend; roteiro de aceitação com 16 passos e evidências ([aceitacao.md](aceitacao.md)).

## 5. Depois da apresentação

As ações do roteiro gravam dados no banco local (agendamentos, bloqueios, um barbeiro novo, a suspensão). Para voltar ao estado inicial, recrie o banco com os comandos do passo 1 da preparação.
