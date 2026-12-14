import { useEffect, useId, useState } from 'react';
import { IMAGEM_TAMANHO_MAXIMO, IMAGEM_TIPOS } from '../../utils/constantes';
import { Button } from '../Button/Button';
import styles from './ImageUpload.module.css';

/** Escolha da imagem com pré-visualização e validação de tipo e tamanho antes do envio. */
export function ImageUpload({ imagemAtual, aoEnviar, rotulo = 'Imagem de apresentação' }) {
  const id = useId();
  const [arquivo, setArquivo] = useState(null);
  const [previa, setPrevia] = useState(null);
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);

  // libera a URL temporária da pré-visualização anterior
  useEffect(() => () => previa && URL.revokeObjectURL?.(previa), [previa]);

  function escolher(evento) {
    const escolhido = evento.target.files?.[0];
    setErro(null);
    setArquivo(null);
    setPrevia(null);
    if (!escolhido) return;
    if (!IMAGEM_TIPOS.includes(escolhido.type)) {
      setErro('Use uma imagem JPG, PNG ou WebP.');
      return;
    }
    if (escolhido.size > IMAGEM_TAMANHO_MAXIMO) {
      setErro('A imagem deve ter no máximo 2 MB.');
      return;
    }
    setArquivo(escolhido);
    setPrevia(URL.createObjectURL ? URL.createObjectURL(escolhido) : null);
  }

  async function enviar() {
    setEnviando(true);
    setErro(null);
    try {
      await aoEnviar(arquivo);
      setArquivo(null);
      setPrevia(null);
    } catch (e) {
      setErro(e?.mensagem ?? 'Não foi possível enviar a imagem.');
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className={styles.upload}>
      <img src={previa ?? imagemAtual} alt={previa ? 'Pré-visualização da nova imagem' : 'Imagem atual'} className={styles.previa} />
      <div className={styles.controles}>
        <label htmlFor={id} className={styles.rotulo}>{rotulo}</label>
        <input id={id} type="file" accept={IMAGEM_TIPOS.join(',')} onChange={escolher} aria-describedby={`${id}-dica`} />
        <p id={`${id}-dica`} className={styles.dica}>JPG, PNG ou WebP, até 2 MB.</p>
        {erro && <p role="alert" className={styles.erro}>{erro}</p>}
        <Button tamanho="sm" onClick={enviar} disabled={!arquivo} carregando={enviando}>Enviar imagem</Button>
      </div>
    </div>
  );
}
