import { http } from './api';

export const dashboardService = {
  cliente: () => http.get('/dashboard/cliente'),
  barbeiro: (data) => http.get('/dashboard/barbeiro', { data }),
  proprietario: (barbeariaId) => http.get('/dashboard/proprietario', { barbeariaId }),
};

export const adminService = {
  estatisticas: () => http.get('/admin/estatisticas'),
  barbearias: (filtros) => http.get('/admin/barbearias', filtros),
};
