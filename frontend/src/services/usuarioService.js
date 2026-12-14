import { http } from './api';

export const usuarioService = {
  listar: (filtros) => http.get('/usuarios', filtros),
  detalhar: (id) => http.get(`/usuarios/${id}`),
  criar: (dados) => http.post('/usuarios', dados),
  atualizar: (id, dados) => http.put(`/usuarios/${id}`, dados),
  desativar: (id) => http.delete(`/usuarios/${id}`),
  definirSenhaProvisoria: (id, senhaProvisoria) => http.patch(`/usuarios/${id}/senha-provisoria`, { senhaProvisoria }),
  atualizarPerfil: (dados) => http.put('/usuarios/me', dados),
};
