-- =====================================================================
-- BarberConnect · V1 · Schema inicial
-- MySQL 8.4 · InnoDB · utf8mb4 / utf8mb4_0900_ai_ci
--
-- Convenções (docs/banco-de-dados.md):
--   * Datas e horas de negócio (DATE/TIME): hora local de America/Sao_Paulo.
--   * Carimbos de auditoria (DATETIME): UTC.
--   * Exclusão lógica (ativo/status); FKs de histórico com ON DELETE RESTRICT.
--   * Enumerações em VARCHAR(20) + CHECK, mapeadas como EnumType.STRING.
-- Esta migration é imutável depois de aplicada: mudanças entram em V2, V3...
-- =====================================================================

-- ---------------------------------------------------------------------
-- usuarios: contas de todos os perfis
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    nome               VARCHAR(120) NOT NULL,
    -- as_ci: sem diferenciar maiúsculas, mas COM acentos ("jose" e "josé" são e-mails distintos)
    email              VARCHAR(160) COLLATE utf8mb4_0900_as_ci NOT NULL,
    senha_hash         VARCHAR(100) NOT NULL,
    telefone           VARCHAR(20)  NULL,
    role               VARCHAR(20)  NOT NULL,
    ativo              BOOLEAN      NOT NULL DEFAULT TRUE,
    deve_alterar_senha BOOLEAN      NOT NULL DEFAULT FALSE,
    termos_aceitos_em  DATETIME     NULL,
    data_criacao       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_role CHECK (role IN ('CLIENTE', 'BARBEIRO', 'PROPRIETARIO', 'ADMIN')),
    CONSTRAINT ck_usuarios_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    -- o e-mail é normalizado (trim + minúsculas) pela aplicação; o banco garante isso
    CONSTRAINT ck_usuarios_email_normalizado CHECK (
        CAST(email AS BINARY) = CAST(LOWER(TRIM(email)) AS BINARY)
    ),
    -- somente dígitos: DDD + número (10 ou 11 dígitos)
    CONSTRAINT ck_usuarios_telefone CHECK (
        telefone IS NULL OR REGEXP_LIKE(telefone, '^[0-9]{10,11}$')
    ),

    INDEX idx_usuarios_role_ativo (role, ativo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- barbearias: estabelecimentos (um proprietário por barbearia)
-- ---------------------------------------------------------------------
CREATE TABLE barbearias (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    proprietario_id  BIGINT        NOT NULL,
    nome             VARCHAR(120)  NOT NULL,
    descricao        VARCHAR(1000) NULL,
    telefone         VARCHAR(20)   NOT NULL,
    email            VARCHAR(160)  COLLATE utf8mb4_0900_as_ci NULL,
    endereco         VARCHAR(160)  NOT NULL,
    numero           VARCHAR(10)   NOT NULL,
    complemento      VARCHAR(80)   NULL,
    bairro           VARCHAR(80)   NOT NULL,
    cidade           VARCHAR(80)   NOT NULL,
    estado           CHAR(2)       NOT NULL,
    cep              CHAR(8)       NOT NULL,
    imagem           VARCHAR(255)  NULL,
    status           VARCHAR(20)   NOT NULL DEFAULT 'ATIVA',
    data_criacao     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_barbearias PRIMARY KEY (id),
    CONSTRAINT fk_barbearias_proprietario FOREIGN KEY (proprietario_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_barbearias_status CHECK (status IN ('ATIVA', 'INATIVA', 'SUSPENSA')),
    CONSTRAINT ck_barbearias_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    -- 'c' = comparação sensível a maiúsculas (a collation padrão não é)
    CONSTRAINT ck_barbearias_estado CHECK (REGEXP_LIKE(estado, '^[A-Z]{2}$', 'c')),
    CONSTRAINT ck_barbearias_cep CHECK (REGEXP_LIKE(cep, '^[0-9]{8}$')),
    CONSTRAINT ck_barbearias_telefone CHECK (REGEXP_LIKE(telefone, '^[0-9]{10,11}$')),

    INDEX idx_barbearias_proprietario (proprietario_id),
    INDEX idx_barbearias_busca (status, cidade, bairro),
    INDEX idx_barbearias_nome (nome)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- barbeiros: perfil profissional de um usuário numa barbearia
--   * usuário BARBEIRO: exatamente um perfil (regra validada na aplicação)
--   * usuário PROPRIETARIO: pode atender nas próprias barbearias
-- ---------------------------------------------------------------------
CREATE TABLE barbeiros (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id       BIGINT       NOT NULL,
    barbearia_id     BIGINT       NOT NULL,
    descricao        VARCHAR(500) NULL,
    especialidade    VARCHAR(100) NULL,
    ativo            BOOLEAN      NOT NULL DEFAULT TRUE,
    data_criacao     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_barbeiros PRIMARY KEY (id),
    CONSTRAINT uk_barbeiros_usuario_barbearia UNIQUE (usuario_id, barbearia_id),
    -- alvo da FK composta de agendamentos (garante "mesma barbearia")
    CONSTRAINT uk_barbeiros_id_barbearia UNIQUE (id, barbearia_id),
    CONSTRAINT fk_barbeiros_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_barbeiros_barbearia FOREIGN KEY (barbearia_id)
        REFERENCES barbearias (id) ON DELETE RESTRICT ON UPDATE RESTRICT,

    INDEX idx_barbeiros_barbearia_ativo (barbearia_id, ativo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- servicos: catálogo de cada barbearia
-- ---------------------------------------------------------------------
CREATE TABLE servicos (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    barbearia_id     BIGINT        NOT NULL,
    nome             VARCHAR(100)  NOT NULL,
    descricao        VARCHAR(500)  NULL,
    preco            DECIMAL(10,2) NOT NULL,
    duracao_minutos  SMALLINT      NOT NULL,
    ativo            BOOLEAN       NOT NULL DEFAULT TRUE,
    data_criacao     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_servicos PRIMARY KEY (id),
    CONSTRAINT uk_servicos_barbearia_nome UNIQUE (barbearia_id, nome),
    CONSTRAINT uk_servicos_id_barbearia UNIQUE (id, barbearia_id),
    CONSTRAINT fk_servicos_barbearia FOREIGN KEY (barbearia_id)
        REFERENCES barbearias (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_servicos_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT ck_servicos_preco CHECK (preco >= 0),
    CONSTRAINT ck_servicos_duracao CHECK (
        duracao_minutos BETWEEN 10 AND 240 AND MOD(duracao_minutos, 5) = 0
    ),

    INDEX idx_servicos_barbearia_ativo (barbearia_id, ativo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- barbeiro_servicos: quais serviços cada barbeiro executa (N:M)
-- A PK composta impede associações duplicadas.
-- ---------------------------------------------------------------------
CREATE TABLE barbeiro_servicos (
    barbeiro_id BIGINT NOT NULL,
    servico_id  BIGINT NOT NULL,

    CONSTRAINT pk_barbeiro_servicos PRIMARY KEY (barbeiro_id, servico_id),
    CONSTRAINT fk_barbeiro_servicos_barbeiro FOREIGN KEY (barbeiro_id)
        REFERENCES barbeiros (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_barbeiro_servicos_servico FOREIGN KEY (servico_id)
        REFERENCES servicos (id) ON DELETE CASCADE ON UPDATE RESTRICT,

    INDEX idx_barbeiro_servicos_servico (servico_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- horarios_funcionamento: expediente semanal (1 = segunda ... 7 = domingo, ISO)
-- ---------------------------------------------------------------------
CREATE TABLE horarios_funcionamento (
    id               BIGINT   NOT NULL AUTO_INCREMENT,
    barbearia_id     BIGINT   NOT NULL,
    dia_semana       TINYINT  NOT NULL,
    hora_abertura    TIME     NOT NULL,
    hora_fechamento  TIME     NOT NULL,
    intervalo_inicio TIME     NULL,
    intervalo_fim    TIME     NULL,
    ativo            BOOLEAN  NOT NULL DEFAULT TRUE,
    data_criacao     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_horarios_funcionamento PRIMARY KEY (id),
    CONSTRAINT uk_horarios_barbearia_dia UNIQUE (barbearia_id, dia_semana),
    CONSTRAINT fk_horarios_barbearia FOREIGN KEY (barbearia_id)
        REFERENCES barbearias (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT ck_horarios_dia CHECK (dia_semana BETWEEN 1 AND 7),
    -- expediente dentro do mesmo dia (sem atravessar a meia-noite)
    CONSTRAINT ck_horarios_expediente CHECK (
        hora_abertura >= '00:00:00' AND hora_fechamento <= '23:59:59'
        AND hora_abertura < hora_fechamento
    ),
    CONSTRAINT ck_horarios_intervalo CHECK (
        (intervalo_inicio IS NULL AND intervalo_fim IS NULL)
        OR (intervalo_inicio IS NOT NULL AND intervalo_fim IS NOT NULL
            AND hora_abertura < intervalo_inicio
            AND intervalo_inicio < intervalo_fim
            AND intervalo_fim < hora_fechamento)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- disponibilidades: bloqueios (faixa de horário) e folgas (dia inteiro).
-- A disponibilidade padrão do barbeiro é o expediente da barbearia;
-- esta tabela registra apenas as exceções (indisponibilidades).
-- ---------------------------------------------------------------------
CREATE TABLE disponibilidades (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    barbeiro_id   BIGINT       NOT NULL,
    data          DATE         NOT NULL,
    hora_inicio   TIME         NULL,
    hora_fim      TIME         NULL,
    tipo          VARCHAR(20)  NOT NULL,
    motivo        VARCHAR(255) NULL,
    criado_por_id BIGINT       NOT NULL,
    data_criacao  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_disponibilidades PRIMARY KEY (id),
    CONSTRAINT fk_disp_barbeiro FOREIGN KEY (barbeiro_id)
        REFERENCES barbeiros (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_disp_criado_por FOREIGN KEY (criado_por_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_disp_tipo CHECK (tipo IN ('BLOQUEIO', 'FOLGA')),
    CONSTRAINT ck_disp_horas CHECK (
        (tipo = 'FOLGA' AND hora_inicio IS NULL AND hora_fim IS NULL)
        OR (tipo = 'BLOQUEIO' AND hora_inicio IS NOT NULL AND hora_fim IS NOT NULL
            AND hora_inicio < hora_fim)
    ),

    INDEX idx_disp_barbeiro_data (barbeiro_id, data)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- agendamentos: reservas com snapshot de preço e duração
-- ---------------------------------------------------------------------
CREATE TABLE agendamentos (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    cliente_id          BIGINT        NOT NULL,
    barbearia_id        BIGINT        NOT NULL,
    barbeiro_id         BIGINT        NOT NULL,
    servico_id          BIGINT        NOT NULL,
    data                DATE          NOT NULL,
    horario_inicio      TIME          NOT NULL,
    horario_fim         TIME          NOT NULL,
    preco_registrado    DECIMAL(10,2) NOT NULL,
    duracao_registrada  SMALLINT      NOT NULL,
    status              VARCHAR(20)   NOT NULL DEFAULT 'CONFIRMED',
    observacao          VARCHAR(500)  NULL,
    cancelado_por       VARCHAR(20)   NULL,
    motivo_cancelamento VARCHAR(255)  NULL,
    data_cancelamento   DATETIME      NULL,
    -- lock otimista (@Version) para mudanças de status concorrentes
    versao              INT           NOT NULL DEFAULT 0,
    -- 1 enquanto o agendamento ocupa a agenda; NULL quando cancelado.
    -- Como o UNIQUE aceita vários NULL, cancelados não bloqueiam o horário.
    slot_ocupado        TINYINT GENERATED ALWAYS AS (
                            CASE WHEN status = 'CANCELLED' THEN NULL ELSE 1 END
                        ) STORED,
    data_criacao        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_agendamentos PRIMARY KEY (id),
    -- segunda barreira contra reserva dupla (mesmo barbeiro, mesmo início, ambos ativos)
    CONSTRAINT uk_agend_slot UNIQUE (barbeiro_id, data, horario_inicio, slot_ocupado),

    CONSTRAINT fk_agend_cliente FOREIGN KEY (cliente_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_agend_barbearia FOREIGN KEY (barbearia_id)
        REFERENCES barbearias (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_agend_barbeiro FOREIGN KEY (barbeiro_id)
        REFERENCES barbeiros (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_agend_servico FOREIGN KEY (servico_id)
        REFERENCES servicos (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    -- FKs compostas: barbeiro e serviço precisam pertencer à barbearia do agendamento
    CONSTRAINT fk_agend_barbeiro_barbearia FOREIGN KEY (barbeiro_id, barbearia_id)
        REFERENCES barbeiros (id, barbearia_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_agend_servico_barbearia FOREIGN KEY (servico_id, barbearia_id)
        REFERENCES servicos (id, barbearia_id) ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT ck_agend_horario CHECK (horario_inicio < horario_fim),
    CONSTRAINT ck_agend_preco CHECK (preco_registrado >= 0),
    CONSTRAINT ck_agend_duracao CHECK (duracao_registrada > 0),
    -- o fim é sempre início + duração registrada
    CONSTRAINT ck_agend_duracao_coerente CHECK (
        TIME_TO_SEC(horario_fim) - TIME_TO_SEC(horario_inicio) = duracao_registrada * 60
    ),
    CONSTRAINT ck_agend_status CHECK (
        status IN ('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')
    ),
    CONSTRAINT ck_agend_cancelado_por CHECK (
        cancelado_por IS NULL
        OR cancelado_por IN ('CLIENTE', 'BARBEIRO', 'PROPRIETARIO', 'ADMIN', 'SISTEMA')
    ),
    -- dados de cancelamento presentes se, e somente se, o status for CANCELLED
    CONSTRAINT ck_agend_cancelamento CHECK (
        (status = 'CANCELLED') = (cancelado_por IS NOT NULL AND data_cancelamento IS NOT NULL)
    ),

    INDEX idx_agend_barbeiro_barbearia (barbeiro_id, barbearia_id),
    INDEX idx_agend_servico_barbearia (servico_id, barbearia_id),
    INDEX idx_agend_barbearia_data (barbearia_id, data, horario_inicio),
    INDEX idx_agend_cliente_data (cliente_id, data, horario_inicio),
    INDEX idx_agend_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
