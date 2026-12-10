import { BasePage } from './BasePage.js';

// AL.03 - envio da documentação comprobatória.
export class DocumentationPage extends BasePage {
  async abrir(inscricaoId) {
    await this.page.goto(`/aluno/ofertas/${inscricaoId}/documentacao`);
  }

  async preencher({ instituicao, disciplina, curso, cargaHoraria }) {
    await this.campo('Instituição').fill(instituicao);
    await this.campo('Nome da disciplina').fill(disciplina);
    await this.campo('Curso da disciplina').fill(curso);
    await this.campo('Carga horária').fill(cargaHoraria);
  }

  async enviar() {
    await this.page.getByRole('button', { name: 'Enviar documentação' }).click();
  }
}
