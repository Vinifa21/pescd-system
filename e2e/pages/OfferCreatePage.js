import { BasePage } from './BasePage.js';

// S.01 - criação de oferta.
export class OfferCreatePage extends BasePage {
  async abrir() {
    await this.page.goto('/secretaria/ofertas/nova');
  }

  get opcoesDeProfessor() {
    return this.campo('Professor responsável').locator('option');
  }

  async preencher({ nome, semestre, inicio, fim, professor }) {
    if (nome) {
      await this.campo('Nome (opcional)').fill(nome);
    }
    await this.campo('Semestre').fill(semestre);
    await this.campo('Início').fill(inicio);
    await this.campo('Fim').fill(fim);
    await this.campo('Professor responsável').selectOption({ label: professor });
  }

  async criar(dados) {
    await this.preencher(dados);
    await this.page.getByRole('button', { name: 'Criar oferta' }).click();
  }
}
