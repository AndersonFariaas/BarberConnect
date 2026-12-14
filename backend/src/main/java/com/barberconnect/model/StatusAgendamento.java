package com.barberconnect.model;

/**
 * Máquina de estados do agendamento (RN32). PENDING fica reservado para evolução futura:
 * no MVP todo agendamento válido nasce CONFIRMED (RN28).
 */
public enum StatusAgendamento {
    PENDING, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW;

    /** Status que ainda podem mudar (os demais são finais). */
    public boolean isAberto() {
        return this == PENDING || this == CONFIRMED;
    }

    /** Todos os status ocupam a agenda, exceto CANCELLED (RN30). */
    public boolean ocupaAgenda() {
        return this != CANCELLED;
    }
}
