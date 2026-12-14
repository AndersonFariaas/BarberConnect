# BarberConnect — Requisitos, Perfis e Regras de Negócio

> Fase 1 — Planejamento e Arquitetura · versão definitiva (pós-revisão crítica) · 13/12/2026
>
> Documentos relacionados: [arquitetura.md](arquitetura.md) · [banco-de-dados.md](banco-de-dados.md) · [casos-de-uso.md](casos-de-uso.md) · [planejamento.md](planejamento.md)

## 1. Análise dos requisitos

### 1.1 Visão geral

O BarberConnect conecta **clientes** a **barbearias de bairro**. O núcleo do sistema é o **motor de agenda**: calcular horários livres a partir de horário de funcionamento, bloqueios individuais e agendamentos existentes, e registrar reservas sem conflitos, mesmo sob concorrência.

Em volta do núcleo existem quatro áreas:

| Área | Usuário | Objetivo |
|---|---|---|
| Vitrine pública | Visitante / Cliente | Encontrar barbearias, ver serviços, preços, profissionais e horários livres |
| Área do cliente | CLIENTE | Agendar, acompanhar, reagendar e cancelar atendimentos |
| Área do barbeiro | BARBEIRO | Ver a própria agenda, bloquear horários e atualizar o status dos atendimentos |
| Área do proprietário | PROPRIETARIO | Administrar barbearia, barbeiros, serviços, preços, horários e agenda geral |
| Administração global | ADMIN | Moderar usuários e barbearias e consultar indicadores gerais |

### 1.2 Requisitos funcionais

**Conta e autenticação**

| ID | Requisito | Perfis |
|---|---|---|
| RF01 | Cadastro público de conta com nome, e-mail, telefone, senha, declaração de maioridade e aceite dos termos | Visitante |
| RF02 | Escolha do tipo de conta no cadastro público: CLIENTE ou PROPRIETARIO (nunca BARBEIRO ou ADMIN) | Visitante |
| RF03 | Login por e-mail e senha, que devolve um token JWT | Todos |
| RF04 | Consulta dos dados do usuário autenticado (`/api/auth/me`) | Todos autenticados |
| RF05 | Edição do próprio perfil (nome e telefone) | Todos autenticados |
| RF06 | Troca da própria senha, obrigatória no primeiro acesso quando a senha for provisória | Todos autenticados |
| RF07 | Logout: o frontend descarta o token | Todos autenticados |

**Vitrine pública**

| ID | Requisito | Perfis |
|---|---|---|
| RF08 | Página inicial com apresentação, busca, destaques, "como funciona", benefícios, chamadas para cadastro e rodapé institucional | Visitante |
| RF09 | Pesquisa de barbearias ativas por nome, com filtros por cidade, bairro e serviço, paginada | Visitante |
| RF10 | Página da barbearia: dados, endereço completo, serviços com preço e duração, profissionais e horários de funcionamento | Visitante |
| RF11 | Consulta de horários livres de um barbeiro para um serviço numa data | Visitante |
| RF12 | Páginas de Termos de Uso e Política de Privacidade (links do rodapé e do cadastro) | Visitante |

**Agendamento**

| ID | Requisito | Perfis |
|---|---|---|
| RF13 | Agendamento guiado: barbeiro → serviço (preço e duração) → data → horário → revisão → confirmação | CLIENTE |
| RF14 | Listagem dos próprios agendamentos: futuros e histórico, com status | CLIENTE |
| RF15 | Reagendamento: troca de data/horário mantendo barbeiro e serviço | CLIENTE, PROPRIETARIO |
| RF16 | Cancelamento de agendamento conforme prazos e regras | CLIENTE, BARBEIRO, PROPRIETARIO, ADMIN |
| RF17 | Atualização do status de um atendimento para COMPLETED ou NO_SHOW | BARBEIRO, PROPRIETARIO |

**Barbeiro**

| ID | Requisito | Perfis |
|---|---|---|
| RF18 | Agenda do dia e da semana com clientes, serviços e linha do tempo (livre / ocupado / bloqueado / intervalo) | BARBEIRO |
| RF19 | Gerenciamento de bloqueios (faixa de horário) e folgas (dia inteiro) | BARBEIRO, PROPRIETARIO |
| RF20 | Consulta dos serviços que está autorizado a executar | BARBEIRO |
| RF21 | Edição do próprio perfil profissional (descrição e especialidade) | BARBEIRO |

**Proprietário**

| ID | Requisito | Perfis |
|---|---|---|
| RF22 | CRUD das próprias barbearias, com upload da imagem de apresentação | PROPRIETARIO |
| RF23 | CRUD de barbeiros da barbearia, incluindo vincular a si mesmo como barbeiro | PROPRIETARIO |
| RF24 | CRUD de serviços: nome, descrição, preço e duração | PROPRIETARIO |
| RF25 | Associação barbeiro ↔ serviços | PROPRIETARIO |
| RF26 | Configuração do horário de funcionamento semanal, com um intervalo opcional por dia | PROPRIETARIO |
| RF27 | Agenda geral da barbearia, com filtros por data, barbeiro e status, e gestão dos agendamentos | PROPRIETARIO |

**Administrador**

| ID | Requisito | Perfis |
|---|---|---|
| RF28 | CRUD de usuários: criar, listar, consultar, editar e desativar | ADMIN |
| RF29 | Listagem de todas as barbearias, edição de dados administrativos, suspensão e reativação | ADMIN |
| RF30 | Gestão de acessos: ativar/desativar usuários e definir senha provisória | ADMIN |

**Dashboards (somente dados reais do banco)**

| ID | Requisito | Perfis |
|---|---|---|
| RF31 | Dashboard do cliente: saudação, próximo atendimento, quantidade de futuros, histórico e atalhos | CLIENTE |
| RF32 | Dashboard do barbeiro: atendimentos do dia, próximos horários, concluídos e bloqueados | BARBEIRO |
| RF33 | Dashboard do proprietário: total de barbeiros e serviços, agendamentos do dia, futuros, concluídos e cancelamentos | PROPRIETARIO |
| RF34 | Estatísticas gerais: usuários por perfil, barbearias por status e agendamentos por status | ADMIN |

### 1.3 Requisitos não funcionais

| ID | Categoria | Requisito |
|---|---|---|
| RNF01 | Segurança | JWT, BCrypt, RBAC no backend, verificação de propriedade (anti-IDOR), validação de entradas, CORS restrito e segredos em variáveis de ambiente |
| RNF02 | Integridade | Transações ACID, FKs, UNIQUE, CHECK e migrations versionadas (Flyway) |
| RNF03 | Concorrência | Dois clientes nunca obtêm o mesmo horário do mesmo barbeiro (comprovado por teste automatizado) |
| RNF04 | Fuso horário | Regras e apresentação em `America/Sao_Paulo` |
| RNF05 | Desempenho | Endpoints principais com p95 < 500 ms com a massa de demonstração; listas paginadas (máx. 50 itens por página); sem consultas N+1 nas listagens |
| RNF06 | Responsividade | Layout mobile-first de 360 px a 1440 px ou mais (smartphone, tablet, notebook e desktop) |
| RNF07 | Acessibilidade | WCAG 2.1 AA: contraste ≥ 4,5:1 em texto, navegação por teclado, foco visível, rótulos e mensagens de erro associadas aos campos |
| RNF08 | Usabilidade | Agendamento em no máximo 5 etapas, com estados de carregamento, vazio e erro em todas as telas |
| RNF09 | Manutenibilidade | Camadas bem separadas, DTOs na fronteira da API e cobertura ≥ 80% (linhas) nos services do backend |
| RNF10 | Portabilidade | Configuração por variáveis de ambiente e `docker-compose.yml` para o ambiente local |
| RNF11 | LGPD | Minimização de dados, finalidade explícita, aceite registrado e nenhum dado pessoal em logs, URLs ou tokens |
| RNF12 | Compatibilidade | Duas últimas versões de Chrome, Firefox, Edge e Safari |

### 1.4 Fora do escopo desta versão (decisões conscientes)

| Item | Motivo | Evolução prevista |
|---|---|---|
| Pagamentos online | Proibido pelo enunciado | Integração com gateway |
| Notificações por e-mail, SMS ou WhatsApp | Não exigido; a confirmação ocorre na interface | Serviço de notificações |
| Recuperação de senha por e-mail | Exige infraestrutura de e-mail | No MVP, o ADMIN define uma senha provisória |
| Avaliações e notas | O enunciado proíbe inventar avaliações | Avaliações somente de atendimentos COMPLETED |
| Agendamento de balcão (cliente sem conta) | Exige `cliente_id` opcional e outro fluxo | Agendamento manual pelo proprietário |
| Jornada semanal individual do barbeiro | No MVP, o barbeiro atende no horário da barbearia, menos bloqueios e folgas | Tabela `jornadas_barbeiro` |
| Feriados e fechamentos da barbearia | Contornável com folgas dos barbeiros | Tabela `fechamentos_barbearia` |
| Múltiplos fusos horários do Brasil | O enunciado fixa `America/Sao_Paulo` | Coluna `fuso_horario` em `barbearias` |
| Vários proprietários (sócios) por barbearia | Simplicidade do vínculo | Tabela `barbearia_proprietarios` |
| Anonimização de conta (direito ao esquecimento) | O histórico depende do vínculo; no MVP há apenas desativação | Rotina de anonimização |
| "Sem preferência de barbeiro" no agendamento | Exige agregar a disponibilidade de vários barbeiros | Busca de horário em qualquer barbeiro |

---

## 2. Perfis e permissões

### 2.1 Perfis

| Perfil | Como é criado | Observação |
|---|---|---|
| CLIENTE | Cadastro público ou pelo ADMIN | Único perfil que cria agendamentos |
| PROPRIETARIO | Cadastro público ou pelo ADMIN | Pode ter várias barbearias e também atender como barbeiro nas próprias barbearias |
| BARBEIRO | Somente pelo PROPRIETARIO, ao cadastrar um barbeiro | Recebe senha provisória e troca no primeiro acesso; pertence a exatamente uma barbearia |
| ADMIN | Bootstrap por variáveis de ambiente (`ADMIN_EMAIL` e `ADMIN_PASSWORD`) ou por outro ADMIN | Nunca pelo cadastro público |

Cada usuário tem **um único perfil**. O papel não é alterado pela API no MVP, porque uma troca de papel deixaria vínculos inconsistentes.

### 2.2 Matriz de permissões

Legenda: **T** = todos os registros · **P** = somente os próprios · **B** = somente da(s) própria(s) barbearia(s) · **A** = somente os ativos (públicos) · **—** = sem acesso

| Recurso / Operação | Visitante | CLIENTE | BARBEIRO | PROPRIETARIO | ADMIN |
|---|---|---|---|---|---|
| Barbearias — listar/consultar | A | A | A | A + P (inclusive inativas) | T |
| Barbearias — criar | — | — | — | ✔ | — |
| Barbearias — editar | — | — | — | P | T (dados administrativos) |
| Barbearias — desativar/reativar | — | — | — | P (não reverte SUSPENSA) | T (suspender/reativar) |
| Barbeiros — listar/consultar | A | A | A + P | B (inclusive inativos) | T |
| Barbeiros — criar/editar/desativar | — | — | Editar P (descrição e especialidade) | B | — |
| Serviços — listar/consultar | A | A | A | B (inclusive inativos) | T |
| Serviços — criar/editar/desativar | — | — | — | B | — |
| Associação barbeiro ↔ serviço | — | — | Consultar P | B | — |
| Horário de funcionamento — consultar | A | A | A | B | T |
| Horário de funcionamento — criar/editar | — | — | — | B | — |
| Horários livres — consultar | ✔ | ✔ | ✔ | ✔ | ✔ |
| Bloqueios/folgas — consultar/criar/remover | — | — | P | B | — |
| Agendamentos — criar | — | P | — | — | — |
| Agendamentos — listar/consultar | — | P | P (os seus atendimentos) | B | T |
| Agendamentos — reagendar | — | P (dentro do prazo) | — | B | — |
| Agendamentos — cancelar | — | P (dentro do prazo) | P (até o início) | B (até o início) | T |
| Agendamentos — COMPLETED/NO_SHOW | — | — | P | B | — |
| Usuários — CRUD | — | — | — | — | T |
| Próprio perfil e senha | — | P | P | P | P |
| Dashboard | — | P | P | B | Estatísticas gerais |

**Dados de clientes visíveis a terceiros (LGPD):** barbeiros e proprietários veem apenas **nome e telefone** dos clientes que têm agendamento com eles ou na barbearia. O e-mail do cliente não é exposto.

---

## 3. Regras de negócio

### 3.1 Contas

- **RN01** — O e-mail é único. É normalizado (trim + minúsculas) antes de salvar e comparar.
- **RN02** — A senha tem de 8 a 72 caracteres, com pelo menos uma letra e um número. O limite de 72 existe porque o BCrypt ignora bytes além de 72.
- **RN03** — O cadastro público aceita apenas os perfis CLIENTE e PROPRIETARIO. Qualquer outro valor resulta em 400.
- **RN04** — No cadastro público são obrigatórios a declaração de maioridade (18+) e o aceite dos Termos e da Política de Privacidade. O sistema grava `termos_aceitos_em`; a data de nascimento não é coletada (minimização).
- **RN05** — Um usuário inativo não autentica. Tokens já emitidos deixam de valer na requisição seguinte, porque o backend confere `ativo` a cada requisição.
- **RN06** — Senhas provisórias (barbeiro criado pelo proprietário e senha redefinida pelo ADMIN) ativam `deve_alterar_senha`. Até a troca, o frontend permite apenas a tela de alteração de senha, e o backend recusa as demais operações com 403. Como essas contas não passaram pelo cadastro público, quem ainda não tem `termos_aceitos_em` precisa aceitar os Termos e a Política de Privacidade na própria troca: sem o aceite, a API recusa a troca (400, campo `aceiteTermos`); com ele, grava a data do aceite *(incluído na Fase 5)*.
- **RN07** — O ADMIN não pode desativar a si mesmo nem o último ADMIN ativo.
- **RN08** — Mensagem de login sempre genérica ("E-mail ou senha inválidos"). Após 5 falhas para o mesmo e-mail e IP em 15 minutos, o login responde 429.

### 3.2 Barbearias

- **RN09** — Uma barbearia tem um único proprietário e status `ATIVA`, `INATIVA` ou `SUSPENSA`.
  - O proprietário alterna entre `ATIVA` e `INATIVA` (o DELETE equivale a `INATIVA`).
  - Somente o ADMIN suspende (`SUSPENSA`) e retira a suspensão; o proprietário não pode reverter uma suspensão.
- **RN10** — Somente barbearias `ATIVA` aparecem na vitrine e aceitam agendamentos.
- **RN11** — Uma barbearia ativa só é **agendável** se tiver pelo menos um dia de funcionamento ativo e pelo menos um barbeiro ativo associado a um serviço ativo. Caso contrário, a página mostra "Agendamento indisponível no momento" e o botão de agendar fica desabilitado, com o motivo exibido.
- **RN12** — "Estabelecimentos em destaque" na página inicial são até 6 barbearias agendáveis, ordenadas da mais recente para a mais antiga. Não há notas nem avaliações inventadas.
- **RN13** — Endereço: UF com 2 letras maiúsculas e CEP com 8 dígitos, ambos validados.

### 3.3 Barbeiros e serviços

- **RN14** — Um barbeiro pertence a uma barbearia. Um usuário BARBEIRO tem exatamente um perfil de barbeiro. Um PROPRIETARIO pode ter perfil de barbeiro **somente nas próprias barbearias** ("eu também atendo").
- **RN15** — Um barbeiro só executa serviços associados a ele e da mesma barbearia. A associação é única por par barbeiro/serviço.
- **RN16** — Serviço: preço ≥ R$ 0,00 (DECIMAL(10,2)) e duração entre 10 e 240 minutos, em múltiplos de 5. O nome é único dentro da barbearia.
- **RN17** — Desativar um barbeiro com perfil BARBEIRO também desativa o login dele; reativar restaura o acesso. Quando o barbeiro é o próprio proprietário, apenas o perfil de barbeiro é desativado.
- **RN18** — O proprietário edita os dados profissionais do barbeiro (descrição, especialidade, serviços e ativo). Os dados pessoais (nome, telefone e senha) são editados apenas pelo próprio barbeiro.

### 3.4 Horários de funcionamento e bloqueios

- **RN19** — Há um registro por dia da semana (1 = segunda … 7 = domingo, padrão ISO). Regras: abertura < fechamento e, se houver intervalo, abertura < início do intervalo < fim do intervalo < fechamento. Expedientes que atravessam a meia-noite não são suportados.
- **RN20** — Uma alteração de horário de funcionamento que deixe agendamentos futuros ativos fora do novo expediente é recusada com 409, informando a quantidade de agendamentos afetados.
- **RN21** — O barbeiro está disponível durante todo o expediente da barbearia, exceto em:
  - **BLOQUEIO**: faixa de horário numa data (ex.: 14:00–15:30);
  - **FOLGA**: dia inteiro.
- **RN22** — Bloqueios e folgas:
  - não podem estar no passado;
  - não podem sobrepor agendamentos ativos (409, com a lista de conflitos; o usuário deve cancelar antes);
  - podem ser criados para um intervalo de até 31 dias (`dataFim` opcional), gerando um registro por dia.
- **RN23** — O barbeiro gerencia apenas os próprios bloqueios. O proprietário gerencia os de qualquer barbeiro da sua barbearia. O sistema registra quem criou cada bloqueio.

### 3.5 Agendamentos

- **RN24** — **Grade de horários:** os inícios possíveis ocorrem a cada 15 minutos a partir da abertura (`app.agenda.passo-minutos`, padrão 15).
- **RN25** — Um horário `[início, início + duração)` é válido somente se:
  1. a data não está no passado e está dentro do horizonte de 60 dias (`app.agenda.horizonte-dias`);
  2. para hoje, o início é ≥ agora + 30 minutos (`app.agenda.antecedencia-minima-minutos`);
  3. a barbearia está `ATIVA` e funciona nesse dia da semana;
  4. o intervalo cabe inteiro no expediente e não cruza o intervalo de almoço;
  5. o barbeiro está ativo, pertence à barbearia e não tem FOLGA nesse dia;
  6. não há sobreposição com BLOQUEIO do barbeiro;
  7. não há sobreposição com agendamentos do barbeiro em status diferente de CANCELLED;
  8. o serviço está ativo, pertence à mesma barbearia e está associado ao barbeiro.
- **RN26** — **Sobreposição:** dois intervalos A e B se sobrepõem quando `A.início < B.fim` e `B.início < A.fim`. Intervalos encostados (um termina às 10:00 e outro começa às 10:00) não conflitam.
- **RN27** — **Revalidação na confirmação:** todas as condições da RN25 são verificadas outra vez dentro da transação de gravação, com bloqueio pessimista da linha do barbeiro (ver [arquitetura.md §8](arquitetura.md#8-motor-de-agenda-e-concorrência)).
- **RN28** — **Confirmação automática:** um agendamento válido nasce `CONFIRMED`. `PENDING` fica reservado para evolução futura (aprovação manual).
- **RN29** — **Snapshot:** `preco_registrado` e `duracao_registrada` são copiados do serviço no momento da reserva. Mudanças posteriores no serviço não afetam agendamentos existentes, e o reagendamento mantém o snapshot.
- **RN30** — **Status que ocupam a agenda:** todos, exceto CANCELLED.
- **RN31** — O cliente não pode ter dois agendamentos ativos sobrepostos (em qualquer barbearia) e pode ter no máximo 5 agendamentos futuros ativos (`app.agenda.max-futuros-por-cliente`).
- **RN32** — **Máquina de estados:**

  | De → Para | Quem | Condição |
  |---|---|---|
  | (novo) → CONFIRMED | CLIENTE | RN25 satisfeita |
  | PENDING → CONFIRMED | PROPRIETARIO | Evolução futura |
  | PENDING/CONFIRMED → CANCELLED | CLIENTE | Até 2 h antes do início (`app.agenda.prazo-cancelamento-horas`) |
  | PENDING/CONFIRMED → CANCELLED | BARBEIRO (o seu), PROPRIETARIO (da barbearia) | Antes do início; motivo obrigatório |
  | PENDING/CONFIRMED → CANCELLED | ADMIN / SISTEMA | A qualquer momento (moderação), com motivo |
  | CONFIRMED → COMPLETED | BARBEIRO (o seu), PROPRIETARIO | Somente após o horário de início |
  | CONFIRMED → NO_SHOW | BARBEIRO (o seu), PROPRIETARIO | Somente após o horário de início |
  | COMPLETED / CANCELLED / NO_SHOW → qualquer outro | — | Estados finais (transição recusada com 409) |

- **RN33** — Todo cancelamento registra `cancelado_por` (CLIENTE, BARBEIRO, PROPRIETARIO, ADMIN ou SISTEMA), `motivo_cancelamento` e `data_cancelamento`. O horário volta a ficar livre imediatamente, respeitando a antecedência mínima e o horizonte.
- **RN34** — **Reagendamento:** muda apenas data e horário, com o mesmo barbeiro e serviço; aplica as mesmas regras da criação (ignorando o próprio agendamento na checagem de conflito) e o prazo da RN32. Trocar de barbeiro ou de serviço exige cancelar e agendar de novo.
- **RN35** — Uma atualização concorrente do mesmo agendamento (ex.: cliente cancela enquanto o barbeiro conclui) é detectada por versionamento otimista e responde 409.

### 3.6 Desativações e seus efeitos (exclusão lógica)

Os quatro CRUDs usam **exclusão lógica** (DELETE desativa) de forma consistente, e o mesmo formulário de edição permite reativar.

| Ação | Efeito sobre agendamentos futuros ativos |
|---|---|
| Proprietário desativa serviço | Permitido. Agendamentos existentes são mantidos (snapshot); o serviço deixa de aceitar novas reservas |
| Proprietário desativa barbeiro | **Recusado (409)** se houver agendamentos futuros ativos; o sistema informa a quantidade |
| Proprietário inativa barbearia | **Recusado (409)** se houver agendamentos futuros ativos |
| ADMIN suspende barbearia | Permitido. Futuros são cancelados com `cancelado_por = SISTEMA` e motivo "Estabelecimento suspenso" |
| ADMIN desativa CLIENTE ou BARBEIRO | Permitido. Futuros do usuário são cancelados com `cancelado_por = SISTEMA` |
| ADMIN desativa PROPRIETARIO | **Recusado (409)** enquanto ele tiver barbearias ATIVA; é preciso suspendê-las antes |

### 3.7 Tempo e fuso

- **RN36** — Datas e horários de negócio (`data`, `horario_inicio`, `hora_abertura`, …) são armazenados como **hora local de parede** de `America/Sao_Paulo`. "Agora" é obtido de um `Clock` configurado nesse fuso e injetável nos testes.
- **RN37** — Carimbos de auditoria (`data_criacao`, `data_atualizacao`, `data_cancelamento`) são armazenados em UTC e convertidos para `America/Sao_Paulo` na apresentação.
- **RN38** — O servidor é a fonte da verdade sobre o tempo. O relógio do dispositivo do cliente nunca decide a validade de um horário.
