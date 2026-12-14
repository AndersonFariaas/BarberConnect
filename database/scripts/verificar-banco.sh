#!/usr/bin/env bash
# =====================================================================
# BarberConnect · Verificação do banco de dados
#
# Cria um banco TEMPORÁRIO (barberconnect_verificacao), aplica as migrations
# e os dados de demonstração, executa os testes de integridade e apaga o banco.
# O banco da aplicação (DB_NAME) nunca é tocado.
#
# Uso (na raiz do repositório):
#   database/scripts/verificar-banco.sh                 # verifica
#   database/scripts/verificar-banco.sh --gerar-schema  # verifica e regenera database/schema.sql
#
# Conexão: por padrão usa o serviço "mysql" do docker-compose.yml.
# Para um MySQL instalado na máquina, defina MYSQL_LOCAL=1 (usa o cliente
# "mysql" do PATH, em DB_HOST:DB_PORT, com o usuário root).
# A senha do root vem de MYSQL_ROOT_PASSWORD (arquivo .env).
#
# Data simulada: VERIFICAR_EM="AAAA-MM-DD HH:MM:SS" (UTC) faz cada sessão do
# MySQL enxergar esse instante como "agora" (SET TIMESTAMP). Serve para provar
# que os dados de demonstração, que usam datas relativas, são válidos em
# qualquer dia da semana.
# =====================================================================
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BANCO="barberconnect_verificacao"
BANCO_SCHEMA="barberconnect_verificacao_schema"   # usado só para testar o schema.sql gerado
GERAR_SCHEMA=false
[[ "${1:-}" == "--gerar-schema" ]] && GERAR_SCHEMA=true

if [[ -f "$RAIZ/.env" ]]; then
    set -a
    # shellcheck disable=SC1091
    source "$RAIZ/.env"
    set +a
fi
: "${MYSQL_ROOT_PASSWORD:?defina MYSQL_ROOT_PASSWORD no arquivo .env}"

INICIO_SESSAO=()
if [[ -n "${VERIFICAR_EM:-}" ]]; then
    [[ "$VERIFICAR_EM" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}\ [0-9]{2}:[0-9]{2}:[0-9]{2}$ ]] \
        || { echo "VERIFICAR_EM deve ter o formato AAAA-MM-DD HH:MM:SS (UTC)" >&2; exit 2; }
    INICIO_SESSAO=("--init-command=SET TIMESTAMP = UNIX_TIMESTAMP('$VERIFICAR_EM')")
fi

# --- acesso ao MySQL (a senha vai por variável de ambiente, nunca na linha de comando)
if [[ -n "${MYSQL_LOCAL:-}" ]]; then
    mysql_cli()     { MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -h "${DB_HOST:-127.0.0.1}" -P "${DB_PORT:-3306}" -uroot --default-character-set=utf8mb4 "${INICIO_SESSAO[@]}" "$@"; }
    mysqldump_cli() { MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -h "${DB_HOST:-127.0.0.1}" -P "${DB_PORT:-3306}" -uroot "$@"; }
else
    mysql_cli()     { docker compose -f "$RAIZ/docker-compose.yml" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 "$@"' -- "${INICIO_SESSAO[@]}" "$@"; }
    mysqldump_cli() { docker compose -f "$RAIZ/docker-compose.yml" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot "$@"' -- "$@"; }
fi

OK=0
FALHAS=0
ok()    { OK=$((OK + 1)); printf '  ✔ %s\n' "$1"; }
falha() { FALHAS=$((FALHAS + 1)); printf '  ✘ %s\n' "$1"; }
secao() { printf '\n== %s ==\n' "$1"; }

valor() { mysql_cli -N -B "$BANCO" -e "$1"; }

# espera_valor "descrição" "valor esperado" "SELECT que devolve um único valor"
espera_valor() {
    local obtido
    obtido="$(valor "$3" 2>&1)" || true
    if [[ "$obtido" == "$2" ]]; then ok "$1"; else falha "$1 (esperado: $2, obtido: $obtido)"; fi
}

# deve_falhar "descrição" "código de erro MySQL" "comando SQL"
# O comando roda numa transação desfeita ao final; se for aceito, é desfeito também.
deve_falhar() {
    local saida
    if saida="$(mysql_cli "$BANCO" -e "START TRANSACTION; $3; ROLLBACK;" 2>&1)"; then
        falha "$1 (o banco ACEITOU o comando)"
    elif grep -q "ERROR $2" <<<"$saida"; then
        ok "$1 [erro $2]"
    else
        falha "$1 (erro inesperado: $saida)"
    fi
}

# deve_aceitar "descrição" "comando SQL" (executado e desfeito)
deve_aceitar() {
    local saida
    if saida="$(mysql_cli "$BANCO" -e "START TRANSACTION; $2; ROLLBACK;" 2>&1)"; then
        ok "$1"
    else
        falha "$1 (recusado: $saida)"
    fi
}

limpar() { mysql_cli -e "DROP DATABASE IF EXISTS $BANCO; DROP DATABASE IF EXISTS $BANCO_SCHEMA" >/dev/null 2>&1 || true; }
trap limpar EXIT

# ---------------------------------------------------------------------
secao "Servidor"
VERSAO="$(mysql_cli -N -B -e "SELECT VERSION()")" || { echo "Não foi possível conectar ao MySQL."; exit 2; }
[[ "$VERSAO" == 8.4* ]] && ok "MySQL $VERSAO (linha 8.4 LTS)" || falha "MySQL $VERSAO (esperado 8.4.x)"
[[ -n "${VERIFICAR_EM:-}" ]] && printf '  • Data simulada: %s UTC (%s em São Paulo)\n' "$VERIFICAR_EM" \
    "$(mysql_cli -N -B -e "SELECT DATE_FORMAT(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '-03:00'), '%a %d/%m %H:%i')")"
FUSO="$(mysql_cli -N -B -e "SELECT @@global.time_zone")"
[[ "$FUSO" == "+00:00" ]] && ok "Fuso do servidor em UTC" || falha "Fuso do servidor: $FUSO (esperado +00:00)"

# ---------------------------------------------------------------------
secao "Migrations"
limpar
mysql_cli -e "CREATE DATABASE $BANCO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"
# (o caminho pode conter espaços: nada de "for x in $(ls ...)")
mapfile -t MIGRATIONS < <(printf '%s\n' "$RAIZ"/database/migrations/V*__*.sql | sort -V)
for arquivo in "${MIGRATIONS[@]}"; do
    if mysql_cli "$BANCO" <"$arquivo"; then ok "Aplicada: $(basename "$arquivo")"; else falha "Erro em $(basename "$arquivo")"; exit 1; fi
done

espera_valor "8 tabelas criadas" 8 \
    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()"
espera_valor "Todas as tabelas em InnoDB" 0 \
    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND engine <> 'InnoDB'"
espera_valor "Todas as tabelas em utf8mb4_0900_ai_ci" 0 \
    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_collation <> 'utf8mb4_0900_ai_ci'"
espera_valor "Chaves estrangeiras (15, incluindo 2 compostas)" 15 \
    "SELECT COUNT(*) FROM information_schema.referential_constraints WHERE constraint_schema = DATABASE()"
espera_valor "Restrições CHECK (24)" 24 \
    "SELECT COUNT(*) FROM information_schema.check_constraints WHERE constraint_schema = DATABASE()"
espera_valor "Nenhuma FK com ON DELETE SET NULL/CASCADE em histórico (agendamentos)" 0 \
    "SELECT COUNT(*) FROM information_schema.referential_constraints
      WHERE constraint_schema = DATABASE() AND table_name = 'agendamentos' AND delete_rule <> 'RESTRICT'"

if $GERAR_SCHEMA; then
    {
        echo "-- ====================================================================="
        echo "-- BarberConnect · schema.sql — RETRATO CONSOLIDADO (não edite à mão)"
        echo "-- Fonte da verdade: database/migrations/ (Flyway)."
        echo "-- Gerado por: database/scripts/verificar-banco.sh --gerar-schema"
        echo "-- Uso manual: CREATE DATABASE barberconnect CHARACTER SET utf8mb4"
        echo "--             COLLATE utf8mb4_0900_ai_ci;  e depois execute este arquivo."
        echo "-- ====================================================================="
        echo
        # Tabelas em ordem de dependência: o arquivo roda do início ao fim sem desligar as FKs.
        mysqldump_cli --no-data --compact --no-tablespaces --skip-add-drop-table "$BANCO" \
            usuarios barbearias barbeiros servicos barbeiro_servicos \
            horarios_funcionamento disponibilidades agendamentos
    } >"$RAIZ/database/schema.sql"
    ok "database/schema.sql regenerado"

    # O retrato precisa reproduzir o mesmo schema quando aplicado num banco vazio.
    mysql_cli -e "DROP DATABASE IF EXISTS $BANCO_SCHEMA;
        CREATE DATABASE $BANCO_SCHEMA CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"
    if mysql_cli "$BANCO_SCHEMA" <"$RAIZ/database/schema.sql" 2>/dev/null; then
        espera_valor "schema.sql aplicado num banco vazio reproduz o schema (tabelas/FKs/CHECKs)" "8/15/24" \
          "SELECT CONCAT(
             (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$BANCO_SCHEMA'), '/',
             (SELECT COUNT(*) FROM information_schema.referential_constraints WHERE constraint_schema = '$BANCO_SCHEMA'), '/',
             (SELECT COUNT(*) FROM information_schema.check_constraints WHERE constraint_schema = '$BANCO_SCHEMA'))"
    else
        falha "schema.sql não pôde ser aplicado num banco vazio"
    fi
    mysql_cli -e "DROP DATABASE IF EXISTS $BANCO_SCHEMA"
fi

# ---------------------------------------------------------------------
secao "Dados de demonstração"
aplicar_seeds() {
    if mysql_cli "$BANCO" <"$RAIZ/database/seeds/afterMigrate.sql"; then ok "Seeds aplicados ($1)"
    else falha "Erro ao aplicar os seeds ($1)"; exit 1; fi
}
aplicar_seeds "1ª execução"
CONTAGEM="SELECT CONCAT_WS('/', (SELECT COUNT(*) FROM usuarios), (SELECT COUNT(*) FROM barbearias),
           (SELECT COUNT(*) FROM barbeiros), (SELECT COUNT(*) FROM servicos), (SELECT COUNT(*) FROM barbeiro_servicos),
           (SELECT COUNT(*) FROM horarios_funcionamento), (SELECT COUNT(*) FROM disponibilidades),
           (SELECT COUNT(*) FROM agendamentos))"
espera_valor "Quantidades: usuarios/barbearias/barbeiros/servicos/associações/horários/bloqueios/agendamentos" \
    "11/3/5/8/11/18/3/24" "$CONTAGEM"
aplicar_seeds "2ª execução"
espera_valor "Idempotência: 2ª execução não duplica nada" "11/3/5/8/11/18/3/24" "$CONTAGEM"
espera_valor "Agendamentos em todos os 4 status usados no MVP" 4 \
    "SELECT COUNT(DISTINCT status) FROM agendamentos"
espera_valor "Snapshot: 1 atendimento com preço registrado diferente do preço atual" 1 \
    "SELECT COUNT(*) FROM agendamentos a JOIN servicos s ON s.id = a.servico_id WHERE a.preco_registrado <> s.preco"

# ---------------------------------------------------------------------
secao "Coerência dos dados de demonstração com as regras de negócio"
HOJE_SP="CAST(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '-03:00') AS DATE)"
espera_valor "Sem sobreposição de agendamentos ativos por barbeiro (RN25/RN26)" 0 \
    "SELECT COUNT(*) FROM agendamentos a JOIN agendamentos b
         ON a.barbeiro_id = b.barbeiro_id AND a.data = b.data AND a.id < b.id
      WHERE a.status <> 'CANCELLED' AND b.status <> 'CANCELLED'
        AND a.horario_inicio < b.horario_fim AND b.horario_inicio < a.horario_fim"
espera_valor "Sem sobreposição de agendamentos ativos por cliente (RN31)" 0 \
    "SELECT COUNT(*) FROM agendamentos a JOIN agendamentos b
         ON a.cliente_id = b.cliente_id AND a.data = b.data AND a.id < b.id
      WHERE a.status <> 'CANCELLED' AND b.status <> 'CANCELLED'
        AND a.horario_inicio < b.horario_fim AND b.horario_inicio < a.horario_fim"
espera_valor "Nenhum cliente em barbearias de cidades diferentes no mesmo dia" 0 \
    "SELECT COUNT(*) FROM agendamentos a JOIN agendamentos b
         ON a.cliente_id = b.cliente_id AND a.data = b.data AND a.id < b.id
       JOIN barbearias ba ON ba.id = a.barbearia_id
       JOIN barbearias bb ON bb.id = b.barbearia_id
      WHERE a.status <> 'CANCELLED' AND b.status <> 'CANCELLED' AND ba.cidade <> bb.cidade"
espera_valor "Todos dentro do expediente, em dia aberto e fora do intervalo (RN25)" 0 \
    "SELECT COUNT(*) FROM agendamentos a
       LEFT JOIN horarios_funcionamento h
         ON h.barbearia_id = a.barbearia_id AND h.dia_semana = WEEKDAY(a.data) + 1 AND h.ativo
      WHERE h.id IS NULL
         OR a.horario_inicio < h.hora_abertura OR a.horario_fim > h.hora_fechamento
         OR (h.intervalo_inicio IS NOT NULL
             AND a.horario_inicio < h.intervalo_fim AND h.intervalo_inicio < a.horario_fim)"
espera_valor "Nenhum agendamento ativo em bloqueio ou folga (RN21)" 0 \
    "SELECT COUNT(*) FROM agendamentos a JOIN disponibilidades d
         ON d.barbeiro_id = a.barbeiro_id AND d.data = a.data
      WHERE a.status <> 'CANCELLED'
        AND (d.tipo = 'FOLGA' OR (a.horario_inicio < d.hora_fim AND d.hora_inicio < a.horario_fim))"
espera_valor "Barbeiro sempre associado ao serviço agendado (RN15)" 0 \
    "SELECT COUNT(*) FROM agendamentos a LEFT JOIN barbeiro_servicos bs
         ON bs.barbeiro_id = a.barbeiro_id AND bs.servico_id = a.servico_id
      WHERE bs.barbeiro_id IS NULL"
espera_valor "Associações barbeiro-serviço sempre da mesma barbearia (RN15)" 0 \
    "SELECT COUNT(*) FROM barbeiro_servicos bs
       JOIN barbeiros b ON b.id = bs.barbeiro_id JOIN servicos s ON s.id = bs.servico_id
      WHERE b.barbearia_id <> s.barbearia_id"
espera_valor "Agendamentos feitos apenas por CLIENTE (ADR-12)" 0 \
    "SELECT COUNT(*) FROM agendamentos a JOIN usuarios u ON u.id = a.cliente_id WHERE u.role <> 'CLIENTE'"
espera_valor "COMPLETED/NO_SHOW apenas antes de hoje (RN32)" 0 \
    "SELECT COUNT(*) FROM agendamentos WHERE status IN ('COMPLETED', 'NO_SHOW') AND data >= $HOJE_SP"
espera_valor "Máximo de 5 agendamentos futuros ativos por cliente (RN31)" 0 \
    "SELECT COUNT(*) FROM (SELECT cliente_id FROM agendamentos
      WHERE status IN ('PENDING', 'CONFIRMED') AND data >= $HOJE_SP
      GROUP BY cliente_id HAVING COUNT(*) > 5) t"
espera_valor "Barbeiros são BARBEIRO ou o PROPRIETARIO da própria barbearia (RN14)" 0 \
    "SELECT COUNT(*) FROM barbeiros b JOIN usuarios u ON u.id = b.usuario_id
       JOIN barbearias ba ON ba.id = b.barbearia_id
      WHERE NOT (u.role = 'BARBEIRO' OR (u.role = 'PROPRIETARIO' AND ba.proprietario_id = u.id))"
espera_valor "Donos de barbearia têm perfil PROPRIETARIO" 0 \
    "SELECT COUNT(*) FROM barbearias b JOIN usuarios u ON u.id = b.proprietario_id WHERE u.role <> 'PROPRIETARIO'"
espera_valor "As 3 barbearias são agendáveis: horário + barbeiro ativo com serviço ativo (RN11)" 3 \
    "SELECT COUNT(*) FROM barbearias ba
      WHERE ba.status = 'ATIVA'
        AND EXISTS (SELECT 1 FROM horarios_funcionamento h WHERE h.barbearia_id = ba.id AND h.ativo)
        AND EXISTS (SELECT 1 FROM barbeiros b JOIN barbeiro_servicos bs ON bs.barbeiro_id = b.id
                      JOIN servicos s ON s.id = bs.servico_id
                     WHERE b.barbearia_id = ba.id AND b.ativo AND s.ativo)"

# ---------------------------------------------------------------------
# Atalhos para os testes de restrição
ANA="(SELECT id FROM usuarios WHERE email = 'ana.costa@barberconnect.test')"
CARLOS="(SELECT id FROM usuarios WHERE email = 'carlos.andrade@barberconnect.test')"
NAVALHA="(SELECT id FROM barbearias WHERE nome = 'Navalha de Ouro')"
BAIRRO="(SELECT id FROM barbearias WHERE nome = 'Barbearia do Bairro')"
RAFAEL="(SELECT b.id FROM barbeiros b JOIN usuarios u ON u.id = b.usuario_id WHERE u.email = 'rafael.lima@barberconnect.test')"
JOAO="(SELECT b.id FROM barbeiros b JOIN usuarios u ON u.id = b.usuario_id WHERE u.email = 'joao.pereira@barberconnect.test')"
CORTE_NAVALHA="(SELECT s.id FROM servicos s JOIN barbearias ba ON ba.id = s.barbearia_id WHERE ba.nome = 'Navalha de Ouro' AND s.nome = 'Corte masculino')"
CORTE_BAIRRO="(SELECT s.id FROM servicos s JOIN barbearias ba ON ba.id = s.barbearia_id WHERE ba.nome = 'Barbearia do Bairro' AND s.nome = 'Corte')"
HASH="'\$2b\$12\$u/UA5kYhVEWyMY9xpJJD6O3ZlJFSM1qqQc9Huo5QmT5pNfOcEhtNW'"
AGEND_COLS="cliente_id, barbearia_id, barbeiro_id, servico_id, data, horario_inicio, horario_fim, preco_registrado, duracao_registrada"

secao "Restrições — usuários"
deve_falhar "E-mail duplicado" 1062 \
    "INSERT INTO usuarios (nome, email, senha_hash, role) VALUES ('X', 'ana.costa@barberconnect.test', $HASH, 'CLIENTE')"
deve_falhar "E-mail com maiúsculas (não normalizado)" 3819 \
    "INSERT INTO usuarios (nome, email, senha_hash, role) VALUES ('X', 'Novo.Usuario@barberconnect.test', $HASH, 'CLIENTE')"
deve_aceitar "E-mail com acento é distinto do sem acento (collation as_ci)" \
    "INSERT INTO usuarios (nome, email, senha_hash, role) VALUES ('X', 'ana.cósta@barberconnect.test', $HASH, 'CLIENTE')"
deve_falhar "Perfil inexistente" 3819 \
    "INSERT INTO usuarios (nome, email, senha_hash, role) VALUES ('X', 'x1@barberconnect.test', $HASH, 'SUPERADMIN')"
deve_falhar "Telefone com máscara" 3819 \
    "INSERT INTO usuarios (nome, email, senha_hash, telefone, role) VALUES ('X', 'x2@barberconnect.test', $HASH, '(11) 99999-0000', 'CLIENTE')"
deve_falhar "Nome em branco" 3819 \
    "INSERT INTO usuarios (nome, email, senha_hash, role) VALUES ('   ', 'x3@barberconnect.test', $HASH, 'CLIENTE')"
deve_falhar "Nome acima de 120 caracteres (modo estrito)" 1406 \
    "INSERT INTO usuarios (nome, email, senha_hash, role) VALUES (REPEAT('a', 121), 'x4@barberconnect.test', $HASH, 'CLIENTE')"
# (DELETE/UPDATE não podem ter subconsulta na própria tabela — erro 1093 —, por isso filtram direto)
deve_falhar "Excluir proprietário que tem barbearia (RESTRICT)" 1451 \
    "DELETE FROM usuarios WHERE email = 'carlos.andrade@barberconnect.test'"

secao "Restrições — barbearias"
BARB_COLS="proprietario_id, nome, telefone, endereco, numero, bairro, cidade, estado, cep"
deve_falhar "UF em minúsculas" 3819 \
    "INSERT INTO barbearias ($BARB_COLS) VALUES ($CARLOS, 'Teste', '1130000009', 'Rua A', '1', 'Centro', 'São Paulo', 'sp', '01001000')"
deve_falhar "CEP com hífen" 3819 \
    "INSERT INTO barbearias ($BARB_COLS) VALUES ($CARLOS, 'Teste', '1130000009', 'Rua A', '1', 'Centro', 'São Paulo', 'SP', '01001-00')"
deve_falhar "Status inexistente" 3819 \
    "UPDATE barbearias SET status = 'APROVADA' WHERE nome = 'Navalha de Ouro'"
deve_falhar "Proprietário inexistente (FK)" 1452 \
    "INSERT INTO barbearias ($BARB_COLS) VALUES (999999, 'Teste', '1130000009', 'Rua A', '1', 'Centro', 'São Paulo', 'SP', '01001000')"

secao "Restrições — barbeiros e serviços"
deve_falhar "Mesmo usuário duas vezes na mesma barbearia" 1062 \
    "INSERT INTO barbeiros (usuario_id, barbearia_id) VALUES ((SELECT id FROM usuarios WHERE email = 'rafael.lima@barberconnect.test'), $NAVALHA)"
deve_falhar "Preço negativo" 3819 \
    "INSERT INTO servicos (barbearia_id, nome, preco, duracao_minutos) VALUES ($NAVALHA, 'Teste', -1, 30)"
deve_falhar "Duração que não é múltipla de 5" 3819 \
    "INSERT INTO servicos (barbearia_id, nome, preco, duracao_minutos) VALUES ($NAVALHA, 'Teste', 10, 32)"
deve_falhar "Duração acima de 240 minutos" 3819 \
    "INSERT INTO servicos (barbearia_id, nome, preco, duracao_minutos) VALUES ($NAVALHA, 'Teste', 10, 245)"
deve_falhar "Nome de serviço repetido na mesma barbearia" 1062 \
    "INSERT INTO servicos (barbearia_id, nome, preco, duracao_minutos) VALUES ($NAVALHA, 'Barba', 10, 30)"
deve_aceitar "Mesmo nome de serviço em outra barbearia" \
    "INSERT INTO servicos (barbearia_id, nome, preco, duracao_minutos) VALUES ($NAVALHA, 'Corte', 10, 30)"
deve_falhar "Associação barbeiro-serviço duplicada (PK composta)" 1062 \
    "INSERT INTO barbeiro_servicos (barbeiro_id, servico_id) VALUES ($RAFAEL, $CORTE_NAVALHA)"

secao "Restrições — horários e bloqueios"
deve_falhar "Abertura depois do fechamento" 3819 \
    "UPDATE horarios_funcionamento SET hora_abertura = '20:00:00' WHERE barbearia_id = $NAVALHA AND dia_semana = 1"
deve_falhar "Intervalo fora do expediente" 3819 \
    "UPDATE horarios_funcionamento SET intervalo_inicio = '08:00:00', intervalo_fim = '09:30:00' WHERE barbearia_id = $NAVALHA AND dia_semana = 1"
deve_falhar "Intervalo com só um dos horários" 3819 \
    "UPDATE horarios_funcionamento SET intervalo_fim = NULL WHERE barbearia_id = $NAVALHA AND dia_semana = 1"
deve_falhar "Dia da semana 8" 3819 \
    "INSERT INTO horarios_funcionamento (barbearia_id, dia_semana, hora_abertura, hora_fechamento) VALUES ($NAVALHA, 8, '09:00:00', '18:00:00')"
deve_falhar "Dois horários para o mesmo dia" 1062 \
    "INSERT INTO horarios_funcionamento (barbearia_id, dia_semana, hora_abertura, hora_fechamento) VALUES ($NAVALHA, 1, '09:00:00', '18:00:00')"
deve_falhar "FOLGA com horário" 3819 \
    "INSERT INTO disponibilidades (barbeiro_id, data, hora_inicio, hora_fim, tipo, criado_por_id) VALUES ($RAFAEL, '2030-01-07', '09:00:00', '10:00:00', 'FOLGA', $CARLOS)"
deve_falhar "BLOQUEIO sem horário" 3819 \
    "INSERT INTO disponibilidades (barbeiro_id, data, tipo, criado_por_id) VALUES ($RAFAEL, '2030-01-07', 'BLOQUEIO', $CARLOS)"
deve_falhar "BLOQUEIO com início depois do fim" 3819 \
    "INSERT INTO disponibilidades (barbeiro_id, data, hora_inicio, hora_fim, tipo, criado_por_id) VALUES ($RAFAEL, '2030-01-07', '11:00:00', '10:00:00', 'BLOQUEIO', $CARLOS)"

secao "Restrições — agendamentos"
deve_aceitar "Agendamento válido" \
    "INSERT INTO agendamentos ($AGEND_COLS) VALUES ($ANA, $NAVALHA, $RAFAEL, $CORTE_NAVALHA, '2030-01-07', '10:00:00', '10:40:00', 45.00, 40)"
deve_falhar "Barbeiro de OUTRA barbearia (FK composta)" 1452 \
    "INSERT INTO agendamentos ($AGEND_COLS) VALUES ($ANA, $NAVALHA, $JOAO, $CORTE_NAVALHA, '2030-01-07', '10:00:00', '10:40:00', 45.00, 40)"
deve_falhar "Serviço de OUTRA barbearia (FK composta)" 1452 \
    "INSERT INTO agendamentos ($AGEND_COLS) VALUES ($ANA, $NAVALHA, $RAFAEL, $CORTE_BAIRRO, '2030-01-07', '10:00:00', '10:30:00', 35.00, 30)"
deve_falhar "Mesmo barbeiro, data e início de um agendamento ativo (UNIQUE)" 1062 \
    "INSERT INTO agendamentos ($AGEND_COLS, status)
     SELECT $AGEND_COLS, 'CONFIRMED' FROM agendamentos WHERE status = 'CONFIRMED' ORDER BY id LIMIT 1"
deve_aceitar "Horário de um agendamento CANCELADO pode ser reservado de novo" \
    "INSERT INTO agendamentos ($AGEND_COLS, status)
     SELECT $AGEND_COLS, 'CONFIRMED' FROM agendamentos WHERE status = 'CANCELLED' ORDER BY id LIMIT 1"
deve_falhar "Fim incoerente com a duração registrada" 3819 \
    "INSERT INTO agendamentos ($AGEND_COLS) VALUES ($ANA, $NAVALHA, $RAFAEL, $CORTE_NAVALHA, '2030-01-07', '10:00:00', '10:30:00', 45.00, 40)"
deve_falhar "Fim antes do início" 3819 \
    "INSERT INTO agendamentos ($AGEND_COLS) VALUES ($ANA, $NAVALHA, $RAFAEL, $CORTE_NAVALHA, '2030-01-07', '10:40:00', '10:00:00', 45.00, 40)"
deve_falhar "Status inexistente" 3819 \
    "UPDATE agendamentos SET status = 'DONE' WHERE status = 'CONFIRMED' ORDER BY id LIMIT 1"
deve_falhar "CANCELLED sem quem cancelou/quando" 3819 \
    "UPDATE agendamentos SET status = 'CANCELLED' WHERE status = 'CONFIRMED' ORDER BY id LIMIT 1"
deve_falhar "CONFIRMED com dados de cancelamento" 3819 \
    "UPDATE agendamentos SET cancelado_por = 'CLIENTE', data_cancelamento = UTC_TIMESTAMP() WHERE status = 'CONFIRMED' ORDER BY id LIMIT 1"
deve_aceitar "Cancelamento completo (status + quem + quando)" \
    "UPDATE agendamentos SET status = 'CANCELLED', cancelado_por = 'CLIENTE', motivo_cancelamento = 'teste', data_cancelamento = UTC_TIMESTAMP() WHERE status = 'CONFIRMED' ORDER BY id LIMIT 1"
deve_falhar "Escrever na coluna gerada slot_ocupado" 3105 \
    "UPDATE agendamentos SET slot_ocupado = 1 WHERE status = 'CANCELLED' ORDER BY id LIMIT 1"
deve_falhar "Excluir serviço com histórico de agendamentos (RESTRICT)" 1451 \
    "DELETE s FROM servicos s JOIN barbearias ba ON ba.id = s.barbearia_id
      WHERE ba.nome = 'Navalha de Ouro' AND s.nome = 'Corte masculino'"
deve_falhar "Excluir cliente com agendamentos (RESTRICT)" 1451 \
    "DELETE FROM usuarios WHERE email = 'ana.costa@barberconnect.test'"

# ---------------------------------------------------------------------
printf '\nResultado: %d verificações OK, %d falha(s).\n' "$OK" "$FALHAS"
[[ "$FALHAS" -eq 0 ]]
