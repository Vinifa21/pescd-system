import { BasePage } from './BasePage.js';

export class LoginPage extends BasePage {
  async abrir() {
    await this.page.goto('/login');
  }

  async entrarComo({ usuario, senha }) {
    await this.page.getByLabel('Usuário').fill(usuario);
    await this.page.getByLabel('Senha').fill(senha);
    await this.page.getByRole('button', { name: 'Entrar' }).click();
  }
}
