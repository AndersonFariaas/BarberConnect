import { http } from './api';

export const agendamentoService = {
  listar: (filtros) => http.get('/agendamentos', filtros),
  detalhar: (id) => http.get(`/agendamentos/${id}`),
  criar: (dados) => http.post('/agendamentos', dados),
  reagendar: (id, data, horarioInicio) => http.put(`/agendamentos/${id}`, { data, horarioInicio }),
  cancelar: (id, motivo) => http.patch(`/agendamentos/${id}/cancelar`, motivo ? { motivo } : {}),
  atualizarStatus: (id, status) => http.patch(`/agendamentos/${id}/status`, { status }),
};
