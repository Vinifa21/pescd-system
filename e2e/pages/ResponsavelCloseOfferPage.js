import { BasePage } from './BasePage.js';

// PR.03 - encerramento da oferta pelo professor responsável.
export class ResponsavelCloseOfferPage extends BasePage {
  async abrir(ofertaId) {
    await this.page.goto(`/professor/responsavel/ofertas/${ofertaId}/encerrar`);
  }

  // Valor do resumo consolidado (par dt/dd), ex.: resumo('Frequência média').
  resumo(rotulo) {
    return this.page.locator('dt', { hasText: rotulo }).locator('xpath=following-sibling::dd[1]');
  }

  get distribuicaoDeNotas() {
    return this.page.locator('.badge');
  }

  linhaDoAluno(nome) {
    return this.linhaDaTabela(nome);
  }

  async encerrar(licoesAprendidas) {
    await this.campo('Lições aprendidas').fill(licoesAprendidas);
    await this.page.getByRole('button', { name: 'Encerrar oferta' }).click();
  }
}
