import { http } from './api';

export const barbeiroService = {
  listar: (barbeariaId, incluirInativos = false) =>
    http.get('/barbeiros', { barbeariaId, incluirInativos: incluirInativos || undefined }),
  detalhar: (id) => http.get(`/barbeiros/${id}`),
  criar: (dados) => http.post('/barbeiros', dados),
  atualizar: (id, dados) => http.put(`/barbeiros/${id}`, dados),
  desativar: (id) => http.delete(`/barbeiros/${id}`),
};
