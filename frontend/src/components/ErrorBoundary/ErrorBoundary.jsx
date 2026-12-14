import { Component } from 'react';
import { Button } from '../Button/Button';
import { EmptyState } from '../EmptyState/EmptyState';

/**
 * Evita a tela em branco quando uma página quebra ao renderizar. O erro some ao navegar
 * para outra rota (`local` muda).
 */
export class ErrorBoundary extends Component {
  constructor(props) {
    super(props);
    this.state = { erro: null, local: props.local };
  }

  static getDerivedStateFromError(erro) {
    return { erro };
  }

  static getDerivedStateFromProps(props, estado) {
    return props.local !== estado.local ? { erro: null, local: props.local } : null;
  }

  componentDidCatch(erro, info) {
    if (import.meta.env.DEV) console.error('Erro de renderização', erro, info.componentStack);
  }

  render() {
    if (!this.state.erro) return this.props.children;
    return (
      <div className="pagina container" role="alert">
        <EmptyState nivel={1}
          titulo="Algo deu errado nesta página"
          descricao="Tente recarregar. Se o problema continuar, volte ao início."
          acao={
            <div className="linha" style={{ justifyContent: 'center' }}>
              <Button onClick={() => window.location.reload()}>Recarregar</Button>
              <Button variante="secundario" onClick={() => window.location.assign('/')}>Ir para o início</Button>
            </div>
          }
        />
      </div>
    );
  }
}
