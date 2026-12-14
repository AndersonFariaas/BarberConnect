import {
  data, dataCurta, dataDoInstante, dataHora, dataPorExtenso, diaDaSemana, diasDoMes, duracao, hoje, hora, mesDe,
  mesPorExtenso, moeda, primeiroNome, somarDias, somarMeses, telefone, cep,
} from './formatadores';

const semEspacoEspecial = (texto) => texto.replace(/\s/g, ' ');

describe('formatadores', () => {
  it('moeda em reais', () => {
    expect(semEspacoEspecial(moeda(55))).toBe('R$ 55,00');
    expect(semEspacoEspecial(moeda('1234.5'))).toBe('R$ 1.234,50');
  });

  it('datas sem deslocamento de fuso', () => {
    expect(data('2030-01-08')).toBe('08/01/2030');
    expect(dataPorExtenso('2030-01-08')).toBe('terça-feira, 8 de janeiro');
    expect(dataCurta('2030-01-08')).toMatch(/^ter\.? 08\/01$/);
    expect(mesPorExtenso('2030-01')).toBe('janeiro de 2030');
  });

  it('instantes UTC da API são mostrados no fuso de São Paulo', () => {
    // 02:00 UTC de 08/01 ainda é 07/01 em São Paulo (UTC-3)
    expect(dataDoInstante('2030-01-08T02:00:00Z')).toBe('07/01/2030');
    expect(dataHora('2030-01-08T13:30:00Z')).toBe('08/01/2030, 10:30');
  });

  it('hora, duração, telefone, cep, primeiro nome', () => {
    expect(hora('09:05:00')).toBe('09:05');
    expect(duracao(45)).toBe('45 min');
    expect(duracao(60)).toBe('1 h');
    expect(duracao(90)).toBe('1 h 30 min');
    expect(telefone('11987654321')).toBe('(11) 98765-4321');
    expect(telefone('1133334444')).toBe('(11) 3333-4444');
    expect(cep('01001000')).toBe('01001-000');
    expect(primeiroNome('Ana Beatriz Costa')).toBe('Ana');
  });

  it('aritmética de calendário atravessa meses e anos', () => {
    expect(somarDias('2030-01-31', 1)).toBe('2030-02-01');
    expect(somarDias('2030-01-01', -1)).toBe('2029-12-31');
    expect(somarMeses('2030-12', 1)).toBe('2031-01');
    expect(mesDe('2030-01-08')).toBe('2030-01');
    expect(diaDaSemana('2030-01-06')).toBe(0); // domingo
    expect(diasDoMes('2028-02')).toHaveLength(29); // bissexto
  });

  it('hoje usa o fuso de São Paulo', () => {
    // 01:00 UTC de 08/01 = 22:00 de 07/01 em São Paulo
    expect(hoje(new Date('2030-01-08T01:00:00Z'))).toBe('2030-01-07');
  });
});
