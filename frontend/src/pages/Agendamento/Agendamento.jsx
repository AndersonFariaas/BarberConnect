import { useEffect, useReducer, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Alert } from '../../components/Alert/Alert';
import { BarbeiroCard } from '../../components/BarbeiroCard/BarbeiroCard';
import { Button } from '../../components/Button/Button';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Textarea } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { SeletorDeHorario } from '../../components/SeletorDeHorario/SeletorDeHorario';
import { ServicoCard } from '../../components/ServicoCard/ServicoCard';
import { Stepper } from '../../components/Stepper/Stepper';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { agendamentoService } from '../../services/agendamentoService';
import { barbeariaService } from '../../services/barbeariaService';
import { PREFIXO_RASCUNHO_AGENDAMENTO } from '../../services/sessao';
import { dataPorExtenso, duracao, hora, moeda } from '../../utils/formatadores';
import styles from './Agendamento.module.css';

const ETAPAS = ['Profissional', 'Serviço', 'Data e horário', 'Revisão'];
const INICIAL = { etapa: 0, barbeiroId: null, servicoId: null, data: null, horario: null, observacao: '', versao: 0 };
// Recusas da API que significam "escolha outro horário"
const VOLTAR_PARA_HORARIO = new Set(['OCUPADO', 'ANTECEDENCIA_MINIMA', 'BLOQUEIO', 'FOLGA', 'FORA_DO_EXPEDIENTE', 'NO_INTERVALO', 'FORA_DA_GRADE', 'DATA_PASSADA', 'FORA_DO_HORIZONTE', 'DIA_FECHADO', 'CONFLITO_CLIENTE']);

function reducer(estado, acao) {
  switch (acao.tipo) {
    case 'barbeiro': return { ...INICIAL, versao: estado.versao, barbeiroId: acao.id, etapa: 1 };
    case 'servico': return { ...estado, servicoId: acao.id, data: null, horario: null, etapa: 2 };
    case 'data': return { ...estado, data: acao.data, horario: null };
    case 'horario': return { ...estado, horario: acao.horario };
    case 'observacao': return { ...estado, observacao: acao.texto };
    case 'irPara': return { ...estado, etapa: acao.etapa };
    case 'horarioRecusado': return { ...estado, horario: null, etapa: 2, versao: estado.versao + 1 };
    case 'reiniciar': return INICIAL;
    default: return estado;
  }
}

// A escolha fica na sessionStorage para sobreviver ao login no meio do fluxo (e à sessão expirada);
// o logout explícito apaga (sessao.js).
const chave = (id) => `${PREFIXO_RASCUNHO_AGENDAMENTO}${id}`;
function carregar(id) {
  try {
    return { ...INICIAL, ...JSON.parse(sessionStorage.getItem(chave(id)) ?? '{}') };
  } catch {
    return INICIAL;
  }
}

/** Agendamento guiado (RF13): profissional → serviço → data → horário → revisão → confirmação. */
export function Agendamento() {
  const { id } = useParams();
  const { usuario } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [estado, dispatch] = useReducer(reducer, id, carregar);
  const [confirmado, setConfirmado] = useState(null);
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const barbearia = useApi(() => barbeariaService.detalhar(id), ['barbearia', id]);

  useEffect(() => {
    if (!confirmado) sessionStorage.setItem(chave(id), JSON.stringify(estado));
  }, [id, estado, confirmado]);

  // A cada etapa: volta ao topo e leva o foco ao título (leitor de tela anuncia a etapa).
  const primeiraEtapa = useRef(true);
  useEffect(() => {
    if (primeiraEtapa.current) {
      primeiraEtapa.current = false;
      return;
    }
    window.scrollTo(0, 0);
    document.getElementById(confirmado ? 'titulo-confirmado' : 'titulo-etapa')?.focus({ preventScroll: true });
  }, [estado.etapa, confirmado]);

  if (barbearia.carregando && !barbearia.dados) return <Loading />;
  if (barbearia.erro) return <div className="pagina container"><ErrorMessage erro={barbearia.erro} aoTentarNovamente={barbearia.recarregar} /></div>;
  const b = barbearia.dados;
  if (!b) return null;

  if (confirmado) return <Confirmacao agendamento={confirmado} />;

  if (!b.agendavel) {
    return (
      <div className="pagina container pilha">
        <Alert tipo="aviso" titulo="Agendamento indisponível">{b.motivoIndisponibilidade ?? 'Esta barbearia não está recebendo agendamentos online.'}</Alert>
        <Link to={`/barbearias/${b.id}`}>Voltar para a barbearia</Link>
      </div>
    );
  }

  const barbeiros = b.barbeiros.filter((p) => p.ativo);
  const barbeiro = barbeiros.find((p) => p.id === estado.barbeiroId);
  const idsDoBarbeiro = new Set((barbeiro?.servicos ?? []).filter((s) => s.ativo).map((s) => s.id));
  const servicos = b.servicos.filter((s) => s.ativo && idsDoBarbeiro.has(s.id));
  const servico = servicos.find((s) => s.id === estado.servicoId);
  // a seleção salva pode ter ficado inválida (ex.: barbeiro desativado)
  const etapa = !barbeiro ? 0 : !servico ? Math.min(estado.etapa, 1) : estado.etapa;

  async function confirmar() {
    if (!usuario) {
      navigate(`/login?redirect=${encodeURIComponent(`/barbearias/${id}/agendar`)}`);
      return;
    }
    setEnviando(true);
    setErro(null);
    try {
      const criado = await agendamentoService.criar({
        barbeariaId: b.id, barbeiroId: barbeiro.id, servicoId: servico.id,
        data: estado.data, horarioInicio: estado.horario, observacao: estado.observacao.trim() || undefined,
      });
      sessionStorage.removeItem(chave(id));
      setConfirmado(criado);
      toast.sucesso('Agendamento confirmado!');
    } catch (e) {
      if (VOLTAR_PARA_HORARIO.has(e.codigo)) {
        dispatch({ tipo: 'horarioRecusado' });
        toast.erro(e.mensagem);
      } else {
        setErro(e);
      }
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="pagina container">
      <div className="cabecalho-pagina">
        <div>
          <h1>Agendar na {b.nome}</h1>
          <p>{b.endereco.bairro} · {b.endereco.cidade}/{b.endereco.estado}</p>
        </div>
        <Link to={`/barbearias/${b.id}`}>Voltar para a barbearia</Link>
      </div>
      <Stepper etapas={ETAPAS} atual={etapa} />

      <section className={`painel ${styles.etapa}`} aria-labelledby="titulo-etapa">
        {etapa === 0 && (
          <>
            <h2 id="titulo-etapa" tabIndex={-1}>Com quem você quer ser atendido?</h2>
            <div className="grade">
              {barbeiros.map((p) => (
                <BarbeiroCard key={p.id} barbeiro={p} selecionado={p.id === estado.barbeiroId} aoSelecionar={() => dispatch({ tipo: 'barbeiro', id: p.id })} />
              ))}
            </div>
          </>
        )}

        {etapa === 1 && (
          <>
            <h2 id="titulo-etapa" tabIndex={-1}>Qual serviço?</h2>
            {servicos.length === 0 && <p className="texto-secundario">Este profissional não tem serviços disponíveis no momento.</p>}
            <div className="pilha">
              {servicos.map((s) => (
                <ServicoCard key={s.id} servico={s} selecionado={s.id === estado.servicoId} aoSelecionar={() => dispatch({ tipo: 'servico', id: s.id })} />
              ))}
            </div>
            <div className="acoes-formulario">
              <Button variante="secundario" onClick={() => dispatch({ tipo: 'irPara', etapa: 0 })}>Voltar</Button>
            </div>
          </>
        )}

        {etapa === 2 && (
          <>
            <h2 id="titulo-etapa" tabIndex={-1}>Quando?</h2>
            <p className="texto-secundario">{servico.nome} com {barbeiro.nome} · {duracao(servico.duracaoMinutos)}</p>
            <SeletorDeHorario
              barbeiroId={barbeiro.id}
              servicoId={servico.id}
              data={estado.data}
              horario={estado.horario}
              versao={estado.versao}
              aoEscolherData={(data) => dispatch({ tipo: 'data', data })}
              aoEscolherHorario={(horario) => dispatch({ tipo: 'horario', horario })}
            />
            <div className="acoes-formulario">
              <Button variante="secundario" onClick={() => dispatch({ tipo: 'irPara', etapa: 1 })}>Voltar</Button>
              <Button disabled={!estado.data || !estado.horario} onClick={() => dispatch({ tipo: 'irPara', etapa: 3 })}>Continuar</Button>
            </div>
          </>
        )}

        {etapa === 3 && (
          <>
            <h2 id="titulo-etapa" tabIndex={-1}>Confira e confirme</h2>
            <dl className={styles.resumo}>
              <div><dt>Barbearia</dt><dd>{b.nome}</dd></div>
              <div><dt>Profissional</dt><dd>{barbeiro.nome}</dd></div>
              <div><dt>Serviço</dt><dd>{servico.nome} · {duracao(servico.duracaoMinutos)}</dd></div>
              <div><dt>Quando</dt><dd className={styles.quando}>{dataPorExtenso(estado.data)} às {hora(estado.horario)}</dd></div>
              <div><dt>Valor</dt><dd>{moeda(servico.preco)} <span className="texto-secundario">(pago na barbearia)</span></dd></div>
            </dl>
            <Textarea
              rotulo="Observação para o barbeiro"
              value={estado.observacao}
              maxLength={500}
              onChange={(e) => dispatch({ tipo: 'observacao', texto: e.target.value })}
              dica="Opcional. Ex.: preferências de corte."
            />
            {erro && <Alert tipo="erro">{erro.mensagem}</Alert>}
            {!usuario && <Alert tipo="info">Para confirmar, entre na sua conta de cliente. Sua escolha fica guardada.</Alert>}
            {usuario && usuario.role !== 'CLIENTE' && <Alert tipo="aviso">Agendamentos são feitos com uma conta de cliente.</Alert>}
            <div className="acoes-formulario">
              <Button variante="secundario" onClick={() => dispatch({ tipo: 'irPara', etapa: 2 })}>Voltar</Button>
              <Button onClick={confirmar} carregando={enviando} disabled={usuario && usuario.role !== 'CLIENTE'}>
                {usuario ? 'Confirmar agendamento' : 'Entrar para confirmar'}
              </Button>
            </div>
          </>
        )}
      </section>
    </div>
  );
}

function Confirmacao({ agendamento: a }) {
  return (
    <div className="pagina container">
      <section className={`painel ${styles.confirmacao}`} aria-labelledby="titulo-confirmado">
        <span className={styles.check} aria-hidden="true">✓</span>
        <h1 id="titulo-confirmado" tabIndex={-1}>Agendamento confirmado</h1>
        <p className={styles.quando}>{dataPorExtenso(a.data)} às {hora(a.horarioInicio)}</p>
        <p>{a.servico.nome} com {a.barbeiro.nome} na {a.barbearia.nome}</p>
        <p className="texto-secundario">{a.barbearia.endereco} — {a.barbearia.bairro}, {a.barbearia.cidade} · {moeda(a.preco)} (pago no local)</p>
        <p className="texto-secundario">Precisa mudar? Você pode remarcar ou cancelar até 2 horas antes.</p>
        <div className="linha" style={{ justifyContent: 'center', marginTop: 'var(--esp-4)' }}>
          <Button para="/cliente/agendamentos">Ver meus agendamentos</Button>
          <Button variante="secundario" para="/barbearias">Voltar à vitrine</Button>
        </div>
      </section>
    </div>
  );
}
