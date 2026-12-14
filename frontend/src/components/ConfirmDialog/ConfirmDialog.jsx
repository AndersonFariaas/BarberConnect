import { useState } from 'react';
import { Button } from '../Button/Button';
import { Textarea } from '../FormField/FormField';
import { Modal } from '../Modal/Modal';

/**
 * Confirmação de ações destrutivas. Com `pedirMotivo`, exige um texto antes de confirmar.
 * `aoConfirmar(motivo)` pode devolver uma Promise; o erro dela aparece no próprio diálogo.
 */
export function ConfirmDialog({
  aberto, titulo, mensagem, textoConfirmar = 'Confirmar', variante = 'perigo',
  pedirMotivo = false, motivoObrigatorio = false, rotuloMotivo = 'Motivo', aoConfirmar, aoCancelar,
}) {
  const [motivo, setMotivo] = useState('');
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);

  function fechar() {
    setMotivo('');
    setErro(null);
    aoCancelar();
  }

  async function confirmar() {
    if (pedirMotivo && motivoObrigatorio && !motivo.trim()) {
      setErro('Informe o motivo.');
      return;
    }
    setEnviando(true);
    setErro(null);
    try {
      await aoConfirmar(motivo.trim() || undefined);
      setMotivo('');
    } catch (e) {
      setErro(e?.mensagem ?? 'Não foi possível concluir a operação.');
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Modal
      aberto={aberto}
      titulo={titulo}
      aoFechar={fechar}
      largura="sm"
      rodape={
        <>
          <Button variante="secundario" onClick={fechar}>Voltar</Button>
          <Button variante={variante} onClick={confirmar} carregando={enviando}>{textoConfirmar}</Button>
        </>
      }
    >
      <div className="pilha">
        {typeof mensagem === 'string' ? <p>{mensagem}</p> : mensagem}
        {pedirMotivo && (
          <Textarea
            rotulo={rotuloMotivo}
            obrigatorio={motivoObrigatorio}
            value={motivo}
            maxLength={255}
            onChange={(e) => setMotivo(e.target.value)}
            erro={erro && motivoObrigatorio && !motivo.trim() ? erro : undefined}
          />
        )}
        {erro && !(motivoObrigatorio && !motivo.trim()) && <p role="alert" style={{ color: 'var(--cor-erro-texto)' }}>{erro}</p>}
      </div>
    </Modal>
  );
}
