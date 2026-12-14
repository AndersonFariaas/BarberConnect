# Diagramas

Cada diagrama tem a **fonte** (`.mmd`, Mermaid) e a **imagem exportada** (`.svg`, com texto selecionável, abre em qualquer navegador). A fonte é a mesma que aparece embutida nos documentos, onde o GitHub e o VS Code também renderizam o diagrama.

| # | Diagrama | Imagem | Fonte | Explicado em |
|---|---|---|---|---|
| 1 | Arquitetura geral (frontend, camadas da API, banco, Flyway, uploads, Swagger) | [SVG](01-arquitetura-geral.svg) | [.mmd](01-arquitetura-geral.mmd) | [arquitetura.md §1](../arquitetura.md#1-visão-geral) |
| 2 | Sequência de autenticação (login, JWT, validação a cada requisição) | [SVG](02-sequencia-autenticacao.svg) | [.mmd](02-sequencia-autenticacao.mmd) | [arquitetura.md §7.1](../arquitetura.md#71-fluxo-de-autenticação) |
| 3 | Sequência da reserva sem condição de corrida (lock pessimista) | [SVG](03-sequencia-reserva-sem-conflito.svg) | [.mmd](03-sequencia-reserva-sem-conflito.mmd) | [arquitetura.md §8.2](../arquitetura.md#82-reserva-sem-condição-de-corrida) |
| 4 | Diagrama entidade-relacionamento (8 tabelas, com colunas e chaves) | [SVG](04-diagrama-entidade-relacionamento.svg) | [.mmd](04-diagrama-entidade-relacionamento.mmd) | [banco-de-dados.md §2](../banco-de-dados.md#2-diagrama-entidade-relacionamento) |
| 5 | Mapa de navegação por perfil | [SVG](05-mapa-de-navegacao.svg) | [.mmd](05-mapa-de-navegacao.mmd) | [casos-de-uso.md §4.1](../casos-de-uso.md#41-mapa-geral) |
| 6 | Estados do wizard de agendamento | [SVG](06-wizard-de-agendamento.svg) | [.mmd](06-wizard-de-agendamento.mmd) | [casos-de-uso.md §4.2](../casos-de-uso.md#42-wizard-de-agendamento) |
| 7 | Primeiro uso do proprietário (do cadastro à agenda aberta) | [SVG](07-primeiro-uso-do-proprietario.svg) | [.mmd](07-primeiro-uso-do-proprietario.mmd) | [casos-de-uso.md §4.3](../casos-de-uso.md#43-primeiro-uso-do-proprietário-fluxo-de-aceitação) |

O modelo lógico (tabela por tabela, com tipos, restrições e índices) está em [banco-de-dados.md §4](../banco-de-dados.md#4-modelo-lógico-tabelas).

## Como regenerar as imagens

Os SVG foram gerados na Fase 6 com o Mermaid 12.4.1 no navegador (`mermaid.render`, rótulos em texto SVG puro, sem `foreignObject`). Ao mudar um diagrama:

1. Edite o bloco `mermaid` no documento e copie o mesmo texto para o `.mmd` correspondente.
2. Gere o SVG de novo, por exemplo colando o `.mmd` no [Mermaid Live Editor](https://mermaid.live) e usando "Export SVG", ou com o `@mermaid-js/mermaid-cli` (`npx -p @mermaid-js/mermaid-cli mmdc -i arquivo.mmd -o arquivo.svg`, que baixa um Chromium na primeira execução).
