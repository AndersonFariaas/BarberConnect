import { useCallback, useState } from 'react';

/**
 * Estado de formulário com validação no envio e erros vindos da API.
 * `validar(valores)` devolve { campo: mensagem } só para os campos inválidos.
 */
export function useForm(valoresIniciais, validar) {
  const [valores, setValores] = useState(valoresIniciais);
  const [erros, setErros] = useState({});
  const [erroGeral, setErroGeral] = useState(null);
  const [enviando, setEnviando] = useState(false);

  const definir = useCallback((nome, valor) => {
    setValores((atuais) => ({ ...atuais, [nome]: valor }));
    setErros((atuais) => {
      if (!atuais[nome]) return atuais;
      const { [nome]: _removido, ...resto } = atuais;
      return resto;
    });
  }, []);

  const handleChange = useCallback(
    (evento) => {
      const { name, value, type, checked } = evento.target;
      definir(name, type === 'checkbox' ? checked : value);
    },
    [definir],
  );

  const handleSubmit = (aoEnviar) => async (evento) => {
    evento?.preventDefault();
    const encontrados = validar ? validar(valores) : {};
    setErros(encontrados);
    setErroGeral(null);
    const primeiro = Object.keys(encontrados)[0];
    if (primeiro) {
      document.getElementsByName(primeiro)[0]?.focus();
      return;
    }
    setEnviando(true);
    try {
      await aoEnviar(valores);
    } catch (erro) {
      const campos = erro?.campos ?? {};
      setErros(campos);
      setErroGeral(
        Object.keys(campos).length ? 'Confira os campos destacados.' : erro?.mensagem ?? 'Ocorreu um erro inesperado.',
      );
      const campoComErro = Object.keys(campos)[0];
      if (campoComErro) document.getElementsByName(campoComErro)[0]?.focus();
    } finally {
      setEnviando(false);
    }
  };

  const reiniciar = useCallback((novos = valoresIniciais) => {
    setValores(novos);
    setErros({});
    setErroGeral(null);
  }, [valoresIniciais]);

  return { valores, erros, erroGeral, enviando, handleChange, handleSubmit, definir, setValores, setErros, setErroGeral, reiniciar };
}
