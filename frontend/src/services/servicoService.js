import { http } from './api';

export const servicoService = {
  listar: (barbeariaId, { barbeiroId, incluirInativos } = {}) =>
    http.get('/servicos', { barbeariaId, barbeiroId, incluirInativos: incluirInativos || undefined }),
  criar: (dados) => http.post('/servicos', dados),
  atualizar: (id, dados) => http.put(`/servicos/${id}`, dados),
  desativar: (id) => http.delete(`/servicos/${id}`),
};
