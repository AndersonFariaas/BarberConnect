# BarberConnect — Casos de Uso e Fluxos de Navegação

> Fase 1 — Planejamento e Arquitetura · versão definitiva (pós-revisão crítica) · 13/12/2026

## 1. Atores

| Ator | Descrição |
|---|---|
| Visitante | Pessoa sem login. Explora barbearias e horários livres |
| Cliente (CLIENTE) | Maior de 18 anos com conta. Agenda e gerencia os próprios atendimentos |
| Barbeiro (BARBEIRO) | Profissional cadastrado pelo proprietário. Gerencia a própria agenda |
| Proprietário (PROPRIETARIO) | Dono de uma ou mais barbearias. Pode também atender como barbeiro |
| Administrador (ADMIN) | Gestor global da plataforma |
| Sistema | Ações automáticas, como cancelar agendamentos de uma barbearia suspensa |

## 2. Lista de casos de uso

| ID | Caso de uso | Ator principal | Requisitos |
|---|---|---|---|
| UC01 | Criar conta | Visitante | RF01, RF02, RN01–RN04 |
| UC02 | Fazer login | Todos | RF03, RN05, RN08 |
| UC03 | Alterar senha (inclusive a provisória) | Todos | RF06, RN06 |
| UC04 | Editar perfil | Todos | RF05 |
| UC05 | Pesquisar barbearias | Visitante | RF09 |
| UC06 | Consultar barbearia | Visitante | RF10, RN11 |
| UC07 | **Realizar agendamento** | Cliente | RF11, RF13, RN24–RN31 |
| UC08 | Consultar meus agendamentos | Cliente | RF14 |
| UC09 | Reagendar | Cliente, Proprietário | RF15, RN34 |
| UC10 | **Cancelar agendamento** | Cliente, Barbeiro, Proprietário, Admin | RF16, RN32, RN33 |
| UC11 | Consultar agenda | Barbeiro, Proprietário | RF18, RF27 |
| UC12 | **Atualizar status do atendimento** | Barbeiro, Proprietário | RF17, RN32 |
| UC13 | **Gerenciar bloqueios e folgas** | Barbeiro, Proprietário | RF19, RN21–RN23 |
| UC14 | Gerenciar barbearia (CRUD + imagem) | Proprietário | RF22, RN09–RN13 |
| UC15 | **Gerenciar barbeiros (CRUD)** | Proprietário | RF23, RF25, RN14–RN18 |
| UC16 | Gerenciar serviços (CRUD) | Proprietário | RF24, RN16 |
| UC17 | Configurar horário de funcionamento | Proprietário | RF26, RN19, RN20 |
| UC18 | Gerenciar usuários (CRUD) | Admin | RF28, RF30, RN07 |
| UC19 | **Moderar barbearias** | Admin | RF29, RN09, seção 3.6 |
| UC20 | Consultar dashboards e estatísticas | Todos os perfis logados | RF31–RF34 |

## 3. Casos de uso detalhados

### UC07 — Realizar agendamento

- **Ator:** Cliente (o visitante pode percorrer o fluxo; o login é exigido na confirmação).
- **Pré-condições:** barbearia ATIVA e agendável (RN11).
- **Pós-condição:** agendamento CONFIRMED gravado com snapshot de preço e duração, visível na agenda do barbeiro e da barbearia.

**Fluxo principal**

1. O cliente abre a barbearia e aciona **Agendar**.
2. O sistema lista os barbeiros ativos. O cliente escolhe um.
3. O sistema lista os serviços que esse barbeiro executa, com **preço e duração**. O cliente escolhe um.
4. O sistema exibe o calendário com os dias disponíveis no mês (`/disponibilidade/dias`). O cliente escolhe uma data.
5. O sistema lista os horários livres (`/disponibilidade`). O cliente escolhe um.
6. O sistema mostra o resumo (barbearia, barbeiro, serviço, preço, data, início e fim) e um campo de observação opcional.
7. O cliente confirma.
8. O sistema revalida tudo na transação com lock (RN27) e grava o agendamento como CONFIRMED.
9. O sistema exibe a tela de sucesso com o resumo e os atalhos "Ver meus agendamentos" e "Voltar ao início".

**Fluxos alternativos**

- **A1 — Não logado no passo 7:** a seleção é guardada em `sessionStorage`, e o sistema leva ao login/cadastro com `redirect`. Depois de autenticado, o cliente volta ao passo 6 com a seleção intacta.
- **A2 — Logado com outro perfil:** a mensagem informa que apenas contas de cliente fazem agendamentos.
- **A3 — Horário tomado entre os passos 5 e 7 (409):** a mensagem diz "Este horário acabou de ser reservado"; o sistema volta ao passo 5 com a lista atualizada.
- **A4 — Regra violada (422):** por exemplo, o cliente já tem um agendamento sobreposto ou atingiu o limite de futuros. A mensagem explica e indica a ação.
- **A5 — Nenhum horário no dia:** o estado vazio sugere outra data.

### UC10 — Cancelar agendamento

1. O ator abre o agendamento (lista ou agenda) e aciona **Cancelar**.
2. O sistema abre `ConfirmDialog` com o resumo e o campo motivo (obrigatório para barbeiro, proprietário e admin).
3. O ator confirma; o sistema valida a permissão, o estado atual e o prazo (RN32).
4. O sistema grava CANCELLED, `cancelado_por`, `motivo_cancelamento` e `data_cancelamento`; o horário volta a ficar livre.
5. A lista é atualizada e um toast de sucesso aparece.

**Alternativos:** prazo expirado (422) → a mensagem informa o prazo e sugere contato com a barbearia (telefone exibido); estado final (409); modificação concorrente (409) → a lista é recarregada.

### UC12 — Atualizar status do atendimento

1. O barbeiro vê a agenda do dia; atendimentos cujo início já passou exibem **Concluir** e **Não compareceu**.
2. O barbeiro aciona uma das ações e confirma.
3. O sistema valida: é o barbeiro do atendimento (ou o dono da barbearia), o status atual é CONFIRMED e o horário de início já passou.
4. O sistema grava COMPLETED ou NO_SHOW, e os indicadores do dashboard são atualizados.

### UC13 — Gerenciar bloqueios e folgas

1. O barbeiro abre **Disponibilidade** e vê o calendário com bloqueios e folgas.
2. Aciona **Novo bloqueio**, escolhe o tipo (faixa de horário ou dia inteiro), a data (e, opcionalmente, uma data final até 31 dias depois), o horário (no caso de BLOQUEIO) e o motivo.
3. O sistema valida que a data é futura, o horário é coerente e não há sobreposição com agendamentos ativos (lock do barbeiro).
4. O sistema grava os registros e atualiza o calendário.

**Alternativo:** conflito (409) → o sistema lista os agendamentos conflitantes com um atalho para cancelá-los.

### UC15 — Gerenciar barbeiros

1. O proprietário abre **Barbeiros**, que mostra a tabela com ativos e inativos (filtro).
2. **Criar:** escolhe "Novo barbeiro" (nome, e-mail, telefone, senha provisória, especialidade, descrição e serviços) ou "Eu também atendo" (vincula o próprio usuário).
3. O sistema cria o usuário BARBEIRO com `deve_alterar_senha = true` e o perfil associado aos serviços (mesma barbearia).
4. O proprietário informa a senha provisória ao barbeiro por fora do sistema (não há e-mail no MVP). No primeiro login, o barbeiro é obrigado a trocá-la e a aceitar os Termos de Uso e a Política de Privacidade.
5. **Editar:** altera especialidade, descrição, serviços e situação.
6. **Excluir:** `ConfirmDialog` → desativação. Se houver agendamentos futuros, o sistema responde 409 com a quantidade e um link para a agenda filtrada.

### UC19 — Moderar barbearias

1. O admin abre **Barbearias**, que lista todas com filtro por status.
2. Aciona **Suspender**, informa o motivo e confirma (o diálogo mostra quantos agendamentos futuros serão cancelados).
3. O sistema, numa única transação, muda o status para SUSPENSA e cancela os futuros com `cancelado_por = SISTEMA`.
4. A barbearia some da vitrine; o proprietário vê o aviso "Suspensa pela administração" e não consegue reativá-la.
5. **Reativar** (somente o admin): o status volta para ATIVA.

## 4. Fluxos de navegação

### 4.1 Mapa geral

```mermaid
flowchart TD
    H["/ (Home)"] --> B["/barbearias<br/>pesquisa + filtros"]
    H --> L["/login"]
    H --> R["/cadastro"]
    H --> RP["/cadastro?perfil=proprietario<br/>(Cadastre sua barbearia)"]
    B --> D["/barbearias/:id<br/>detalhes"]
    D --> W["/barbearias/:id/agendar<br/>wizard"]
    W -- "confirmar sem login" --> L
    L -- "redirect seguro" --> W
    W -- "sucesso" --> CA["/cliente/agendamentos"]
    L --> RED{"perfil?"}
    R --> RED
    RP --> RED
    RED -- "deveAlterarSenha" --> AS["/alterar-senha"]
    RED -- CLIENTE --> C["/cliente"]
    RED -- BARBEIRO --> BB["/barbeiro"]
    RED -- PROPRIETARIO --> P["/proprietario"]
    RED -- ADMIN --> A["/admin"]
    P -- "sem barbearia" --> PB["/proprietario/barbearias<br/>(cadastre a primeira)"]
```

### 4.2 Wizard de agendamento

```mermaid
stateDiagram-v2
    [*] --> Barbeiro
    Barbeiro --> Servico: escolhe barbeiro
    Servico --> Data: escolhe serviço (vê preço/duração)
    Data --> Horario: escolhe data disponível
    Horario --> Revisao: escolhe horário
    Revisao --> Login: não autenticado
    Login --> Revisao: autenticado (seleção restaurada)
    Revisao --> Sucesso: 201 CONFIRMED
    Revisao --> Horario: 409 horário tomado
    Revisao --> Revisao: 422 regra (mensagem)
    Sucesso --> [*]
    Servico --> Barbeiro: voltar
    Data --> Servico: voltar
    Horario --> Data: voltar
```

### 4.3 Primeiro uso do proprietário (fluxo de aceitação)

```mermaid
flowchart LR
    A["Cadastro como<br/>proprietário"] --> B["Cadastra<br/>barbearia"] --> C["Define horário<br/>de funcionamento"] --> D["Cadastra<br/>serviços"] --> E["Cadastra barbeiros<br/>e associa serviços"] --> F["Barbearia<br/>agendável ✔"]
```

O dashboard do proprietário mostra um **checklist de configuração** (horários, serviços, barbeiros) até a barbearia se tornar agendável. Isso evita uma barbearia publicada sem possibilidade de agendamento.

### 4.4 Menus por perfil

| Perfil | Itens do menu lateral |
|---|---|
| CLIENTE | Início · Meus agendamentos · Buscar barbearias · Meu perfil |
| BARBEIRO | Início · Minha agenda · Disponibilidade · Meu perfil |
| PROPRIETARIO | Início · Agenda · Barbeiros · Serviços · Horários · Bloqueios · Minhas barbearias · Meu perfil (seletor de barbearia no topo quando houver mais de uma) |
| ADMIN | Início (estatísticas) · Usuários · Barbearias · Meu perfil |
