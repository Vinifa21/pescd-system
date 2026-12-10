import { BasePage } from './BasePage.js';

// S.03 - lista de ofertas do secretário.
export class OffersListPage extends BasePage {
  async abrir() {
    await this.page.goto('/secretaria/ofertas');
  }

  linhaDaOferta(nome) {
    return this.linhaDaTabela(nome);
  }

  statusDaOferta(nome) {
    return this.linhaDaOferta(nome).locator('.badge');
  }

  async abrirDetalhes(nome) {
    await this.linhaDaOferta(nome).getByRole('link', { name: 'Detalhes' }).click();
  }

  async novaOferta() {
    await this.page.getByRole('link', { name: 'Nova oferta' }).click();
  }
}
