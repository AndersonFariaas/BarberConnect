import {
  caminhoInterno, cep, duracaoServico, email, obrigatorio, preco, senhaForte, tamanhoMaximo, telefone, uf, validar,
} from './validadores';

describe('validadores', () => {
  it('obrigatorio recusa vazio e espaços', () => {
    expect(obrigatorio('')).toBe('Campo obrigatório.');
    expect(obrigatorio('   ')).toBe('Campo obrigatório.');
    expect(obrigatorio(null)).toBe('Campo obrigatório.');
    expect(obrigatorio('x')).toBeNull();
  });

  it('email', () => {
    expect(email('ana@exemplo.test')).toBeNull();
    expect(email('ana@')).toMatch(/e-mail válido/);
    expect(email('')).toBeNull(); // vazio é tratado por "obrigatorio"
  });

  it('telefone aceita 10 ou 11 dígitos com máscara', () => {
    expect(telefone('(11) 98765-4321')).toBeNull();
    expect(telefone('1133334444')).toBeNull();
    expect(telefone('12345')).toMatch(/DDD/);
    expect(telefone('11 9abc-4321')).toMatch(/DDD/);
  });

  it('senhaForte exige 8+ caracteres, letras e números e no máximo 72 bytes', () => {
    expect(senhaForte('abc12345')).toBeNull();
    expect(senhaForte('abc123')).toMatch(/8 caracteres/);
    expect(senhaForte('abcdefgh')).toMatch(/letras e números/);
    expect(senhaForte('12345678')).toMatch(/letras e números/);
    expect(senhaForte(`a1${'é'.repeat(36)}`)).toMatch(/72 bytes/);
  });

  it('cep, uf, tamanho máximo', () => {
    expect(cep('01001-000')).toBeNull();
    expect(cep('01001000')).toBeNull();
    expect(cep('0100')).toMatch(/8 dígitos/);
    expect(uf('sp')).toBeNull();
    expect(uf('XX')).toMatch(/estado/);
    expect(tamanhoMaximo('abcd', 3)).toMatch(/3 caracteres/);
    expect(tamanhoMaximo('abc', 3)).toBeNull();
  });

  it('preço com vírgula ou ponto e até duas casas', () => {
    expect(preco('45,50')).toBeNull();
    expect(preco('45.5')).toBeNull();
    expect(preco('12,345')).toMatch(/duas casas/);
    expect(preco('-1')).toMatch(/maior ou igual a zero/);
  });

  it('duração do serviço: 10 a 240, múltiplo de 5', () => {
    expect(duracaoServico('30')).toBeNull();
    expect(duracaoServico('7')).toMatch(/múltiplos de 5/);
    expect(duracaoServico('245')).toMatch(/240/);
    expect(duracaoServico('33')).toMatch(/múltiplos de 5/);
  });

  it('validar devolve só os campos inválidos, com a primeira regra que falhar', () => {
    const erros = validar({ nome: '', email: 'x' }, { nome: [obrigatorio], email: [obrigatorio, email] });
    expect(erros).toEqual({ nome: 'Campo obrigatório.', email: 'Informe um e-mail válido.' });
  });

  it('validar passa apenas o valor do campo para cada regra (regressão)', () => {
    // obrigatorio(v, mensagem) usaria um 2º argumento como mensagem — não pode receber os valores
    const erros = validar({ email: '', senha: '' }, { email: [obrigatorio] });
    expect(erros.email).toBe('Campo obrigatório.');
  });

  it('caminhoInterno bloqueia redirecionamento para outro site', () => {
    expect(caminhoInterno('/barbearias/1/agendar')).toBe(true);
    expect(caminhoInterno('//malicioso.test')).toBe(false);
    expect(caminhoInterno('https://malicioso.test')).toBe(false);
    expect(caminhoInterno('/\\malicioso.test')).toBe(false);
    expect(caminhoInterno(null)).toBe(false);
  });
});
