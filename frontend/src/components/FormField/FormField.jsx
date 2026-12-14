import { useId } from 'react';
import styles from './FormField.module.css';

/** Rótulo, dica e mensagem de erro ligados ao campo (aria-describedby / aria-invalid). */
export function FormField({ id, rotulo, dica, erro, obrigatorio, children, className = '' }) {
  return (
    <div className={`${styles.campo} ${className}`}>
      {rotulo && (
        <label htmlFor={id} className={styles.rotulo}>
          {rotulo}
          {obrigatorio && <span aria-hidden="true" className={styles.obrigatorio}> *</span>}
        </label>
      )}
      {children}
      {dica && !erro && <p id={`${id}-dica`} className={styles.dica}>{dica}</p>}
      {erro && <p id={`${id}-erro`} className={styles.erro}>{erro}</p>}
    </div>
  );
}

function useCampo({ id, dica, erro }) {
  const gerado = useId();
  const campoId = id ?? gerado;
  const descricao = erro ? `${campoId}-erro` : dica ? `${campoId}-dica` : undefined;
  return { campoId, aria: { 'aria-invalid': erro ? true : undefined, 'aria-describedby': descricao } };
}

export function Input({ rotulo, dica, erro, obrigatorio, className, id, ...resto }) {
  const { campoId, aria } = useCampo({ id, dica, erro });
  return (
    <FormField id={campoId} rotulo={rotulo} dica={dica} erro={erro} obrigatorio={obrigatorio} className={className}>
      <input id={campoId} className={styles.entrada} required={obrigatorio} {...aria} {...resto} />
    </FormField>
  );
}

export function Select({ rotulo, dica, erro, obrigatorio, opcoes = [], vazio, className, id, ...resto }) {
  const { campoId, aria } = useCampo({ id, dica, erro });
  return (
    <FormField id={campoId} rotulo={rotulo} dica={dica} erro={erro} obrigatorio={obrigatorio} className={className}>
      <select id={campoId} className={styles.entrada} required={obrigatorio} {...aria} {...resto}>
        {vazio !== undefined && <option value="">{vazio}</option>}
        {opcoes.map((o) => (
          <option key={o.valor} value={o.valor}>{o.rotulo}</option>
        ))}
      </select>
    </FormField>
  );
}

export function Textarea({ rotulo, dica, erro, obrigatorio, className, id, rows = 3, ...resto }) {
  const { campoId, aria } = useCampo({ id, dica, erro });
  return (
    <FormField id={campoId} rotulo={rotulo} dica={dica} erro={erro} obrigatorio={obrigatorio} className={className}>
      <textarea id={campoId} rows={rows} className={styles.entrada} required={obrigatorio} {...aria} {...resto} />
    </FormField>
  );
}

export function Checkbox({ rotulo, erro, dica, className = '', id, ...resto }) {
  const { campoId, aria } = useCampo({ id, dica, erro });
  return (
    <div className={`${styles.campo} ${className}`}>
      <label htmlFor={campoId} className={styles.checkbox}>
        <input id={campoId} type="checkbox" {...aria} {...resto} />
        <span>{rotulo}</span>
      </label>
      {dica && !erro && <p id={`${campoId}-dica`} className={styles.dica}>{dica}</p>}
      {erro && <p id={`${campoId}-erro`} className={styles.erro}>{erro}</p>}
    </div>
  );
}
