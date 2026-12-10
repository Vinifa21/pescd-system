import { test as base, expect } from '@playwright/test';
import { PescdApi } from './api.js';
import { Cenario } from './cenario.js';

/**
 * test estendido com três fixtures:
 *  - autenticarComo(credenciais): faz o login pela API no contexto do navegador,
 *    para os testes que não são do login não repetirem a tela de login;
 *  - criarCenario(opcoes): oferta + aluno inscrito prontos para o teste;
 *  - apiComo(credenciais): cliente da API para preparar dados avulsos.
 * Tudo que as fixtures abrem é fechado ao final de cada teste.
 */
export const test = base.extend({
  autenticarComo: async ({ page }, use) => {
    await use(async ({ usuario, senha }) => {
      const resposta = await page.request.post('/api/auth/login', {
        data: { username: usuario, password: senha },
      });
      expect(resposta.ok(), `login de "${usuario}" pela API`).toBeTruthy();
    });
  },

  criarCenario: async ({ baseURL }, use) => {
    const criados = [];
    await use(async (opcoes) => {
      const cenario = await Cenario.criar(baseURL, opcoes);
      criados.push(cenario);
      return cenario;
    });
    await Promise.all(criados.map((cenario) => cenario.encerrar()));
  },

  apiComo: async ({ baseURL }, use) => {
    const abertas = [];
    await use(async (credenciais) => {
      const api = await PescdApi.autenticar(baseURL, credenciais);
      abertas.push(api);
      return api;
    });
    await Promise.all(abertas.map((api) => api.encerrar()));
  },
});

export { expect };
