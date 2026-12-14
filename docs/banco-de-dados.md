# BarberConnect — Modelagem do Banco de Dados

> Fase 1 — Planejamento e Arquitetura · versão definitiva (pós-revisão crítica) · 13/12/2026
>
> **Fase 2:** o DDL está implementado em [`database/migrations/V1__schema_inicial.sql`](../database/migrations/V1__schema_inicial.sql) (fonte única da verdade; a Fase 6 acrescentou [`V2__senha_alterada_em.sql`](../database/migrations/V2__senha_alterada_em.sql)), os dados de demonstração em [`database/seeds/afterMigrate.sql`](../database/seeds/afterMigrate.sql) e a verificação automática em [`database/scripts/verificar-banco.sh`](../database/scripts/verificar-banco.sh) (§9).

## 1. Convenções

| Item | Decisão |
|---|---|
| SGBD | **MySQL 8.4 LTS** (linha 8.x; a 8.0 deixou de receber suporte em abril de 2026) |
| Engine | InnoDB em todas as tabelas |
| Charset / collation | `utf8mb4` / `utf8mb4_0900_ai_ci`: suporta todos os caracteres brasileiros e faz buscas sem diferenciar acentos e maiúsculas ("sao paulo" encontra "São Paulo"). **Exceção:** colunas de e-mail usam `utf8mb4_0900_as_ci` (ignora maiúsculas, mas não acentos), para que `jose@` e `josé@` não sejam tratados como o mesmo e-mail no UNIQUE |
| Nomes | Tabelas no plural, colunas em `snake_case` e em português, conforme o enunciado |
| Chave primária | `id BIGINT AUTO_INCREMENT`, exceto na tabela associativa (PK composta) |
| Restrições nomeadas | `pk_`, `fk_<tabela>_<ref>`, `uk_<tabela>_<colunas>`, `ck_<tabela>_<regra>`, `idx_<tabela>_<colunas>` |
| Enumerações | `VARCHAR(20)` + `CHECK (col IN (...))`, mapeadas com `@Enumerated(EnumType.STRING)`. Não se usa `ENUM` nativo, pois mudanças exigem ALTER e a ordem interna é frágil |
| Dinheiro | `DECIMAL(10,2)` |
| Datas de negócio | `DATE` e `TIME` (hora local de `America/Sao_Paulo`) |
| Auditoria | `data_criacao` e `data_atualizacao` como `DATETIME`, gravados em **UTC** |
| Booleanos | `BOOLEAN` (`TINYINT(1)`) |
| Exclusão | Lógica (`ativo` / `status`). FKs para histórico usam `ON DELETE RESTRICT`; tabelas filhas de configuração usam `ON DELETE CASCADE`. IDs nunca mudam, portanto `ON UPDATE RESTRICT` |
| Senhas | Apenas hash BCrypt (`senha_hash`); nunca texto puro |
| Migrations | Flyway (`V1__...sql`, `V2__...sql`). O Hibernate usa `ddl-auto=validate` e nunca cria nem altera o schema |

## 2. Diagrama entidade-relacionamento

```mermaid
erDiagram
    USUARIOS ||--o{ BARBEARIAS : "é proprietário de"
    USUARIOS ||--o{ BARBEIROS : "atua como"
    BARBEARIAS ||--o{ BARBEIROS : "tem"
    BARBEARIAS ||--o{ SERVICOS : "oferece"
    BARBEARIAS ||--o{ HORARIOS_FUNCIONAMENTO : "funciona em"
    BARBEIROS ||--o{ BARBEIRO_SERVICOS : "executa"
    SERVICOS ||--o{ BARBEIRO_SERVICOS : "é executado por"
    BARBEIROS ||--o{ DISPONIBILIDADES : "tem bloqueios"
    USUARIOS ||--o{ DISPONIBILIDADES : "registrou"
    USUARIOS ||--o{ AGENDAMENTOS : "agenda (cliente)"
    BARBEARIAS ||--o{ AGENDAMENTOS : "recebe"
    BARBEIROS ||--o{ AGENDAMENTOS : "atende"
    SERVICOS ||--o{ AGENDAMENTOS : "é prestado em"

    USUARIOS {
        bigint id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        varchar telefone
        varchar role "CLIENTE|BARBEIRO|PROPRIETARIO|ADMIN"
        boolean ativo
        boolean deve_alterar_senha
        datetime senha_alterada_em
        datetime termos_aceitos_em
        datetime data_criacao
        datetime data_atualizacao
    }
    BARBEARIAS {
        bigint id PK
        bigint proprietario_id FK
        varchar nome
        varchar descricao
        varchar telefone
        varchar email
        varchar endereco
        varchar numero
        varchar complemento
        varchar bairro
        varchar cidade
        char estado
        char cep
        varchar imagem
        varchar status "ATIVA|INATIVA|SUSPENSA"
        datetime data_criacao
        datetime data_atualizacao
    }
    BARBEIROS {
        bigint id PK
        bigint usuario_id FK
        bigint barbearia_id FK
        varchar descricao
        varchar especialidade
        boolean ativo
        datetime data_criacao
        datetime data_atualizacao
    }
    SERVICOS {
        bigint id PK
        bigint barbearia_id FK
        varchar nome
        varchar descricao
        decimal preco
        smallint duracao_minutos
        boolean ativo
        datetime data_criacao
        datetime data_atualizacao
    }
    BARBEIRO_SERVICOS {
        bigint barbeiro_id PK, FK
        bigint servico_id PK, FK
    }
    HORARIOS_FUNCIONAMENTO {
        bigint id PK
        bigint barbearia_id FK
        tinyint dia_semana "1=seg ... 7=dom"
        time hora_abertura
        time hora_fechamento
        time intervalo_inicio
        time intervalo_fim
        boolean ativo
        datetime data_criacao
        datetime data_atualizacao
    }
    DISPONIBILIDADES {
        bigint id PK
        bigint barbeiro_id FK
        date data
        time hora_inicio
        time hora_fim
        varchar tipo "BLOQUEIO|FOLGA"
        varchar motivo
        bigint criado_por_id FK
        datetime data_criacao
    }
    AGENDAMENTOS {
        bigint id PK
        bigint cliente_id FK
        bigint barbearia_id FK
        bigint barbeiro_id FK
        bigint servico_id FK
        date data
        time horario_inicio
        time horario_fim
        decimal preco_registrado
        smallint duracao_registrada
        varchar status "PENDING|CONFIRMED|COMPLETED|CANCELLED|NO_SHOW"
        varchar observacao
        varchar cancelado_por
        varchar motivo_cancelamento
        datetime data_cancelamento
        int versao
        tinyint slot_ocupado "coluna gerada"
        datetime data_criacao
        datetime data_atualizacao
    }
```

## 3. Relacionamentos

| Relacionamento | Cardinalidade | Implementação | Regra de exclusão |
|---|---|---|---|
| Usuário (PROPRIETARIO) → Barbearias | 1 : N | `barbearias.proprietario_id` → `usuarios.id` | RESTRICT |
| Usuário → Barbeiros | 1 : N (BARBEIRO tem exatamente 1; PROPRIETARIO, 0..N) | `barbeiros.usuario_id` → `usuarios.id` | RESTRICT |
| Barbearia → Barbeiros | 1 : N | `barbeiros.barbearia_id` → `barbearias.id` | RESTRICT |
| Barbearia → Serviços | 1 : N | `servicos.barbearia_id` → `barbearias.id` | RESTRICT |
| Barbeiros ↔ Serviços | N : M | `barbeiro_servicos` (PK composta) | CASCADE (filha pura) |
| Barbearia → Horários de funcionamento | 1 : N (no máx. 7) | `horarios_funcionamento.barbearia_id` + UNIQUE(barbearia_id, dia_semana) | CASCADE |
| Barbeiro → Disponibilidades (bloqueios/folgas) | 1 : N | `disponibilidades.barbeiro_id` | CASCADE |
| Usuário → Disponibilidades (autor) | 1 : N | `disponibilidades.criado_por_id` | RESTRICT |
| Cliente → Agendamentos | 1 : N | `agendamentos.cliente_id` | RESTRICT |
| Barbearia / Barbeiro / Serviço → Agendamentos | 1 : N | FKs simples e **FKs compostas** (abaixo) | RESTRICT |

### 3.1 Integridade "mesma barbearia" garantida pelo banco

A regra "não permitir reservas fora da barbearia selecionada" é validada no service **e** garantida por FKs compostas:

```sql
-- alvos das FKs compostas
ALTER TABLE barbeiros ADD CONSTRAINT uk_barbeiros_id_barbearia UNIQUE (id, barbearia_id);
ALTER TABLE servicos  ADD CONSTRAINT uk_servicos_id_barbearia  UNIQUE (id, barbearia_id);

-- em agendamentos: o barbeiro e o serviço precisam pertencer à barbearia do agendamento
CONSTRAINT fk_agendamentos_barbeiro_barbearia FOREIGN KEY (barbeiro_id, barbearia_id)
    REFERENCES barbeiros (id, barbearia_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_agendamentos_servico_barbearia  FOREIGN KEY (servico_id, barbearia_id)
    REFERENCES servicos (id, barbearia_id)  ON DELETE RESTRICT ON UPDATE RESTRICT
```

O JPA não precisa conhecer essas FKs: elas apenas impedem, no banco, um INSERT inconsistente.

## 4. Modelo lógico (tabelas)

### 4.1 `usuarios`

| Coluna | Tipo | Nulo | Restrição / padrão |
|---|---|---|---|
| id | BIGINT | não | PK, AUTO_INCREMENT |
| nome | VARCHAR(120) | não | |
| email | VARCHAR(160) `as_ci` | não | `uk_usuarios_email`; `ck_usuarios_email_normalizado`: precisa estar sem espaços nas pontas e em minúsculas |
| senha_hash | VARCHAR(100) | não | Hash BCrypt (60 caracteres; folga para futura troca de algoritmo) |
| telefone | VARCHAR(20) | sim | `ck_usuarios_telefone`: somente dígitos (10–11); obrigatório no cadastro público (validação da aplicação) |
| role | VARCHAR(20) | não | `ck_usuarios_role` IN ('CLIENTE','BARBEIRO','PROPRIETARIO','ADMIN') |
| ativo | BOOLEAN | não | DEFAULT TRUE |
| deve_alterar_senha | BOOLEAN | não | DEFAULT FALSE |
| senha_alterada_em | DATETIME | sim | UTC, em segundos; última troca de senha ou senha provisória do ADMIN. Tokens emitidos antes disso são recusados (V2, ADR-23) |
| termos_aceitos_em | DATETIME | sim | UTC; preenchido no cadastro público ou no primeiro acesso de contas criadas por terceiros (RN06) |
| data_criacao | DATETIME | não | DEFAULT CURRENT_TIMESTAMP |
| data_atualizacao | DATETIME | não | DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP |

Índices: `uk_usuarios_email (email)`, `idx_usuarios_role_ativo (role, ativo)` para os filtros do ADMIN.

### 4.2 `barbearias`

| Coluna | Tipo | Nulo | Restrição / padrão |
|---|---|---|---|
| id | BIGINT | não | PK |
| proprietario_id | BIGINT | não | FK → usuarios(id) RESTRICT |
| nome | VARCHAR(120) | não | |
| descricao | VARCHAR(1000) | sim | |
| telefone | VARCHAR(20) | não | Contato público; `ck_barbearias_telefone`: 10–11 dígitos |
| email | VARCHAR(160) `as_ci` | sim | Contato público opcional |
| endereco | VARCHAR(160) | não | Logradouro |
| numero | VARCHAR(10) | não | Aceita "S/N" |
| complemento | VARCHAR(80) | sim | |
| bairro | VARCHAR(80) | não | |
| cidade | VARCHAR(80) | não | |
| estado | CHAR(2) | não | `ck_barbearias_estado`: duas letras maiúsculas (a lista das 27 UFs é validada na aplicação) |
| cep | CHAR(8) | não | `ck_barbearias_cep`: 8 dígitos |
| imagem | VARCHAR(255) | sim | Nome do arquivo armazenado (UUID + extensão), não uma URL externa |
| status | VARCHAR(20) | não | DEFAULT 'ATIVA'; `ck_barbearias_status` IN ('ATIVA','INATIVA','SUSPENSA') |
| data_criacao / data_atualizacao | DATETIME | não | |

Índices: `idx_barbearias_proprietario (proprietario_id)`, `idx_barbearias_busca (status, cidade, bairro)`, `idx_barbearias_nome (nome)`.

> A busca por nome usa `LIKE '%termo%'` parametrizado. Com o volume esperado ela é adequada; um índice `FULLTEXT` fica como evolução.

### 4.3 `barbeiros`

| Coluna | Tipo | Nulo | Restrição / padrão |
|---|---|---|---|
| id | BIGINT | não | PK |
| usuario_id | BIGINT | não | FK → usuarios(id) RESTRICT |
| barbearia_id | BIGINT | não | FK → barbearias(id) RESTRICT |
| descricao | VARCHAR(500) | sim | |
| especialidade | VARCHAR(100) | sim | |
| ativo | BOOLEAN | não | DEFAULT TRUE |
| data_criacao / data_atualizacao | DATETIME | não | |

Restrições e índices: `uk_barbeiros_usuario_barbearia (usuario_id, barbearia_id)`, `uk_barbeiros_id_barbearia (id, barbearia_id)` (alvo de FK composta) e `idx_barbeiros_barbearia_ativo (barbearia_id, ativo)`.

> "Usuário BARBEIRO tem exatamente um perfil" é validado na aplicação. Um UNIQUE em `usuario_id` impediria o proprietário de atender em mais de uma barbearia própria.

### 4.4 `servicos`

| Coluna | Tipo | Nulo | Restrição / padrão |
|---|---|---|---|
| id | BIGINT | não | PK |
| barbearia_id | BIGINT | não | FK → barbearias(id) RESTRICT |
| nome | VARCHAR(100) | não | `uk_servicos_barbearia_nome (barbearia_id, nome)` |
| descricao | VARCHAR(500) | sim | |
| preco | DECIMAL(10,2) | não | `ck_servicos_preco`: preco >= 0 |
| duracao_minutos | SMALLINT | não | `ck_servicos_duracao`: BETWEEN 10 AND 240 AND múltiplo de 5 |
| ativo | BOOLEAN | não | DEFAULT TRUE |
| data_criacao / data_atualizacao | DATETIME | não | |

Índices: `uk_servicos_id_barbearia (id, barbearia_id)` e `idx_servicos_barbearia_ativo (barbearia_id, ativo)`.

### 4.5 `barbeiro_servicos`

| Coluna | Tipo | Nulo | Restrição |
|---|---|---|---|
| barbeiro_id | BIGINT | não | PK composta; FK → barbeiros(id) CASCADE |
| servico_id | BIGINT | não | PK composta; FK → servicos(id) CASCADE |

Índice adicional: `idx_barbeiro_servicos_servico (servico_id)`. A PK composta substitui `id` + UNIQUE, impede duplicidade por construção e mapeia de forma direta para `@ManyToMany`. A regra "mesma barbearia" é validada no service.

### 4.6 `horarios_funcionamento`

| Coluna | Tipo | Nulo | Restrição |
|---|---|---|---|
| id | BIGINT | não | PK |
| barbearia_id | BIGINT | não | FK → barbearias(id) CASCADE |
| dia_semana | TINYINT | não | `ck_horarios_dia` BETWEEN 1 AND 7 (ISO; igual a `DayOfWeek.getValue()`) |
| hora_abertura | TIME | não | |
| hora_fechamento | TIME | não | `ck_horarios_expediente`: abertura < fechamento |
| intervalo_inicio | TIME | sim | |
| intervalo_fim | TIME | sim | `ck_horarios_intervalo`: ambos nulos, ou abertura < início < fim < fechamento |
| ativo | BOOLEAN | não | DEFAULT TRUE (false = fechado nesse dia) |
| data_criacao / data_atualizacao | DATETIME | não | |

Restrição: `uk_horarios_barbearia_dia (barbearia_id, dia_semana)`.

### 4.7 `disponibilidades` (bloqueios e folgas individuais)

| Coluna | Tipo | Nulo | Restrição |
|---|---|---|---|
| id | BIGINT | não | PK |
| barbeiro_id | BIGINT | não | FK → barbeiros(id) CASCADE |
| data | DATE | não | |
| hora_inicio | TIME | sim | |
| hora_fim | TIME | sim | |
| tipo | VARCHAR(20) | não | `ck_disp_tipo` IN ('BLOQUEIO','FOLGA') |
| motivo | VARCHAR(255) | sim | |
| criado_por_id | BIGINT | não | FK → usuarios(id) RESTRICT |
| data_criacao | DATETIME | não | |

Restrição `ck_disp_horas`: `(tipo='FOLGA' AND hora_inicio IS NULL AND hora_fim IS NULL) OR (tipo='BLOQUEIO' AND hora_inicio IS NOT NULL AND hora_fim IS NOT NULL AND hora_inicio < hora_fim)`.
Índice: `idx_disp_barbeiro_data (barbeiro_id, data)`.

> O nome da tabela segue o enunciado. Semanticamente ela guarda **indisponibilidades**: a disponibilidade padrão do barbeiro é o expediente da barbearia.

### 4.8 `agendamentos`

| Coluna | Tipo | Nulo | Restrição |
|---|---|---|---|
| id | BIGINT | não | PK |
| cliente_id | BIGINT | não | FK → usuarios(id) RESTRICT |
| barbearia_id | BIGINT | não | FK → barbearias(id) RESTRICT |
| barbeiro_id | BIGINT | não | FK → barbeiros(id) + FK composta (barbeiro_id, barbearia_id) |
| servico_id | BIGINT | não | FK → servicos(id) + FK composta (servico_id, barbearia_id) |
| data | DATE | não | |
| horario_inicio | TIME | não | |
| horario_fim | TIME | não | `ck_agend_horario`: início < fim; `ck_agend_duracao_coerente`: fim = início + `duracao_registrada` |
| preco_registrado | DECIMAL(10,2) | não | `ck_agend_preco` >= 0 (snapshot) |
| duracao_registrada | SMALLINT | não | `ck_agend_duracao` > 0 (snapshot) |
| status | VARCHAR(20) | não | `ck_agend_status` IN ('PENDING','CONFIRMED','COMPLETED','CANCELLED','NO_SHOW') |
| observacao | VARCHAR(500) | sim | Observação do cliente |
| cancelado_por | VARCHAR(20) | sim | IN ('CLIENTE','BARBEIRO','PROPRIETARIO','ADMIN','SISTEMA') |
| motivo_cancelamento | VARCHAR(255) | sim | |
| data_cancelamento | DATETIME | sim | UTC; `ck_agend_cancelamento`: status <> 'CANCELLED' OR (cancelado_por e data_cancelamento NOT NULL) |
| versao | INT | não | DEFAULT 0; `@Version` (lock otimista) |
| slot_ocupado | TINYINT | sim | **Coluna gerada**: `CASE WHEN status = 'CANCELLED' THEN NULL ELSE 1 END` STORED |
| data_criacao / data_atualizacao | DATETIME | não | |

Restrições e índices:

| Nome | Colunas | Finalidade |
|---|---|---|
| `uk_agend_slot` | (barbeiro_id, data, horario_inicio, slot_ocupado) | **Segunda barreira contra reserva dupla**: impede dois agendamentos ativos com o mesmo início para o mesmo barbeiro. Como o MySQL aceita vários NULL num UNIQUE, cancelados não bloqueiam o horário. Também serve de índice para a agenda do barbeiro |
| `idx_agend_barbeiro_barbearia` | (barbeiro_id, barbearia_id) | Índice exigido pela FK composta do barbeiro |
| `idx_agend_servico_barbearia` | (servico_id, barbearia_id) | Índice exigido pela FK composta do serviço (também atende a FK simples) |
| `idx_agend_barbearia_data` | (barbearia_id, data, horario_inicio) | Agenda geral da barbearia e dashboard do proprietário |
| `idx_agend_cliente_data` | (cliente_id, data, horario_inicio) | "Meus agendamentos" e regra de sobreposição do cliente |
| `idx_agend_status` | (status) | Estatísticas e filtros |

> Sobreposições com **inícios diferentes** (ex.: 10:00–10:45 contra 10:30–11:00) não são detectáveis por UNIQUE; isso é tratado pelo bloqueio pessimista transacional descrito em [arquitetura.md §8](arquitetura.md#8-motor-de-agenda-e-concorrência). O UNIQUE é defesa em profundidade para o caso mais comum: dois cliques no mesmo horário.

## 5. Consultas críticas (referência para a Fase 3)

```sql
-- Conflito de agenda do barbeiro (executada APÓS o SELECT ... FOR UPDATE do barbeiro)
SELECT COUNT(*) FROM agendamentos
 WHERE barbeiro_id = :barbeiroId AND data = :data AND status <> 'CANCELLED'
   AND horario_inicio < :fim AND horario_fim > :inicio
   AND (:ignorarId IS NULL OR id <> :ignorarId);

-- Insumos do cálculo de horários livres (3 consultas por dia, sem N+1)
SELECT * FROM horarios_funcionamento WHERE barbearia_id = :b AND dia_semana = :dow AND ativo = TRUE;
SELECT * FROM disponibilidades      WHERE barbeiro_id = :id AND data = :data;
SELECT horario_inicio, horario_fim FROM agendamentos
 WHERE barbeiro_id = :id AND data = :data AND status <> 'CANCELLED';
```

## 6. Tabelas complementares avaliadas

| Necessidade | Decisão no MVP | Justificativa |
|---|---|---|
| Auditoria | Colunas `data_criacao`, `data_atualizacao`, `cancelado_por`, `motivo_cancelamento`, `data_cancelamento` e `criado_por_id` | Cobrem as perguntas de auditoria do MVP ("quem cancelou?", "quem bloqueou?") sem uma tabela genérica de eventos |
| Controle de permissões | Papéis fixos (enum em `usuarios.role`) + verificação de propriedade no service | Quatro perfis estáveis; tabelas de permissões seriam complexidade sem benefício agora |
| Refresh tokens | Não | Token de acesso com expiração curta; o refresh token fica para evolução |
| Jornada semanal do barbeiro | Não (evolução) | Expediente da barbearia − bloqueios − folgas atende ao requisito |
| Feriados da barbearia | Não (evolução) | Contornável com folgas |

## 7. Dados de demonstração

- **Arquivo:** `database/seeds/afterMigrate.sql`, um *callback* do Flyway executado após cada `migrate`. O backend só inclui a pasta `seeds` nas `locations` do Flyway quando o perfil é `dev`; em teste e produção ela nunca é carregada.
- **Idempotência:** `INSERT ... SELECT ... WHERE NOT EXISTS`. Não usa `INSERT IGNORE`, que transformaria violações de CHECK em simples avisos.
- **Datas relativas e válidas:** uma tabela temporária numera os dias de funcionamento (segunda a sábado) a partir de hoje em São Paulo (k = 0, ±1, ±2...). Assim, nenhum agendamento cai num domingo, e dois deslocamentos diferentes nunca caem no mesmo dia. Agendamentos e bloqueios só são inseridos quando as tabelas estão vazias; para renovar as datas, recrie o banco (`docker compose down -v`).
- **Conteúdo:**

  | Tipo | Quantidade | Destaques |
  |---|---|---|
  | Usuários | 11 | 1 ADMIN, 2 PROPRIETARIO, 4 BARBEIRO, 4 CLIENTE; e-mails no domínio reservado `.test` |
  | Barbearias | 3 | Navalha de Ouro (Vila Madalena/SP), Barbearia do Bairro (Mooca/SP), Studio Corte Fino (Laranjeiras/RJ) |
  | Barbeiros | 5 | Carlos é **proprietário e barbeiro** da Navalha de Ouro |
  | Serviços / associações | 8 / 11 | Preços de R$ 15 a R$ 70; durações de 15 a 60 min |
  | Horários | 18 | Segunda a sábado; intervalo de almoço nos dias úteis; domingo fechado |
  | Bloqueios | 3 | 2 BLOQUEIO e 1 FOLGA (motivos sem dados sensíveis) |
  | Agendamentos | 24 | Passados (COMPLETED, NO_SHOW, CANCELLED), de hoje e futuros (CONFIRMED, CANCELLED); um atendimento antigo guarda o preço de R$ 40,00, diferente do atual (R$ 45,00), para demonstrar o snapshot |

- **Senha:** todos os usuários de demonstração usam a mesma senha, documentada **somente** na seção de desenvolvimento do README; o arquivo guarda apenas o hash BCrypt (custo 12). O ADMIN real de qualquer ambiente vem de `ADMIN_EMAIL` e `ADMIN_PASSWORD`.

## 8. `database/schema.sql` × migrations

- **Fonte única da verdade:** `database/migrations/V*.sql`. O `pom.xml` do backend inclui essa pasta no classpath (`db/migration`), sem cópias duplicadas em `src/main/resources`.
- `database/schema.sql` é um **retrato consolidado** gerado pelo script de verificação (`--gerar-schema`) a partir de um banco migrado, para leitura e instalação manual. Nunca é editado à mão e é regenerado sempre que uma migration nova for criada.

## 9. Verificação automática

`database/scripts/verificar-banco.sh` cria o banco temporário `barberconnect_verificacao` (o banco da aplicação nunca é tocado), aplica as migrations e os seeds, executa as verificações e apaga o banco ao final:

| Grupo | O que verifica |
|---|---|
| Servidor | MySQL 8.4.x e fuso UTC |
| Migrations | Aplicação do zero; 8 tabelas InnoDB em `utf8mb4_0900_ai_ci`; 15 FKs (2 compostas); 24 CHECKs; nenhuma FK de `agendamentos` diferente de RESTRICT. Com `--gerar-schema`, o `schema.sql` gerado é reaplicado num banco vazio e precisa reproduzir o mesmo schema |
| Seeds | Quantidades esperadas; idempotência (segunda execução não duplica nada); snapshot de preço |
| Coerência com as regras | Sem sobreposição por barbeiro nem por cliente; nenhum cliente em cidades diferentes no mesmo dia; dentro do expediente e fora do intervalo; sem conflito com bloqueio/folga; barbeiro associado ao serviço; associações na mesma barbearia; COMPLETED/NO_SHOW só no passado; limite de futuros por cliente; papéis coerentes; 3 barbearias agendáveis |
| Restrições (casos negativos) | Cada CHECK, UNIQUE e FK é provocado com um comando inválido, que precisa falhar com o código de erro esperado (3819, 1062, 1452, 1451, 1406, 3105). Os casos positivos correspondentes (ex.: reservar de novo o horário de um agendamento cancelado) precisam ser aceitos. Tudo dentro de transações desfeitas |

```bash
database/scripts/verificar-banco.sh                 # usa o MySQL do docker compose
database/scripts/verificar-banco.sh --gerar-schema  # também regenera database/schema.sql
MYSQL_LOCAL=1 database/scripts/verificar-banco.sh   # usa um MySQL instalado na máquina
VERIFICAR_EM="2026-12-19 12:00:00" database/scripts/verificar-banco.sh  # simula outra data (UTC)
```

**Data simulada.** Como os dados de demonstração usam datas relativas, uma única execução não prova que eles são válidos em qualquer dia: num sábado, por exemplo, os expedientes são mais curtos. `VERIFICAR_EM` faz cada sessão do MySQL enxergar o instante informado como "agora" (`SET TIMESTAMP`).

**Resultado da Fase 2 (13/12/2026, MySQL 8.4.13 via Docker):** 71 verificações OK, nenhuma falha. A simulação passou em 10 datas: segunda a domingo, duas viradas de dia em que a data em UTC já é a seguinte e a de São Paulo não, e 1º de janeiro.
