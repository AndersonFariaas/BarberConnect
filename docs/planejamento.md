# BarberConnect — Relatório da Fase 1 (Planejamento)

> 13/12/2026 · Atualizado em 14/12/2026 · Status: **Fases 1 a 5 aprovadas · Fase 6 (revisão e entrega) concluída e verificada, aguardando aprovação** (registros nas seções 8 a 12)

## 1. Índice da entrega

| # | Item pedido | Onde está |
|---|---|---|
| 1 | Análise completa dos requisitos | [requisitos.md §1](requisitos.md#1-análise-dos-requisitos) |
| 2 | Arquitetura proposta | [arquitetura.md §1–2](arquitetura.md#1-visão-geral) |
| 3 | Estrutura de diretórios | [arquitetura.md §3](arquitetura.md#3-estrutura-de-diretórios) |
| 4 | Modelagem do banco | [banco-de-dados.md §1, §4](banco-de-dados.md) |
| 5 | Diagrama entidade-relacionamento | [banco-de-dados.md §2](banco-de-dados.md#2-diagrama-entidade-relacionamento) |
| 6 | Relacionamentos entre entidades | [banco-de-dados.md §3](banco-de-dados.md#3-relacionamentos) |
| 7 | Perfis e permissões | [requisitos.md §2](requisitos.md#2-perfis-e-permissões) |
| 8 | Regras de negócio | [requisitos.md §3](requisitos.md#3-regras-de-negócio) |
| 9 | Endpoints da API | [arquitetura.md §5–6](arquitetura.md#6-endpoints-da-api) |
| 10 | Fluxos de navegação | [casos-de-uso.md §4](casos-de-uso.md#4-fluxos-de-navegação) |
| 11 | Componentes React | [arquitetura.md §9](arquitetura.md#9-frontend) |
| 12 | Autenticação e segurança | [arquitetura.md §7–8](arquitetura.md#7-autenticação-e-segurança) |
| 13 | Estratégia de testes | [§2 abaixo](#2-estratégia-de-testes) |
| 14 | Cronograma | [§3 abaixo](#3-cronograma-de-desenvolvimento) |
| 15 | Riscos técnicos | [§4 abaixo](#4-riscos-técnicos-e-possíveis-falhas) |
| — | Revisão crítica e correções | [§5 abaixo](#5-revisão-crítica-da-arquitetura) |
| — | Registro da Fase 2 (banco de dados) | [§8 abaixo](#8-registro-da-fase-2--banco-de-dados) |
| — | Registro da Fase 3 (backend) | [§9 abaixo](#9-registro-da-fase-3--backend) |
| — | Registro da Fase 4 (frontend) | [§10 abaixo](#10-registro-da-fase-4--frontend) |
| — | Registro da Fase 5 (integração) | [§11 abaixo](#11-registro-da-fase-5--integração) e [aceitacao.md](aceitacao.md) |
| — | Registro da Fase 6 (revisão e entrega) | [§12 abaixo](#12-registro-da-fase-6--revisão-e-entrega), [diagramas/](diagramas/README.md) e [demonstracao.md](demonstracao.md) |

## 2. Estratégia de testes

### 2.1 Pirâmide

| Nível | Ferramentas | Escopo | Meta |
|---|---|---|---|
| Unitário backend | JUnit 5 + Mockito | Services (regras, transições de status, permissões) e `CalculadoraDeHorarios` (classe pura, sem mocks) | ≥ 80% de linhas no pacote `service` (relatório JaCoCo) |
| Integração backend | `@SpringBootTest` + MockMvc + Spring Security Test + **Testcontainers MySQL 8.4** | Controllers ponta a ponta, segurança, constraints do banco e migrations | Todos os endpoints com caminho feliz + principais erros |
| Repositório | `@DataJpaTest` + Testcontainers | FKs compostas, UNIQUE (`uk_agend_slot`, e-mail), CHECKs e consultas de conflito | Cada restrição da modelagem com pelo menos 1 teste |
| Unitário/componente frontend | Vitest + React Testing Library + user-event + jest-dom | Componentes (Button, Modal, ConfirmDialog, Calendar, TimeSlotPicker, FormField, StatusBadge) | Componentes compartilhados cobertos |
| Página frontend | Vitest + RTL + **MSW** (API simulada só nos testes) | Login, cadastro, pesquisa, wizard, CRUDs, dashboards, rotas protegidas, interceptors | Estados de carregamento, vazio, erro e sucesso por página |
| Aceitação | MockMvc + Testcontainers (API) + roteiro manual na UI | Os 16 passos do enunciado | 100% dos passos executados e registrados |

### 2.2 Casos obrigatórios (backend)

- **Autenticação:** cadastro válido/duplicado/perfil proibido (ADMIN/BARBEIRO → 400), login válido/inválido, usuário inativo → 401, token expirado → 401, limitador → 429, senha provisória bloqueando rotas → 403.
- **Autorização (matriz parametrizada):** para cada endpoint protegido, testes com anônimo (401), papel errado (403), dono de *outra* barbearia (403, anti-IDOR) e dono correto (2xx).
- **CRUDs (usuários, barbearias, barbeiros, serviços):** criar, listar, consultar, atualizar, desativar e reativar, validações (400), conflitos (409) e efeitos de desativação ([requisitos.md §3.6](requisitos.md#36-desativações-e-seus-efeitos-exclusão-lógica)).
- **Agenda (`CalculadoraDeHorarios`):** expediente com e sem intervalo, serviço que não cabe no fim do expediente, intervalos encostados (sem conflito), sobreposição parcial, folga, bloqueio, antecedência mínima de hoje, horizonte, data passada e dia fechado (com `Clock` fixo).
- **Agendamentos:** criação feliz com snapshot; barbeiro/serviço inativo; serviço não associado; barbearia diferente (422 no service e falha de FK composta no banco); sobreposição do cliente; limite de futuros; cancelamento dentro e fora do prazo; COMPLETED antes do início (422); transições a partir de estados finais (409); reagendamento; alteração de preço do serviço sem afetar o histórico.
- **Concorrência (`ConcorrenciaAgendamentoIT`):** 10 threads, mesmo barbeiro e mesmo horário → 1 × 201 e 9 × 409, 1 linha no banco. Variante com inícios diferentes e sobrepostos (10:00 × 10:15). Variante bloqueio × reserva.
- **Integridade:** exclusão física bloqueada por FK (RESTRICT) e associação duplicada barbeiro-serviço impedida pela PK.

### 2.3 Casos obrigatórios (frontend)

Renderização de todas as páginas; validação dos formulários (mensagens por campo); login e redirecionamento por perfil; `ProtectedRoute`/`RoleRoute` (anônimo → login; perfil errado → acesso negado); fluxo do wizard (inclusive 409 → volta aos horários); CRUDs (criar → item aparece; editar; excluir com confirmação → lista atualizada); interceptor (401 → logout); estados de carregamento e de erro com "tentar novamente".

### 2.4 Aceitação (16 passos do enunciado)

`FluxoAceitacaoIT` executa, contra MySQL real, os 16 passos em ordem: o proprietário cria conta → barbearia → barbeiro → serviços; o barbeiro vê a agenda; o cliente cria conta, pesquisa, escolhe, agenda; a reserva é verificada no MySQL; o barbeiro vê o atendimento; o cliente consulta e cancela; o horário volta a aparecer livre. O mesmo roteiro é executado **manualmente na interface** (checklist em `docs/`, com prints) na Fase 5.

### 2.5 Pré-requisito de ambiente para testes

O Testcontainers exige **Docker** (instalado na Fase 2) e a compilação exige um **JDK** (não só o JRE). Os testes de integração usam o MySQL 8.4 real em contêiner; **o H2 não é usado**, porque não reproduz o comportamento de lock do InnoDB nem os CHECKs do MySQL.

### 2.6 Comandos (a partir da Fase 3)

```bash
cd backend && ./mvnw verify          # testes unitários + integração + JaCoCo
cd frontend && npm test              # Vitest
cd frontend && npm run test:coverage # cobertura (v8)
```

## 3. Cronograma de desenvolvimento

Estimativas em dias de trabalho, de forma sequencial, conforme o plano obrigatório. Cada etapa termina com a aplicação executável e os testes da etapa passando (regras 19, 20 e 28).

| Fase / etapa | Entregas | Critério de pronto | Estimativa |
|---|---|---|---|
| **1 · Planejamento** | Documentos em `docs/` | Aprovação do usuário | ✔ concluída |
| **2 · Banco de dados** | `docker-compose.yml` (MySQL 8.4), `database/migrations/V1..`, seeds de dev, `schema.sql`, `.env.example`, `.gitignore`, repositório git | Migrations aplicam do zero; script de verificação de constraints (inserts inválidos falham); seeds carregam | 1–2 dias |
| **3.1** Setup backend | Projeto Maven (Boot 3.5.16), perfis, conexão, Flyway lendo `database/migrations`, `Clock`, `ProblemDetail` | `./mvnw verify` verde; aplicação sobe e valida o schema | 1 dia |
| **3.2** Entidades e repositórios | 8 entidades + enums + repositories | `@DataJpaTest` das restrições | 1 dia |
| **3.3** Segurança | Register/login/me/senha, JWT, filtros, limitador, bootstrap do admin | Testes de autenticação + matriz inicial de autorização | 1,5 dia |
| **3.4** CRUDs | Usuários, barbearias (+ imagem), barbeiros, serviços, horários | Testes de integração por CRUD | 2 dias |
| **3.5** Motor de agenda | `CalculadoraDeHorarios`, disponibilidade, bloqueios, agendamentos, status e cancelamento | Unitários da calculadora + `ConcorrenciaAgendamentoIT` | 2 dias |
| **3.6** Dashboards e admin | Indicadores e moderação | Testes com dados reais | 1 dia |
| **3.7** Swagger + aceitação API | OpenAPI documentado + `FluxoAceitacaoIT` | Cobertura ≥ 80% em `service` | 0,5–1 dia |
| **4.1** Setup frontend | Vite + React + Router + Axios + Vitest + tokens CSS | `npm run build` e `npm test` verdes | 0,5 dia |
| **4.2** Base visual | Componentes reutilizáveis + layouts | Testes de componentes | 2 dias |
| **4.3** Público + autenticação | Home, pesquisa, detalhe, login, cadastro, termos | Testes de página | 1,5 dia |
| **4.4** Wizard de agendamento | Fluxo completo com Calendar e TimeSlotPicker | Testes do fluxo (MSW) | 1,5 dia |
| **4.5** Áreas logadas | Cliente, barbeiro, proprietário (CRUDs) e admin | Testes dos CRUDs e dashboards | 3 dias |
| **4.6** Responsividade e acessibilidade | Ajustes em 360/768/1024/1440 px | Checklist WCAG AA | 1 dia |
| **5 · Integração** | Front ↔ API real, permissões, conflitos, persistência | Roteiro de aceitação manual completo | 3–4 dias |
| **6 · Revisão e entrega** | Revisão de código e segurança, `dependency-check`, README, diagramas exportados, dados de demo, relatório final | Todos os critérios de aceitação com evidência | 2–3 dias |

**Total estimado: 25–30 dias de trabalho (≈ 5–6 semanas).** Após a etapa 3.4, os contratos da API estão estáveis, e o frontend poderia começar em paralelo se houver mais pessoas na equipe.

## 4. Riscos técnicos e possíveis falhas

| ID | Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|---|
| R01 | **Ambiente sem MySQL e sem Docker** (verificado nesta máquina) | ~~Certa~~ | Alto (bloqueia a Fase 2) | **Resolvido na Fase 2:** Docker 29.1.3 + Compose 2.40.3 instalados; MySQL 8.4.13 em contêiner |
| R02 | **Spring Boot 3.x sem suporte OSS desde 30/06/2026** (última versão 3.5.16); correções de segurança futuras só com suporte comercial | Certa | Médio | Usar 3.5.16 (exigência "3.x"); auditar as dependências na Fase 6; não usar APIs depreciadas, para facilitar a migração; migração para Boot 4.x registrada como primeira evolução. **Fase 6:** auditoria feita na base OSV (o `dependency-check-maven` exige chave da NVD e horas de download; §12). Alertas de Tomcat, Jackson, Log4j e commons-lang3 corrigidos fixando versões da mesma linha (ADR-24); restam 3 alertas do Spring Framework 6.2.19 em recursos não usados |
| R03 | Reserva dupla por condição de corrida | Média | Alto | Lock pessimista + READ_COMMITTED + UNIQUE + teste de concorrência (arquitetura §8.2) |
| R04 | Snapshot do REPEATABLE READ escondendo o conflito | Média | Alto | Isolamento READ_COMMITTED na transação de reserva + lock como primeira instrução; coberto pelo teste de concorrência |
| R05 | Deadlocks ou espera longa por lock | Baixa | Médio | Lock único e sempre na mesma ordem; timeout de 5 s → 409 |
| R06 | Erros de fuso (JVM, banco e navegador divergentes) | Média | Alto | `Clock` explícito em São Paulo, `hibernate.jdbc.time_zone=UTC`, hora de parede para o negócio e testes com `Clock.fixed` em horários de virada de dia |
| R07 | Token em `localStorage` exposto a XSS | Baixa | Alto | Sem HTML dinâmico, CSP em produção, expiração de 4 h e checagem de `ativo` por requisição. Evolução: refresh token em cookie httpOnly |
| R08 | IDOR (acesso a recursos de outra barbearia por troca de ID) | Média | Alto | `AutorizacaoService` + matriz de testes com "dono de outra barbearia" |
| R09 | Divergência entre o contrato da API e o frontend | Média | Médio | OpenAPI como referência; serviços do frontend centralizados; regra 17 (mudou o contrato → atualiza front e docs) |
| R10 | `schema.sql` desatualizado em relação às migrations | Média | Baixo | Gerado por `mysqldump --no-data` ao fim de cada fase com mudança de schema |
| R11 | Upload malicioso ou disco cheio | Baixa | Médio | Bytes mágicos, 2 MB, UUID, sem SVG, diretório isolado e substituição da imagem anterior (sem acúmulo) |
| R12 | MySQL 8.4 com `caching_sha2_password` recusando a conexão sem SSL | Média | Baixo | `allowPublicKeyRetrieval=true` **apenas** no perfil dev local; documentado |
| R13 | N+1 na listagem de barbearias (serviços, barbeiros e horários por card) | Média | Médio | Carga em lote por IDs da página (3 consultas extras por página), verificada nos logs SQL em dev |
| R14 | Testcontainers indisponível sem Docker | Alta | Médio | Perfil `test` com MySQL local (§2.5) |
| R15 | Dourado `#C8A45D` com contraste insuficiente sobre fundo claro | Certa | Médio | Token `--cor-dourado-texto: #8B6B2E` para texto sobre claro (arquitetura §9.4) |
| R16 | Escopo excessivo para o prazo acadêmico | Média | Alto | Itens "fora do escopo" explícitos ([requisitos.md §1.4](requisitos.md#14-fora-do-escopo-desta-versão-decisões-conscientes)); prioridade: CRUDs → agenda → dashboards |
| R17 | Proprietário publica barbearia sem horários, serviços ou barbeiros | Alta | Médio | Flag `agendavel` + checklist de configuração (casos-de-uso §4.3) |
| R18 | Barbeiro sem e-mail para receber a senha provisória | Certa | Baixo | O proprietário informa pessoalmente; troca obrigatória no primeiro acesso |
| R19 | Limitador de login em memória não funciona com várias instâncias | Baixa (instância única) | Baixo | Documentado; evolução: limitador distribuído |

## 5. Revisão crítica da arquitetura

A primeira versão do planejamento, derivada diretamente do enunciado, foi revisada com foco em consistência, segurança, modelagem e cobertura de requisitos. **Todas as correções abaixo já estão incorporadas aos documentos definitivos.**

### 5.1 Inconsistências encontradas

| # | Problema | Correção aplicada |
|---|---|---|
| I1 | O enunciado pede "monólito modular", mas recomenda pacotes **por camada** | Mantidas as camadas (estrutura recomendada) com convenções de módulo e regra de dependência entre services (ADR-01) |
| I2 | A estrutura sugerida do frontend **não tem páginas do proprietário**, embora o perfil exija um dashboard completo e 3 CRUDs | Criada `pages/Proprietario/` (Dashboard, Barbearias, Barbeiros, Serviços, Horários, Agenda, Bloqueios) |
| I3 | O banco é exigido em `database/migrations`, mas o Flyway lê de `src/main/resources`, o que levaria a duas cópias | Fonte única em `database/migrations`, incluída no classpath pelo Maven; `schema.sql` vira retrato gerado (ADR-04) |
| I4 | A tabela `disponibilidades` é usada apenas para **indisponibilidades**, e não estava claro de onde vem a disponibilidade padrão | Definido: disponibilidade = expediente da barbearia − FOLGA − BLOQUEIO; `tipo` ∈ {BLOQUEIO, FOLGA}; o nome da tabela foi mantido por ser obrigatório |
| I5 | `PUT /api/agendamentos/{id}` não tinha semântica definida | Definido como **reagendamento** de data e horário, preservando barbeiro, serviço e snapshot (RN34) |
| I6 | `GET /api/disponibilidade` era ambíguo (horários livres ou bloqueios?) | Separado em `/disponibilidade` (livres, público), `/dias`, `/agenda-dia` e `/bloqueios` |
| I7 | Não havia endpoint para atualizar status (exigido para o barbeiro) | Adicionado `PATCH /api/agendamentos/{id}/status` com máquina de estados (RN32) |
| I8 | O enunciado lista `id` em `barbeiro_servicos` + UNIQUE | Trocado por PK composta (mesma garantia, mapeamento mais simples) |

### 5.2 Riscos de segurança encontrados

| # | Problema | Correção aplicada |
|---|---|---|
| S1 | Cadastro público poderia aceitar `role` livre → **escalonamento para ADMIN** | Cadastro público aceita apenas CLIENTE ou PROPRIETARIO (RN03), com teste |
| S2 | JWT stateless não pode ser revogado: um usuário desativado continuaria acessando até expirar | Usuário recarregado do banco a cada requisição (RN05) |
| S3 | O proprietário poderia **desfazer a suspensão** feita pelo ADMIN com um simples `ativo = true` | `status` com SUSPENSA controlada apenas pelo ADMIN (ADR-07) |
| S4 | Barbeiro criado pelo proprietário teria uma senha conhecida por terceiros indefinidamente | Senha provisória com troca obrigatória no primeiro acesso (RN06) |
| S5 | IDs sequenciais facilitam IDOR | Verificação de propriedade em todo service + testes "dono de outra barbearia" |
| S6 | Possível vazamento de PII no token e nos logs | JWT só com `sub` e `role`; logs sem e-mail, senha ou token |
| S7 | Upload de imagem como vetor de XSS (SVG) e de abuso | Lista permitida por bytes mágicos, 2 MB, UUID, SVG recusado |
| S8 | Força bruta no login | Limitador 5/15 min → 429 |
| S9 | Admin removendo o último administrador (perda de controle da plataforma) | RN07 |
| S10 | `redirect` pós-login permitindo open redirect | Apenas caminhos internos |
| S11 | Swagger exposto em produção | Habilitado só no perfil dev |

### 5.3 Problemas de modelagem encontrados

| # | Problema | Correção aplicada |
|---|---|---|
| M1 | **Proprietário que também corta cabelo** (comum em barbearias pequenas) não era representável, pois cada usuário tem um único papel | `barbeiros.usuario_id` pode referenciar o PROPRIETARIO nas próprias barbearias (RN14) |
| M2 | Nada impedia, no banco, um agendamento com barbeiro ou serviço de **outra barbearia** | FKs compostas `(barbeiro_id, barbearia_id)` e `(servico_id, barbearia_id)` |
| M3 | Corrida no mesmo horário dependia só da aplicação | UNIQUE com coluna gerada `slot_ocupado` (ignora cancelados) como segunda barreira |
| M4 | O padrão REPEATABLE READ do InnoDB pode invalidar a checagem de conflito | Transação de reserva em READ_COMMITTED + lock como primeira instrução |
| M5 | Desativar barbeiro, barbearia ou usuário deixaria **agendamentos futuros órfãos** | Tabela de efeitos de desativação (requisitos §3.6) |
| M6 | Alterar o horário de funcionamento poderia deixar reservas fora do expediente | RN20 (409) |
| M7 | O cancelamento não registrava quem cancelou nem por quê | `cancelado_por`, `motivo_cancelamento` e `data_cancelamento` + CHECK de consistência |
| M8 | Atualizações concorrentes de status (cliente cancela × barbeiro conclui) | `versao` com `@Version` → 409 |
| M9 | BCrypt ignora bytes após o 72º: senhas longas teriam uma falsa sensação de segurança | Senha limitada a 72 caracteres (RN02) |
| M10 | Busca com acentos ("Sao Paulo" × "São Paulo") falharia | Collation `utf8mb4_0900_ai_ci` |

### 5.4 Requisitos não atendidos ou ambíguos no enunciado

| # | Situação | Decisão |
|---|---|---|
| N1 | "Clientes maiores de 18 anos" sem dizer como verificar | Declaração de maioridade + aceite dos termos registrado; sem coletar data de nascimento (LGPD) |
| N2 | Recuperação de senha não prevista e sem infraestrutura de e-mail | ADMIN define senha provisória; e-mail como evolução |
| N3 | "Estabelecimentos em destaque" sem critério, e é proibido inventar avaliações | Critério objetivo: agendáveis mais recentes (RN12) |
| N4 | Fuso único `America/Sao_Paulo`, enquanto o Brasil tem 4 fusos | Seguido o enunciado; limitação registrada; evolução: fuso por barbearia |
| N5 | Feriados e jornada semanal do barbeiro não modelados | Contornáveis com FOLGA/BLOQUEIO; evolução registrada |
| N6 | Rodapé institucional exige links funcionais (regra 12) | Páginas Termos e Privacidade incluídas (RF12) |
| N7 | Barbearia publicada sem dados suficientes para agendar | Flag `agendavel` + checklist do proprietário |
| N8 | Contraste da paleta (dourado e verde sobre branco reprovam no WCAG AA) | Tokens de texto mais escuros, mantendo a paleta |
| N9 | Spring Boot 3.x fora do suporte OSS na data atual | Mantido 3.5.16 por exigência acadêmica; risco R02 documentado |

## 6. Decisões que dependem do usuário

Nenhuma bloqueia a aprovação desta fase. Os padrões abaixo serão adotados se nada for dito.

| Decisão | Padrão adotado | Quando importa |
|---|---|---|
| Versão do Spring Boot | **3.5.16** (cumpre "3.x"). Se o professor aceitar 4.x, a troca é feita antes da Fase 3 | Fase 3 |
| Como rodar o MySQL | **Docker + Compose** — decidido e instalado na Fase 2 | ✔ Resolvido |
| Repositório git | `git init` feito na Fase 2, ainda sem commits; commit e push a critério do usuário | Quando o usuário pedir |

## 7. Critérios de aceitação — situação atual

Nenhum item é marcado sem evidência de implementação e teste. "Testes de tela" são os testes automatizados do frontend (§10); "navegador" é a conferência manual contra a API real no perfil `dev`; "roteiro" é o roteiro de aceitação da Fase 5 ([aceitacao.md](aceitacao.md)), feito na interface e conferido no MySQL.

- [x] Aplicação frontend ReactJS funcional — *96 testes de tela; build de produção gerado; conferida no navegador contra a API real (Fase 4)*
- [x] Backend Java com Spring Boot funcional — *124 testes automatizados passando; API sobe no perfil `dev` (Fase 3)*
- [x] Banco MySQL conectado e operacional — *Flyway aplica a migration e o seed ao subir; o Hibernate valida o schema (Fase 3)*
- [x] Cadastro e autenticação de usuários — *API (Fase 3) + telas de cadastro, login, troca de senha e sessão expirada com testes (`Register.test.jsx`, `Login.test.jsx`, `rotas.test.jsx`, `Perfil.test.jsx`); roteiro passos 1, 5 e 6, token adulterado, limite de tentativas e aceite dos termos no primeiro acesso*
- [x] Controle de acesso por perfil — *API (Fase 3) + rotas protegidas por perfil no frontend (anônimo → login; perfil errado → acesso negado; senha provisória → troca obrigatória), com testes; o backend continua decidindo: 21 de 21 casos de permissão e IDOR com tokens reais no roteiro (aceitacao.md §3.4)*
- [x] CRUD de usuários completo — *tela de administração: listar com filtros, criar (sem o perfil BARBEIRO, que nasce pela barbearia), editar, desativar/reativar e senha provisória (`Admin.test.jsx` + navegador)*
- [x] CRUD de barbearias completo — *proprietário cria, edita, envia imagem, inativa e reativa; administrador edita, suspende (com motivo) e reativa (`Proprietario.test.jsx`, `Admin.test.jsx` + navegador)*
- [x] CRUD de barbeiros completo — *cadastrar (com senha provisória ou vinculando o próprio proprietário), editar serviços e perfil, desativar e reativar (`Proprietario.test.jsx` + navegador)*
- [x] CRUD de serviços completo — *cadastrar, editar, desativar e reativar; preço com vírgula convertido para número (`Proprietario.test.jsx` + navegador)*
- [x] Todos os CRUDs acessíveis pelo frontend — *usuários (admin), barbearias, barbeiros e serviços (proprietário; barbearias também no admin)*
- [x] Pesquisa de barbearias funcional — *filtros por nome, cidade, bairro e serviço na URL, com paginação (`Barbearias.test.jsx` + navegador)*
- [x] Visualização de serviços e preços — *página pública da barbearia com serviços, preços, duração, equipe e horários (`Barbearias.test.jsx` + navegador)*
- [x] Agendamento funcional — *wizard em 4 etapas; horário recusado (409/422) volta à escolha de horário com a lista atualizada; login no meio do fluxo preserva a escolha (`Agendamento.test.jsx`); roteiro passos 7 a 12, com a reserva conferida no MySQL*
- [x] Controle de disponibilidade — *horários de funcionamento, bloqueios e folgas com lista de atendimentos em conflito; calendário só habilita dias com vaga (`Proprietario.test.jsx`, `componentes.test.jsx` + navegador)*
- [x] Prevenção de conflitos de horários — *10 reservas simultâneas no mesmo horário resultam em 1 sucesso e 9 recusas, inclusive com horários sobrepostos diferentes (`ConcorrenciaAgendamentoIT`); no roteiro, horário tomado durante a revisão (409 tratado na tela), 5 reservas simultâneas contra a API em execução (1 aceita) e bloqueio sobre atendimento recusado*
- [x] Cancelamento de agendamentos — *cliente cancela (motivo opcional); barbeiro e proprietário cancelam com motivo obrigatório; quem cancelou aparece no histórico (`Cliente.test.jsx` + navegador); roteiro passos 15 e 16, os três perfis cancelando pela tela e o prazo de 2 h recusado pela API*
- [x] Dashboard do cliente — *próximo atendimento, limite de agendamentos e histórico (`Cliente.test.jsx` + navegador)*
- [x] Dashboard do barbeiro — *painel, agenda do dia com linha do tempo, visão semanal e conclusão/falta (`Barbeiro.test.jsx` + navegador)*
- [x] Dashboard do proprietário — *indicadores e lista do que falta para abrir a agenda online (`Proprietario.test.jsx` + navegador)*
- [x] Painel administrativo — *estatísticas, usuários e barbearias (`Admin.test.jsx` + navegador)*
- [x] Interface responsiva — *conferida no navegador em 375 px, ~800 px, ~1000 px e 1440 px, sem rolagem horizontal; tabelas viram cartões quando falta espaço. Fase 6: 26 combinações de rota e perfil medidas em 375, 768 e 1440 px, sem rolagem horizontal; margem lateral das páginas públicas no celular corrigida (§12.3)*
- [x] Tratamento de erros — *backend em `ProblemDetail`; o frontend mostra a mensagem da API, marca os campos recusados, trata 401/403 e tem `ErrorBoundary` contra tela em branco (`api.test.js`, testes de tela)*
- [x] Testes automatizados — *backend: 49 unitários + 79 de integração (Fase 6); frontend: 96 testes de componentes, rotas e páginas; banco: 70 verificações automáticas*
- [x] Documentação técnica — *requisitos, casos de uso, arquitetura (25 ADRs, endpoints, segurança, LGPD), banco (DER e modelo lógico), 7 diagramas exportados em SVG, estratégia e registro de testes, roteiro de aceitação com evidências, roteiro de demonstração; Swagger no perfil `dev` (§12.4)*
- [x] README com instruções de instalação e execução — *todos os itens do enunciado; seguido do zero numa pasta e caches vazios, nos modos desenvolvimento e contêineres (§12.5)*
- [x] Repositório organizado — *estrutura do enunciado (`frontend/`, `backend/`, `database/` com `schema.sql` e `migrations/`, `docs/` com `diagramas/`, `docker-compose.yml`, `.gitignore`, `README.md`); 385 arquivos versionáveis, sem segredos nem artefatos gerados (§12.5)*

## 8. Registro da Fase 2 — Banco de dados

**Entregue:** `docker-compose.yml` (MySQL 8.4, só em `127.0.0.1`, fuso UTC), `.env.example`, `.gitignore`, `database/migrations/V1__schema_inicial.sql`, `database/seeds/afterMigrate.sql`, `database/scripts/verificar-banco.sh` e `database/schema.sql` (gerado pelo script).

**Verificação:** 71 verificações automáticas OK, nenhuma falha, no MySQL 8.4.13. A simulação de datas passou em 10 dias diferentes. Detalhes em [banco-de-dados.md §9](banco-de-dados.md#9-verificação-automática).

**Corrigido durante a validação:**

| Problema | Correção |
|---|---|
| 4 testes negativos usavam subconsulta na própria tabela em `DELETE`/`UPDATE` (erro 1093 do MySQL), então não chegavam a testar a restrição | Filtro direto por e-mail ou nome; os 4 agora falham com o código esperado (1451/3819) |
| `schema.sql` não rodava num banco vazio: o `mysqldump --compact` lista as tabelas em ordem alfabética e omite o `FOREIGN_KEY_CHECKS=0` | Tabelas geradas em ordem de dependência, mais uma verificação que reaplica o arquivo num banco vazio |
| Um cliente de demonstração tinha horário em São Paulo e, 75 min depois, no Rio | Horário do Rio passado para outro cliente, mais uma verificação permanente |
| Datas relativas só eram testadas no dia da execução | Opção `VERIFICAR_EM` e simulação da semana inteira |

## 9. Registro da Fase 3 — Backend

**Entregue:** API Spring Boot 3.5.16 em `backend/` (Java 21, Maven Wrapper), com os 4 CRUDs, autenticação JWT, controle de acesso por perfil, vitrine pública, motor de agenda, agendamentos, dashboards, painel administrativo, upload de imagem e Swagger (perfil `dev`). Variáveis do backend no `.env.example`. Decisões novas: ADR-13 a 18 em [arquitetura.md §10](arquitetura.md#10-registro-de-decisões-arquiteturais-resumo).

**Verificação (`./mvnw verify`):**

| Item | Resultado |
|---|---|
| Testes unitários (`*Test`) | 48 passando |
| Testes de integração (`*IT`, MySQL 8.4 real via Testcontainers, JVM em `America/Sao_Paulo`) | 76 passando, em 13 classes, incluindo o fluxo de aceitação de 16 passos (`FluxoAceitacaoIT`) e a concorrência (`ConcorrenciaAgendamentoIT`) |
| Cobertura da camada `service` (JaCoCo, unitários + integração) | 98,0% das linhas e 87,0% dos ramos (mínimo exigido: 80% das linhas) |
| Cobertura total | 95,8% das linhas |
| Subida no perfil `dev` contra o MySQL do Docker | Flyway aplicou a migration e o seed; Hibernate validou o schema; login dos 4 perfis, painéis, reserva, recusa de horário ocupado (409), cancelamento, CORS e Swagger conferidos com requisições reais |

**Corrigido durante a validação:**

| Problema | Correção |
|---|---|
| `hibernate.jdbc.time_zone=UTC` convertia também as colunas `TIME`/`DATE`: o seed aparecia 3 h adiantado (expediente 06:00–16:00) e um expediente até 22:30 virava 01:30 no banco, violando o CHECK (erro 500). Os testes pela API não percebiam, porque a conversão errada se desfazia na leitura | Configuração removida (o driver já grava os carimbos em UTC); novo `FusoHorarioIT` confere o valor bruto no MySQL e falhava antes da correção; o único registro gravado com o defeito (um agendamento cancelado do teste manual) foi corrigido |
| Um teste esperava 200 num caso que deve responder 400 (`sort` não permitido) | Teste corrigido; a API já respondia 400 |
| Editar um barbeiro sem enviar descrição ou especialidade apagava esses campos | Campos ausentes são mantidos; texto vazio apaga |

**Limitações e avisos conhecidos:**

- O Flyway da versão gerenciada pelo Spring Boot avisa que não testou o MySQL 8.4; migrations e seed funcionam e são cobertos pelos testes. Atualizar quando o Spring Boot trouxer versão mais nova.
- Os limites de tentativas de login e de cadastro ficam em memória (uma instância; zeram ao reiniciar) — ADR-15.
- Os dados de demonstração usam datas relativas ao dia da criação do banco; para renová-las, recrie o banco de desenvolvimento.

## 10. Registro da Fase 4 — Frontend

**Entregue:** aplicação React em `frontend/` com as áreas pública, do cliente, do barbeiro, do proprietário e de administração; 35 componentes; rotas protegidas por perfil; wizard de agendamento; testes com Vitest, Testing Library e MSW. Variável do frontend em `frontend/.env.example`. Decisões e desvios do plano em [arquitetura.md §9.5](arquitetura.md#95-implementação-fase-4-decisões-e-desvios-do-plano) (ADR-19 a 21).

**Verificação:**

| Item | Resultado |
|---|---|
| Testes (`npm test`) | 96 passando em 15 arquivos: utilitários, interceptors da API, componentes, rotas e sessão, e páginas de todas as áreas |
| Cobertura (`npm run test:coverage`) | 87,6% das linhas e 78,8% dos ramos |
| Lint (`npm run lint`) | Sem avisos |
| Build de produção (`npm run build`) | Pacote inicial de 384 kB (125 kB com gzip); áreas logadas em arquivos separados |
| `npm audit` | Nenhuma vulnerabilidade conhecida |
| Navegador, contra a API real no perfil `dev` | Os 4 perfis navegados; reserva feita, reagendada e cancelada pelo cliente (conferida no MySQL); recusa de conflito exibida; bloqueio com conflito listado; 375 a 1440 px sem rolagem horizontal; um único `h1`, título próprio e todos os campos rotulados em cada página conferida |

**Corrigido durante a validação:**

| Problema | Correção |
|---|---|
| Enviar o login vazio deixava a página em branco: a validação passava o objeto de valores como mensagem de erro | `validar` passa só o valor do campo; teste de regressão |
| Depois do login, o usuário ia para o painel do perfil em vez de voltar ao agendamento | Um único cálculo do destino pós-login; teste com página carregada sob demanda, que falha com o código antigo |
| Sair de uma página protegida levava ao login em vez do início | Limpeza da sessão e navegação na mesma transição; teste que falha com o código antigo |
| Data de cadastro dos usuários aparecia como `NaN/12/2026` | Formatador próprio para instantes (UTC → horário de São Paulo); teste |
| Campos de busca com texto branco sobre fundo branco; "Dezembro De 2026" no calendário; notificação invisível sobre o rodapé escuro | Cores e capitalização ajustadas |
| Tabelas, grade de horários e envio de imagem estouravam a largura com a barra lateral aberta | Tabela por *container query*; grade de horários responsiva; envio de imagem reposicionado |
| Páginas de 404, acesso negado e "barbearia não encontrada" não tinham título de nível 1 | `EmptyState` aceita `nivel={1}` nessas páginas |
| Editar barbeiro mandava `null` para "limpar" especialidade, o que a API entende como "manter" | Envia texto vazio; teste |

**Limitações conhecidas:** listadas em [arquitetura.md §9.5](arquitetura.md#95-implementação-fase-4-decisões-e-desvios-do-plano). O banco de desenvolvimento ficou com um agendamento cancelado do teste manual (cliente de demonstração, 17/12/2026), que não afeta a agenda.

## 11. Registro da Fase 5 — Integração

**Entregue:** o roteiro de aceitação dos 16 passos do enunciado, feito na interface contra a API e o MySQL reais, com prints e consultas ao banco em [aceitacao.md](aceitacao.md); testes complementares de conflito, concorrência, regras de tempo, permissões, sessão, persistência e build de produção; três correções.

**Verificação:**

| Item | Resultado |
|---|---|
| Roteiro de aceitação (16 passos) | 16 de 16 aprovados; cada gravação conferida no MySQL; 20 prints em `docs/aceitacao/` |
| Conflitos e concorrência | Bloqueio sobre atendimento recusado com a lista; horário tomado durante a revisão tratado na tela; 5 reservas simultâneas → 1 aceita, 4 recusadas, 1 linha no banco |
| Regras de tempo | Antecedência mínima, data passada, horizonte de 60 dias, dia fechado e prazo de 2 h para o cliente recusados com o código certo; proprietária cancela com motivo até o início; horário liberado volta à lista |
| Permissões (tokens reais) | 21 de 21 casos com o status esperado, incluindo IDOR entre clientes, entre barbeiros e entre proprietários; nenhuma gravação indevida no banco |
| Sessão | Token adulterado → login com aviso de sessão expirada e retorno ao destino; 6.ª tentativa de login → 429 |
| Persistência | API e MySQL reiniciados: contagens e assinatura dos agendamentos idênticas antes e depois |
| Build de produção | `vite preview` na porta 5173: navegação, login e histórico contra a API, sem erros no console |
| Backend (`./mvnw verify`) | 125 testes (48 unitários + 77 de integração) passando; metas de cobertura atingidas (camada de serviço 98%) |
| Frontend | 96 testes passando; cobertura de 87,6% das linhas e 78,7% dos ramos; lint sem avisos; build de 384 kB (125 kB com gzip); `npm audit` sem vulnerabilidades |

**Corrigido durante a integração:**

| Problema | Correção |
|---|---|
| Contas criadas por terceiros (barbeiro, usuário criado pelo admin, admin inicial) nunca registravam o aceite dos Termos e da Política de Privacidade | Aceite obrigatório no primeiro acesso, validado pela API na troca da senha provisória e gravado em `termos_aceitos_em` (RN06, ADR-22); teste de integração novo e teste de tela ampliado |
| A mensagem de limite de login repetia a orientação ("aguarde… tente de novo em 15 min") | Mensagem única com o tempo do `Retry-After`; o teste passou a usar o corpo real da API |
| O bloqueio recusado por conflito mostrava dois alertas com a mesma informação | Um único alerta de erro com a lista de atendimentos; teste |

**Limitações conhecidas:** as contas de demonstração de administrador e barbeiros, e o barbeiro criado no roteiro antes da correção, ainda não têm o aceite registrado; ele será pedido na próxima troca de senha (detalhes em [aceitacao.md §5](aceitacao.md#5-observações-avaliadas-e-mantidas)). As pendências de interface de [arquitetura.md §9.5](arquitetura.md#95-implementação-fase-4-decisões-e-desvios-do-plano) continuam para a Fase 6.


## 12. Registro da Fase 6 — Revisão e entrega

**Entregue:** revisão de arquitetura, código e segurança, com 8 correções (todas com teste ou conferência no navegador); auditoria das dependências; conferência da responsividade em todas as rotas; ambiente de demonstração em contêineres; diagramas exportados ([diagramas/](diagramas/README.md)); README completo; roteiro de apresentação ([demonstracao.md](demonstracao.md)); instalação do zero seguindo o README.

### 12.1 Revisão de código e segurança

Revisados: configuração de segurança, emissão e validação do JWT, filtro de senha provisória, CORS, upload de imagens, limitador de tentativas, criação do primeiro admin, tratamento de erros, controllers e serviços de autorização; no frontend, sessão, interceptors, armazenamento local e formulários.

| # | Problema encontrado | Correção | Evidência |
|---|---|---|---|
| 1 | Trocar a senha não derrubava os tokens já emitidos: quem trocava a senha por suspeita de invasão continuava com a sessão do invasor aberta por até 4 h | Coluna `senha_alterada_em` (migration V2) comparada com o `iat` do token no conversor que já carrega o usuário; a troca devolve um token novo para a sessão atual; a senha provisória definida pelo ADMIN também derruba as sessões (ADR-23). **Contrato alterado:** `PATCH /api/auth/senha` passou de 204 para 200 com `{ token, expiraEm, usuario }`; frontend (`trocarSenha` no `AuthContext`) e [arquitetura.md §6](arquitetura.md#6-endpoints-da-api) atualizados | 2 testes de integração novos (`AuthIT`): os dois tokens antigos recebem 401 e o novo funciona; a senha provisória derruba a sessão aberta. `FluxoAceitacaoIT` confere que o token provisório deixa de valer; teste de tela confere que o token novo é guardado |
| 2 | O limitador de tentativas de login nunca apagava as chaves antigas: e-mails inventados em sequência faziam a memória crescer sem limite | Limpeza a cada 5 min (`@Scheduled`) das chaves sem tentativas na janela; registro com `compute` atômico, para a limpeza não remover uma fila no meio do registro | Teste unitário: 1.000 chaves expiradas são apagadas e a que ainda conta continua bloqueando |
| 3 | Sair da conta deixava na `sessionStorage` o rascunho do agendamento, que pode ter observações digitadas (LGPD, aparelho compartilhado) | O logout apaga os rascunhos; a sessão que só expira mantém o rascunho, para a pessoa continuar depois de entrar de novo | Teste de rota: depois de "Sair", o rascunho some e outras chaves ficam |
| 4 | O campo de telefone do perfil mostrava só dígitos (pendência da Fase 4) | Campo formatado, com exemplo; envio só com dígitos | Teste de tela confere o valor formatado e o corpo enviado |
| 5 | Num clone novo, numa máquina sem `unzip`, o `./mvnw` falhava ("Failed to validate Maven distribution SHA-256"): sem `unzip`, o wrapper baixa o `.tar.gz` e o compara com o checksum do `.zip`. Não aparecia aqui porque o Maven já estava em cache | `unzip` nos pré-requisitos do README e instalado na imagem da API. O checksum foi mantido (conferido contra o SHA-512 publicado no Maven Central) | Imagem da API montada do zero; instalação limpa (§12.5) |
| 6 | No celular, as páginas públicas (busca, barbearia, agendamento, termos) ficavam sem margem lateral: `.pagina` usava o atalho `padding` e anulava o espaço lateral de `.container` abaixo de 768 px | `.pagina` passou a definir só o espaço vertical (`padding-block`) | Medição de todas as rotas em 375 px (§12.3) e prints |
| 7 | O botão nativo de escolher a foto da barbearia tinha 22 px de altura | Mesma área de toque dos outros botões (44 px) | Medição de alvos de toque em 375 px |
| 8 | Na navegação da área (tablet), a barra de rolagem padrão aparecia como uma faixa clara grossa sobre o fundo escuro | Barra fina no tom do tema | Print em 768 px |

**Conferido e mantido:** segredo do JWT obrigatório (a API não sobe sem ele); CORS restrito e sem credenciais; upload conferido pelos bytes mágicos, com nome UUID e caminho normalizado; tempo de resposta do login igualado para e-mail inexistente; IP lido do socket; erros sem stack trace e logs sem dados pessoais; Swagger só no perfil `dev`; nenhum `innerHTML`, `eval` ou `console.log` no frontend; autorização por propriedade no `AutorizacaoService` (os `@PreAuthorize` só cobrem o perfil).

### 12.2 Auditoria das dependências

O `dependency-check-maven` previsto no plano exige uma chave da API da NVD e horas de download da base. A auditoria foi feita na **base OSV** (`api.osv.dev`, que agrega os avisos do GitHub, da NVD e dos projetos) com a árvore completa do Maven: 91 dependências de produção e 44 só de teste. As versões corrigidas foram confirmadas no Maven Central antes de entrar no `pom.xml`.

| Biblioteca (gerenciada pelo Boot 3.5.16) | Alertas | Correção |
|---|---|---|
| `tomcat-embed-core` 10.1.55 | 7 (5 críticos, 1 alto, 1 moderado) | 10.1.63 |
| `jackson-databind` e `jackson-core` 2.21.4 | 11 (5 altos, 6 moderados) | 2.21.10 |
| `log4j-api` 2.24.3 | 1 moderado | 2.25.6 |
| `commons-lang3` 3.17.0 | 1 moderado | 3.22.0 |
| `commons-compress` 1.24.0 (só testes, via Testcontainers) | 2 moderados | 1.28.0 |
| `spring-web` / `spring-webmvc` 6.2.19 | 3 (2 críticos, 1 moderado) | **Sem versão gratuita corrigida na linha 6.2.** Não aplicáveis: `XsltView`, fragmentos de SSE e `EscapedErrors` não são usados ([arquitetura.md §4](arquitetura.md#4-tecnologias-e-versões)). Correção definitiva: Boot 4 (R02) |

Depois das correções, a nova consulta à OSV só aponta os 3 alertas do Spring Framework. A suíte completa passou com as versões novas (ADR-24). No frontend, `npm audit` não encontra vulnerabilidades; os pacotes desatualizados são apenas versões *major* de ferramentas de desenvolvimento (Vite 8, Vitest 5, ESLint 10, MSW 3, jsdom 31), mantidas por decisão (ADR-19).

### 12.3 Responsividade

Foram carregadas 26 combinações de rota e perfil em 375, 768 e 1440 px: todas as rotas públicas (inclusive a página 404) e todas as das áreas de cliente, barbeiro, proprietário e administrador, cada uma com o perfil certo e dados reais da API (a página de perfil, com cliente e com barbeiro):

| Verificação | Resultado |
|---|---|
| Rolagem horizontal (78 medições) | Nenhuma página passa da largura da tela |
| Margem lateral no celular | Corrigida nas páginas públicas (item 6); nas áreas logadas, nada encosta na borda. As faixas de largura total da página inicial e da barbearia são intencionais, com o conteúdo recuado |
| Alvos de toque menores que 32 px em 375 px | Só caixas de seleção e rádios (dentro de rótulos de 32 a 118 px, que são o alvo real), o link "Voltar" (24 px, dentro do mínimo da WCAG 2.2) e o botão de arquivo, corrigido (item 7) |

Prints: [barbearia em 375 px](aceitacao/r1-barbearia-375.jpg), [busca em 375 px](aceitacao/r2-busca-375.jpg), [agenda do proprietário em 768 px](aceitacao/r3-proprietario-agenda-768.jpg), [usuários do admin em 1440 px](aceitacao/r4-admin-usuarios-1440.jpg).

### 12.4 Ambiente de demonstração e documentação

- **Contêineres** (ADR-25): `docker compose --profile app up -d --build` sobe MySQL, API (perfil `dev`, com os dados de demonstração) e o build de produção do frontend no nginx, com `Content-Security-Policy` e demais cabeçalhos. Conferido: link direto para rotas internas, login, chamadas à API sem erros no console, CSP liberando a API e bloqueando outras origens, cache longo só nos arquivos com hash.
- **Diagramas:** os 7 diagramas Mermaid exportados em SVG (texto selecionável) com as fontes `.mmd`; a sequência de autenticação e o DER foram atualizados com `senha_alterada_em`.
- **README:** reescrito com todos os itens pedidos (apresentação, objetivo, funcionalidades, tecnologias, arquitetura, requisitos, configuração do banco, do backend e do frontend, variáveis de ambiente, execução, estrutura de diretórios, Swagger, testes, limitações).
- **Roteiro de apresentação:** [demonstracao.md](demonstracao.md), com preparação, contas, 15 passos e pontos técnicos.

### 12.5 Instalação do zero e verificação final

**Instalação do zero:** os 385 arquivos que iriam para o repositório (sem `.env`, `node_modules`, `target`, `dist` nem uploads) foram copiados para uma pasta vazia, com caches do Maven e do npm vazios, e o README foi seguido passo a passo, com `.env` novo e banco novo (projeto Compose separado, para não tocar nos dados locais):

| Passo do README | Resultado |
|---|---|
| `.env` a partir do `.env.example` + `docker compose up -d mysql` | MySQL saudável com volume novo |
| `database/scripts/verificar-banco.sh` | 70 verificações OK |
| `./mvnw verify` com cache vazio | Maven e 808 artefatos baixados do zero; 49 unitários + 79 de integração passando; cobertura atingida; 4 min 16 s |
| `npm install` com cache vazio, `npm test`, `npm run lint`, `npm run build` | 323 pacotes, 0 vulnerabilidades; 96 testes; lint limpo; build gerado |
| `docker compose --profile app up -d --build` | Flyway aplicou V1 e V2 no banco vazio e carregou os dados de demonstração; agendamento feito pela tela (cliente → Rafael → Corte masculino → sexta 16:00) e conferido no MySQL (`CONFIRMED`, R$ 45,00) |
| Modo desenvolvimento (`./mvnw spring-boot:run` + `npm run dev`) | Login do barbeiro e agenda do dia com a linha do tempo, sem erros no console |

O teste revelou o problema 5 da §12.1 (Maven Wrapper sem `unzip`), corrigido antes da rodada final. No fim, o projeto de teste e seus volumes foram removidos, e o MySQL local voltou com os dados intactos.

**Verificação final (árvore do projeto):**

| Item | Resultado |
|---|---|
| Backend (`./mvnw verify`) | 128 testes (49 unitários + 79 de integração) passando; metas de cobertura atingidas (camada de serviço 98,1%) |
| Frontend | 96 testes passando; cobertura de 87,65% das linhas e 78,8% dos ramos; lint sem avisos; build de 384 kB (126 kB com gzip); `npm audit` sem vulnerabilidades |
| Banco | 72 verificações OK com `--gerar-schema` (`schema.sql` regenerado com a coluna nova) |
| Dependências do backend | Só os 3 alertas não aplicáveis do Spring Framework 6.2.19 (§12.2) |

### 12.6 O que fica como evolução

- Migração para o Spring Boot 4 (fecha os 3 alertas restantes do Spring Framework; R02).
- Atalho "Minha agenda" no menu do proprietário que também atende (hoje ele usa a agenda da barbearia, filtrando por barbeiro).
- Atualização das ferramentas de frontend para os *majors* novos (Vite 8, Vitest 5, ESLint 10, MSW 3, jsdom 31).
- Refresh token em cookie `httpOnly` (R07) e limitador de tentativas em armazenamento compartilhado, se houver mais de uma instância.
- Itens fora do escopo desta versão: [requisitos.md §1.4](requisitos.md#14-fora-do-escopo-desta-versão-decisões-conscientes).
