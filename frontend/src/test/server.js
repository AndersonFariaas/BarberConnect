import { setupServer } from 'msw/node';

/** API simulada apenas nos testes (MSW). Cada teste registra os handlers de que precisa. */
export const API = 'http://localhost:8080/api';
export const server = setupServer();
