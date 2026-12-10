import { BasePage } from './BasePage.js';

// V.01 - lista pública de ofertas.
export class PublicOffersPage extends BasePage {
  async abrir() {
    await this.page.goto('/ofertas');
  }

  linhaDaOferta(nome) {
    return this.linhaDaTabela(nome);
  }

  // Posição (a partir de 0) da oferta na ordem em que a tabela a exibe.
  async posicaoDaOferta(nome) {
    await this.linhaDaOferta(nome).waitFor();
    const nomes = await this.page.locator('tbody tr td:first-child').allTextContents();
    return nomes.indexOf(nome);
  }
}
