// Datas da agenda chegam como "AAAA-MM-DD" e horas como "HH:mm" (hora local da barbearia).
// As funções abaixo nunca passam essas datas por new Date("AAAA-MM-DD"), que as interpretaria
// em UTC e poderia mostrar o dia anterior.

const FUSO = 'America/Sao_Paulo';
const moedaFmt = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export function moeda(valor) {
  if (valor === null || valor === undefined || valor === '') return '';
  return moedaFmt.format(Number(valor));
}

function partes(iso) {
  const [ano, mes, dia] = iso.split('-').map(Number);
  return { ano, mes, dia };
}

function utc(iso) {
  const { ano, mes, dia } = partes(iso);
  return new Date(Date.UTC(ano, mes - 1, dia));
}

export function data(iso) {
  if (!iso) return '';
  const { ano, mes, dia } = partes(iso);
  return `${String(dia).padStart(2, '0')}/${String(mes).padStart(2, '0')}/${ano}`;
}

/** "terça-feira, 16 de dezembro" */
export function dataPorExtenso(iso, opcoes = {}) {
  if (!iso) return '';
  return new Intl.DateTimeFormat('pt-BR', {
    weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC', ...opcoes,
  }).format(utc(iso));
}

/** "ter., 16/12" */
export function dataCurta(iso) {
  if (!iso) return '';
  const semana = new Intl.DateTimeFormat('pt-BR', { weekday: 'short', timeZone: 'UTC' }).format(utc(iso));
  return `${semana} ${data(iso).slice(0, 5)}`;
}

/** "dezembro de 2026" a partir de "2026-12" */
export function mesPorExtenso(mesIso) {
  const [ano, mes] = mesIso.split('-').map(Number);
  return new Intl.DateTimeFormat('pt-BR', { month: 'long', year: 'numeric', timeZone: 'UTC' })
    .format(new Date(Date.UTC(ano, mes - 1, 1)));
}

/** Carimbo de data e hora (ISO com fuso) mostrado no horário de Brasília. */
export function dataHora(instante) {
  if (!instante) return '';
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', timeZone: FUSO,
  }).format(new Date(instante));
}

/** Data (sem hora) de um instante UTC da API, no fuso da plataforma. */
export function dataDoInstante(instante) {
  if (!instante) return '';
  return new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', timeZone: FUSO }).format(new Date(instante));
}

export function hora(valor) {
  return valor ? valor.slice(0, 5) : '';
}

export function duracao(minutos) {
  if (!minutos && minutos !== 0) return '';
  const h = Math.floor(minutos / 60);
  const m = minutos % 60;
  if (!h) return `${m} min`;
  return m ? `${h} h ${m} min` : `${h} h`;
}

export function telefone(valor) {
  const d = (valor || '').replace(/\D/g, '');
  if (d.length === 11) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`;
  if (d.length === 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`;
  return valor || '';
}

export function cep(valor) {
  const d = (valor || '').replace(/\D/g, '');
  return d.length === 8 ? `${d.slice(0, 5)}-${d.slice(5)}` : valor || '';
}

export function primeiroNome(nome) {
  return (nome || '').trim().split(/\s+/)[0] || '';
}

// ---- datas de calendário (strings AAAA-MM-DD) ----

/** Hoje no fuso da barbearia (America/Sao_Paulo), independente do fuso do computador. */
export function hoje(agora = new Date()) {
  return new Intl.DateTimeFormat('en-CA', { timeZone: FUSO }).format(agora);
}

export function somarDias(iso, dias) {
  const d = utc(iso);
  d.setUTCDate(d.getUTCDate() + dias);
  return d.toISOString().slice(0, 10);
}

export function mesDe(iso) {
  return iso.slice(0, 7);
}

export function somarMeses(mesIso, meses) {
  const [ano, mes] = mesIso.split('-').map(Number);
  const d = new Date(Date.UTC(ano, mes - 1 + meses, 1));
  return d.toISOString().slice(0, 7);
}

/** 0 = domingo … 6 = sábado */
export function diaDaSemana(iso) {
  return utc(iso).getUTCDay();
}

export function diasDoMes(mesIso) {
  const [ano, mes] = mesIso.split('-').map(Number);
  const total = new Date(Date.UTC(ano, mes, 0)).getUTCDate();
  return Array.from({ length: total }, (_, i) => `${mesIso}-${String(i + 1).padStart(2, '0')}`);
}
