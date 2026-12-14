-- BarberConnect · V2 · Revogação das sessões na troca de senha (Fase 6, ADR-23)
--
-- Momento (UTC, precisão de segundos, igual à do campo iat do JWT) da última troca de senha feita pelo
-- usuário ou da última senha provisória definida pelo administrador. Tokens emitidos antes disso deixam
-- de valer. NULL: a senha nunca foi trocada, e todo token ainda dentro da validade é aceito.

ALTER TABLE usuarios
    ADD COLUMN senha_alterada_em DATETIME NULL AFTER deve_alterar_senha;
