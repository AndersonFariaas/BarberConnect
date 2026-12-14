import { http } from './api';

export const horarioService = {
  listar: (barbeariaId) => http.get('/horarios-funcionamento', { barbeariaId }),
  criar: (dados) => http.post('/horarios-funcionamento', dados),
  atualizar: (id, dados) => http.put(`/horarios-funcionamento/${id}`, dados),
};
