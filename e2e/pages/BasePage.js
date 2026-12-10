const escaparRegex = (texto) => texto.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/**
 * Comportamento comum a todas as páginas. As páginas do front não têm
 * data-testid e os <label> não estão ligados aos campos (sem htmlFor), então os
 * campos são localizados pelo texto do rótulo dentro do seu .form-group.
 * Os PageObjects só agem e consultam: as asserções ficam nos testes.
 */
export class BasePage {
  constructor(page) {
    this.page = page;
  }

  // Campo (input, select ou textarea) cujo rótulo começa com o texto informado
  // (os rótulos obrigatórios terminam com " *").
  campo(rotulo, escopo = this.page) {
    const rotuloDoCampo = this.page.locator('label', {
      hasText: new RegExp(`^\\s*${escaparRegex(rotulo)}`),
    });
    return escopo.locator('.form-group').filter({ has: rotuloDoCampo }).locator('input, select, textarea');
  }

  get titulo() {
    return this.page.getByRole('heading', { level: 1 });
  }

  get alertaErro() {
    return this.page.locator('.alert-error');
  }

  get alertaSucesso() {
    return this.page.locator('.alert-success');
  }

  get usuarioLogado() {
    return this.page.locator('.user-chip');
  }

  linhaDaTabela(texto) {
    return this.page.getByRole('row').filter({ hasText: texto });
  }

  linkDoMenu(nome) {
    return this.page.getByRole('navigation').getByRole('link', { name: nome, exact: true });
  }

  async sair() {
    await this.page.getByRole('button', { name: 'Sair' }).click();
  }

  async anexar(arquivo) {
    await this.page.locator('input[type="file"]').setInputFiles(arquivo);
  }
}
