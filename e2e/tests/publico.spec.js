import { test, expect } from '../support/fixtures.js';
import { LoginPage } from '../pages/LoginPage.js';
import { PublicOffersPage } from '../pages/PublicOffersPage.js';
import { UsersPage } from '../pages/UsersPage.js';
import { USUARIOS } from '../support/constantes.js';

test('V.01 RN-1: a lista pública mostra as datas de início e de fim da oferta sem deslocar o dia', async ({ page, criarCenario }) => {
  test.fail(true, 'BUG: formatDate (frontend/src/utils/format.js) lê "2099-02-01" como UTC e, no fuso do Brasil, exibe 31/01/2099.');
  const cenario = await criarCenario({ oferta: { inicio: '2099-02-01', fim: '2099-06-30' } });
  const ofertas = new PublicOffersPage(page);

  await ofertas.abrir();

  await expect(ofertas.linhaDaOferta(cenario.oferta.nome)).toContainText(/01\/02\/2099\s*–\s*30\/06\/2099/);
});

test('U.01 RN-3: o login do secretário o leva à tela do seu perfil e ao sair ele perde o acesso', async ({ page }) => {
  const login = new LoginPage(page);
  await login.abrir();

  await login.entrarComo(USUARIOS.secretario);

  await expect(page).toHaveURL('/secretaria/ofertas');
  await expect(login.usuarioLogado).toContainText(USUARIOS.secretario.nome);

  await login.sair();

  await expect(page).toHaveURL('/login');
  await page.goto('/secretaria/ofertas');
  await expect(page).toHaveURL('/login');
});

test('AD.01 RN-1: o formulário só oferece os perfis Administrador, Secretário e Professor', async ({ page, autenticarComo }) => {
  test.fail(true, 'BUG: UsersPage.jsx também oferece o perfil "Aluno", que o back-end recusa ("O perfil deve ser Administrador, Secretário ou Professor.").');
  await autenticarComo(USUARIOS.admin);
  const usuarios = new UsersPage(page);

  await usuarios.abrir();

  await expect(usuarios.opcoesDePerfil).toHaveText(['Administrador', 'Secretário', 'Professor']);
});
