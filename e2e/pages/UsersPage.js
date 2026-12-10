import { BasePage } from './BasePage.js';

// AD.01 - administração de usuários.
export class UsersPage extends BasePage {
  async abrir() {
    await this.page.goto('/admin/usuarios');
  }

  linhaDoUsuario(nomeDeUsuario) {
    return this.linhaDaTabela(nomeDeUsuario);
  }

  get opcoesDePerfil() {
    return this.campo('Perfil').locator('option');
  }

  async preencher({ nome, email, usuario, senha, perfil }) {
    await this.campo('Nome completo').fill(nome);
    await this.campo('E-mail').fill(email);
    await this.campo('Usuário').fill(usuario);
    if (senha !== undefined) {
      await this.campo('Senha').fill(senha);
    }
    if (perfil !== undefined) {
      await this.campo('Perfil').selectOption({ label: perfil });
    }
  }

  async criar(dados) {
    await this.preencher(dados);
    await this.page.getByRole('button', { name: 'Criar' }).click();
  }

  async editar(nomeDeUsuario) {
    await this.linhaDoUsuario(nomeDeUsuario).getByRole('button', { name: 'Editar' }).click();
  }

  async salvar() {
    await this.page.getByRole('button', { name: 'Salvar' }).click();
  }

  // A remoção pede confirmação com window.confirm: o diálogo é aceito aqui.
  async remover(nomeDeUsuario) {
    this.page.once('dialog', (dialogo) => dialogo.accept());
    await this.linhaDoUsuario(nomeDeUsuario).getByRole('button', { name: 'Remover' }).click();
  }
}
