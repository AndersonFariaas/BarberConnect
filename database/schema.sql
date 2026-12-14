-- =====================================================================
-- BarberConnect · schema.sql — RETRATO CONSOLIDADO (não edite à mão)
-- Fonte da verdade: database/migrations/ (Flyway).
-- Gerado por: database/scripts/verificar-banco.sh --gerar-schema
-- Uso manual: CREATE DATABASE barberconnect CHARACTER SET utf8mb4
--             COLLATE utf8mb4_0900_ai_ci;  e depois execute este arquivo.
-- =====================================================================

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nome` varchar(120) NOT NULL,
  `email` varchar(160) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci NOT NULL,
  `senha_hash` varchar(100) NOT NULL,
  `telefone` varchar(20) DEFAULT NULL,
  `role` varchar(20) NOT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  `deve_alterar_senha` tinyint(1) NOT NULL DEFAULT '0',
  `senha_alterada_em` datetime DEFAULT NULL,
  `termos_aceitos_em` datetime DEFAULT NULL,
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `data_atualizacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_usuarios_email` (`email`),
  KEY `idx_usuarios_role_ativo` (`role`,`ativo`),
  CONSTRAINT `ck_usuarios_email_normalizado` CHECK ((cast(`email` as char charset binary) = cast(lower(trim(`email`)) as char charset binary))),
  CONSTRAINT `ck_usuarios_nome` CHECK ((char_length(trim(`nome`)) > 0)),
  CONSTRAINT `ck_usuarios_role` CHECK ((`role` in (_utf8mb4'CLIENTE',_utf8mb4'BARBEIRO',_utf8mb4'PROPRIETARIO',_utf8mb4'ADMIN'))),
  CONSTRAINT `ck_usuarios_telefone` CHECK (((`telefone` is null) or regexp_like(`telefone`,_utf8mb4'^[0-9]{10,11}$')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `barbearias` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `proprietario_id` bigint NOT NULL,
  `nome` varchar(120) NOT NULL,
  `descricao` varchar(1000) DEFAULT NULL,
  `telefone` varchar(20) NOT NULL,
  `email` varchar(160) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci DEFAULT NULL,
  `endereco` varchar(160) NOT NULL,
  `numero` varchar(10) NOT NULL,
  `complemento` varchar(80) DEFAULT NULL,
  `bairro` varchar(80) NOT NULL,
  `cidade` varchar(80) NOT NULL,
  `estado` char(2) NOT NULL,
  `cep` char(8) NOT NULL,
  `imagem` varchar(255) DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ATIVA',
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `data_atualizacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_barbearias_proprietario` (`proprietario_id`),
  KEY `idx_barbearias_busca` (`status`,`cidade`,`bairro`),
  KEY `idx_barbearias_nome` (`nome`),
  CONSTRAINT `fk_barbearias_proprietario` FOREIGN KEY (`proprietario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_barbearias_cep` CHECK (regexp_like(`cep`,_utf8mb4'^[0-9]{8}$')),
  CONSTRAINT `ck_barbearias_estado` CHECK (regexp_like(`estado`,_utf8mb4'^[A-Z]{2}$',_utf8mb4'c')),
  CONSTRAINT `ck_barbearias_nome` CHECK ((char_length(trim(`nome`)) > 0)),
  CONSTRAINT `ck_barbearias_status` CHECK ((`status` in (_utf8mb4'ATIVA',_utf8mb4'INATIVA',_utf8mb4'SUSPENSA'))),
  CONSTRAINT `ck_barbearias_telefone` CHECK (regexp_like(`telefone`,_utf8mb4'^[0-9]{10,11}$'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `barbeiros` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `barbearia_id` bigint NOT NULL,
  `descricao` varchar(500) DEFAULT NULL,
  `especialidade` varchar(100) DEFAULT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `data_atualizacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_barbeiros_usuario_barbearia` (`usuario_id`,`barbearia_id`),
  UNIQUE KEY `uk_barbeiros_id_barbearia` (`id`,`barbearia_id`),
  KEY `idx_barbeiros_barbearia_ativo` (`barbearia_id`,`ativo`),
  CONSTRAINT `fk_barbeiros_barbearia` FOREIGN KEY (`barbearia_id`) REFERENCES `barbearias` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_barbeiros_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `servicos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `barbearia_id` bigint NOT NULL,
  `nome` varchar(100) NOT NULL,
  `descricao` varchar(500) DEFAULT NULL,
  `preco` decimal(10,2) NOT NULL,
  `duracao_minutos` smallint NOT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `data_atualizacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_servicos_barbearia_nome` (`barbearia_id`,`nome`),
  UNIQUE KEY `uk_servicos_id_barbearia` (`id`,`barbearia_id`),
  KEY `idx_servicos_barbearia_ativo` (`barbearia_id`,`ativo`),
  CONSTRAINT `fk_servicos_barbearia` FOREIGN KEY (`barbearia_id`) REFERENCES `barbearias` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_servicos_duracao` CHECK (((`duracao_minutos` between 10 and 240) and ((`duracao_minutos` % 5) = 0))),
  CONSTRAINT `ck_servicos_nome` CHECK ((char_length(trim(`nome`)) > 0)),
  CONSTRAINT `ck_servicos_preco` CHECK ((`preco` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `barbeiro_servicos` (
  `barbeiro_id` bigint NOT NULL,
  `servico_id` bigint NOT NULL,
  PRIMARY KEY (`barbeiro_id`,`servico_id`),
  KEY `idx_barbeiro_servicos_servico` (`servico_id`),
  CONSTRAINT `fk_barbeiro_servicos_barbeiro` FOREIGN KEY (`barbeiro_id`) REFERENCES `barbeiros` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_barbeiro_servicos_servico` FOREIGN KEY (`servico_id`) REFERENCES `servicos` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `horarios_funcionamento` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `barbearia_id` bigint NOT NULL,
  `dia_semana` tinyint NOT NULL,
  `hora_abertura` time NOT NULL,
  `hora_fechamento` time NOT NULL,
  `intervalo_inicio` time DEFAULT NULL,
  `intervalo_fim` time DEFAULT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `data_atualizacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_horarios_barbearia_dia` (`barbearia_id`,`dia_semana`),
  CONSTRAINT `fk_horarios_barbearia` FOREIGN KEY (`barbearia_id`) REFERENCES `barbearias` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `ck_horarios_dia` CHECK ((`dia_semana` between 1 and 7)),
  CONSTRAINT `ck_horarios_expediente` CHECK (((`hora_abertura` >= _utf8mb4'00:00:00') and (`hora_fechamento` <= _utf8mb4'23:59:59') and (`hora_abertura` < `hora_fechamento`))),
  CONSTRAINT `ck_horarios_intervalo` CHECK ((((`intervalo_inicio` is null) and (`intervalo_fim` is null)) or ((`intervalo_inicio` is not null) and (`intervalo_fim` is not null) and (`hora_abertura` < `intervalo_inicio`) and (`intervalo_inicio` < `intervalo_fim`) and (`intervalo_fim` < `hora_fechamento`))))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `disponibilidades` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `barbeiro_id` bigint NOT NULL,
  `data` date NOT NULL,
  `hora_inicio` time DEFAULT NULL,
  `hora_fim` time DEFAULT NULL,
  `tipo` varchar(20) NOT NULL,
  `motivo` varchar(255) DEFAULT NULL,
  `criado_por_id` bigint NOT NULL,
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_disp_criado_por` (`criado_por_id`),
  KEY `idx_disp_barbeiro_data` (`barbeiro_id`,`data`),
  CONSTRAINT `fk_disp_barbeiro` FOREIGN KEY (`barbeiro_id`) REFERENCES `barbeiros` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_disp_criado_por` FOREIGN KEY (`criado_por_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_disp_horas` CHECK ((((`tipo` = _utf8mb4'FOLGA') and (`hora_inicio` is null) and (`hora_fim` is null)) or ((`tipo` = _utf8mb4'BLOQUEIO') and (`hora_inicio` is not null) and (`hora_fim` is not null) and (`hora_inicio` < `hora_fim`)))),
  CONSTRAINT `ck_disp_tipo` CHECK ((`tipo` in (_utf8mb4'BLOQUEIO',_utf8mb4'FOLGA')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `agendamentos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cliente_id` bigint NOT NULL,
  `barbearia_id` bigint NOT NULL,
  `barbeiro_id` bigint NOT NULL,
  `servico_id` bigint NOT NULL,
  `data` date NOT NULL,
  `horario_inicio` time NOT NULL,
  `horario_fim` time NOT NULL,
  `preco_registrado` decimal(10,2) NOT NULL,
  `duracao_registrada` smallint NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'CONFIRMED',
  `observacao` varchar(500) DEFAULT NULL,
  `cancelado_por` varchar(20) DEFAULT NULL,
  `motivo_cancelamento` varchar(255) DEFAULT NULL,
  `data_cancelamento` datetime DEFAULT NULL,
  `versao` int NOT NULL DEFAULT '0',
  `slot_ocupado` tinyint GENERATED ALWAYS AS ((case when (`status` = _utf8mb4'CANCELLED') then NULL else 1 end)) STORED,
  `data_criacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `data_atualizacao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agend_slot` (`barbeiro_id`,`data`,`horario_inicio`,`slot_ocupado`),
  KEY `idx_agend_barbeiro_barbearia` (`barbeiro_id`,`barbearia_id`),
  KEY `idx_agend_servico_barbearia` (`servico_id`,`barbearia_id`),
  KEY `idx_agend_barbearia_data` (`barbearia_id`,`data`,`horario_inicio`),
  KEY `idx_agend_cliente_data` (`cliente_id`,`data`,`horario_inicio`),
  KEY `idx_agend_status` (`status`),
  CONSTRAINT `fk_agend_barbearia` FOREIGN KEY (`barbearia_id`) REFERENCES `barbearias` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_agend_barbeiro` FOREIGN KEY (`barbeiro_id`) REFERENCES `barbeiros` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_agend_barbeiro_barbearia` FOREIGN KEY (`barbeiro_id`, `barbearia_id`) REFERENCES `barbeiros` (`id`, `barbearia_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_agend_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_agend_servico` FOREIGN KEY (`servico_id`) REFERENCES `servicos` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_agend_servico_barbearia` FOREIGN KEY (`servico_id`, `barbearia_id`) REFERENCES `servicos` (`id`, `barbearia_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_agend_cancelado_por` CHECK (((`cancelado_por` is null) or (`cancelado_por` in (_utf8mb4'CLIENTE',_utf8mb4'BARBEIRO',_utf8mb4'PROPRIETARIO',_utf8mb4'ADMIN',_utf8mb4'SISTEMA')))),
  CONSTRAINT `ck_agend_cancelamento` CHECK (((`status` = _utf8mb4'CANCELLED') = ((`cancelado_por` is not null) and (`data_cancelamento` is not null)))),
  CONSTRAINT `ck_agend_duracao` CHECK ((`duracao_registrada` > 0)),
  CONSTRAINT `ck_agend_duracao_coerente` CHECK (((time_to_sec(`horario_fim`) - time_to_sec(`horario_inicio`)) = (`duracao_registrada` * 60))),
  CONSTRAINT `ck_agend_horario` CHECK ((`horario_inicio` < `horario_fim`)),
  CONSTRAINT `ck_agend_preco` CHECK ((`preco_registrado` >= 0)),
  CONSTRAINT `ck_agend_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'CONFIRMED',_utf8mb4'COMPLETED',_utf8mb4'CANCELLED',_utf8mb4'NO_SHOW')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
