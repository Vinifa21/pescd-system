import { BasePage } from './BasePage.js';

// AL.04 - envio do relatório final.
export class ReportPage extends BasePage {
  async abrir(inscricaoId) {
    await this.page.goto(`/aluno/ofertas/${inscricaoId}/relatorio`);
  }

  get campoFrequencia() {
    return this.campo('Frequência (%)');
  }

  get cartaoDoPlanoAprovado() {
    return this.page.locator('.card').filter({ has: this.page.getByRole('heading', { name: 'Plano de trabalho aprovado' }) });
  }

  async preencher({ frequencia }) {
    await this.campoFrequencia.fill(frequencia);
  }

  async enviar() {
    await this.page.getByRole('button', { name: 'Enviar relatório' }).click();
  }
}
