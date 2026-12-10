import { BasePage } from './BasePage.js';

// AL.01 - ofertas em que o aluno está inscrito.
export class EnrollmentsPage extends BasePage {
  async abrir() {
    await this.page.goto('/aluno/ofertas');
  }

  linhaDaOferta(nome) {
    return this.linhaDaTabela(nome);
  }

  statusDaOferta(nome) {
    return this.linhaDaOferta(nome).locator('.badge');
  }

  async abrirOferta(nome) {
    await this.linhaDaOferta(nome).getByRole('link', { name: 'Abrir' }).click();
  }
}
