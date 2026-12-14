import axios from 'axios';
import { API_URL } from '../config';
import { tokenAtual } from './sessao';

/** Erro de API já traduzido para a interface: mensagem em português e erros por campo. */
export class ErroApi extends Error {
  constructor({ status, mensagem, campos = {}, codigo = null, dados = null }) {
    super(mensagem);
    this.name = 'ErroApi';
    this.status = status;
    this.mensagem = mensagem;
    this.campos = campos;
    this.codigo = codigo;
    this.dados = dados;
  }
}

const MENSAGENS_PADRAO = {
  0: 'Não foi possível falar com o servidor. Verifique sua conexão e tente novamente.',
  400: 'Confira os dados informados.',
  401: 'Sua sessão expirou. Entre novamente.',
  403: 'Você não tem permissão para realizar esta operação.',
  404: 'Não encontramos o que você procurava.',
  409: 'A operação entrou em conflito com o estado atual. Atualize a página e tente de novo.',
  413: 'O arquivo é grande demais.',
  422: 'A operação não é permitida pelas regras do sistema.',
  429: 'Muitas tentativas. Aguarde um pouco e tente novamente.',
  500: 'Ocorreu um erro inesperado. Tente novamente em instantes.',
};

/** Converte o ProblemDetail (RFC 9457) do backend em ErroApi. */
export function normalizarErro(erro) {
  if (erro instanceof ErroApi) return erro;
  const resposta = erro?.response;
  if (!resposta) {
    return new ErroApi({ status: 0, mensagem: MENSAGENS_PADRAO[0] });
  }
  const corpo = resposta.data && typeof resposta.data === 'object' ? resposta.data : {};
  const campos = {};
  for (const item of Array.isArray(corpo.campos) ? corpo.campos : []) {
    if (item?.campo && !campos[item.campo]) campos[item.campo] = item.mensagem;
  }
  const status = resposta.status;
  let mensagem = corpo.detail || MENSAGENS_PADRAO[status] || MENSAGENS_PADRAO[500];
  if (status >= 500) mensagem = MENSAGENS_PADRAO[500]; // nunca exibe detalhes internos
  if (status === 429) {
    // O texto da API diz "aguarde alguns minutos"; com o Retry-After dá para dizer quanto.
    const espera = Number(resposta.headers?.['retry-after']);
    if (espera > 0) mensagem = `Muitas tentativas em pouco tempo. Tente de novo em ${Math.ceil(espera / 60)} min.`;
  }
  return new ErroApi({ status, mensagem, campos, codigo: corpo.codigo ?? null, dados: corpo });
}

// Avisos para o AuthContext (que conhece o roteador): sessão expirada e senha provisória.
const ouvintes = new Set();
export function ouvirEventosDaApi(funcao) {
  ouvintes.add(funcao);
  return () => ouvintes.delete(funcao);
}
function avisar(evento) {
  ouvintes.forEach((funcao) => funcao(evento));
}

export const api = axios.create({ baseURL: API_URL, timeout: 20000 });

api.interceptors.request.use((config) => {
  const token = tokenAtual();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (resposta) => resposta,
  (erro) => {
    const normalizado = normalizarErro(erro);
    const enviouToken = Boolean(erro?.config?.headers?.Authorization);
    if (normalizado.status === 401 && enviouToken) avisar('sessao-expirada');
    if (normalizado.status === 403 && normalizado.codigo === 'SENHA_PROVISORIA') avisar('senha-provisoria');
    return Promise.reject(normalizado);
  },
);

/** Atalhos que já devolvem o corpo da resposta. */
export const http = {
  get: (url, params) => api.get(url, { params: limpar(params) }).then((r) => r.data),
  post: (url, corpo) => api.post(url, corpo).then((r) => r.data),
  put: (url, corpo) => api.put(url, corpo).then((r) => r.data),
  patch: (url, corpo) => api.patch(url, corpo).then((r) => r.data),
  delete: (url) => api.delete(url).then((r) => r.data),
};

/** Remove filtros vazios para não enviar "?cidade=" à API. */
function limpar(params) {
  if (!params) return undefined;
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''));
}
