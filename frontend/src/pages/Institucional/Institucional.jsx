import { Button } from '../../components/Button/Button';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import styles from './Institucional.module.css';

function Documento({ titulo, atualizado, children }) {
  return (
    <div className="pagina container">
      <article className={`painel ${styles.documento}`}>
        <h1>{titulo}</h1>
        <p className="texto-secundario">Última atualização: {atualizado}. Texto de referência de um projeto acadêmico.</p>
        {children}
      </article>
    </div>
  );
}

export function Termos() {
  return (
    <Documento titulo="Termos de Uso" atualizado="dezembro de 2026">
      <h2>1. O serviço</h2>
      <p>O BarberConnect aproxima clientes e barbearias: permite pesquisar estabelecimentos, consultar serviços e preços e marcar horários. O atendimento, o preço final e o pagamento são de responsabilidade da barbearia; não há pagamento pela plataforma.</p>
      <h2>2. Contas</h2>
      <p>Para criar uma conta é preciso ter 18 anos ou mais e informar dados verdadeiros. Você é responsável por manter sua senha em sigilo. Contas de barbeiro são criadas pelo proprietário da barbearia, com senha provisória que deve ser trocada no primeiro acesso.</p>
      <h2>3. Agendamentos</h2>
      <ul>
        <li>Cada cliente pode ter até 5 agendamentos futuros ao mesmo tempo.</li>
        <li>O cliente pode cancelar ou remarcar até 2 horas antes do horário marcado.</li>
        <li>A barbearia pode cancelar informando o motivo, que fica visível para o cliente.</li>
        <li>Faltas sem aviso podem ser registradas pela barbearia.</li>
      </ul>
      <h2>4. Uso adequado</h2>
      <p>É proibido usar a plataforma para reservar horários sem intenção de comparecer, publicar informações falsas ou tentar acessar dados de outras pessoas. Contas ou barbearias que descumprirem estes termos podem ser desativadas ou suspensas pela administração.</p>
    </Documento>
  );
}

export function Privacidade() {
  return (
    <Documento titulo="Política de Privacidade" atualizado="dezembro de 2026">
      <p>Esta política segue os princípios da Lei Geral de Proteção de Dados (Lei nº 13.709/2018): finalidade, necessidade, transparência e segurança.</p>
      <h2>Dados que coletamos</h2>
      <ul>
        <li><strong>Conta:</strong> nome, e-mail, telefone e senha (guardada apenas como hash, nunca em texto).</li>
        <li><strong>Agendamentos:</strong> barbearia, profissional, serviço, data, horário e observações que você escrever.</li>
        <li>Não coletamos CPF, data de nascimento, endereço do cliente nem dados de pagamento.</li>
      </ul>
      <h2>Para que usamos</h2>
      <p>Somente para operar os agendamentos: identificar você, mostrar seus horários e permitir que a barbearia entre em contato sobre o atendimento.</p>
      <h2>Com quem compartilhamos</h2>
      <p>A barbearia em que você marcou vê apenas seu nome, telefone e os dados do agendamento. Não vendemos nem cedemos dados a terceiros.</p>
      <h2>Seus direitos</h2>
      <p>Você pode consultar e corrigir seus dados na página de perfil e pedir a desativação da conta à administração. O histórico de atendimentos é mantido para a barbearia pelo tempo necessário à sua operação.</p>
      <h2>Segurança</h2>
      <p>O acesso é protegido por senha e token com validade limitada, as conexões devem usar HTTPS em produção e cada perfil só acessa o que é necessário para sua função.</p>
    </Documento>
  );
}

export function NotFound() {
  return (
    <div className="pagina container">
      <EmptyState nivel={1} titulo="Página não encontrada" descricao="O endereço pode estar incorreto ou a página foi removida." acao={<Button para="/">Ir para o início</Button>} />
    </div>
  );
}

export function AcessoNegado() {
  return (
    <div className="pagina container">
      <EmptyState nivel={1} titulo="Acesso negado" descricao="Seu perfil não tem permissão para acessar esta página." acao={<Button para="/">Ir para o início</Button>} />
    </div>
  );
}
