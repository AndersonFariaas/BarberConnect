// Espelham as regras do backend para dar retorno imediato; quem decide continua sendo a API.
import { UFS } from './constantes';

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const vazio = (v) => v === null || v === undefined || String(v).trim() === '';

export function obrigatorio(v, mensagem = 'Campo obrigatório.') {
  return vazio(v) ? mensagem : null;
}

export function email(v) {
  if (vazio(v)) return null;
  return EMAIL.test(String(v).trim()) ? null : 'Informe um e-mail válido.';
}

export function telefone(v) {
  if (vazio(v)) return null;
  const texto = String(v);
  const digitos = texto.replace(/\D/g, '');
  return /^[0-9()\-\s+]*$/.test(texto) && digitos.length >= 10 && digitos.length <= 11
    ? null
    : 'Informe o telefone com DDD (10 ou 11 dígitos).';
}

export function senhaForte(v) {
  if (vazio(v)) return null;
  const bytes = new TextEncoder().encode(v).length;
  if (v.length < 8) return 'A senha precisa ter pelo menos 8 caracteres.';
  if (bytes > 72) return 'A senha é longa demais (máximo de 72 bytes).';
  if (!/\p{L}/u.test(v) || !/\d/.test(v)) return 'Use letras e números na senha.';
  return null;
}

export function cep(v) {
  if (vazio(v)) return null;
  return /^\d{5}-?\d{3}$/.test(String(v).trim()) ? null : 'Informe o CEP com 8 dígitos.';
}

export function uf(v) {
  if (vazio(v)) return null;
  return UFS.includes(String(v).trim().toUpperCase()) ? null : 'Selecione um estado válido.';
}

export function tamanhoMaximo(v, maximo) {
  if (vazio(v)) return null;
  return String(v).trim().length > maximo ? `Use no máximo ${maximo} caracteres.` : null;
}

export function preco(v) {
  if (vazio(v)) return null;
  const n = Number(String(v).replace(',', '.'));
  if (Number.isNaN(n) || n < 0) return 'Informe um valor maior ou igual a zero.';
  if (!/^\d{1,8}([.,]\d{1,2})?$/.test(String(v).trim())) return 'Use até duas casas decimais.';
  return null;
}

export function duracaoServico(v) {
  if (vazio(v)) return null;
  const n = Number(v);
  return Number.isInteger(n) && n >= 10 && n <= 240 && n % 5 === 0
    ? null
    : 'A duração deve ficar entre 10 e 240 minutos, em múltiplos de 5.';
}

/**
 * Aplica as regras de cada campo e devolve só os campos com erro.
 * Ex.: validar(valores, { nome: [obrigatorio, (v) => tamanhoMaximo(v, 120)] })
 */
/**
 * Aplica as regras de cada campo e devolve { campo: mensagem } só para os inválidos.
 * Cada regra recebe apenas o valor do campo (regras entre campos ficam fora daqui).
 */
export function validar(valores, regras) {
  const erros = {};
  for (const [campo, lista] of Object.entries(regras)) {
    for (const regra of lista) {
      const erro = regra(valores[campo]);
      if (erro) {
        erros[campo] = erro;
        break;
      }
    }
  }
  return erros;
}

export function caminhoInterno(destino) {
  return typeof destino === 'string' && destino.startsWith('/') && !destino.startsWith('//') && !destino.includes('\\');
}
