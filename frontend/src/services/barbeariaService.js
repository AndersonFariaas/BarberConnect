import { api, http } from './api';

export const barbeariaService = {
  pesquisar: (filtros) => http.get('/barbearias', filtros),
  destaques: () => http.get('/barbearias/destaques'),
  filtros: () => http.get('/barbearias/filtros'),
  minhas: () => http.get('/barbearias/minhas'),
  detalhar: (id) => http.get(`/barbearias/${id}`),
  criar: (dados) => http.post('/barbearias', dados),
  atualizar: (id, dados) => http.put(`/barbearias/${id}`, dados),
  inativar: (id) => http.delete(`/barbearias/${id}`),
  alterarStatus: (id, status, motivo) => http.patch(`/barbearias/${id}/status`, { status, motivo }),
  enviarImagem: (id, arquivo) => {
    const formulario = new FormData();
    formulario.append('arquivo', arquivo);
    return api.post(`/barbearias/${id}/imagem`, formulario).then((r) => r.data);
  },
};
