import { BasePage } from './BasePage.js';

// PS.02 (aprovar plano) e PS.03 (aprovar relatório) do professor supervisor.
export class SupervisorEnrollmentPage extends BasePage {
  async abrir(ofertaId, alunoId) {
    await this.page.goto(`/professor/supervisor/ofertas/${ofertaId}/alunos/${alunoId}`);
  }

  get status() {
    return this.page.locator('.page-header .badge');
  }

  // Dados somente leitura do plano/relatório enviados pelo aluno.
  dado(rotulo) {
    return this.page.locator('.info-item').filter({ hasText: rotulo }).locator('span');
  }

  get botaoAprovarPlano() {
    return this.page.getByRole('button', { name: /Aprovar plano/ });
  }

  get botaoAprovarRelatorio() {
    return this.page.getByRole('button', { name: /Aprovar relatório/ });
  }

  get campoFrequencia() {
    return this.campo('Frequência confirmada');
  }

  get registrosDoHistorico() {
    return this.page.locator('.timeline li');
  }

  async aprovarPlano(parecer) {
    await this.campo('Parecer').fill(parecer);
    await this.botaoAprovarPlano.click();
  }

  async aprovarRelatorio({ parecer, frequencia, nota }) {
    await this.campo('Parecer').fill(parecer);
    await this.campoFrequencia.fill(frequencia);
    await this.campo('Sugestão de nota').selectOption(nota);
    await this.botaoAprovarRelatorio.click();
  }
}
