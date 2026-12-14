# BarberConnect — Arquitetura

> Fase 1 — Planejamento e Arquitetura · versão definitiva (pós-revisão crítica) · 13/12/2026
>
> Documentos relacionados: [requisitos.md](requisitos.md) · [banco-de-dados.md](banco-de-dados.md) · [casos-de-uso.md](casos-de-uso.md) · [planejamento.md](planejamento.md)

## 1. Visão geral

Arquitetura **cliente-servidor** em três camadas, com o backend organizado como **monólito modular**.

```mermaid
flowchart LR
    U["Navegador<br/>(desktop, tablet, smartphone)"] --> FE["Frontend SPA<br/>React + Vite + React Router"]
    FE -- "HTTP/REST · JSON<br/>Authorization: Bearer JWT" --> API
    subgraph API["Backend · Spring Boot 3.5 (Java 21+)"]
        direction TB
        SEC["Spring Security<br/>CORS · JWT · regras por rota"] --> CTRL["Controllers<br/>(DTOs + Bean Validation)"]
        CTRL --> SVC["Services<br/>(regras de negócio, transações, autorização por propriedade)"]
        SVC --> REPO["Repositories<br/>(Spring Data JPA)"]
        EXC["GlobalExceptionHandler<br/>(ProblemDetail)"] -.-> CTRL
    end
    REPO -- "JPA / Hibernate<br/>JDBC (Connector/J)" --> DB[("MySQL 8.4<br/>InnoDB · utf8mb4")]
    FLY["Flyway<br/>migrations versionadas"] --> DB
    API --> UP[("Armazenamento local<br/>de imagens (uploads/)")]
    SW["Swagger UI / OpenAPI<br/>(perfil dev)"] -.-> API
```

**Princípios**

1. O frontend nunca acessa o banco. Toda regra e toda autorização são verificadas no backend.
2. Entidades JPA nunca saem da API: entrada e saída usam DTOs (`record`s) específicos por operação, o que evita mass assignment e vazamento de dados.
3. Controllers não têm regra de negócio; services não conhecem HTTP; repositories não têm regra.
4. Tudo que é configurável vem de variáveis de ambiente.
5. Simplicidade: nenhuma abstração sem um problema concreto que ela resolva.

## 2. Backend — monólito modular em camadas

### 2.1 Decisão de organização (ADR-01)

O enunciado pede "monólito modular" e, ao mesmo tempo, recomenda a estrutura **por camadas** (`controller/`, `service/`...). Para manter a estrutura recomendada, conhecida pelos estudantes e esperada na avaliação, os pacotes de primeiro nível são **por camada**, e a modularidade é garantida por **convenções de domínio**:

- cada módulo de domínio tem nome consistente em todas as camadas (`Agendamento` → `AgendamentoController`, `AgendamentoService`, `AgendamentoRepository`, `dto/agendamento/...`);
- um controller chama apenas services; um service usa o próprio repository e, para dados de outro módulo, o **service** desse módulo, nunca o repository alheio. A exceção são consultas somente leitura de dashboards, concentradas em `DashboardService`;
- as regras de propriedade ficam centralizadas em `AutorizacaoService`.

| Módulo | Controller | Services | Entidades |
|---|---|---|---|
| Autenticação | `AuthController` | `AuthService`, `TokenService`, `LimitadorTentativasLogin` | — |
| Usuários | `UsuarioController` | `UsuarioService` | `Usuario` |
| Barbearias | `BarbeariaController`, `AdminBarbeariaController` | `BarbeariaService`, `ImagemService` | `Barbearia` |
| Barbeiros | `BarbeiroController` | `BarbeiroService` | `Barbeiro` |
| Serviços | `ServicoController` | `ServicoService` | `Servico` |
| Horários | `HorarioFuncionamentoController` | `HorarioFuncionamentoService` | `HorarioFuncionamento` |
| Disponibilidade | `DisponibilidadeController` | `DisponibilidadeService`, `CalculadoraDeHorarios` | `Disponibilidade` |
| Agendamentos | `AgendamentoController` | `AgendamentoService` | `Agendamento` |
| Dashboards | `DashboardController`, `AdminEstatisticaController` | `DashboardService` | — |
| Transversal | — | `AutorizacaoService`, `UsuarioAutenticadoProvider` | — |

### 2.2 Responsabilidades por pacote

| Pacote | Responsabilidade | Exemplo |
|---|---|---|
| `controller` | Receber HTTP, validar DTO (`@Valid`), delegar ao service e escolher o status HTTP | `POST /api/agendamentos` → 201 + `Location` |
| `service` | Regras de negócio, transações (`@Transactional`) e verificação de propriedade | `AgendamentoService.criar(...)` |
| `repository` | Persistência (Spring Data JPA, JPQL parametrizado, `Specification`) | `AgendamentoRepository.existeConflito(...)` |
| `model` | Entidades JPA e enums | `Agendamento`, `StatusAgendamento` |
| `dto` | `record`s de entrada (`...Request`) e saída (`...Response`), por módulo | `AgendamentoRequest`, `AgendamentoResponse` |
| `mapper` | Conversão entidade ↔ DTO, escrita à mão (sem MapStruct) | `AgendamentoMapper.toResponse(...)` |
| `security` | Configuração do Spring Security, emissão de JWT, conversão de claims e principal | `SecurityConfig`, `TokenService` |
| `exception` | Exceções de domínio e `GlobalExceptionHandler` | `ConflitoException` → 409 |
| `config` | CORS, OpenAPI, `Clock`, propriedades tipadas (`@ConfigurationProperties`) e bootstrap do admin | `AgendaProperties`, `ClockConfig` |
| `validation` | Validadores customizados de Bean Validation | `@Telefone`, `@Cep`, `@Uf`, `@SenhaForte` |

## 3. Estrutura de diretórios

### 3.1 Repositório

```text
barberconnect/
├── frontend/                  # SPA React (Vite, JavaScript) + Dockerfile e nginx.conf.template (demonstração)
├── backend/                   # API Spring Boot (Maven Wrapper) + Dockerfile (demonstração)
├── database/
│   ├── schema.sql             # retrato consolidado (gerado a partir das migrations)
│   ├── migrations/            # V1__..., V2__... (fonte única; incluídas no classpath do backend)
│   └── seeds/                 # dados de demonstração — somente perfil dev
├── docs/
│   ├── arquitetura.md
│   ├── requisitos.md
│   ├── casos-de-uso.md
│   ├── banco-de-dados.md
│   ├── planejamento.md        # testes, cronograma, riscos, critérios e registro de cada fase
│   ├── aceitacao.md           # roteiro de aceitação da Fase 5, com prints em aceitacao/
│   ├── demonstracao.md        # roteiro de apresentação (Fase 6)
│   └── diagramas/             # SVG + fontes Mermaid (.mmd) dos 7 diagramas (Fase 6)
├── docker-compose.yml         # MySQL 8.4; API e frontend no perfil "app" (demonstração, Fase 6)
├── .dockerignore              # contexto das imagens sem segredos nem artefatos locais
├── .env.example               # variáveis de ambiente sem valores reais
├── .gitignore
└── README.md
```

### 3.2 Backend

```text
backend/
├── mvnw, mvnw.cmd, .mvn/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/barberconnect/
    │   │   ├── BarberConnectApplication.java
    │   │   ├── config/        # ClockConfig, CorsConfig, OpenApiConfig, AgendaProperties,
    │   │   │                  # JwtProperties, UploadProperties, AdminBootstrap
    │   │   ├── controller/    # AuthController, UsuarioController, BarbeariaController,
    │   │   │                  # AdminBarbeariaController, BarbeiroController, ServicoController,
    │   │   │                  # HorarioFuncionamentoController, DisponibilidadeController,
    │   │   │                  # AgendamentoController, DashboardController, AdminEstatisticaController
    │   │   ├── dto/           # auth/, usuario/, barbearia/, barbeiro/, servico/, horario/,
    │   │   │                  # disponibilidade/, agendamento/, dashboard/, comum/ (PageResponse)
    │   │   ├── exception/     # RecursoNaoEncontradoException, ConflitoException,
    │   │   │                  # RegraNegocioException, AcessoNegadoException, GlobalExceptionHandler
    │   │   ├── mapper/
    │   │   ├── model/         # entidades + enums (Role, StatusBarbearia, StatusAgendamento,
    │   │   │                  # TipoDisponibilidade, CanceladoPor)
    │   │   ├── repository/
    │   │   ├── security/      # SecurityConfig, TokenService, UsuarioJwtAuthenticationConverter,
    │   │   │                  # UsuarioAutenticado, JsonAuthenticationEntryPoint, JsonAccessDeniedHandler
    │   │   ├── service/
    │   │   └── validation/
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       └── application-test.yml
    └── test/java/com/barberconnect/
        ├── unit/              # JUnit 5 + Mockito (services, CalculadoraDeHorarios)
        ├── integration/       # @SpringBootTest + MockMvc + MySQL (Testcontainers)
        └── support/           # builders de dados, Clock fixo, utilitários de autenticação
```

### 3.3 Frontend

Estrutura como implementada na Fase 4 (as diferenças em relação ao plano estão na §9.5).

```text
frontend/
├── index.html
├── vite.config.js            # Vite + configuração do Vitest (jsdom, cobertura v8)
├── eslint.config.js
├── .npmrc                    # versões exatas; legacy-peer-deps (ver §9.5)
├── .env.example              # VITE_API_URL (público; sem segredos)
└── src/
    ├── main.jsx              # fonte Inter local, estilos globais, StrictMode + BrowserRouter
    ├── App.jsx               # ToastProvider > AuthProvider > AppRoutes
    ├── config.js             # API_URL e origem do backend (imagens)
    ├── assets/               # logotipo e imagem padrão de barbearia (SVG)
    ├── styles/               # tokens.css (variáveis), reset.css, global.css
    ├── components/           # Nome/Nome.jsx + Nome.module.css; testes em componentes.test.jsx
    │   ├── Navbar/  Footer/  Sidebar/  Logo/  Button/  FormField/ (Input, Select, Textarea, Checkbox)
    │   ├── Modal/  ConfirmDialog/  Alert/  Toast/  Card/  BarbeariaCard/  BarbeiroCard/  ServicoCard/
    │   ├── Table/  Pagination/  StatCard/  StatusBadge/  Loading/  EmptyState/  ErrorMessage/  ErrorBoundary/
    │   ├── Calendar/  TimeSlotPicker/  Stepper/  SearchBar/  ImageUpload/  ProtectedRoute/  RoleRoute/
    │   └── AgendamentoItem/  SeletorDeHorario/  LinhaDoTempo/  GerenciarBloqueios/  BarbeariaForm/
    ├── layouts/              # PublicLayout, AuthLayout, DashboardLayout
    ├── pages/                # um arquivo *.test.jsx por área
    │   ├── Home/  Login/  Register/  AlterarSenha/  Barbearias/  BarbeariaDetails/  Perfil/
    │   ├── Agendamento/      # wizard de agendamento + confirmação
    │   ├── Cliente/          # Dashboard, MeusAgendamentos
    │   ├── Barbeiro/         # Dashboard, Agenda (dia/semana), Disponibilidade
    │   ├── Proprietario/     # AreaProprietario (cabeçalho comum) + Dashboard, Barbearias, Barbeiros,
    │   │                     # Servicos, Horarios, Agenda, Bloqueios
    │   ├── Admin/            # Dashboard, Usuarios, Barbearias
    │   └── Institucional/    # Termos, Privacidade, NotFound, AcessoNegado
    ├── contexts/             # AuthProvider, ToastProvider, ProprietarioProvider (barbearia selecionada)
    ├── hooks/                # useAuth, useToast, useProprietario, useApi, useForm, useDebounce
    ├── services/             # api.js (Axios + interceptors), sessao.js e um serviço por recurso
    ├── routes/               # AppRoutes (rotas sob demanda), MudancaDeRota (título, foco), titulos.js
    ├── utils/                # formatadores (BRL, data, hora, telefone), validadores, constantes, imagem
    └── test/                 # setup, servidor MSW, dados fictícios (fixtures) e utilitários de render
```

## 4. Tecnologias e versões

As versões exatas são confirmadas (registro do Maven Central e do npm) no início de cada fase, para não fixar versões inexistentes.

| Camada | Tecnologia | Versão-alvo | Observação |
|---|---|---|---|
| Linguagem backend | Java | **21** (`maven.compiler.release=21`) | JDK 25 LTS instalado localmente; compilar com `--release 21` mantém compatibilidade com quem tiver o JDK 21 |
| Framework | Spring Boot | **3.5.16** (última da linha 3.x) | Exigência "3.x" do enunciado; o suporte OSS da linha 3.5 terminou em 30/06/2026 (ver risco R02) |
| Módulos Spring | Web, Data JPA (Hibernate 6), Security, Validation, OAuth2 Resource Server (JWT) | Gerenciados pelo Boot | O Resource Server valida JWT HS256 sem biblioteca de terceiros |
| Migrations | Flyway + `flyway-mysql` | Gerenciado pelo Boot | O Flyway 10+ exige o módulo `flyway-mysql` |
| Driver | MySQL Connector/J (`com.mysql:mysql-connector-j`) | Gerenciado pelo Boot | |
| API docs | springdoc-openapi-starter-webmvc-ui | 2.8.x | Compatível com o Boot 3.5 |
| Build | Maven via Maven Wrapper | 3.9.x | O Maven não está instalado; o `mvnw` baixa automaticamente |
| Testes backend | JUnit 5, Mockito, Spring Boot Test, Spring Security Test, Testcontainers (MySQL) | Gerenciados pelo Boot | O Testcontainers exige Docker |
| Banco | MySQL | **8.4 LTS** | |
| Frontend | React + React DOM | **19.3.1** | |
| Build frontend | Vite + @vitejs/plugin-react | **7.3.8** + 5.2.0 | Exige Node ^20.19 ou ≥ 22.12 (instalado: 22.22.1 ✔) |
| Roteamento | react-router-dom | **7.18.7** | O pacote `react-router-dom` continua publicado na v7 |
| HTTP | Axios | **1.22.0** | |
| Fonte | @fontsource/inter | 5.3.2 | Inter servida pela própria aplicação (sem Google Fonts) |
| Testes frontend | Vitest 4.1.12 (+ coverage-v8), @testing-library/react 16.3.3, dom 10.4.2, user-event 14.6.15, jest-dom 6.10.0, jsdom 29.1.1, MSW 2.15.0 | Exatas | O MSW simula a API **apenas nos testes**; o jsdom 29 exige Node ^20.19 ou ≥ 22.13 |
| Lint | ESLint 9.39.5 + react-hooks 7.1.1 + react-refresh 0.5.8 | Exatas | Configuração plana (`eslint.config.js`) |

**Correções de segurança acima do Spring Boot 3.5.16 (Fase 6).** A auditoria das dependências na base OSV ([planejamento.md §12](planejamento.md#12-registro-da-fase-6--revisão-e-entrega)) achou alertas em bibliotecas gerenciadas pelo Boot. Como a linha 3.5 não recebe mais versões gratuitas, o `pom.xml` fixa as versões corrigidas da mesma linha: Tomcat 10.1.63, Jackson 2.21.10, Log4j 2.25.6 e commons-lang3 3.22.0 (e commons-compress 1.28.0, só nos testes). Ficaram 3 alertas do Spring Framework 6.2.19 sem versão gratuita corrigida: CVE-2026-47884 (`XsltView`) e CVE-2026-47890 (fragmentos em *Server-Sent Events*), ambos classificados como críticos, e CVE-2026-59281 (`EscapedErrors`), moderado. Os três estão em recursos que a aplicação **não usa** (conferido no código: nenhuma view XSLT, nenhum `SseEmitter` ou fragmento, nenhum JSP/`EscapedErrors`; a API só devolve JSON), então não há como explorá-los aqui. A correção definitiva é a migração para o Boot 4 (R02, ADR-24).

As versões do frontend são fixadas sem `^` (`save-exact`), para que `npm install` reproduza a mesma árvore. Já existem majors mais novos de algumas ferramentas (Vite 8, Vitest 5, MSW 3, ESLint 10, jsdom 30); ficou mantido o alvo da Fase 1 (Vite 7.x) e as versões compatíveis com ele, para não misturar troca de ferramenta com desenvolvimento de telas. A atualização fica como evolução (§9.5).

**Fora da stack por decisão:** TypeScript (proibido nesta versão), Lombok (geradores de bytecode costumam quebrar com JDKs novos; `record`s cobrem os DTOs), MapStruct (mapeamento manual é mais didático), bibliotecas de UI e CSS-in-JS (o enunciado pede CSS3; uso CSS Modules + variáveis CSS) e bibliotecas de formulário (hook `useForm` próprio).

## 5. Convenções da API

| Tema | Convenção |
|---|---|
| Base | `/api`, JSON UTF-8, campos em `camelCase` |
| Datas e horas | `yyyy-MM-dd` (data), `HH:mm` (hora local de São Paulo), ISO-8601 com offset para carimbos (`2026-12-13T20:00:00-03:00`) |
| Dinheiro | Número decimal com 2 casas (`45.00`); a formatação em BRL é feita no frontend com `Intl.NumberFormat('pt-BR')` |
| Paginação | `?page=0&size=20&sort=nome,asc`, com tamanho máximo 50 e `sort` limitado a uma lista permitida por recurso. Resposta: `{ "conteudo": [...], "pagina": 0, "tamanho": 20, "totalElementos": 57, "totalPaginas": 3 }` |
| Criação | `201 Created` + cabeçalho `Location` + corpo com o recurso |
| Exclusão lógica | `204 No Content` |
| Erros | **RFC 9457 `ProblemDetail`** (`application/problem+json`), nativo do Spring 6 |

Exemplo de erro de validação:

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos estão inválidos.",
  "instance": "/api/servicos",
  "timestamp": "2026-12-13T20:15:00-03:00",
  "campos": [
    { "campo": "preco", "mensagem": "deve ser maior ou igual a 0" },
    { "campo": "duracaoMinutos", "mensagem": "deve ser múltiplo de 5 entre 10 e 240" }
  ]
}
```

**Mapeamento de códigos HTTP**

| Código | Quando | Origem |
|---|---|---|
| 200 | Consulta ou atualização bem-sucedida | — |
| 201 | Recurso criado | — |
| 204 | Desativação ou troca de senha | — |
| 400 | JSON malformado, Bean Validation, parâmetro inválido ou `sort` não permitido | `MethodArgumentNotValidException`, `HttpMessageNotReadableException` |
| 401 | Sem token, token inválido ou expirado, usuário inativo, credenciais inválidas | Entry point JSON |
| 403 | Autenticado sem permissão (papel ou propriedade), ou senha provisória pendente | `AcessoNegadoException`, `AccessDeniedException` |
| 404 | Recurso inexistente ou não visível para o perfil (ex.: barbearia INATIVA na vitrine) | `RecursoNaoEncontradoException` |
| 409 | Conflito com o estado atual: horário ocupado, e-mail duplicado, transição inválida, desativação com dependências, versão concorrente | `ConflitoException`, `DataIntegrityViolationException`, `OptimisticLockException` |
| 422 | Regra de negócio violada pela entrada: data passada, fora do expediente, fora do horizonte, prazo de cancelamento expirado, barbeiro não executa o serviço | `RegraNegocioException` |
| 429 | Excesso de tentativas de login (com `Retry-After`) | `LimitadorTentativasLogin` |
| 500 | Erro inesperado: mensagem genérica, sem stack trace; o detalhe vai apenas para o log do servidor | Handler genérico |

## 6. Endpoints da API

Legenda de acesso: **Público** · **Auth** (qualquer autenticado) · perfis em MAIÚSCULAS · "dono" = proprietário da barbearia do recurso · "próprio" = o próprio usuário/barbeiro.

### 6.1 Autenticação

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| POST | `/api/auth/register` | Público | Cadastro (perfil CLIENTE ou PROPRIETARIO); devolve token (login automático) | 201, 400, 409, 429 |
| POST | `/api/auth/login` | Público | Devolve `{ token, tipo, expiraEm, usuario }` | 200, 400, 401, 429 |
| GET | `/api/auth/me` | Auth | Usuário logado + `deveAlterarSenha` + `termosAceitos` + `perfisBarbeiro: [{ barbeiroId, barbeariaId }]` | 200, 401 |
| PATCH | `/api/auth/senha` | Auth | Troca da própria senha `{ senhaAtual, novaSenha, aceiteTermos? }`; `aceiteTermos: true` é obrigatório enquanto a conta não tiver aceite registrado (RN06). Devolve `{ token, expiraEm, usuario }`: os tokens anteriores deixam de valer (ADR-23) *(era 204 até a Fase 5)* | 200, 400, 401, 422 |

### 6.2 Usuários (CRUD 1)

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/usuarios` | ADMIN | Lista paginada; filtros `busca` (nome/e-mail), `role`, `ativo` | 200 |
| GET | `/api/usuarios/{id}` | ADMIN | Detalhe | 200, 404 |
| POST | `/api/usuarios` | ADMIN | Cria CLIENTE, PROPRIETARIO ou ADMIN com senha provisória (BARBEIRO é criado via `/api/barbeiros`) | 201, 400, 409 |
| PUT | `/api/usuarios/{id}` | ADMIN | Atualiza nome, e-mail, telefone e ativo (papel imutável) | 200, 400, 404, 409 |
| DELETE | `/api/usuarios/{id}` | ADMIN | Desativa, com os efeitos de [requisitos.md §3.6](requisitos.md#36-desativações-e-seus-efeitos-exclusão-lógica) | 204, 404, 409 |
| PATCH | `/api/usuarios/{id}/senha-provisoria` | ADMIN | Define senha provisória e ativa `deve_alterar_senha`; as sessões abertas da pessoa caem (ADR-23) | 204, 400, 404 |
| PUT | `/api/usuarios/me` | Auth | Atualiza o próprio nome e telefone | 200, 400 |

### 6.3 Barbearias (CRUD 2)

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/barbearias` | Público | Barbearias ATIVA; filtros `nome`, `cidade`, `bairro`, `servico`; paginada. Cada item traz endereço, contato, horários, nomes de serviços e de barbeiros e a flag `agendavel` | 200 |
| GET | `/api/barbearias/destaques` | Público | Até 6 barbearias agendáveis mais recentes | 200 |
| GET | `/api/barbearias/filtros` | Público | Cidades, bairros e nomes de serviços existentes nas barbearias ativas (alimenta os filtros) | 200 |
| GET | `/api/barbearias/{id}` | Público (ATIVA) · dono · ADMIN | Detalhe completo | 200, 404 |
| GET | `/api/barbearias/minhas` | PROPRIETARIO | Barbearias do proprietário em qualquer status | 200 |
| POST | `/api/barbearias` | PROPRIETARIO | Cria (status ATIVA) | 201, 400 |
| PUT | `/api/barbearias/{id}` | dono · ADMIN | Atualiza dados | 200, 400, 403, 404 |
| DELETE | `/api/barbearias/{id}` | dono | Inativa (recusado se houver agendamentos futuros) | 204, 403, 404, 409 |
| PATCH | `/api/barbearias/{id}/status` | dono (ATIVA↔INATIVA) · ADMIN (ATIVA↔SUSPENSA, com motivo) | Reativa, inativa ou suspende | 200, 403, 404, 409, 422 |
| POST | `/api/barbearias/{id}/imagem` | dono | Upload `multipart/form-data` (JPEG, PNG ou WebP, ≤ 2 MB) | 200, 400, 403, 413 |
| GET | `/api/admin/barbearias` | ADMIN | Todas as barbearias, com filtros de status, cidade e nome | 200 |
| GET | `/uploads/barbearias/{arquivo}` | Público | Imagem estática (somente arquivos gerados pelo sistema) | 200, 404 |

### 6.4 Barbeiros (CRUD 3)

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/barbeiros?barbeariaId=` | Público (ativos) · dono (`incluirInativos=true`) | Lista com os serviços de cada barbeiro | 200, 400 |
| GET | `/api/barbeiros/{id}` | Público (ativo) · dono · próprio | Detalhe | 200, 404 |
| POST | `/api/barbeiros` | dono | Cria usuário BARBEIRO + perfil (`nome`, `email`, `telefone`, `senhaProvisoria`, `descricao`, `especialidade`, `servicoIds`) **ou** vincula o próprio proprietário (`vincularProprietario: true`) | 201, 400, 403, 409, 422 |
| PUT | `/api/barbeiros/{id}` | dono (`descricao`, `especialidade`, `servicoIds`, `ativo`) · próprio (`descricao`, `especialidade`) | Atualiza | 200, 400, 403, 404, 409 |
| DELETE | `/api/barbeiros/{id}` | dono | Desativa (recusado se houver agendamentos futuros) | 204, 403, 404, 409 |

### 6.5 Serviços (CRUD 4)

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/servicos?barbeariaId=&barbeiroId=` | Público (ativos) · dono (`incluirInativos=true`) | Lista; com `barbeiroId`, apenas os que o barbeiro executa | 200, 400 |
| GET | `/api/servicos/{id}` | Público (ativo) · dono | Detalhe | 200, 404 |
| POST | `/api/servicos` | dono | Cria | 201, 400, 403, 409 |
| PUT | `/api/servicos/{id}` | dono | Atualiza (não altera agendamentos existentes) | 200, 400, 403, 404, 409 |
| DELETE | `/api/servicos/{id}` | dono | Desativa | 204, 403, 404 |

### 6.6 Horários de funcionamento

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/horarios-funcionamento?barbeariaId=` | Público | Semana da barbearia | 200, 400 |
| POST | `/api/horarios-funcionamento` | dono | Cria o horário de um dia da semana | 201, 400, 403, 409 |
| PUT | `/api/horarios-funcionamento/{id}` | dono | Atualiza (recusado se deixar agendamentos fora do expediente) | 200, 400, 403, 404, 409 |

### 6.7 Disponibilidade

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/disponibilidade?barbeiroId=&servicoId=&data=` | Público | Horários livres: `{ data, duracaoMinutos, preco, horarios: ["09:00", "09:15", ...] }` | 200, 400, 404 |
| GET | `/api/disponibilidade/dias?barbeiroId=&servicoId=&mes=2026-12` | Público | Dias do mês com pelo menos um horário livre (o calendário desabilita os demais) | 200, 400 |
| GET | `/api/disponibilidade/agenda-dia?barbeiroId=&data=` | próprio · dono | Linha do tempo do dia: segmentos LIVRE, OCUPADO, BLOQUEADO e INTERVALO | 200, 403 |
| GET | `/api/disponibilidade/bloqueios?barbeiroId=&dataInicio=&dataFim=` | próprio · dono | Bloqueios e folgas do período | 200, 403 |
| POST | `/api/disponibilidade/bloqueios` | próprio · dono | Cria BLOQUEIO ou FOLGA (`dataFim` opcional, até 31 dias) | 201, 400, 403, 409, 422 |
| DELETE | `/api/disponibilidade/bloqueios/{id}` | próprio · dono | Remove (exclusão física: não há histórico a preservar) | 204, 403, 404 |

### 6.8 Agendamentos

| Método | Rota | Acesso | Descrição | Códigos |
|---|---|---|---|---|
| GET | `/api/agendamentos` | Auth | **Escopo automático por perfil**: cliente → os seus; barbeiro → os seus atendimentos; proprietário → das suas barbearias; admin → todos. Filtros: `periodo` (FUTUROS/HISTORICO), `dataInicio`, `dataFim`, `status`, `barbeariaId`, `barbeiroId`; paginada | 200 |
| GET | `/api/agendamentos/{id}` | participante · dono · ADMIN | Detalhe | 200, 403, 404 |
| POST | `/api/agendamentos` | CLIENTE | `{ barbeariaId, barbeiroId, servicoId, data, horarioInicio, observacao }` → CONFIRMED | 201, 400, 409, 422 |
| PUT | `/api/agendamentos/{id}` | cliente dono (no prazo) · dono da barbearia | Reagenda: `{ data, horarioInicio, observacao }` | 200, 400, 403, 404, 409, 422 |
| PATCH | `/api/agendamentos/{id}/cancelar` | participante · dono · ADMIN | `{ motivo }` (obrigatório exceto para o cliente) | 200, 403, 404, 409, 422 |
| PATCH | `/api/agendamentos/{id}/status` | barbeiro do atendimento · dono | `{ status: COMPLETED \| NO_SHOW }` | 200, 403, 404, 409, 422 |

### 6.9 Dashboards e estatísticas

| Método | Rota | Acesso | Conteúdo (dados reais) |
|---|---|---|---|
| GET | `/api/dashboard/cliente` | CLIENTE | Próximo agendamento, quantidade de futuros, últimos atendimentos |
| GET | `/api/dashboard/barbeiro?data=` | BARBEIRO | Atendimentos do dia, próximos horários, concluídos no mês, bloqueios futuros |
| GET | `/api/dashboard/proprietario?barbeariaId=` | dono | Totais de barbeiros e serviços ativos, agendamentos de hoje, futuros, concluídos e cancelados (mês corrente) |
| GET | `/api/admin/estatisticas` | ADMIN | Usuários por perfil e situação, barbearias por status, agendamentos por status (mês e total) |

### 6.10 Documentação

`/swagger-ui.html` e `/v3/api-docs`, habilitados apenas no perfil `dev` (`springdoc.api-docs.enabled=false` nos demais).

## 7. Autenticação e segurança

### 7.1 Fluxo de autenticação

```mermaid
sequenceDiagram
    autonumber
    participant FE as Frontend (AuthContext)
    participant API as AuthController / AuthService
    participant DB as MySQL
    FE->>API: POST /api/auth/login { email, senha }
    API->>API: Limitador de tentativas (e-mail + IP)
    API->>DB: busca usuário por e-mail normalizado
    API->>API: BCrypt.matches(senha, senha_hash) e ativo = true
    API-->>FE: 200 { token (JWT HS256), expiraEm, usuario }
    FE->>FE: guarda token e expiraEm, redireciona pelo perfil
    FE->>API: GET /api/... (Authorization: Bearer token)
    API->>API: Resource Server valida assinatura, exp e iss
    API->>DB: carrega usuário pelo "sub" (confere ativo, papel atual e iat ≥ senha_alterada_em)
    API-->>FE: 200 / 401 / 403
```

### 7.2 Decisões (ADR-02)

| Tema | Decisão |
|---|---|
| Validação de JWT | **Spring Security OAuth2 Resource Server** com `NimbusJwtDecoder` (HS256) e emissão com `NimbusJwtEncoder`. Componentes oficiais do Spring, sem filtro de criptografia escrito à mão |
| Claims | `sub` (id do usuário), `role`, `iss = barberconnect`, `iat`, `exp`. **Sem e-mail ou nome no token** (o payload JWT é legível; LGPD) |
| Segredo | `JWT_SECRET` (Base64, ≥ 256 bits). A aplicação **não sobe** sem ele (falha rápida) |
| Expiração | 240 min (`JWT_EXPIRATION_MINUTES`); sem refresh token no MVP. O interceptor trata o 401 com logout e volta ao login preservando a rota |
| Revogação efetiva | O conversor de autenticação carrega o usuário do banco a cada requisição (consulta por PK): conta desativada ou papel alterado vale na hora. Tokens com `iat` anterior a `senha_alterada_em` são recusados (401): trocar a senha, ou o ADMIN definir uma provisória, derruba as outras sessões; quem trocou recebe um token novo na resposta (ADR-23, Fase 6) |
| Senhas | `BCryptPasswordEncoder` com custo 12 (configurável; 4 nos testes para velocidade) |
| Sessão e CSRF | `SessionCreationPolicy.STATELESS`; CSRF desabilitado com justificativa: autenticação por cabeçalho Bearer, sem cookies de sessão |
| Força bruta | `LimitadorTentativasLogin` em memória: 5 falhas por e-mail+IP em 15 min → 429. As chaves sem tentativas na janela são apagadas a cada 5 min (`@Scheduled`), para a memória não crescer com e-mails inventados (Fase 6). Limitação documentada: vale para uma única instância |
| Enumeração de contas | Login sempre com mensagem genérica. O cadastro com e-mail existente retorna 409, uma troca de usabilidade aceita e documentada |

### 7.3 Autorização em três camadas

1. **Rotas (`SecurityFilterChain`)**: `GET` públicos explícitos (`/api/barbearias/**`, `/api/barbeiros/**`, `/api/servicos/**`, `/api/horarios-funcionamento/**`, `/api/disponibilidade` e `/dias`, `/uploads/**`), `/api/auth/register` e `/api/auth/login`; `/api/admin/**` exige ADMIN; todo o resto exige autenticação.
2. **Papel no método (`@PreAuthorize`)**: ex.: `hasRole('PROPRIETARIO')` em `POST /api/barbearias` e `hasRole('CLIENTE')` em `POST /api/agendamentos`.
3. **Propriedade no service (anti-IDOR)**: `AutorizacaoService` tem métodos como `garantirDonoDaBarbearia(barbeariaId)`, `garantirPodeGerenciarBarbeiro(barbeiroId)` e `garantirParticipante(agendamento)`. Nenhum service confia em IDs vindos do cliente sem conferir o vínculo com o usuário autenticado.

Também há um filtro de **senha provisória**: com `deve_alterar_senha = true`, apenas `GET /api/auth/me` e `PATCH /api/auth/senha` são aceitos (demais → 403 com `codigo: SENHA_PROVISORIA`).

### 7.4 Proteções adicionais

| Ameaça | Proteção |
|---|---|
| SQL injection | Apenas JPQL/Criteria com parâmetros e Spring Data; nenhuma concatenação de SQL; `sort` limitado a uma lista permitida |
| Mass assignment | DTOs específicos por operação; entidades nunca são desserializadas a partir da requisição |
| XSS | O React escapa a saída por padrão; `dangerouslySetInnerHTML` proibido; o backend devolve JSON puro. O nginx do ambiente de demonstração já envia `Content-Security-Policy` (scripts só do próprio site; API e imagens só da origem da API), `X-Frame-Options`, `Referrer-Policy` e `Permissions-Policy` (`frontend/nginx.conf.template`, Fase 6) |
| CORS | Origens permitidas via `CORS_ALLOWED_ORIGINS` (ex.: `http://localhost:5173`); métodos e cabeçalhos explícitos; sem `allowCredentials` |
| Upload malicioso | Lista permitida de tipos conferida pelos **bytes mágicos** (JPEG, PNG, WebP; SVG recusado), limite de 2 MB, nome gerado (UUID), diretório fora do código-fonte, `X-Content-Type-Options: nosniff` |
| Exposição de dados | `ProblemDetail` sem stack trace; logs sem senha, token ou corpo de requisição; usuários identificados nos logs por `id`, nunca por e-mail |
| Cabeçalhos | Padrões do Spring Security (`X-Content-Type-Options`, `X-Frame-Options: DENY`, `Cache-Control` em respostas autenticadas) |
| Segredos | Somente em variáveis de ambiente / `.env` (no `.gitignore`); `.env.example` sem valores reais |
| Open redirect (frontend) | O parâmetro `redirect` pós-login só aceita caminhos internos (começa com `/`, sem `//`) |

### 7.5 Variáveis de ambiente

| Variável | Uso | Exemplo (`.env.example`) |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev`, `test` ou `prod` | `dev` |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | Monta a URL JDBC padrão (`connectionTimeZone=UTC`) | `127.0.0.1` / `3306` / `barberconnect` |
| `DB_URL` | Opcional: substitui a URL montada acima | — |
| `SERVER_PORT` | Porta HTTP da API | `8080` |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciais do banco (usuário da aplicação, nunca o root) | `barberconnect` / `<defina>` |
| `JWT_SECRET` | Chave HMAC (Base64, ≥ 32 bytes) | `<gere com: openssl rand -base64 48>` |
| `JWT_EXPIRATION_MINUTES` | Expiração do token | `240` |
| `CORS_ALLOWED_ORIGINS` | Origens do frontend | `http://localhost:5173` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Bootstrap do primeiro ADMIN (somente se não existir nenhum) | `<defina>` |
| `UPLOAD_DIR` | Diretório de imagens | `./uploads` |
| `VITE_API_URL` | Base URL do Axios (frontend) | `http://localhost:8080/api` |

### 7.6 LGPD

- **Minimização:** coleta apenas nome, e-mail, telefone e senha; não coleta data de nascimento (a maioridade é declarada), CPF ou endereço do cliente.
- **Dispositivo compartilhado:** sair da conta apaga o token e também os rascunhos do agendamento guardados na `sessionStorage` (que podem ter observações digitadas); a sessão que só expira mantém o rascunho, para a pessoa continuar depois de entrar de novo *(Fase 6)*.
- **Finalidade e transparência:** páginas de Termos e Política de Privacidade; aceite registrado em `termos_aceitos_em`. Quem se cadastra aceita no cadastro; contas criadas por terceiros (barbeiro, usuário criado pelo admin, admin inicial) aceitam no primeiro acesso, junto com a troca obrigatória da senha provisória (RN06). Sem o aceite, a API não conclui a troca.
- **Necessidade de acesso:** barbeiros e proprietários veem somente nome e telefone dos próprios clientes.
- **Segurança:** hash de senhas, nenhum dado pessoal no JWT ou em URLs, logs sem PII.
- **Limitação conhecida:** sem anonimização no MVP (apenas desativação); registrada como evolução.
- **Reativação de proprietário:** ao reativar a conta de um PROPRIETARIO, as barbearias dele continuam como estavam (INATIVA ou SUSPENSA); a reabertura é uma ação separada, para não republicar estabelecimentos sem decisão explícita.

## 8. Motor de agenda e concorrência

### 8.1 Cálculo de horários livres (ADR-03)

`CalculadoraDeHorarios` é uma **classe Java pura** (sem Spring nem banco), testável com JUnit puro, e é a **única fonte de verdade** sobre "este horário é válido?". Ela é usada tanto para listar horários livres quanto para validar a reserva.

Entradas: data, horário de funcionamento do dia, duração, bloqueios e folgas do barbeiro na data, intervalos ocupados (agendamentos ≠ CANCELLED), `agora` (do `Clock` em `America/Sao_Paulo`) e as configurações (passo de 15 min, antecedência de 30 min, horizonte de 60 dias).

```text
se data < hoje ou data > hoje + horizonte        → []
se barbearia fechada no dia ou barbeiro de FOLGA → []
janelas  = [abertura, fechamento) − [intervalo_inicio, intervalo_fim)
ocupados = BLOQUEIOS ∪ AGENDAMENTOS_ATIVOS
para t = abertura; t + duração ≤ fechamento; t += passo:
    candidato = [t, t + duração)
    válido se: candidato ⊆ alguma janela
               e nenhum ocupado sobrepõe o candidato (a.início < b.fim e b.início < a.fim)
               e (data > hoje ou t ≥ agora + antecedência)
```

Custo: três consultas por dia (expediente, bloqueios, agendamentos), sem N+1. Para o mês (`/dias`), as mesmas três consultas cobrem o intervalo inteiro.

### 8.2 Reserva sem condição de corrida

```mermaid
sequenceDiagram
    autonumber
    participant C1 as Cliente A
    participant C2 as Cliente B
    participant S as AgendamentoService (@Transactional READ_COMMITTED)
    participant DB as MySQL (InnoDB)
    C1->>S: POST /agendamentos (barbeiro 7, 10:00)
    C2->>S: POST /agendamentos (barbeiro 7, 10:15)
    S->>DB: [Tx A] SELECT * FROM barbeiros WHERE id=7 FOR UPDATE
    S->>DB: [Tx B] SELECT * FROM barbeiros WHERE id=7 FOR UPDATE (aguarda)
    S->>DB: [Tx A] valida regras + conflito (nenhum) → INSERT 10:00–10:45
    S->>DB: [Tx A] COMMIT (libera o lock)
    DB-->>S: [Tx B] obtém o lock
    S->>DB: [Tx B] conflito? 10:15–11:00 sobrepõe 10:00–10:45 → SIM
    S-->>C2: 409 "Este horário acabou de ser reservado. Escolha outro."
    S-->>C1: 201 CONFIRMED
```

**Estratégia em camadas**

1. **Lock pessimista da linha do barbeiro** (`@Lock(PESSIMISTIC_WRITE)` → `SELECT ... FOR UPDATE`) como **primeira instrução** da transação. Serializa reservas, reagendamentos e bloqueios **do mesmo barbeiro**, sem afetar outros barbeiros.
2. **Isolamento `READ_COMMITTED`** na transação de reserva. No `REPEATABLE READ` (padrão do InnoDB), uma leitura feita antes do lock fixaria um *snapshot* antigo, e a checagem de conflito poderia não enxergar o agendamento que outra transação acabou de gravar. Com `READ_COMMITTED`, cada consulta enxerga o que já foi confirmado.
3. **Revalidação completa** (`CalculadoraDeHorarios`) dentro da transação, após o lock.
4. **`UNIQUE uk_agend_slot`**: barreira final no banco para inícios idênticos. A violação é traduzida em 409.
5. **Timeout de lock** de 5 s (`jakarta.persistence.lock.timeout`). Se for atingido, a resposta é 409 "Agenda ocupada no momento, tente novamente".
6. **Ordem de locks única** (sempre e apenas a linha do barbeiro), o que elimina deadlocks entre essas operações.
7. **Lock otimista (`@Version`)** para mudanças de status e cancelamentos concorrentes → 409.

Isso é comprovado pelo teste de integração `ConcorrenciaAgendamentoIT`: N threads disputam o mesmo horário contra um MySQL real (Testcontainers), e o resultado esperado é exatamente 1 sucesso, N−1 respostas 409 e 1 linha no banco.

### 8.3 Tempo

- Um `@Bean Clock` com `ZoneId.of("America/Sao_Paulo")` é injetado nos services; os testes usam `Clock.fixed(...)`.
- Campos de negócio (`data`, `horario_inicio`, expediente) são `LocalDate`/`LocalTime` gravados **sem conversão** (hora de parede da barbearia).
- Carimbos de auditoria (`Instant` ↔ `DATETIME`) ficam em UTC pelo driver (`connectionTimeZone=UTC` na URL JDBC). **Não** se usa `hibernate.jdbc.time_zone`: ele converteria também `TIME`/`DATE` e deslocaria os horários em 3 h (defeito encontrado e corrigido na Fase 3; protegido por `FusoHorarioIT`, que lê o valor bruto gravado no MySQL com a JVM em `America/Sao_Paulo`).
- A JVM não depende do fuso do sistema operacional (a `Clock` é explícita), evitando diferenças entre máquinas.

## 9. Frontend

### 9.1 Rotas

| Rota | Página | Acesso |
|---|---|---|
| `/` | Home | Público |
| `/barbearias` | Pesquisa (filtros na query string, compartilháveis) | Público |
| `/barbearias/:id` | Detalhe da barbearia | Público |
| `/barbearias/:id/agendar` | Wizard de agendamento (login exigido apenas na confirmação) | Público → CLIENTE |
| `/login`, `/cadastro`, `/cadastro?perfil=proprietario` | Login e cadastro | Público (redireciona se já logado) |
| `/alterar-senha` | Troca de senha (obrigatória quando provisória) | Auth |
| `/perfil` | Perfil do usuário (página única; para o barbeiro, inclui descrição e especialidade) | Auth |
| `/termos`, `/privacidade` | Institucional | Público |
| `/cliente`, `/cliente/agendamentos` | Área do cliente | CLIENTE |
| `/barbeiro`, `/barbeiro/agenda`, `/barbeiro/disponibilidade` | Área do barbeiro | BARBEIRO |
| `/proprietario`, `/proprietario/barbearias`, `/proprietario/barbeiros`, `/proprietario/servicos`, `/proprietario/horarios`, `/proprietario/agenda`, `/proprietario/bloqueios` | Área do proprietário (bloqueios reutilizam o componente de disponibilidade do barbeiro, com seletor de barbeiro) | PROPRIETARIO |
| `/admin`, `/admin/usuarios`, `/admin/barbearias` | Administração global | ADMIN |
| `/acesso-negado`, `*` | 403 / 404 | Público |

### 9.2 Componentes reutilizáveis

| Componente | Responsabilidade |
|---|---|
| `Navbar` | Logotipo, links, menu do usuário por perfil e menu hambúrguer no mobile |
| `Footer` | Rodapé institucional (sobre, termos, privacidade, cadastrar barbearia) |
| `Sidebar` | Navegação lateral das áreas logadas (recolhe no mobile) |
| `Button` | Variantes `primary` (dourado com texto escuro), `secondary`, `danger`, `ghost`; estados `loading` e `disabled` |
| `Input`, `Select`, `Textarea`, `FormField` | Rótulo, dica, erro com `aria-describedby` e `aria-invalid` |
| `Form` | `<form noValidate>` integrado ao `useForm`; mostra o erro geral da API |
| `Modal`, `ConfirmDialog` | Diálogo acessível (foco preso, Esc, `role="dialog"`), usado na confirmação de exclusão |
| `Alert`, `Toast` | Mensagens de sucesso, erro e aviso (`role="status"` / `role="alert"`) |
| `Card`, `BarbeariaCard`, `BarbeiroCard`, `ServicoCard` | Cartões da vitrine e do wizard |
| `Table`, `Pagination` | Tabelas administrativas (viram cartões empilhados no mobile) e paginação |
| `StatCard` | Indicadores dos dashboards |
| `StatusBadge` | Status do agendamento com cor e texto (nunca só cor) |
| `Calendar` | Calendário mensal; desabilita dias sem horário (via `/disponibilidade/dias`) |
| `TimeSlotPicker` | Grade de horários livres, navegável por teclado |
| `Stepper` | Indicador de etapas do wizard |
| `SearchBar` | Busca com debounce |
| `ImageUpload` | Pré-visualização e validação de tipo e tamanho antes do envio |
| `Loading`, `EmptyState`, `ErrorMessage` | Estados de carregamento (spinner/skeleton), vazio (com ação) e erro (com "tentar novamente") |
| `ProtectedRoute`, `RoleRoute` | Exigem login e perfil (melhoria de UX; o backend continua decidindo) |

### 9.3 Estado, serviços e hooks

- **`AuthContext`**: `usuario`, `token`, `login()`, `registrar()`, `logout()`, `trocarSenha()`, `recarregarUsuario()`. O token e `expiraEm` ficam em `localStorage`; ao carregar a aplicação, valida `expiraEm` e chama `/auth/me`. `trocarSenha()` guarda o token novo que a API devolve (ADR-23); `logout()` também apaga os rascunhos do agendamento.
- **`ToastContext`**: notificações globais.
- **`services/api.js`**: instância Axios com `baseURL = import.meta.env.VITE_API_URL`, interceptor de requisição (anexa o Bearer) e de resposta (401 → logout + redirecionamento; 403 `SENHA_PROVISORIA` → `/alterar-senha`; normaliza o `ProblemDetail` em `{ mensagem, campos }`).
- **Um serviço por recurso:** `authService`, `usuarioService`, `barbeariaService`, `barbeiroService`, `servicoService`, `horarioService`, `disponibilidadeService`, `agendamentoService`, `dashboardService`, `adminService`.
- **Hooks:** `useApi(fn, deps)` → `{ dados, carregando, erro, recarregar }`; `useForm(valoresIniciais, validar)` → `{ valores, erros, handleChange, handleSubmit, setErrosDaApi }`; `useDebounce`.
- **Validação dupla:** os validadores do frontend espelham as regras do backend para dar feedback imediato; os erros de campo da API (`campos`) são exibidos nos respectivos inputs.
- **Wizard de agendamento:** `useReducer` com as etapas; a seleção é salva em `sessionStorage` para sobreviver ao login no meio do fluxo. Na confirmação, o horário é revalidado e, se houver 409, a etapa de horários é reaberta com a lista atualizada.

### 9.4 Identidade visual e acessibilidade

| Token | Valor | Uso |
|---|---|---|
| `--cor-grafite` | `#151515` | Fundo do hero, sidebar e rodapé |
| `--cor-cinza-escuro` | `#202020` | Texto principal sobre fundo claro; superfícies escuras |
| `--cor-cinza-medio` | `#343434` | Bordas e superfícies em áreas escuras |
| `--cor-branco` | `#FFFFFF` | Cartões e texto sobre fundo escuro |
| `--cor-cinza-claro` | `#F3F4F6` | Fundo das áreas de conteúdo |
| `--cor-dourado` | `#C8A45D` | Detalhes, ícones, foco e botões primários **com texto escuro** (contraste ≈ 7,8:1 sobre `#151515`) |
| `--cor-dourado-texto` | `#8B6B2E` | Texto dourado **sobre fundo claro** (≈ 4,9:1). O `#C8A45D` sobre branco tem ≈ 2,3:1 e reprova no AA |
| `--cor-sucesso` | `#16A34A` | Ícones, bordas e badges |
| `--cor-sucesso-texto` | `#15803D` | Texto verde sobre branco (≈ 5,0:1). O `#16A34A` tem ≈ 3,3:1 e só passa em texto grande |
| `--cor-erro` | `#DC2626` | Erros (≈ 4,8:1 sobre branco ✔) |

- **Tipografia:** Inter self-hosted (`@fontsource/inter`, sem Google Fonts por privacidade) com fallback `system-ui`; base de 16 px.
- **Espaçamento:** escala de 4 px; raio de 8 px; sombras discretas.
- **Breakpoints (mobile-first):** 480, 768, 1024 e 1280 px.
- **Acessibilidade:** link "pular para o conteúdo", foco visível (anel dourado), alvos de toque ≥ 44 px, `prefers-reduced-motion`, rótulos em todos os campos e status sempre com texto.

### 9.5 Implementação (Fase 4): decisões e desvios do plano

| Tema | Como ficou | Motivo |
|---|---|---|
| `Input`, `Select`, `Textarea`, `Checkbox` | Exportados juntos por `FormField/` | Compartilham rótulo, dica, erro e `aria-describedby`; quatro pastas quase iguais não ajudariam |
| `Form` | Não virou componente: cada formulário usa `<form noValidate>` + `useForm` | O componente só repassaria propriedades |
| Componentes de domínio | `AgendamentoItem`, `SeletorDeHorario`, `LinhaDoTempo`, `GerenciarBloqueios`, `BarbeariaForm` | Reaproveitados entre cliente, barbeiro, proprietário e admin (ex.: bloqueios do barbeiro e do proprietário) |
| Tabelas | `Table` decide entre tabela e cartões empilhados por *container query* (≥ 720 px de largura disponível), não pela largura da janela | Com a barra lateral, a área útil pode ser estreita mesmo em telas largas |
| Rotas | Páginas públicas e de login carregam junto; as áreas logadas (cliente, barbeiro, proprietário, admin, perfil) são carregadas sob demanda (`React.lazy`) | Pacote inicial menor para quem só pesquisa e agenda |
| Destino depois do login | Uma única função (`destinoDepoisDoLogin`) usada pelo login, pelo cadastro e pelo redirecionamento de quem já está logado | Com rotas sob demanda, o React Router mantém a tela antiga montada durante a transição; duas regras diferentes levavam o usuário à área errada (bug corrigido, com teste) |
| Sair / sessão expirada | Limpar a sessão e navegar acontecem na mesma transição (`startTransition`) | Sem isso, a página protegida via a sessão vazia antes da navegação e mandava ao login (bug corrigido, com teste) |
| Falhas de renderização | `ErrorBoundary` em volta das rotas, reiniciado a cada mudança de caminho | Um erro numa página mostra uma mensagem com "Recarregar", em vez de tela em branco, e não contamina a próxima página |
| Títulos e foco | Cada rota define o título da aba; ao navegar, o foco vai para o conteúdo principal; no wizard, para o título da etapa | Leitores de tela anunciam a mudança de página |
| Área do proprietário | `ProprietarioProvider` guarda a barbearia selecionada; `AreaProprietario` mostra o seletor e trata "nenhuma barbearia" | Um proprietário pode ter mais de uma barbearia; todas as páginas da área usam a mesma seleção |
| Testes | Um arquivo por área (`componentes.test.jsx`, `Agendamento.test.jsx`…), com o app completo renderizado em memória e a API simulada pelo MSW; datas fixas com `vi.useFakeTimers({ toFake: ['Date'] })` | Testa fluxos como o usuário os percorre (rotas, sessão, formulários) sem depender do backend |
| `.npmrc` com `legacy-peer-deps=true` | Mantido | O resolvedor de *peer dependencies* do npm 9 entra em ciclo com os peers opcionais do Vite e do Vitest (`Cannot read properties of null (reading 'edgesOut')`). Todas as dependências estão declaradas no `package.json` e `npm ls` não aponta problemas |

**Pendências conhecidas:** ~~o telefone aparece sem máscara no campo do perfil~~ (resolvido na Fase 6: o campo mostra o número formatado e envia só os dígitos); o proprietário que também atende como barbeiro usa a agenda do proprietário (não há atalho "Minha agenda" no menu dele); atualizar Vite/Vitest/MSW/ESLint/jsdom para os majors mais novos.

## 10. Registro de decisões arquiteturais (resumo)

| ADR | Decisão | Alternativa descartada | Motivo |
|---|---|---|---|
| 01 | Pacotes por camada com convenções de módulo | Pacotes por feature | Estrutura recomendada no enunciado e mais familiar para estudantes |
| 02 | JWT via Spring Security OAuth2 Resource Server (HS256) | Filtro JWT próprio com biblioteca de terceiros | Menos código de segurança escrito à mão; componentes oficiais e testados |
| 03 | Lock pessimista no barbeiro + READ_COMMITTED + UNIQUE parcial | Apenas lock otimista, ou fila | Garantia forte e simples de explicar; o lock afeta só o barbeiro envolvido |
| 04 | Migrations em `database/migrations` como fonte única, incluídas no classpath | Cópia em `src/main/resources` | Evita divergência entre duas cópias |
| 05 | Exclusão lógica nos quatro CRUDs | Exclusão física quando não houver vínculos | Comportamento único e previsível; preserva o histórico |
| 06 | Hora de parede de `America/Sao_Paulo` + `Clock` injetável | `TIMESTAMP` UTC para os horários de agendamento | Agendamento é um conceito de "hora local"; testes determinísticos |
| 07 | `status` de barbearia com SUSPENSA separada de INATIVA | Um único booleano `ativo` | Evita que o proprietário desfaça uma suspensão do ADMIN |
| 08 | Sem Lombok; `record`s nos DTOs | Lombok | Compatibilidade com JDKs novos e código explícito |
| 09 | `ProblemDetail` (RFC 9457) para erros | Formato de erro próprio | Padrão da indústria, nativo no Spring 6 |
| 10 | Upload local de imagem com validação | URL externa livre | Proprietários pequenos não têm hospedagem de imagens; URL externa permitiria rastreamento e conteúdo arbitrário |
| 11 | Spring Boot 3.5.16 | Spring Boot 4.x | Cumpre a exigência "3.x"; a migração para 4.x fica registrada como evolução (ver R02) |
| 12 | Agendamento só por CLIENTE | Qualquer perfil agenda | Evita ambiguidades de papel; o agendamento de balcão é evolução |
| 13 | Efeitos de desativação/suspensão por eventos síncronos do Spring (`UsuarioDesativadoEvent`, `BarbeariaSuspensaEvent`) | Serviços chamando uns aos outros | Evita dependência circular (usuário ↔ agendamento); roda na mesma transação, então tudo ou nada |
| 14 | Lock também na linha do cliente ao agendar/reagendar (depois do barbeiro) | Só o lock do barbeiro | Fecha a corrida em que o mesmo cliente reserva, em barbeiros diferentes, dois horários sobrepostos ou acima do limite de 5; a ordem fixa (barbeiro → cliente) evita deadlock |
| 15 | Limite de tentativas de login (5 falhas por e-mail+IP em 15 min) e de cadastros por IP, em memória | Redis / tabela | Suficiente para uma instância; perde o estado ao reiniciar. Com várias instâncias, migrar para armazenamento compartilhado |
| 16 | IP do cliente lido de `getRemoteAddr()` | Cabeçalho `X-Forwarded-For` | O cabeçalho pode ser forjado; atrás de um proxy confiável, configurar `server.forward-headers-strategy` |
| 17 | Primeiro ADMIN criado na inicialização a partir de `ADMIN_EMAIL`/`ADMIN_PASSWORD`, só se não houver nenhum, com troca de senha obrigatória | Endpoint público de "primeiro acesso" ou senha fixa | Sem credencial no código e sem janela de ataque na primeira subida |
| 18 | Leituras públicas da vitrine em um serviço próprio (`VitrineService`), em lote | Montar cada cartão com consultas individuais | Evita N+1 na busca e nos destaques |
| 19 | Versões do frontend fixadas no alvo da Fase 1 (Vite 7, Vitest 4, MSW 2, ESLint 9, jsdom 29) | Majors mais novos | Evita trocar ferramenta de build e teste durante o desenvolvimento das telas; atualização registrada como evolução |
| 20 | Áreas logadas carregadas sob demanda + um só cálculo do destino pós-login + `startTransition` ao sair | Tudo no pacote inicial | Pacote inicial menor; os dois efeitos colaterais da transição foram corrigidos e têm teste de regressão |
| 21 | Testes de página com o app completo e API simulada (MSW) | Testes isolados de cada componente com mocks de serviço | Exercita rotas, sessão e interceptors como o usuário usa |
| 22 | Aceite dos termos no primeiro acesso das contas criadas por terceiros, exigido pela API na troca da senha provisória | Aceite pelo proprietário/admin em nome da pessoa; ou deixar sem aceite | O consentimento tem de ser da própria pessoa (LGPD); o primeiro acesso já é obrigatório para todas essas contas, então não cria um passo novo |
| 23 | Troca de senha invalida os tokens anteriores: coluna `senha_alterada_em` comparada com o `iat` do JWT no conversor que já carrega o usuário; a troca devolve um token novo | Lista de tokens revogados (tabela ou cache); ou manter o token válido até expirar | Sem tabela nova nem consulta extra (o usuário já é lido a cada requisição). Quem trocou a senha por suspeita de invasão derruba as outras sessões na hora. Precisão de segundos, a mesma do `iat` |
| 24 | Versões corrigidas de Tomcat, Jackson, Log4j e commons-lang3 fixadas no `pom.xml`, acima das gerenciadas pelo Boot 3.5.16 | Migrar para o Boot 4 na Fase 6; ou aceitar os alertas | Corrige 5 alertas críticos e vários altos sem trocar de linha (mesmas versões *minor*, suíte completa verde). A migração para o Boot 4 mexe em toda a aplicação e fica como evolução (R02) |
| 25 | Ambiente de demonstração em contêineres no perfil `app` do Compose (API com o perfil `dev`, frontend de produção no nginx), portas só em `127.0.0.1` e variáveis passadas uma a uma | Subir tudo sempre no Compose; ou só documentar a execução manual | Um comando para apresentar sem JDK nem Node; o fluxo de desenvolvimento (`docker compose up -d mysql`) não muda. Usar `dev` aqui é intencional (dados de demonstração e Swagger) e está documentado como não-produção |
