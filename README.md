# BarberConnect

Plataforma web de agendamento e gestão para **barbearias de bairro**. O cliente encontra a barbearia, vê serviços, preços e profissionais e marca o horário sozinho, sem ligação nem fila. O proprietário e os barbeiros organizam a agenda, os serviços e os horários em uma área própria.

Projeto acadêmico, desenvolvido em seis fases (planejamento, banco, backend, frontend, integração, revisão), cada uma com testes e evidências registrados em [docs/planejamento.md](docs/planejamento.md).

**ODS relacionadas:** 8 (Trabalho Decente e Crescimento Econômico), por dar a pequenos negócios uma ferramenta de gestão sem custo de licença, e 10 (Redução das Desigualdades), por dar visibilidade online a estabelecimentos de bairro.

## Objetivo

Substituir o caderno e o WhatsApp por uma agenda online confiável: o cliente só vê horários realmente livres, dois clientes nunca ficam com o mesmo horário (nem com reservas simultâneas), e cada perfil acessa apenas o que lhe cabe. A versão atual não faz pagamentos online: o pagamento continua na barbearia.

## Funcionalidades

| Perfil | O que pode fazer |
|---|---|
| **Visitante** | Pesquisar barbearias por nome, cidade, bairro e serviço; ver serviços, preços, duração, equipe e horário de funcionamento; criar conta de cliente ou de proprietário |
| **Cliente** | Agendar em 4 etapas (profissional → serviço → data e horário → revisão); acompanhar, reagendar e cancelar (até 2 h antes); histórico com quem cancelou; painel com o próximo atendimento |
| **Barbeiro** | Agenda do dia (com linha do tempo) e da semana; marcar atendimento como concluído ou falta; bloqueios de horário e folgas; perfil profissional |
| **Proprietário** | Cadastrar e editar barbearias (com foto), barbeiros (com senha provisória), serviços e preços, horário de funcionamento por dia da semana, bloqueios e folgas da equipe; agenda geral; painel com indicadores e o que falta para abrir a agenda online. Pode também atender como barbeiro |
| **Administrador** | Indicadores da plataforma; CRUD de usuários (desativar, reativar, senha provisória); moderar barbearias (suspender com motivo, reativar) |

Regras importantes, todas aplicadas pelo backend: horários a cada 15 min dentro do expediente e fora do almoço; antecedência mínima de 30 min e horizonte de 60 dias; no máximo 5 agendamentos futuros por cliente; preço e duração congelados no momento da reserva; reserva protegida por lock pessimista contra condição de corrida. A lista completa (38 regras) está em [docs/requisitos.md §3](docs/requisitos.md#3-regras-de-negócio).

## Tecnologias utilizadas

| Camada | Tecnologias |
|---|---|
| Frontend | React 19, JavaScript (sem TypeScript), Vite 7, React Router 7, Axios, Context API, CSS Modules |
| Backend | Java 21 (compila com qualquer JDK ≥ 21), Spring Boot 3.5.16 (Web, Data JPA/Hibernate, Security, OAuth2 Resource Server para JWT, Validation), Maven Wrapper |
| Banco | MySQL 8.4 com Flyway (migrations versionadas) |
| Segurança | JWT HS256 assinado, BCrypt (custo 12), CORS restrito, limite de tentativas de login |
| Documentação da API | springdoc-openapi (Swagger UI) |
| Testes | JUnit 5, Mockito, Spring Boot Test, Testcontainers (MySQL real), JaCoCo; Vitest, React Testing Library, MSW (só nos testes) |
| Ambiente | Docker Compose (MySQL; API e frontend opcionais para demonstração) |

Versões exatas e justificativas: [docs/arquitetura.md §4](docs/arquitetura.md#4-tecnologias-e-versões).

## Arquitetura

SPA React que consome uma API REST Spring Boot organizada em camadas (controller → service → repository), com MySQL acessado via JPA. A autenticação é por JWT no cabeçalho `Authorization`; a autorização é decidida no backend em três camadas (rota, perfil e propriedade do recurso), e o frontend apenas esconde o que o perfil não pode usar.

![Arquitetura geral](docs/diagramas/01-arquitetura-geral.svg)

Detalhes, decisões (25 ADRs) e endpoints: [docs/arquitetura.md](docs/arquitetura.md). Todos os diagramas (arquitetura, sequências, DER, navegação) estão em [docs/diagramas](docs/diagramas/README.md).

## Estrutura de diretórios

```text
barberconnect/
├── backend/                              # API Spring Boot (Maven Wrapper, Java 21)
│   ├── src/main/java/com/barberconnect/  # config, controller, dto, exception, mapper, model, repository, security, service
│   ├── src/test/java/com/barberconnect/  # unitários (*Test) e integração com MySQL real (*IT)
│   └── Dockerfile                        # imagem da API (ambiente de demonstração)
├── frontend/                             # React 19 + Vite 7 (JavaScript)
│   ├── src/components/                   # componentes reutilizáveis (CSS Modules)
│   ├── src/pages/                        # páginas: pública, cliente, barbeiro, proprietário, admin
│   ├── src/contexts/, src/hooks/         # sessão, notificações, barbearia selecionada; useApi, useForm…
│   ├── src/services/                     # Axios + um serviço por recurso da API
│   ├── src/routes/                       # rotas, proteção por perfil, títulos das páginas
│   ├── src/test/                         # setup do Vitest, API simulada (MSW) e dados fictícios de teste
│   └── Dockerfile, nginx.conf.template   # build de produção servido pelo nginx (demonstração)
├── database/
│   ├── migrations/                       # V1__schema_inicial.sql, V2__senha_alterada_em.sql (Flyway; fonte única)
│   ├── seeds/afterMigrate.sql            # dados de demonstração (somente perfil dev)
│   ├── scripts/verificar-banco.sh        # verificação automática do banco
│   └── schema.sql                        # retrato consolidado, gerado pelo script
├── docs/                                 # requisitos, arquitetura, banco, casos de uso, planejamento, aceitação
│   └── diagramas/                        # diagramas em SVG + fontes Mermaid
├── docker-compose.yml                    # MySQL 8.4 (+ API e frontend no perfil "app")
├── .env.example                          # variáveis de ambiente (sem valores reais)
└── README.md
```

## Requisitos para instalação

| Ferramenta | Versão | Para quê |
|---|---|---|
| Docker Engine + plugin Compose | Testado com Docker 29 e Compose 2.40 | MySQL local; testes de integração (Testcontainers); ambiente de demonstração |
| JDK | 21 ou mais novo (com `javac`; só o JRE não basta). Testado com o 25 | Compilar e rodar a API. O Maven não precisa ser instalado (`./mvnw`) |
| Node.js + npm | 20.19+ ou 22.13+. Testado com o 22.22.1 | Frontend |
| Git, `openssl`, `unzip` | Qualquer recente | Clonar o projeto; gerar o `JWT_SECRET`; o Maven Wrapper usa o `unzip` para conferir o SHA-256 do Maven que baixa (sem ele, a conferência falha) |

No Ubuntu/Pop!_OS:

```bash
sudo apt update && sudo apt install docker.io docker-compose-v2 openjdk-25-jdk-headless unzip
```

```bash
sudo usermod -aG docker $USER
```

Depois do segundo comando, saia e entre de novo na sessão para a permissão do Docker valer. O Node.js 22 pode ser instalado pelo [site oficial](https://nodejs.org) ou por um gerenciador de versões como o `nvm`.

> Só quer ver o sistema funcionando? Com o Docker instalado basta seguir [Configuração do banco](#configuração-do-banco) (passos 1 e 2) e [Execução › Demonstração em contêineres](#demonstração-em-contêineres): JDK e Node não são necessários nesse caso.

## Variáveis de ambiente

Ficam no arquivo `.env` da raiz, criado a partir do `.env.example`. O `.env` está no `.gitignore` e **nunca** deve ser versionado.

| Variável | Obrigatória | Para que serve |
|---|---|---|
| `DB_NAME`, `DB_USERNAME` | sim (já preenchidas) | Banco e usuário da aplicação (o usuário só acessa esse banco; a aplicação nunca usa o root) |
| `DB_PASSWORD` | **sim** | Senha do usuário da aplicação no MySQL |
| `MYSQL_ROOT_PASSWORD` | **sim** | Senha do root, usada só pelo contêiner e pelo script de verificação |
| `DB_HOST`, `DB_PORT` | não | Endereço do MySQL vista pela API (padrão `127.0.0.1:3306`) |
| `JWT_SECRET` | **sim** | Chave de assinatura dos tokens, em Base64 com pelo menos 32 bytes. A API não sobe sem ela |
| `JWT_EXPIRATION_MINUTES` | não | Validade do token (padrão 240) |
| `SPRING_PROFILES_ACTIVE` | não | `dev` lê o `.env`, carrega os dados de demonstração e liga o Swagger |
| `SERVER_PORT` | não | Porta da API (padrão 8080) |
| `CORS_ALLOWED_ORIGINS` | não | Origens do frontend autorizadas, separadas por vírgula (padrão `http://localhost:5173`; nunca `*`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | não | Primeiro administrador, criado na inicialização só se ainda não houver nenhum (no perfil `dev` o seed já cria um: deixe em branco); troca de senha obrigatória no primeiro acesso |
| `UPLOAD_DIR` | não | Pasta das imagens enviadas (padrão `./uploads`, fora do controle de versão) |

O frontend tem uma única variável, `VITE_API_URL` (padrão `http://localhost:8080/api`), em `frontend/.env.example`. Para mudar, copie para `frontend/.env.local`. Tudo que começa com `VITE_` vai para o código entregue ao navegador: nunca coloque segredos ali.

## Configuração do banco

1. Crie o `.env` e preencha `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD` e `JWT_SECRET`:

   ```bash
   cp .env.example .env
   ```

   ```bash
   openssl rand -base64 48
   ```

   O segundo comando gera um valor para o `JWT_SECRET`. Use senhas próprias e não reaproveite valores de outro ambiente.

2. Suba o MySQL (fica acessível apenas em `127.0.0.1:3306`):

   ```bash
   docker compose up -d mysql
   ```

   O banco nasce vazio: o Flyway da API cria as tabelas (`database/migrations`) e, no perfil `dev`, carrega os dados de demonstração.

3. (Opcional) Verifique migrations, dados de demonstração e restrições num banco temporário, que é apagado ao final:

   ```bash
   database/scripts/verificar-banco.sh
   ```

   Com `--gerar-schema`, o script também regenera `database/schema.sql`. Detalhes em [docs/banco-de-dados.md §9](docs/banco-de-dados.md#9-verificação-automática).

Para recomeçar do zero (**apaga todos os dados locais**), pare a API e recrie o volume; o Flyway recria tudo na próxima subida:

```bash
docker compose down -v
```

```bash
docker compose up -d mysql
```

## Configuração do backend

Não há configuração além do `.env`: o perfil `dev` lê o arquivo da raiz. O `application.yml` não contém segredos; cada valor sensível vem de uma variável de ambiente. Na primeira execução, o Maven Wrapper baixa o Maven e as dependências (alguns minutos).

## Configuração do frontend

```bash
cd frontend && npm install
```

As versões estão fixadas no `package-lock.json`. O `.npmrc` do projeto liga `legacy-peer-deps` por causa de um problema conhecido do npm com os *peers* opcionais do Vite e do Vitest ([arquitetura.md §9.5](docs/arquitetura.md#95-implementação-fase-4-decisões-e-desvios-do-plano)).

## Execução

### Desenvolvimento

Com o MySQL no ar ([Configuração do banco](#configuração-do-banco)), em dois terminais:

```bash
cd backend && SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

```bash
cd frontend && npm run dev
```

| Endereço | O quê |
|---|---|
| `http://localhost:5173` | Aplicação (Vite, com recarga automática) |
| `http://localhost:8080/api` | API |
| `http://localhost:8080/swagger-ui.html` | Documentação interativa da API (só no perfil `dev`) |

Para conferir o build de produção do frontend: `npm run build` e depois `npm run preview` (porta 4173, que precisa estar em `CORS_ALLOWED_ORIGINS`).

### Demonstração em contêineres

Sobe MySQL, API e o build de produção do frontend (servido pelo nginx, com cabeçalhos de segurança), já com os dados de demonstração. Só precisa do Docker e do `.env` preenchido:

```bash
docker compose --profile app up -d --build
```

| Endereço | O quê |
|---|---|
| `http://localhost:4173` | Aplicação |
| `http://localhost:8080/swagger-ui.html` | Swagger |

O primeiro build leva alguns minutos (baixa as imagens base e as dependências). A API fica pronta cerca de 30 s depois do MySQL; acompanhe com `docker compose --profile app logs -f api`. Para parar (os dados ficam no volume):

```bash
docker compose --profile app down
```

Esse ambiente usa o perfil `dev` de propósito (dados de demonstração e Swagger): é para apresentação local, não para produção. As portas ficam presas a `127.0.0.1`. Não rode a API dos dois modos ao mesmo tempo: ambas usam a porta 8080. O roteiro de apresentação está em [docs/demonstracao.md](docs/demonstracao.md).

## Dados de demonstração

Carregados apenas no perfil `dev`, a partir de `database/seeds/afterMigrate.sql`, com datas relativas ao dia em que o banco é criado. **Senha de todos os usuários de demonstração: `Demo@2026`.** Não use essas contas fora do ambiente local.

| Perfil | E-mail |
|---|---|
| ADMIN | `admin@barberconnect.test` |
| PROPRIETARIO (também barbeiro) | `carlos.andrade@barberconnect.test` |
| PROPRIETARIO | `marina.souza@barberconnect.test` |
| BARBEIRO | `rafael.lima@barberconnect.test`, `joao.pereira@barberconnect.test`, `diego.santos@barberconnect.test`, `lucas.oliveira@barberconnect.test` |
| CLIENTE | `ana.costa@barberconnect.test`, `bruno.martins@barberconnect.test`, `camila.ferreira@barberconnect.test`, `daniel.rocha@barberconnect.test` |

Conteúdo: 3 barbearias (São Paulo e Rio de Janeiro), 5 barbeiros, 8 serviços, horários de segunda a sábado, bloqueios e folgas e 24 agendamentos passados, de hoje e futuros ([banco-de-dados.md §7](docs/banco-de-dados.md#7-dados-de-demonstração)).

## Documentação da API (Swagger)

Com a API no perfil `dev`: **`http://localhost:8080/swagger-ui.html`** (especificação OpenAPI em `http://localhost:8080/v3/api-docs`). Para testar endpoints protegidos, faça login em `POST /api/auth/login`, copie o `token` e use o botão **Authorize**. Fora do perfil `dev` o Swagger fica desligado. A tabela de endpoints, com perfis e códigos de resposta, está em [docs/arquitetura.md §6](docs/arquitetura.md#6-endpoints-da-api).

## Testes

| Comando | O que roda | Precisa de |
|---|---|---|
| `cd backend && ./mvnw test` | 49 testes unitários (regras de negócio, cálculo de horários, segurança) | JDK |
| `cd backend && ./mvnw verify` | Os unitários + 79 de integração contra um MySQL 8.4 descartável (Testcontainers), incluindo concorrência e matriz de permissões; confere a cobertura mínima (camada de serviço ≥ 80%; hoje 98%) | JDK e Docker |
| `cd frontend && npm test` | 96 testes de componentes, rotas e páginas, com a API simulada pelo MSW | Node |
| `cd frontend && npm run test:coverage` | Os mesmos, com cobertura (relatório em `frontend/coverage/index.html`) | Node |
| `cd frontend && npm run lint` | ESLint | Node |
| `database/scripts/verificar-banco.sh` | 70 verificações do banco (migrations, seeds, CHECKs, FKs, UNIQUEs), num banco temporário; 72 com `--gerar-schema` | Docker com o MySQL no ar |

Os testes de integração nunca usam o banco de desenvolvimento, e os do frontend não precisam da API. O relatório de cobertura do backend fica em `backend/target/site/jacoco/index.html`. A aceitação ponta a ponta (16 passos na interface, contra a API e o MySQL reais) está registrada com prints em [docs/aceitacao.md](docs/aceitacao.md). Estratégia de testes: [docs/planejamento.md §2](docs/planejamento.md#2-estratégia-de-testes).

## Status

| Fase | Situação |
|---|---|
| 1 · Planejamento e arquitetura | ✔ Concluída e aprovada |
| 2 · Banco de dados | ✔ Concluída e aprovada |
| 3 · Backend | ✔ Concluída e aprovada |
| 4 · Frontend | ✔ Concluída e aprovada |
| 5 · Integração | ✔ Concluída e aprovada — 16 passos do roteiro aprovados ([registro](docs/aceitacao.md)) |
| 6 · Revisão e entrega | ✔ Concluída, aguardando aprovação — revisão de código, segurança e dependências, responsividade, documentação, ambiente de demonstração e instalação do zero ([registro](docs/planejamento.md#12-registro-da-fase-6--revisão-e-entrega)) |

## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/requisitos.md](docs/requisitos.md) | Requisitos funcionais e não funcionais, perfis, matriz de permissões, regras de negócio |
| [docs/casos-de-uso.md](docs/casos-de-uso.md) | Casos de uso e fluxos de navegação |
| [docs/arquitetura.md](docs/arquitetura.md) | Arquitetura, tecnologias, endpoints, segurança, LGPD, motor de agenda, frontend, ADRs |
| [docs/banco-de-dados.md](docs/banco-de-dados.md) | DER, relacionamentos, modelo lógico, dados de demonstração, verificação |
| [docs/diagramas/](docs/diagramas/README.md) | Diagramas em SVG e fontes Mermaid |
| [docs/planejamento.md](docs/planejamento.md) | Estratégia de testes, cronograma, riscos, critérios de aceitação e registro de cada fase |
| [docs/aceitacao.md](docs/aceitacao.md) | Roteiro de aceitação com evidências |
| [docs/demonstracao.md](docs/demonstracao.md) | Roteiro de apresentação |

## Limitações conhecidas e evoluções

- **Fora do escopo por decisão:** pagamento online (proibido nesta versão), notificações por e-mail ou WhatsApp, recuperação de senha por e-mail (o ADMIN define uma senha provisória), avaliações e anonimização de conta. Lista completa em [requisitos.md §1.4](docs/requisitos.md#14-fora-do-escopo-desta-versão-decisões-conscientes).
- **Spring Boot 3.5** está fora do suporte gratuito desde 30/06/2026. As bibliotecas com alertas de segurança foram atualizadas dentro da mesma linha; restam 3 alertas do Spring Framework em recursos que a aplicação não usa. A migração para o Boot 4 é a primeira evolução (risco R02, ADR-24).
- **Uma instância só:** o limite de tentativas de login fica em memória; com várias instâncias, ele precisa de armazenamento compartilhado.
- **Token no `localStorage`**, com expiração de 4 h e sem refresh token; a evolução é um cookie `httpOnly` (risco R07).
