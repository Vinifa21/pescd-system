import { BasePage } from './BasePage.js';

// S.02 (adicionar alunos), S.03 (acompanhar) e S.04 (encerrar) do secretário.
export class OfferDetailsPage extends BasePage {
  async abrir(ofertaId) {
    await this.page.goto(`/secretaria/ofertas/${ofertaId}`);
  }

  get statusDaOferta() {
    return this.page.locator('.card').first().locator('.badge');
  }

  get tituloDosAlunos() {
    return this.page.getByRole('heading', { name: /Alunos inscritos/ });
  }

  get mensagemSemAlunos() {
    return this.page.getByText('Nenhum aluno inscrito ainda.');
  }

  linhaDoAluno(nome) {
    return this.linhaDaTabela(nome);
  }

  async verDetalhesDoAluno(nome) {
    await this.linhaDoAluno(nome).getByRole('link', { name: 'Ver detalhes' }).click();
  }

  get cartaoDeNovoAluno() {
    return this.page.locator('.card').filter({ has: this.page.getByRole('heading', { name: /Adicionar aluno/ }) });
  }

  async adicionarAluno({ nome, email, ra }) {
    const cartao = this.cartaoDeNovoAluno;
    await this.campo('Nome completo', cartao).fill(nome);
    await this.campo('E-mail', cartao).fill(email);
    await this.campo('RA', cartao).fill(ra);
    await cartao.getByRole('button', { name: 'Adicionar' }).click();
  }

  async importarCsv(arquivo) {
    await this.anexar(arquivo);
    await this.page.getByRole('button', { name: 'Importar' }).click();
  }

  get botaoEncerrar() {
    return this.page.getByRole('button', { name: 'Encerrar oferta' });
  }

  async encerrarOferta() {
    await this.botaoEncerrar.click();
  }
}
