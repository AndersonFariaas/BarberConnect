-- =====================================================================
-- BarberConnect · Dados de demonstração — SOMENTE AMBIENTE DE DESENVOLVIMENTO
--
-- Callback "afterMigrate" do Flyway: o backend só inclui esta pasta quando
-- o perfil "dev" está ativo (Fase 3). Nunca é carregado em teste ou produção.
--
-- * Idempotente: pode rodar a cada inicialização sem duplicar registros.
--   Não usa INSERT IGNORE, porque ele transformaria violações de CHECK em avisos.
-- * Datas relativas ao dia atual em São Paulo, só em dias de funcionamento
--   (segunda a sábado). Agendamentos e bloqueios são inseridos apenas quando
--   as tabelas estão vazias; para renovar as datas, recrie o banco.
-- * Todos os usuários de demonstração usam a mesma senha, documentada no
--   README (seção "Dados de demonstração"). O hash abaixo é BCrypt, custo 12.
-- * E-mails no domínio reservado .test (RFC 2606): não pertencem a ninguém.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Usuários
-- ---------------------------------------------------------------------
INSERT INTO usuarios (nome, email, senha_hash, telefone, role, termos_aceitos_em)
SELECT d.nome, d.email,
       '$2b$12$u/UA5kYhVEWyMY9xpJJD6O3ZlJFSM1qqQc9Huo5QmT5pNfOcEhtNW',
       d.telefone, d.role,
       CASE WHEN d.role IN ('CLIENTE', 'PROPRIETARIO') THEN UTC_TIMESTAMP() END
  FROM (
        SELECT 'Administrador Demo' AS nome, 'admin@barberconnect.test' AS email,
               NULL AS telefone, 'ADMIN' AS role
        UNION ALL SELECT 'Carlos Andrade',    'carlos.andrade@barberconnect.test',    '11900000002', 'PROPRIETARIO'
        UNION ALL SELECT 'Marina Souza',      'marina.souza@barberconnect.test',      '11900000003', 'PROPRIETARIO'
        UNION ALL SELECT 'Rafael Lima',       'rafael.lima@barberconnect.test',       '11900000004', 'BARBEIRO'
        UNION ALL SELECT 'João Pereira',      'joao.pereira@barberconnect.test',      '11900000005', 'BARBEIRO'
        UNION ALL SELECT 'Diego Santos',      'diego.santos@barberconnect.test',      '11900000006', 'BARBEIRO'
        UNION ALL SELECT 'Lucas Oliveira',    'lucas.oliveira@barberconnect.test',    '21900000007', 'BARBEIRO'
        UNION ALL SELECT 'Ana Beatriz Costa', 'ana.costa@barberconnect.test',         '11900000008', 'CLIENTE'
        UNION ALL SELECT 'Bruno Martins',     'bruno.martins@barberconnect.test',     '11900000009', 'CLIENTE'
        UNION ALL SELECT 'Camila Ferreira',   'camila.ferreira@barberconnect.test',   '21900000010', 'CLIENTE'
        UNION ALL SELECT 'Daniel Rocha',      'daniel.rocha@barberconnect.test',      '11900000011', 'CLIENTE'
       ) AS d
 WHERE NOT EXISTS (
        SELECT 1 FROM usuarios u WHERE u.email = d.email COLLATE utf8mb4_0900_as_ci
       );

-- ---------------------------------------------------------------------
-- Barbearias
-- ---------------------------------------------------------------------
INSERT INTO barbearias (proprietario_id, nome, descricao, telefone, email,
                        endereco, numero, complemento, bairro, cidade, estado, cep)
SELECT u.id, d.nome, d.descricao, d.telefone, d.email,
       d.endereco, d.numero, d.complemento, d.bairro, d.cidade, d.estado, d.cep
  FROM (
        SELECT 'carlos.andrade@barberconnect.test' AS dono,
               'Navalha de Ouro' AS nome,
               'Barbearia clássica com atendimento personalizado, toalha quente e acabamento na navalha.' AS descricao,
               '1130000001' AS telefone, 'contato.navalha@barberconnect.test' AS email,
               'Rua das Palmeiras' AS endereco, '120' AS numero, NULL AS complemento,
               'Vila Madalena' AS bairro, 'São Paulo' AS cidade, 'SP' AS estado, '05435000' AS cep
        UNION ALL
        SELECT 'marina.souza@barberconnect.test', 'Barbearia do Bairro',
               'Corte rápido e bem feito, perto de casa. Atendimento de segunda a sábado.',
               '1130000002', NULL,
               'Avenida Central', '455', 'Loja 2', 'Mooca', 'São Paulo', 'SP', '03104000'
        UNION ALL
        SELECT 'marina.souza@barberconnect.test', 'Studio Corte Fino',
               'Especialistas em degradê e design de sobrancelha.',
               '2130000003', 'contato.cortefino@barberconnect.test',
               'Rua das Laranjeiras', '88', NULL, 'Laranjeiras', 'Rio de Janeiro', 'RJ', '22240000'
       ) AS d
  JOIN usuarios u ON u.email = d.dono COLLATE utf8mb4_0900_as_ci
 WHERE NOT EXISTS (
        SELECT 1 FROM barbearias b WHERE b.nome = d.nome COLLATE utf8mb4_0900_ai_ci
       );

-- ---------------------------------------------------------------------
-- Barbeiros (Carlos é proprietário E barbeiro da Navalha de Ouro)
-- ---------------------------------------------------------------------
INSERT INTO barbeiros (usuario_id, barbearia_id, descricao, especialidade)
SELECT u.id, b.id, d.descricao, d.especialidade
  FROM (
        SELECT 'carlos.andrade@barberconnect.test' AS email, 'Navalha de Ouro' AS barbearia,
               'Proprietário e barbeiro há 15 anos.' AS descricao, 'Barba e navalha' AS especialidade
        UNION ALL SELECT 'rafael.lima@barberconnect.test',    'Navalha de Ouro',
                         'Atende na Navalha de Ouro desde 2021.', 'Cortes clássicos'
        UNION ALL SELECT 'joao.pereira@barberconnect.test',   'Barbearia do Bairro',
                         'Rapidez sem perder a qualidade.', 'Cortes masculinos'
        UNION ALL SELECT 'diego.santos@barberconnect.test',   'Barbearia do Bairro',
                         'Pigmentação e desenhos com máquina.', 'Pigmentação'
        UNION ALL SELECT 'lucas.oliveira@barberconnect.test', 'Studio Corte Fino',
                         'Degradê navalhado e sobrancelha.', 'Degradê'
       ) AS d
  JOIN usuarios u   ON u.email = d.email COLLATE utf8mb4_0900_as_ci
  JOIN barbearias b ON b.nome = d.barbearia COLLATE utf8mb4_0900_ai_ci
 WHERE NOT EXISTS (
        SELECT 1 FROM barbeiros x WHERE x.usuario_id = u.id AND x.barbearia_id = b.id
       );

-- ---------------------------------------------------------------------
-- Serviços
-- ---------------------------------------------------------------------
INSERT INTO servicos (barbearia_id, nome, descricao, preco, duracao_minutos)
SELECT b.id, d.nome, d.descricao, d.preco, d.duracao
  FROM (
        SELECT 'Navalha de Ouro' AS barbearia, 'Corte masculino' AS nome,
               'Corte na tesoura ou máquina, com lavagem.' AS descricao, 45.00 AS preco, 40 AS duracao
        UNION ALL SELECT 'Navalha de Ouro',     'Barba',         'Barba com toalha quente e navalha.',     35.00, 30
        UNION ALL SELECT 'Navalha de Ouro',     'Corte + barba', 'Combo completo de corte e barba.',       70.00, 60
        UNION ALL SELECT 'Barbearia do Bairro', 'Corte',         'Corte masculino na máquina ou tesoura.', 35.00, 30
        UNION ALL SELECT 'Barbearia do Bairro', 'Barba',         'Barba feita na navalha.',                25.00, 20
        UNION ALL SELECT 'Barbearia do Bairro', 'Pigmentação',   'Pigmentação de barba ou cabelo.',        50.00, 45
        UNION ALL SELECT 'Studio Corte Fino',   'Corte degradê', 'Degradê com acabamento na navalha.',     55.00, 45
        UNION ALL SELECT 'Studio Corte Fino',   'Sobrancelha',   'Design de sobrancelha na navalha.',      15.00, 15
       ) AS d
  JOIN barbearias b ON b.nome = d.barbearia COLLATE utf8mb4_0900_ai_ci
 WHERE NOT EXISTS (
        SELECT 1 FROM servicos s
         WHERE s.barbearia_id = b.id AND s.nome = d.nome COLLATE utf8mb4_0900_ai_ci
       );

-- ---------------------------------------------------------------------
-- Serviços que cada barbeiro executa
-- ---------------------------------------------------------------------
INSERT INTO barbeiro_servicos (barbeiro_id, servico_id)
SELECT bb.id, s.id
  FROM (
        SELECT 'carlos.andrade@barberconnect.test' AS email, 'Navalha de Ouro' AS barbearia, 'Corte masculino' AS servico
        UNION ALL SELECT 'carlos.andrade@barberconnect.test',  'Navalha de Ouro',     'Barba'
        UNION ALL SELECT 'carlos.andrade@barberconnect.test',  'Navalha de Ouro',     'Corte + barba'
        UNION ALL SELECT 'rafael.lima@barberconnect.test',     'Navalha de Ouro',     'Corte masculino'
        UNION ALL SELECT 'rafael.lima@barberconnect.test',     'Navalha de Ouro',     'Corte + barba'
        UNION ALL SELECT 'joao.pereira@barberconnect.test',    'Barbearia do Bairro', 'Corte'
        UNION ALL SELECT 'joao.pereira@barberconnect.test',    'Barbearia do Bairro', 'Barba'
        UNION ALL SELECT 'diego.santos@barberconnect.test',    'Barbearia do Bairro', 'Corte'
        UNION ALL SELECT 'diego.santos@barberconnect.test',    'Barbearia do Bairro', 'Pigmentação'
        UNION ALL SELECT 'lucas.oliveira@barberconnect.test',  'Studio Corte Fino',   'Corte degradê'
        UNION ALL SELECT 'lucas.oliveira@barberconnect.test',  'Studio Corte Fino',   'Sobrancelha'
       ) AS d
  JOIN usuarios u    ON u.email = d.email COLLATE utf8mb4_0900_as_ci
  JOIN barbearias ba ON ba.nome = d.barbearia COLLATE utf8mb4_0900_ai_ci
  JOIN barbeiros bb  ON bb.usuario_id = u.id AND bb.barbearia_id = ba.id
  JOIN servicos s    ON s.barbearia_id = ba.id AND s.nome = d.servico COLLATE utf8mb4_0900_ai_ci
 WHERE NOT EXISTS (
        SELECT 1 FROM barbeiro_servicos x WHERE x.barbeiro_id = bb.id AND x.servico_id = s.id
       );

-- ---------------------------------------------------------------------
-- Horário de funcionamento (1 = segunda ... 7 = domingo; domingo fechado)
-- ---------------------------------------------------------------------
INSERT INTO horarios_funcionamento (barbearia_id, dia_semana, hora_abertura, hora_fechamento,
                                    intervalo_inicio, intervalo_fim)
SELECT b.id, dd.dia, h.abertura, h.fechamento, h.intervalo_inicio, h.intervalo_fim
  FROM (
        SELECT 'Navalha de Ouro' AS barbearia, 1 AS dia_de, 5 AS dia_ate,
               TIME '09:00:00' AS abertura, TIME '19:00:00' AS fechamento,
               TIME '12:00:00' AS intervalo_inicio, TIME '13:00:00' AS intervalo_fim
        UNION ALL SELECT 'Navalha de Ouro',     6, 6, TIME '09:00:00', TIME '17:00:00', NULL, NULL
        UNION ALL SELECT 'Barbearia do Bairro', 1, 5, TIME '08:00:00', TIME '18:00:00', TIME '12:00:00', TIME '13:00:00'
        UNION ALL SELECT 'Barbearia do Bairro', 6, 6, TIME '08:00:00', TIME '14:00:00', NULL, NULL
        UNION ALL SELECT 'Studio Corte Fino',   1, 6, TIME '10:00:00', TIME '20:00:00', TIME '14:00:00', TIME '15:00:00'
       ) AS h
  JOIN (SELECT 1 AS dia UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
        UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7) AS dd
    ON dd.dia BETWEEN h.dia_de AND h.dia_ate
  JOIN barbearias b ON b.nome = h.barbearia COLLATE utf8mb4_0900_ai_ci
 WHERE NOT EXISTS (
        SELECT 1 FROM horarios_funcionamento x WHERE x.barbearia_id = b.id AND x.dia_semana = dd.dia
       );

-- ---------------------------------------------------------------------
-- Calendário auxiliar: k = 0 é o primeiro dia de funcionamento a partir de
-- hoje (em São Paulo); k > 0 são os próximos e k < 0 os anteriores.
-- Domingos são pulados, então dois k diferentes nunca caem no mesmo dia.
-- O Brasil não tem horário de verão desde 2019: o offset -03:00 é fixo.
-- ---------------------------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS demo_dias;

CREATE TEMPORARY TABLE demo_dias (
    k   INT  NOT NULL PRIMARY KEY,
    dia DATE NOT NULL
);

INSERT INTO demo_dias (k, dia)
WITH RECURSIVE
    seq (n) AS (
        SELECT -20
        UNION ALL
        SELECT n + 1 FROM seq WHERE n < 20
    ),
    base AS (
        SELECT CAST(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '-03:00') AS DATE) AS hoje
    ),
    dias_uteis AS (
        SELECT DATE_ADD(b.hoje, INTERVAL s.n DAY) AS dia, b.hoje
          FROM seq s CROSS JOIN base b
         WHERE DAYOFWEEK(DATE_ADD(b.hoje, INTERVAL s.n DAY)) <> 1  -- 1 = domingo
    )
SELECT CAST(ROW_NUMBER() OVER (ORDER BY dia) AS SIGNED)
       - (SELECT COUNT(*) FROM dias_uteis WHERE dia < hoje) - 1 AS k,
       dia
  FROM dias_uteis;

-- ---------------------------------------------------------------------
-- Bloqueios e folgas (apenas se a tabela estiver vazia)
-- ---------------------------------------------------------------------
INSERT INTO disponibilidades (barbeiro_id, data, hora_inicio, hora_fim, tipo, motivo, criado_por_id)
SELECT bb.id, dd.dia, d.hora_inicio, d.hora_fim, d.tipo, d.motivo, autor.id
  FROM (
        SELECT 'rafael.lima@barberconnect.test' AS barbeiro, 'Navalha de Ouro' AS barbearia, 1 AS k,
               TIME '15:00:00' AS hora_inicio, TIME '16:30:00' AS hora_fim, 'BLOQUEIO' AS tipo,
               'Curso de capacitação' AS motivo, 'rafael.lima@barberconnect.test' AS autor
        UNION ALL SELECT 'joao.pereira@barberconnect.test', 'Barbearia do Bairro', 4,
                         NULL, NULL, 'FOLGA', 'Folga combinada', 'marina.souza@barberconnect.test'
        UNION ALL SELECT 'lucas.oliveira@barberconnect.test', 'Studio Corte Fino', 2,
                         TIME '10:00:00', TIME '11:00:00', 'BLOQUEIO', 'Compromisso pessoal',
                         'lucas.oliveira@barberconnect.test'
       ) AS d
  JOIN usuarios ub   ON ub.email = d.barbeiro COLLATE utf8mb4_0900_as_ci
  JOIN barbearias ba ON ba.nome = d.barbearia COLLATE utf8mb4_0900_ai_ci
  JOIN barbeiros bb  ON bb.usuario_id = ub.id AND bb.barbearia_id = ba.id
  JOIN usuarios autor ON autor.email = d.autor COLLATE utf8mb4_0900_as_ci
  JOIN demo_dias dd  ON dd.k = d.k
 WHERE NOT EXISTS (SELECT 1 FROM disponibilidades);

-- ---------------------------------------------------------------------
-- Agendamentos em todos os status (apenas se a tabela estiver vazia).
-- O horário de fim e o snapshot de duração vêm do serviço; o preço
-- registrado também, exceto no primeiro atendimento, que guarda o preço
-- antigo (R$ 40,00) para demonstrar a preservação do histórico.
-- Os horários respeitam expediente, intervalos, bloqueios e folgas, sem
-- sobreposição por barbeiro nem por cliente (verificado pelo script de
-- integridade).
-- ---------------------------------------------------------------------
INSERT INTO agendamentos (cliente_id, barbearia_id, barbeiro_id, servico_id, data,
                          horario_inicio, horario_fim, preco_registrado, duracao_registrada,
                          status, observacao, cancelado_por, motivo_cancelamento,
                          data_cancelamento, data_criacao)
SELECT c.id, ba.id, bb.id, s.id, dd.dia,
       a.inicio,
       ADDTIME(a.inicio, SEC_TO_TIME(s.duracao_minutos * 60)),
       COALESCE(a.preco_antigo, s.preco),
       s.duracao_minutos,
       a.status, a.observacao, a.cancelado_por, a.motivo,
       CASE WHEN a.status = 'CANCELLED'
            THEN LEAST(UTC_TIMESTAMP(), TIMESTAMP(DATE_SUB(dd.dia, INTERVAL 1 DAY), '21:00:00'))
       END,
       LEAST(UTC_TIMESTAMP(), TIMESTAMP(DATE_SUB(dd.dia, INTERVAL 3 DAY), '15:00:00'))
  FROM (
        -- Navalha de Ouro · Rafael
        SELECT 'ana.costa@barberconnect.test' AS cliente, 'rafael.lima@barberconnect.test' AS barbeiro,
               'Navalha de Ouro' AS barbearia, 'Corte masculino' AS servico, -10 AS k,
               TIME '10:00:00' AS inicio, 'COMPLETED' AS status, 40.00 AS preco_antigo,
               NULL AS observacao, NULL AS cancelado_por, NULL AS motivo
        UNION ALL SELECT 'bruno.martins@barberconnect.test', 'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte + barba',    -6, TIME '14:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',  'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte masculino',  -4, TIME '11:00:00', 'NO_SHOW',   NULL, NULL, NULL, NULL
        UNION ALL SELECT 'ana.costa@barberconnect.test',     'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte masculino',  -2, TIME '15:00:00', 'CANCELLED', NULL, NULL, 'CLIENTE', 'Imprevisto no trabalho'
        UNION ALL SELECT 'bruno.martins@barberconnect.test', 'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte masculino',   0, TIME '10:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',  'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte + barba',     0, TIME '14:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'ana.costa@barberconnect.test',     'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte + barba',     1, TIME '10:00:00', 'CONFIRMED', NULL, 'Prefiro máquina 2 nas laterais.', NULL, NULL
        UNION ALL SELECT 'camila.ferreira@barberconnect.test','rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte masculino',   3, TIME '16:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'bruno.martins@barberconnect.test', 'rafael.lima@barberconnect.test', 'Navalha de Ouro', 'Corte masculino',   5, TIME '09:00:00', 'CANCELLED', NULL, NULL, 'BARBEIRO', 'Barbeiro indisponível; cliente avisado por telefone'
        -- Navalha de Ouro · Carlos (proprietário que também atende)
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',    'carlos.andrade@barberconnect.test', 'Navalha de Ouro', 'Barba', -3, TIME '10:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'camila.ferreira@barberconnect.test', 'carlos.andrade@barberconnect.test', 'Navalha de Ouro', 'Barba',  0, TIME '11:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'ana.costa@barberconnect.test',       'carlos.andrade@barberconnect.test', 'Navalha de Ouro', 'Barba',  2, TIME '13:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        -- Barbearia do Bairro · João
        UNION ALL SELECT 'bruno.martins@barberconnect.test',   'joao.pereira@barberconnect.test', 'Barbearia do Bairro', 'Corte', -8, TIME '09:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'camila.ferreira@barberconnect.test', 'joao.pereira@barberconnect.test', 'Barbearia do Bairro', 'Corte', -1, TIME '10:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',    'joao.pereira@barberconnect.test', 'Barbearia do Bairro', 'Barba',  0, TIME '09:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'ana.costa@barberconnect.test',       'joao.pereira@barberconnect.test', 'Barbearia do Bairro', 'Corte',  3, TIME '11:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        -- Barbearia do Bairro · Diego
        UNION ALL SELECT 'ana.costa@barberconnect.test',     'diego.santos@barberconnect.test', 'Barbearia do Bairro', 'Pigmentação', -5, TIME '08:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'bruno.martins@barberconnect.test', 'diego.santos@barberconnect.test', 'Barbearia do Bairro', 'Pigmentação',  2, TIME '09:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',  'diego.santos@barberconnect.test', 'Barbearia do Bairro', 'Corte',        6, TIME '10:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        -- Studio Corte Fino · Lucas
        UNION ALL SELECT 'camila.ferreira@barberconnect.test', 'lucas.oliveira@barberconnect.test', 'Studio Corte Fino', 'Corte degradê', -7, TIME '16:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'camila.ferreira@barberconnect.test', 'lucas.oliveira@barberconnect.test', 'Studio Corte Fino', 'Sobrancelha',   -7, TIME '16:45:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',    'lucas.oliveira@barberconnect.test', 'Studio Corte Fino', 'Corte degradê', -2, TIME '18:00:00', 'COMPLETED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'camila.ferreira@barberconnect.test', 'lucas.oliveira@barberconnect.test', 'Studio Corte Fino', 'Corte degradê',  1, TIME '17:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
        UNION ALL SELECT 'daniel.rocha@barberconnect.test',    'lucas.oliveira@barberconnect.test', 'Studio Corte Fino', 'Corte degradê',  2, TIME '11:00:00', 'CONFIRMED', NULL, NULL, NULL, NULL
       ) AS a
  JOIN usuarios c    ON c.email = a.cliente COLLATE utf8mb4_0900_as_ci
  JOIN usuarios ub   ON ub.email = a.barbeiro COLLATE utf8mb4_0900_as_ci
  JOIN barbearias ba ON ba.nome = a.barbearia COLLATE utf8mb4_0900_ai_ci
  JOIN barbeiros bb  ON bb.usuario_id = ub.id AND bb.barbearia_id = ba.id
  JOIN servicos s    ON s.barbearia_id = ba.id AND s.nome = a.servico COLLATE utf8mb4_0900_ai_ci
  JOIN demo_dias dd  ON dd.k = a.k
 WHERE NOT EXISTS (SELECT 1 FROM agendamentos);

DROP TEMPORARY TABLE IF EXISTS demo_dias;
