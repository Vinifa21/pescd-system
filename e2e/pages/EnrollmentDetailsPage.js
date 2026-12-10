import { BasePage } from './BasePage.js';

// AL.01 - detalhes da inscrição, com os envios e o histórico de status.
export class EnrollmentDetailsPage extends BasePage {
  async abrir(inscricaoId) {
    await this.page.goto(`/aluno/ofertas/${inscricaoId}`);
  }

  get status() {
    return this.page.locator('.card').first().locator('.badge');
  }

  get acaoEnviarPlano() {
    return this.page.getByRole('link', { name: /Enviar plano/ });
  }

  get acaoEnviarDocumentacao() {
    return this.page.getByRole('link', { name: /Enviar documentação/ });
  }

  get acaoEnviarRelatorio() {
    return this.page.getByRole('link', { name: /Enviar relatório/ });
  }

  cartao(titulo) {
    return this.page.locator('.card').filter({ has: this.page.getByRole('heading', { name: titulo }) });
  }

  get cartaoDoPlano() {
    return this.cartao('Plano de trabalho');
  }

  get cartaoDaDocumentacao() {
    return this.cartao('Documentação comprobatória');
  }

  get cartaoDoRelatorio() {
    return this.cartao('Relatório final');
  }

  get cartaoDoHistorico() {
    return this.cartao('Histórico de status');
  }
}
