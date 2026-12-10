import { BasePage } from './BasePage.js';

// PR.01 (concluir relatório) e PR.02 (analisar documentação) do professor responsável.
export class ResponsavelEnrollmentPage extends BasePage {
  async abrir(ofertaId, alunoId) {
    await this.page.goto(`/professor/responsavel/ofertas/${ofertaId}/alunos/${alunoId}`);
  }

  get status() {
    return this.page.locator('.page-header .badge');
  }

  dado(rotulo) {
    return this.page.locator('.info-item').filter({ hasText: rotulo }).locator('span');
  }

  get avaliacaoDoSupervisor() {
    return this.page.locator('.supervisor-box');
  }

  get botaoConcluirRelatorio() {
    return this.page.getByRole('button', { name: /Concluir relatório/ });
  }

  get botaoConcluirAnalise() {
    return this.page.getByRole('button', { name: /Concluir análise/ });
  }

  get campoFrequencia() {
    return this.campo('Frequência (%)');
  }

  get campoNota() {
    return this.campo('Nota final');
  }

  async preencherParecer({ parecer, frequencia, nota }) {
    await this.campo('Parecer').fill(parecer);
    await this.campoFrequencia.fill(frequencia);
    await this.campoNota.selectOption(nota);
  }

  async concluirRelatorio(dados) {
    await this.preencherParecer(dados);
    await this.botaoConcluirRelatorio.click();
  }

  async analisarDocumentacao(dados) {
    await this.preencherParecer(dados);
    await this.botaoConcluirAnalise.click();
  }
}
