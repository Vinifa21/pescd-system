import { BasePage } from './BasePage.js';

// S.03 RN-3 - detalhes do aluno na oferta, com o histórico de status.
export class StudentDetailsPage extends BasePage {
  async abrir(ofertaId, inscricaoId) {
    await this.page.goto(`/secretaria/ofertas/${ofertaId}/alunos/${inscricaoId}`);
  }

  dado(rotulo) {
    return this.page.locator('dt', { hasText: rotulo }).locator('xpath=following-sibling::dd[1]');
  }

  get registrosDoHistorico() {
    return this.page.getByRole('row').filter({ has: this.page.locator('td') });
  }
}
