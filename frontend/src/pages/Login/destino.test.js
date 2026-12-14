import { usuarios } from '../../test/fixtures';
import { destinoDepoisDoLogin } from './destino';

describe('destinoDepoisDoLogin', () => {
  it('vai para a área do perfil por padrão', () => {
    expect(destinoDepoisDoLogin(usuarios.cliente)).toBe('/cliente');
    expect(destinoDepoisDoLogin(usuarios.admin)).toBe('/admin');
  });

  it('respeita redirect interno e ignora endereço externo', () => {
    expect(destinoDepoisDoLogin(usuarios.cliente, '/barbearias/1/agendar')).toBe('/barbearias/1/agendar');
    expect(destinoDepoisDoLogin(usuarios.cliente, '//malicioso.test')).toBe('/cliente');
  });

  it('senha provisória sempre leva à troca de senha', () => {
    expect(destinoDepoisDoLogin({ ...usuarios.barbeiro, deveAlterarSenha: true }, '/barbeiro')).toBe('/alterar-senha');
  });
});
