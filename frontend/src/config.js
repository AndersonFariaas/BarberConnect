/** Endereço da API. Em desenvolvimento, o padrão aponta para o backend local. */
export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080/api').replace(/\/+$/, '');
/** Origem do backend (as imagens enviadas são servidas fora do prefixo /api). */
export const API_ORIGEM = new URL(API_URL).origin;
