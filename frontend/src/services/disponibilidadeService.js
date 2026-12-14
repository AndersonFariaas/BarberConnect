import { http } from './api';

export const disponibilidadeService = {
  horariosLivres: (barbeiroId, servicoId, data) => http.get('/disponibilidade', { barbeiroId, servicoId, data }),
  diasDisponiveis: (barbeiroId, servicoId, mes) => http.get('/disponibilidade/dias', { barbeiroId, servicoId, mes }),
  agendaDoDia: (barbeiroId, data) => http.get('/disponibilidade/agenda-dia', { barbeiroId, data }),
  listarBloqueios: (barbeiroId, dataInicio, dataFim) =>
    http.get('/disponibilidade/bloqueios', { barbeiroId, dataInicio, dataFim }),
  criarBloqueios: (dados) => http.post('/disponibilidade/bloqueios', dados),
  removerBloqueio: (id) => http.delete(`/disponibilidade/bloqueios/${id}`),
};
