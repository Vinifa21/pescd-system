import { BasePage } from './BasePage.js';

// PR.04 - acompanhamento de uma oferta pelo responsável, com busca de alunos.
export class ResponsavelOfferDetailsPage extends BasePage {
  async abrir(ofertaId) {
    await this.page.goto(`/professor/responsavel/ofertas/${ofertaId}`);
  }

  get statusDaOferta() {
    return this.page.locator('dt', { hasText: 'Status' }).locator('xpath=following-sibling::dd[1]');
  }

  linhaDoAluno(nome) {
    return this.linhaDaTabela(nome);
  }

  get mensagemSemResultado() {
    return this.page.getByText('Nenhum aluno encontrado.');
  }

  async buscar(nome) {
    await this.page.getByPlaceholder('Buscar aluno pelo nome').fill(nome);
    await this.page.getByRole('button', { name: 'Buscar' }).click();
  }
}
