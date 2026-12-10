import { BasePage } from './BasePage.js';

/**
 * Painel de ofertas e alunos do professor. O front reutiliza o mesmo
 * componente para o supervisor (PS.01) e para o responsável (PR.04).
 */
class ProfessorDashboard extends BasePage {
  constructor(page, caminho, endpoint) {
    super(page);
    this.caminho = caminho;
    this.endpoint = endpoint;
  }

  // Espera a resposta da API que alimenta o painel, para que as asserções de
  // "não aparece" não passem antes de a lista terminar de carregar.
  async abrir() {
    await Promise.all([
      this.page.waitForResponse((resposta) => new URL(resposta.url()).pathname === this.endpoint),
      this.page.goto(this.caminho),
    ]);
  }

  cartaoDaOferta(nomeDaOferta) {
    return this.page.locator('.card').filter({ has: this.page.getByRole('heading', { name: nomeDaOferta }) });
  }

  linhaDoAluno(nomeDaOferta, nomeDoAluno) {
    return this.cartaoDaOferta(nomeDaOferta).getByRole('row').filter({ hasText: nomeDoAluno });
  }

  // Botão de ação do aluno (ex.: "Aprovar plano") ou o link "Ver detalhes".
  acaoDoAluno(nomeDaOferta, nomeDoAluno) {
    return this.linhaDoAluno(nomeDaOferta, nomeDoAluno).getByRole('link');
  }

  statusDoAluno(nomeDaOferta, nomeDoAluno) {
    return this.linhaDoAluno(nomeDaOferta, nomeDoAluno).locator('.badge');
  }

  async abrirAluno(nomeDaOferta, nomeDoAluno) {
    await this.acaoDoAluno(nomeDaOferta, nomeDoAluno).click();
  }
}

export class SupervisorDashboard extends ProfessorDashboard {
  constructor(page) {
    super(page, '/professor/supervisor', '/api/professor/supervisor/offers');
  }
}

export class ResponsavelDashboard extends ProfessorDashboard {
  constructor(page) {
    super(page, '/professor/responsavel', '/api/professor/responsavel/offers');
  }

  async verOferta(nomeDaOferta) {
    await this.cartaoDaOferta(nomeDaOferta).getByRole('link', { name: 'Ver oferta' }).click();
  }

  async encerrarOferta(nomeDaOferta) {
    await this.cartaoDaOferta(nomeDaOferta).getByRole('link', { name: 'Encerrar oferta' }).click();
  }
}
