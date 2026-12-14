# BarberConnect — Roteiro de aceitação (Fase 5 · Integração)

> Executado em 14/12/2026, das 08h30 às 09h20 (horário de Brasília), contra a aplicação real: React (Vite, porta 5173) → API Spring Boot no perfil `dev` (porta 8080) → MySQL 8.4 no Docker. Nenhuma parte da API foi simulada.
>
> Cada passo foi feito na interface, como um usuário faria, e conferido no banco com consultas SQL. Os prints estão em [`docs/aceitacao/`](aceitacao/). Os testes de permissão e de concorrência usaram `curl` com tokens reais, porque a interface não deixa montar essas requisições (e o backend não pode depender disso).

## 1. Contas usadas

Todas são contas **de desenvolvimento**, com domínio `.test`, que só existem no banco local. Nenhuma credencial real foi usada.

| Conta | Perfil | Origem |
|---|---|---|
| `renata.teixeira@barberconnect.test` | PROPRIETARIO | Criada no passo 1 |
| `tiago.mendes@barberconnect.test` | BARBEIRO | Criado pela proprietária no passo 3 |
| `felipe.araujo@barberconnect.test` | CLIENTE | Criado no passo 6 |
| `bruna.lopes@barberconnect.test` | BARBEIRO | Criada para conferir a correção do aceite dos termos (§4) |
| `ana.costa`, `bruno.martins`, `camila.ferreira`, `daniel.rocha`, `marina.souza`, `admin` `@barberconnect.test` | vários | Dados de demonstração do perfil `dev` |

As contas criadas no roteiro usam a mesma senha das contas de demonstração ([README](../README.md#dados-de-demonstração)). Os dois barbeiros entraram pela primeira vez com a senha provisória `Provisoria2026`, definida pela proprietária, e a trocaram em seguida.

## 2. Os 16 passos do enunciado

| # | Passo | O que foi feito na interface | Conferência no banco | Print |
|---|---|---|---|---|
| 1 | Proprietário cria uma conta | Renata se cadastra em `/cadastro?perfil=proprietario`, com declaração de maioridade e aceite dos termos | `usuarios.id = 12`, `role = PROPRIETARIO`, senha em BCrypt (`$2a$12$`), `termos_aceitos_em` preenchido | [01](aceitacao/01-proprietaria-cria-conta.jpg) |
| 2 | Proprietário cadastra uma barbearia | "Barbearia Navalha Fina", Cambuí, Campinas/SP | `barbearias.id = 4`, `status = ATIVA`, CEP gravado só com dígitos | [02](aceitacao/02-proprietaria-cadastra-barbearia.jpg) |
| 3 | Proprietário cadastra um barbeiro | Tiago Mendes, especialidade "Degradê e barba", com senha provisória | `barbeiros.id = 6`; `usuarios.id = 13`, `role = BARBEIRO`, `deve_alterar_senha = 1` | [03](aceitacao/03-proprietaria-cadastra-barbeiro.jpg) |
| 4 | Proprietário cadastra serviços | "Corte social" (R$ 45,00, 45 min) e "Barba completa" (R$ 35,50, 30 min); Tiago autorizado nos dois. Horários: seg.–sex. 09h–19h com intervalo 12h–13h, sáb. 09h–14h, domingo fechado | `servicos` 9 e 10 com `preco` 45.00 e 35.50; `barbeiro_servicos` (6, 9) e (6, 10); horários gravados sem deslocamento de fuso | [04](aceitacao/04-proprietaria-cadastra-servicos.jpg), [04b](aceitacao/04b-proprietaria-define-horarios.jpg) |
| 5 | Barbeiro recebe sua agenda | Tiago entra com a senha provisória e é levado à troca obrigatória; enquanto isso, a API recusa o resto com 403 `SENHA_PROVISORIA`. Depois da troca, a agenda mostra 09–12 livre, 12–13 intervalo e 13–19 livre | `deve_alterar_senha = 0` depois da troca | [05](aceitacao/05-barbeiro-recebe-agenda.jpg) |
| 6 | Cliente cria uma conta | Felipe se cadastra em `/cadastro` | `usuarios.id = 14`, `role = CLIENTE`, telefone só com dígitos, `termos_aceitos_em` preenchido | [06](aceitacao/06-cliente-cria-conta.jpg) |
| 7 | Cliente pesquisa a barbearia | Busca "Navalha" + Campinas → `?nome=Navalha&cidade=Campinas`, "1 barbearia encontrada", com serviços, preços, equipe e horários na página da barbearia | — (leitura) | [07](aceitacao/07-cliente-pesquisa-barbearia.jpg) |
| 8 | Cliente seleciona profissional | Etapa 1 do agendamento: Tiago Mendes | — | [08](aceitacao/08-cliente-seleciona-profissional.jpg) |
| 9 | Cliente escolhe serviço | Etapa 2: Corte social (só aparecem os serviços autorizados para Tiago) | — | [09](aceitacao/09-cliente-escolhe-servico.jpg) |
| 10 | Cliente seleciona horário disponível | Etapa 3: dias passados e domingos desabilitados; em 16/12, horários de 15 em 15 min, de 09:00 a 11:15 e de 13:00 a 18:15 (o corte de 45 min precisa caber antes do intervalo e do fechamento). Escolhe 10:00 | — | [10](aceitacao/10-cliente-seleciona-horario.jpg) |
| 11 | Cliente confirma o agendamento | Etapa 4: revisão com observação → "Agendamento confirmado", com o aviso do prazo de 2 h para mudanças | — | [11](aceitacao/11-cliente-confirma-agendamento.jpg) |
| 12 | Sistema registra a reserva no MySQL | — | `agendamentos.id = 34`: cliente 14, barbearia 4, barbeiro 6, serviço 9, 16/12/2026 10:00–10:45, `preco_registrado = 45.00`, `duracao_registrada = 45`, `status = CONFIRMED`, `slot_ocupado = 1` | (consulta SQL) |
| 13 | Barbeiro visualiza o atendimento | Tiago entra por `/login?redirect=/barbeiro/agenda` (o destino é respeitado); em 16/12 aparece "10:00–10:45 · Felipe Araújo · Corte social · telefone · Confirmado" | — | [13](aceitacao/13-barbeiro-visualiza-atendimento.jpg) |
| 14 | Cliente consulta seu agendamento | "Meus agendamentos" → Próximos: data, horário, serviço, valor, barbearia, barbeiro, endereço e observação | — | [14](aceitacao/14-cliente-consulta-agendamento.jpg) |
| 15 | Cliente cancela a reserva | "Cancelar" → motivo opcional "Imprevisto no trabalho" → o item vai para o Histórico como "Cancelado pelo cliente em 14/12/2026, 09:03" | `id = 34`: `status = CANCELLED`, `cancelado_por = CLIENTE`, motivo e `data_cancelamento` gravados, `slot_ocupado = NULL` (libera a trava de unicidade) | [15](aceitacao/15-cliente-cancela-reserva.jpg) |
| 16 | Horário volta a ficar disponível, respeitando as regras | Novo agendamento para Tiago / Corte social em 16/12: 09:30 a 10:15 voltam à lista (antes estavam ocultos por colidir com 10:00–10:45). As regras de tempo continuam valendo (§3.3) | — | [16](aceitacao/16-horario-volta-a-ficar-disponivel.jpg) |

**Resultado: 16 de 16 passos aprovados.**

## 3. Testes complementares de integração

### 3.1 Conflitos e concorrência

| Caso | Como | Resultado |
|---|---|---|
| C1 · Bloqueio sobre atendimento marcado | Tiago tenta bloquear 16/12 09:30–10:30, com o agendamento das 10:00 ativo | 409; a tela lista "qua. 16/12 · 10:00–10:45 · Felipe Araújo"; nenhuma linha em `disponibilidades` ([print](aceitacao/c1-bloqueio-sobre-atendimento-recusado.jpg)) |
| C2 · Horário tomado durante a revisão | Felipe para na revisão das 11:00; enquanto isso, Bruno reserva o mesmo horário pela API (201) e Felipe confirma | 409 `OCUPADO`; aviso "Este horário acabou de ser reservado. Escolha outro."; o assistente volta à escolha de horário com a lista atualizada, sem 11:00; no banco, só a reserva de Bruno ([print](aceitacao/c2-horario-tomado-durante-a-revisao.jpg)) |
| C2b · Cinco reservas simultâneas | 5 clientes enviam ao mesmo tempo (`xargs -P 5`) a reserva de 16/12 14:00 | 1 × 201 e 4 × 409 `OCUPADO`; 1 linha no banco |

### 3.2 Cancelamento por perfil

| Quem | Onde | Regra conferida |
|---|---|---|
| Cliente | Meus agendamentos | Motivo opcional; até 2 h antes |
| Barbeiro | Minha agenda | Sem motivo, a tela recusa ("Informe o motivo."); com motivo, cancela |
| Proprietária | Agenda da barbearia | Motivo obrigatório; pode cancelar até o início |

A agenda da proprietária mostra os três cancelamentos, cada um com quem cancelou, quando e o motivo ([print](aceitacao/c3-agenda-proprietaria-cancelamentos.jpg)).

### 3.3 Regras de tempo (API, às 09:04 de 14/12)

| Caso | Esperado | Obtido |
|---|---|---|
| Horários de hoje | primeiro horário ≥ agora + 30 min | primeiro: 09:45 ✔ |
| Reservar hoje às 09:15 | 422 | 422 `ANTECEDENCIA_MINIMA` ✔ |
| Reservar em data passada | 422 | 422 `DATA_PASSADA` ✔ |
| Reservar além de 60 dias | 422 | 422 `FORA_DO_HORIZONTE` ✔ |
| Reservar num domingo | 422 | 422 `DIA_FECHADO` ✔ |
| Reservar hoje às 10:30 | 201 | 201 ✔ |
| Cliente cancela essa reserva (menos de 2 h antes) | 422 | 422 `PRAZO_EXPIRADO` ✔ |
| Proprietária cancela sem motivo | 400 | 400 ✔ |
| Proprietária cancela com motivo | 200 | 200, `cancelado_por = PROPRIETARIO` ✔ |
| 10:30 de hoje volta à lista | sim | sim ✔ |

### 3.4 Permissões (API com tokens reais)

21 de 21 casos com o status esperado. Depois, o banco foi conferido: nenhum serviço "X" criado, nenhuma conta "invasor", barbearia 4 e barbeiro 6 inalterados.

| Caso | Esperado | Obtido |
|---|---|---|
| Anônimo lista agendamentos | 401 | 401 |
| Token adulterado | 401 | 401 |
| Cliente lista usuários / vê estatísticas da plataforma | 403 | 403 / 403 |
| Cliente cancela ou detalha agendamento de outro cliente (IDOR) | 403 ou 404 | 403 / 403 |
| Cliente cria serviço | 403 | 403 |
| Barbeiro cria serviço / edita a barbearia / agenda como cliente | 403 | 403 / 403 / 403 |
| Barbeiro conclui atendimento de outro barbeiro | 403 ou 404 | 403 |
| Proprietária de outra barbearia edita a barbearia, cria serviço, desativa barbeiro ou lê bloqueios (IDOR) | 403 ou 404 | 403 nos quatro |
| Proprietária suspende a própria barbearia (só ADMIN) / lista usuários | 403 | 403 / 403 |
| Proprietária lê bloqueios do próprio barbeiro | 200 | 200 |
| Admin lista usuários / vê estatísticas | 200 | 200 / 200 |
| Cadastro público pedindo perfil ADMIN | 400 | 400 |

Na interface, o cliente que abre `/proprietario/servicos` vai para "Acesso negado".

### 3.5 Sessão e autenticação

| Caso | Resultado |
|---|---|
| Token adulterado no navegador | Na próxima chamada à API (401), a sessão é limpa e a tela vai para `/login?expirada=1&redirect=/cliente/agendamentos` com "Sua sessão expirou. Entre novamente para continuar." |
| Senha errada | "E-mail ou senha inválidos."; nenhum token gravado |
| Limite de tentativas | 5 × 401 e, na sexta tentativa, 429; a tela mostra "Muitas tentativas em pouco tempo. Tente de novo em 15 min." (texto corrigido, §4) |
| Senha provisória | Só `/auth/me` e a troca de senha respondem; o resto dá 403 `SENHA_PROVISORIA` |

### 3.6 Persistência

A API e o contêiner do MySQL foram reiniciados (o volume de dados foi mantido). Contagens e uma assinatura MD5 de todos os agendamentos (id, status, motivo), tiradas antes e depois, ficaram **idênticas**: 14 usuários, 4 barbearias, 6 barbeiros, 10 serviços, 24 horários, 30 agendamentos, 8 cancelados. Depois do reinício, o cliente entrou e viu o próprio histórico. Um token emitido antes do reinício continuou válido, porque o segredo do JWT vem do `.env` e não é gerado a cada subida.

### 3.7 Build de produção

`npm run build` + `vite preview` na porta 5173: rotas profundas respondem 200 (fallback da SPA); login, redirecionamento e histórico funcionam contra a API; nenhum erro no console.

## 4. Problemas encontrados e corrigidos

| Problema | Correção | Teste |
|---|---|---|
| **LGPD:** contas criadas por terceiros (barbeiro pelo proprietário, usuário pelo admin, admin inicial) nunca registravam o aceite dos Termos e da Política de Privacidade (`termos_aceitos_em` ficava nulo) | No primeiro acesso, junto com a troca da senha provisória, a conta precisa aceitar os termos: a tela mostra a caixa de aceite, a **API recusa a troca sem o aceite** (400, campo `aceiteTermos`) e grava `termos_aceitos_em`. `/auth/me` passou a informar `termosAceitos` | `AuthIT.contaCriadaPorTerceiroAceitaOsTermosNoPrimeiroAcesso`, `FluxoAceitacaoIT`, `Perfil.test.jsx`; conferido na tela, por `curl` (que não consegue pular o aceite) e no banco ([print](aceitacao/c4-primeiro-acesso-aceite-dos-termos.jpg)) |
| A mensagem do limite de login repetia a orientação: "…Aguarde alguns minutos e tente novamente. Tente de novo em 15 min." | Com o cabeçalho `Retry-After`, a mensagem fica "Muitas tentativas em pouco tempo. Tente de novo em 15 min."; sem ele, vale o texto da API | `api.test.js` agora usa o corpo real da API (o teste antigo usava um corpo vazio e por isso não pegou a repetição) |
| O bloqueio recusado por conflito mostrava dois alertas com a mesma informação (o genérico, em vermelho, e a lista, em amarelo) | Um único alerta de erro, com a lista dos atendimentos e a orientação | `Proprietario.test.jsx` confere que há só um alerta |

## 5. Observações avaliadas e mantidas

- **Contas anteriores à correção:** o administrador e os barbeiros dos dados de demonstração, e o Tiago (criado neste roteiro antes da correção), continuam sem aceite registrado. Na próxima troca de senha, a tela e a API vão pedir o aceite. Em produção não há dados de demonstração, e o administrador inicial nasce com senha provisória, então aceita os termos no primeiro acesso.
- **Login mantém a senha digitada depois de um erro:** é o comportamento comum dos navegadores, o campo é do tipo `password` e nada vai para a URL. Mantido.
- **Usuário logado que abre o link de login de outro perfil** (ex.: barbeiro em `/login?redirect=/cliente/...`) vai para "Acesso negado". É o esperado: a sessão já existe e a página pedida não é do perfil dele.

## 6. Estado do banco de desenvolvimento

O roteiro deixou no banco local as contas da §1, a Barbearia Navalha Fina (id 4) com dois serviços e dois barbeiros, e os agendamentos 34 a 37, todos cancelados. Nada disso existe fora do perfil `dev`. Para voltar ao estado inicial, recrie o volume do MySQL (comando no README, seção do banco de dados).
